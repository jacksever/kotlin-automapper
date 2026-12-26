/*
 * Copyright (c) 2026 Alexander Gorodnikov
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.jacksever.automapper.processor

import com.google.devtools.ksp.impl.KotlinSymbolProcessing
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * Verifies that sealed mappings reject ambiguous or incompatible leaves before writing generated code.
 */
class SealedDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test duplicate sealed object targets report all candidates`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            sealed interface Source {
                sealed interface Left : Source {
                    data object Item : Left
                }

                sealed interface Right : Source {
                    data object Item : Right
                }
            }

            sealed interface Target {
                sealed interface Left : Target {
                    data object Item : Left
                }

                sealed interface Right : Target {
                    data object Item : Right
                }
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """
        val expectedCandidates = "example.Target.Left.Item\n  - example.Target.Right.Item"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Ambiguous sealed leaf mapping")
        assertContains(charSequence = result.errors.single(), other = "example.Source.Left.Item")
        assertContains(charSequence = result.errors.single(), other = "example.Target")
        assertContains(charSequence = result.errors.single(), other = "matching 'Item'")
        assertContains(charSequence = result.errors.single(), other = expectedCandidates)
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test duplicate sealed data targets report a diagnostic regardless of declaration order`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            sealed interface Source {
                data class Item(val value: Int) : Source
            }

            sealed interface Target {
                sealed interface Right : Target {
                    data class Item(val value: Int) : Right
                }

                sealed interface Left : Target {
                    data class Item(val value: Int) : Left
                }
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """
        val expectedCandidates = "example.Target.Left.Item\n  - example.Target.Right.Item"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Ambiguous sealed leaf mapping")
        assertContains(charSequence = result.errors.single(), other = "example.Source.Item")
        assertContains(charSequence = result.errors.single(), other = "example.Target")
        assertContains(charSequence = result.errors.single(), other = "matching 'Item'")
        assertContains(charSequence = result.errors.single(), other = expectedCandidates)
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test renamed sealed leaf still rejects ambiguous targets`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source {
                data class Original(val value: Int) : Source
            }

            sealed interface Target {
                sealed interface Left : Target {
                    data class Renamed(val value: Int) : Left
                }

                sealed interface Right : Target {
                    data class Renamed(val value: Int) : Right
                }
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "Original", to = "Renamed")],
                )
                fun map(source: Source): Target
            }
            """
        val expectedCandidates = "example.Target.Left.Renamed\n  - example.Target.Right.Renamed"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Ambiguous sealed leaf mapping")
        assertContains(charSequence = result.errors.single(), other = "example.Source.Original")
        assertContains(charSequence = result.errors.single(), other = "example.Target")
        assertContains(charSequence = result.errors.single(), other = "matching 'Renamed'")
        assertContains(charSequence = result.errors.single(), other = expectedCandidates)
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test reverse sealed mapping rejects duplicate target names`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            sealed interface Source {
                sealed interface Left : Source {
                    data class Item(val value: Int) : Left
                }

                sealed interface Right : Source {
                    data class Item(val value: Int) : Right
                }
            }

            sealed interface Target {
                data class Item(val value: Int) : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper
                fun map(source: Source): Target
            }
            """
        val expectedCandidates = "example.Source.Left.Item\n  - example.Source.Right.Item"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Ambiguous sealed leaf mapping")
        assertContains(charSequence = result.errors.single(), other = "example.Target.Item")
        assertContains(charSequence = result.errors.single(), other = "example.Source")
        assertContains(charSequence = result.errors.single(), other = "matching 'Item'")
        assertContains(charSequence = result.errors.single(), other = expectedCandidates)
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test compatible generic sealed targets remain ambiguous`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            sealed interface Source<T> {
                data class Item<T>(val value: T) : Source<T>
            }

            sealed interface Target<T> {
                sealed interface Left<T> : Target<T> {
                    data class Item<T>(val value: T) : Left<T>
                }

                sealed interface Right<T> : Target<T> {
                    data class Item<T>(val value: T) : Right<T>
                }
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source<Int>): Target<Int>
            }
            """
        val expectedCandidates = "example.Target.Left.Item\n  - example.Target.Right.Item"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Ambiguous sealed leaf mapping")
        assertContains(charSequence = result.errors.single(), other = "example.Source.Item")
        assertContains(charSequence = result.errors.single(), other = "example.Target")
        assertContains(charSequence = result.errors.single(), other = "matching 'Item'")
        assertContains(charSequence = result.errors.single(), other = expectedCandidates)
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test open generic sealed targets remain ambiguous`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            sealed interface Source<T> {
                data class Item<T>(val value: T) : Source<T>
            }

            sealed interface Target<T> {
                sealed interface Left<T> : Target<T> {
                    data class Item<T>(val value: T) : Left<T>
                }

                sealed interface Right<T> : Target<T> {
                    data class Item<T>(val value: T) : Right<T>
                }
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun <T> map(source: Source<T>): Target<T>
            }
            """
        val expectedCandidates = "example.Target.Left.Item\n  - example.Target.Right.Item"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Ambiguous sealed leaf mapping")
        assertContains(charSequence = result.errors.single(), other = "example.Source.Item")
        assertContains(charSequence = result.errors.single(), other = "example.Target")
        assertContains(charSequence = result.errors.single(), other = "matching 'Item'")
        assertContains(charSequence = result.errors.single(), other = expectedCandidates)
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test sealed object cannot map to a class with constructor defaults`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            sealed interface Source {
                data object Empty : Source
            }

            sealed interface Target {
                data class Empty(val id: Int = 0) : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Incompatible sealed leaf mapping")
        assertContains(charSequence = result.errors.single(), other = "object 'example.Source.Empty'")
        assertContains(charSequence = result.errors.single(), other = "class 'example.Target.Empty'")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test sealed class cannot map to an object`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            sealed interface Source {
                data class Empty(val id: Int) : Source
            }

            sealed interface Target {
                data object Empty : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Incompatible sealed leaf mapping")
        assertContains(charSequence = result.errors.single(), other = "class 'example.Source.Empty'")
        assertContains(charSequence = result.errors.single(), other = "object 'example.Target.Empty'")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test renamed sealed object cannot map to a class`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source {
                object Empty : Source
            }

            sealed interface Target {
                data class Ready(val id: Int) : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "Empty", to = "Ready")],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Incompatible sealed leaf mapping")
        assertContains(charSequence = result.errors.single(), other = "object 'example.Source.Empty'")
        assertContains(charSequence = result.errors.single(), other = "class 'example.Target.Ready'")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }
}
