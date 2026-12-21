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

/** Verifies diagnostics for invalid registered converter signatures */
class ConverterDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test converter with multiple parameters reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Long)

            object InvalidConverter {

                @AutoConverter
                fun convert(first: Int, second: Int): Long = (first + second).toLong()
            }

            @AutoMapperModule(converters = [InvalidConverter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Invalid @AutoConverter function 'example.InvalidConverter.convert': must have exactly one parameter and a non-Unit return type"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }

    @Test
    fun `test converter with unresolved source type reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Long)

            object InvalidConverter {

                @AutoConverter
                fun convert(value: MissingSource): Long = 0L
            }

            @AutoMapperModule(converters = [InvalidConverter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Cannot resolve signature of @AutoConverter function 'example.InvalidConverter.convert' in registered converter 'example.InvalidConverter'"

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
    fun `test converter with unresolved return type reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Long)

            object InvalidConverter {

                @AutoConverter
                fun convert(value: Int): MissingTarget = error("Unresolved return type")
            }

            @AutoMapperModule(converters = [InvalidConverter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Cannot resolve signature of @AutoConverter function 'example.InvalidConverter.convert' in registered converter 'example.InvalidConverter'"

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
    fun `test converter returning Unit reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Long)

            object InvalidConverter {

                @AutoConverter
                fun convert(value: Int): Unit = Unit
            }

            @AutoMapperModule(converters = [InvalidConverter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Invalid @AutoConverter function 'example.InvalidConverter.convert': must have a non-Unit return type"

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
    fun `test converter with implicit Unit return reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Long)

            object InvalidConverter {

                @AutoConverter
                fun convert(value: Int) {
                    value.toLong()
                }
            }

            @AutoMapperModule(converters = [InvalidConverter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Invalid @AutoConverter function 'example.InvalidConverter.convert': must have a non-Unit return type"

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
    fun `test converter returning nullable Unit reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Long)

            object InvalidConverter {

                @AutoConverter
                fun convert(value: Int): Unit? = null
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, converters = [InvalidConverter::class])
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Invalid @AutoConverter function 'example.InvalidConverter.convert': must have a non-Unit return type"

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
    fun `test converter returning an alias of Unit reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Long)

            typealias Completion = Unit
            typealias ConverterResult = Completion

            object InvalidConverter {

                @AutoConverter
                fun convert(value: Int): ConverterResult = Unit
            }

            @AutoMapperModule(converters = [InvalidConverter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Invalid @AutoConverter function 'example.InvalidConverter.convert': must have a non-Unit return type"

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
    fun `test inherited converter returning substituted Unit reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Long)

            open class ConverterBase<T> {

                @AutoConverter
                fun convert(value: Int): T = error(message = "Unused test converter")
            }

            object InvalidConverter : ConverterBase<Unit>()

            @AutoMapperModule(converters = [InvalidConverter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Invalid @AutoConverter function 'example.InvalidConverter.convert': must have a non-Unit return type"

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
