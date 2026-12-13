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
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

/** Verifies diagnostics for invalid mapper declarations and unsupported property mappings */
class MapperDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test mapper without source parameter reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Target(val value: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(): Target
            }
            """.trimIndent()
        val expectedMessage = "Function 'map' annotated with @AutoMapper must have exactly one parameter"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }

    @Test
    fun `test missing required target property reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Int, val required: String)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Cannot map property 'required' for example.Target. No matching property found in example.Source and no default value is provided"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }

    @Test
    fun `test nullable root mapping reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source<T>(val payload: T)
            data class Target<T>(val payload: T)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source<String>?): Target<String>
            }
            """.trimIndent()
        val expectedMessage = "Mapper 'map' must use non-nullable source and target types"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }

    @Test
    fun `test mapper with multiple source parameters reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(first: Source, second: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Function 'map' annotated with @AutoMapper must have exactly one parameter"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }

    @Test
    fun `test nullable target root reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target?
            }
            """.trimIndent()
        val expectedMessage = "Mapper 'map' must use non-nullable source and target types"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }

    @Test
    fun `test mismatched root kinds report a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            enum class Source { VALUE }
            data class Target(val value: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Unsupported mapping from example.Source to example.Target"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }

    @Test
    fun `test missing sealed target leaf reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            sealed interface Source {
                data object Present : Source
                data object Missing : Source
            }
            sealed interface Target {
                data object Present : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Target hierarchy is missing implementations for: Missing"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }

    @Test
    fun `test runtime fallback for unknown target property reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val value: Int)
            data class Target(val value: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [DefaultValue(property = "missing", source = DefaultValueSource.PARAMETER)],
                )
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "DefaultValue specified for non-existent property 'missing' in Target"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }

    @Test
    fun `test unsupported property conversion reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Boolean)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "No conversion available from 'Int' to 'Boolean'"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }
}
