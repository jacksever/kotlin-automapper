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

/** Verifies diagnostics for unsupported map entry types, container pairs, and context dependencies */
class MapDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test unsupported map key conversion reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val items: Map<Boolean, Int>)
            data class Target(val items: Map<Long, Int>)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "No conversion available from 'Boolean' to 'Long'"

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
    fun `test unsupported map value conversion reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val items: Map<Int, Int>)
            data class Target(val items: Map<Int, Boolean>)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(from: Source): Target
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

    @Test
    fun `test map to list conversion reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val items: Map<Int, Int>)
            data class Target(val items: List<Long>)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "No conversion available"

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
    fun `test list to map conversion reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val items: List<Int>)
            data class Target(val items: Map<Int, Int>)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "No conversion available"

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
    fun `test map key converter without context does not silently use built-in conversion`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class Settings
            data class Source(val items: Map<Int, String>)
            data class Target(val items: Map<Long, String>)

            object Converter {

                @AutoConverter
                context(settings: Settings)
                fun convert(value: Int): Long = value.toLong()
            }

            @AutoMapperModule(converters = [Converter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "requires context 'Settings', but no matching value is available"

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
