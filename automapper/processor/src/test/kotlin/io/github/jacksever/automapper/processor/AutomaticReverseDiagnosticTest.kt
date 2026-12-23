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
 * Verifies diagnostics for automatic inverses that combine explicit and implicit assignments.
 */
class AutomaticReverseDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test implicit enum entry conflicts with an explicit inverse`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            enum class Source { OLD, NEW }
            enum class Target { NEW }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    propertyMappings = [
                        PropertyMapping(from = "OLD", to = "NEW"),
                    ],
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
        assertContains(charSequence = result.errors.single(), other = "Ambiguous automatic reverse mapping")
        assertContains(charSequence = result.errors.single(), other = "example.MapperModule.map")
        assertContains(charSequence = result.errors.single(), other = "example.Source.OLD -> example.Target.NEW (explicit rule)")
        assertContains(charSequence = result.errors.single(), other = "example.Source.NEW -> example.Target.NEW (name match)")
        assertContains(charSequence = result.errors.single(), other = "Set reversible = false")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test implicit property copy conflicts with an explicit inverse`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            data class Source(val name: String)
            data class Target(val name: String, val displayName: String)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    propertyMappings = [
                        PropertyMapping(from = "name", to = "displayName"),
                    ],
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
        assertContains(charSequence = result.errors.single(), other = "Ambiguous automatic reverse mapping")
        assertContains(charSequence = result.errors.single(), other = "example.MapperModule.map")
        assertContains(charSequence = result.errors.single(), other = "example.Source.name -> example.Target.displayName (explicit rule)")
        assertContains(charSequence = result.errors.single(), other = "example.Source.name -> example.Target.name (name match)")
        assertContains(charSequence = result.errors.single(), other = "Set reversible = false")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test implicit sealed variant conflicts with an explicit inverse`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source { data object Legacy : Source; data object Current : Source }
            sealed interface Target { data object Current : Target }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    propertyMappings = [
                        PropertyMapping(from = "Legacy", to = "Current"),
                    ],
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
        assertContains(charSequence = result.errors.single(), other = "Ambiguous automatic reverse mapping")
        assertContains(charSequence = result.errors.single(), other = "example.MapperModule.map")
        assertContains(charSequence = result.errors.single(), other = "example.Source.Legacy -> example.Target.Current (explicit rule)")
        assertContains(charSequence = result.errors.single(), other = "example.Source.Current -> example.Target.Current (name match)")
        assertContains(charSequence = result.errors.single(), other = "Set reversible = false")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test implicit sealed property copy conflicts within its actual leaf pair`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source { data class Loaded(val name: String) : Source }
            sealed interface Target { data class Ready(val name: String, val displayName: String) : Target }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    propertyMappings = [
                        PropertyMapping(from = "Loaded", to = "Ready"),
                        PropertyMapping(from = "name", to = "displayName"),
                    ],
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
        assertContains(charSequence = result.errors.single(), other = "Ambiguous automatic reverse mapping")
        assertContains(charSequence = result.errors.single(), other = "example.MapperModule.map")
        assertContains(charSequence = result.errors.single(), other = "example.Source.Loaded.name -> example.Target.Ready.displayName (explicit rule)")
        assertContains(charSequence = result.errors.single(), other = "example.Source.Loaded.name -> example.Target.Ready.name (name match)")
        assertContains(charSequence = result.errors.single(), other = "Set reversible = false")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test open generic property copy conflicts with an explicit inverse`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            data class Source<T>(val payload: T)
            data class Target<T>(val payload: T, val value: T)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    propertyMappings = [
                        PropertyMapping(from = "payload", to = "value"),
                    ],
                )
                fun <T> map(source: Source<T>): Target<T>
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Ambiguous automatic reverse mapping")
        assertContains(charSequence = result.errors.single(), other = "example.MapperModule.map")
        assertContains(charSequence = result.errors.single(), other = "example.Source.payload -> example.Target.value (explicit rule)")
        assertContains(charSequence = result.errors.single(), other = "example.Source.payload -> example.Target.payload (name match)")
        assertContains(charSequence = result.errors.single(), other = "Set reversible = false")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test open generic sealed variants conflict with an explicit inverse`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source<T> { data class Legacy<T>(val value: T) : Source<T>; data class Current<T>(val value: T) : Source<T> }
            sealed interface Target<T> { data class Current<T>(val value: T) : Target<T> }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    propertyMappings = [
                        PropertyMapping(from = "Legacy", to = "Current"),
                    ],
                )
                fun <T> map(source: Source<T>): Target<T>
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Ambiguous automatic reverse mapping")
        assertContains(charSequence = result.errors.single(), other = "example.MapperModule.map")
        assertContains(charSequence = result.errors.single(), other = "example.Source.Legacy -> example.Target.Current (explicit rule)")
        assertContains(charSequence = result.errors.single(), other = "example.Source.Current -> example.Target.Current (name match)")
        assertContains(charSequence = result.errors.single(), other = "Set reversible = false")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test inherited property copy conflicts with an explicit inverse`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            interface Named { val name: String }
            data class Source(override val name: String) : Named
            data class Target(val name: String, val displayName: String)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    propertyMappings = [
                        PropertyMapping(from = "name", to = "displayName"),
                    ],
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
        assertContains(charSequence = result.errors.single(), other = "Ambiguous automatic reverse mapping")
        assertContains(charSequence = result.errors.single(), other = "example.MapperModule.map")
        assertContains(charSequence = result.errors.single(), other = "example.Source.name -> example.Target.displayName (explicit rule)")
        assertContains(charSequence = result.errors.single(), other = "example.Source.name -> example.Target.name (name match)")
        assertContains(charSequence = result.errors.single(), other = "Set reversible = false")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test a fallback does not hide an ambiguous property inverse`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping
            import io.github.jacksever.automapper.annotation.DefaultValue

            data class Source(val name: String?)
            data class Target(val name: String?, val displayName: String)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    propertyMappings = [
                        PropertyMapping(from = "name", to = "displayName"),
                    ],
                    defaultValues = [DefaultValue(property = "displayName", value = "Guest")],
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
        assertContains(charSequence = result.errors.single(), other = "Ambiguous automatic reverse mapping")
        assertContains(charSequence = result.errors.single(), other = "example.MapperModule.map")
        assertContains(charSequence = result.errors.single(), other = "example.Source.name -> example.Target.displayName (explicit rule)")
        assertContains(charSequence = result.errors.single(), other = "example.Source.name -> example.Target.name (name match)")
        assertContains(charSequence = result.errors.single(), other = "Set reversible = false")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }
}
