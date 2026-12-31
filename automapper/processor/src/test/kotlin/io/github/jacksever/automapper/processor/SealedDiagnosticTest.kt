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
import kotlin.io.path.readText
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

    @Test
    fun `test sealed enum leaves cannot be constructed`() {
        // Given
        val source = sealedConstructorSource(
            sourceLeaf = "enum class Status : Source { READY, DONE }",
            targetLeaf = "enum class Status : Target { READY, DONE }",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Source.Status")
        assertContains(charSequence = error, other = "Target.Status")
        assertContains(charSequence = error, other = "an enum requires an explicit entry")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test sealed abstract target cannot be instantiated`() {
        // Given
        val source = sealedConstructorSource(
            sourceLeaf = "data class Status(val id: Int) : Source",
            targetLeaf = "abstract class Status(val id: Int) : Target",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Source.Status")
        assertContains(charSequence = error, other = "Target.Status")
        assertContains(charSequence = error, other = "abstract")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test sealed private target constructor is inaccessible`() {
        // Given
        val source = sealedConstructorSource(
            sourceLeaf = "data class Status(val id: Int) : Source",
            targetLeaf = "class Status private constructor(val id: Int) : Target",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Source.Status")
        assertContains(charSequence = error, other = "Target.Status")
        assertContains(charSequence = error, other = "private")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test sealed protected target constructor is inaccessible`() {
        // Given
        val source = sealedConstructorSource(
            sourceLeaf = "data class Status(val id: Int) : Source",
            targetLeaf = "open class Status protected constructor(val id: Int) : Target",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Source.Status")
        assertContains(charSequence = error, other = "Target.Status")
        assertContains(charSequence = error, other = "protected")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test sealed reverse cannot instantiate an abstract leaf`() {
        // Given
        val source = sealedConstructorSource(
            sourceLeaf = "abstract class Status(val id: Int) : Source",
            targetLeaf = "data class Status(val id: Int) : Target",
            reversible = true,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Mapping: Target -> Source")
        assertContains(charSequence = error, other = "Sealed leaf: example.Target.Status -> example.Source.Status")
        assertContains(charSequence = error, other = "an abstract class cannot be instantiated")
        assertContains(
            charSequence = error,
            other = "Hint: Select a concrete target class or write an explicit mapping function.",
        )
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test sealed abstract source can map to a concrete target`() {
        // Given
        val source = sealedConstructorSource(
            sourceLeaf = "abstract class Status(val id: Int) : Source",
            targetLeaf = "data class Status(val id: Int) : Target",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "is Source.Status -> Target.Status(")
    }

    @Test
    fun `test sealed internal constructor is accessible in the same module`() {
        // Given
        val source = sealedConstructorSource(
            sourceLeaf = "data class Status(val id: Int) : Source",
            targetLeaf = "class Status internal constructor(val id: Int) : Target",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "is Source.Status -> Target.Status(")
    }

    @Test
    fun `test sealed object leaves use singleton references`() {
        // Given
        val source = sealedConstructorSource(
            sourceLeaf = "data object Status : Source",
            targetLeaf = "data object Status : Target",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "Source.Status -> Target.Status")
    }

    @Test
    fun `test sealed interface has no instances`() {
        // Given
        val source = sealedConstructorSource(
            sourceLeaf = "data class Status(val id: Int) : Source",
            targetLeaf = "interface Status : Target",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Cannot map sealed leaf")
        assertContains(charSequence = error, other = "interface")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test sealed secondary constructor cannot replace a primary constructor`() {
        // Given
        val source = sealedConstructorSource(
            sourceLeaf = "data class Status(val id: Int) : Source",
            targetLeaf = "class Status : Target { constructor(id: Int) }",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Cannot map sealed leaf")
        assertContains(charSequence = error, other = "no primary constructor")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test sealed inner class requires a receiver`() {
        // Given
        val source = sealedConstructorSource(
            sourceLeaf = "data class Status(val id: Int) : Source",
            targetLeaf = "class Owner { inner class Status(val id: Int) : Target }",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Cannot map sealed leaf")
        assertContains(charSequence = error, other = "enclosing instance")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test sealed private target class hides its public constructor`() {
        // Given
        val source = sealedConstructorSource(
            sourceLeaf = "data class Status(val id: Int) : Source",
            targetLeaf = "private class Status(val id: Int) : Target",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Cannot map sealed leaf")
        assertContains(charSequence = error, other = "private")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test renamed sealed leaf reports the selected constructor at the mapper declaration`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source {
                data class Legacy(val id: Int) : Source
            }

            sealed interface Target {
                class Current private constructor(val id: Int) : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "Legacy", to = "Current")],
                )
                fun map(source: Source): Target
            }
            """.trimIndent()
        val mapperLine = source.lines().indexOfFirst { line -> "fun map(" in line } + 1

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = mapperLine, actual = result.errorLocations.single()?.lineNumber)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Mapper: MapperModule.map")
        assertContains(charSequence = error, other = "Sealed leaf: example.Source.Legacy -> example.Target.Current")
        assertContains(charSequence = error, other = "the primary constructor is private")
        assertContains(charSequence = error, other = "Hint:")
    }

    @Test
    fun `test sealed internal constructor in a dependency is inaccessible`() {
        // Given
        val library = BinarySealedTarget::class.java.protectionDomain.codeSource.location.toURI()
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.processor.BinarySealedTarget

            sealed interface Source {
                data class Status(val id: Int) : Source
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): BinarySealedTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalLibraries = listOf(Path.of(library).toFile()),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "primary constructor is internal")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test public inline sealed mapping rejects an internal constructor`() {
        // Given
        val source = inlineSealedSource(constructor = "internal constructor")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "public inline")
        assertContains(charSequence = result.errors.single(), other = "@PublishedApi")
    }

    @Test
    fun `test public inline sealed mapping accepts a published internal constructor`() {
        // Given
        val source = inlineSealedSource(constructor = "@PublishedApi internal constructor")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "Target.Status")
    }

    /**
     * Generates a public inline extension that references a generic target leaf.
     */
    private fun inlineSealedSource(constructor: String): String = """
        package example

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule

        sealed interface Source<T> {
            data class Status<T>(val item: T) : Source<T>
        }

        sealed interface Target<T> {
            class Status<T> $constructor(val item: T) : Target<T>
        }

        @AutoMapperModule
        interface MapperModule {

            @AutoMapper(reversible = false)
            private inline fun <reified T> map(source: Source<T>): Target<T> =
                error(message = "This method only declares a mapping")
        }
        """

    /**
     * Varies the matched leaves independently so only the destination requires construction.
     */
    private fun sealedConstructorSource(
        sourceLeaf: String,
        targetLeaf: String,
        reversible: Boolean = false,
    ): String = """
        package example

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule

        sealed interface Source {
            $sourceLeaf
        }

        sealed interface Target {
            $targetLeaf
        }

        @AutoMapperModule
        internal interface MapperModule {

            @AutoMapper(reversible = $reversible)
            fun map(source: Source): Target
        }
        """
}

/**
 * Provides a target from a different compilation for constructor visibility checks.
 */
sealed interface BinarySealedTarget {

    /**
     * Exposes a public leaf with a module-private constructor.
     */
    class Status internal constructor(val id: Int) : BinarySealedTarget
}
