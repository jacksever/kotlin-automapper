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
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

/** Verifies diagnostics for invalid context dependencies, inference, and generated signatures */
class ContextParameterDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test missing converter context reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class Settings
            class OtherSettings
            data class Source(val value: Int)
            data class Target(val value: String)

            object Converter {

                @AutoConverter
                context(settings: Settings)
                fun convert(value: Int): String = value.toString()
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
        assertContains(charSequence = result.errors.single(), other = "Hint: Provide context(_: Settings)")
    }

    @Test
    fun `test incompatible context type reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class Settings
            class OtherSettings
            data class Source(val value: Int)
            data class Target(val value: String)

            object Converter {

                @AutoConverter
                context(settings: Settings)
                fun convert(value: Int): String = value.toString()
            }

            @AutoMapperModule(converters = [Converter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                context(settings: OtherSettings)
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

    @Test
    fun `test nullable context cannot satisfy a required non-null dependency`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class Settings
            class OtherSettings
            data class Source(val value: Int)
            data class Target(val value: String)

            object Converter {

                @AutoConverter
                context(settings: Settings)
                fun convert(value: Int): String = value.toString()
            }

            @AutoMapperModule(converters = [Converter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                context(settings: Settings?)
                fun map(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "requires context 'Settings', but no matching value is available"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "Available: settings: Settings?, receiver: Source")
        assertContains(charSequence = result.errors.single(), other = "change 'settings: Settings?' to 'settings: Settings'")
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }

    @Test
    fun `test ambiguous context values report a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class Settings
            class OtherSettings
            data class Source(val value: Int)
            data class Target(val value: String)

            object Converter {

                @AutoConverter
                context(settings: Settings)
                fun convert(value: Int): String = value.toString()
            }

            @AutoMapperModule(converters = [Converter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                context(first: Settings, second: Settings)
                fun map(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "requires context 'Settings', but matching values are ambiguous"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "Available: first: Settings, second: Settings, receiver: Source")
        assertContains(charSequence = result.errors.single(), other = "Hint: Keep exactly one")
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }

    @Test
    fun `test context name conflicting with a runtime fallback reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            class Settings
            data class Source(val id: Int)
            data class Target(val id: Int, val value: String)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", source = DefaultValueSource.PARAMETER)])
                context(value: Settings)
                fun map(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Context parameter 'value' in mapper 'map' conflicts with a runtime default parameter"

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
    fun `test renamed context parameters do not distinguish generated signatures`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class Settings
            class OtherSettings
            data class Source(val value: Int)
            data class Target(val value: String)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                context(first: Settings)
                fun first(from: Source): Target

                @AutoMapper(reversible = false)
                context(second: Settings)
                fun second(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Conflicting generated mapping signature"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "Signature: ")
        assertContains(charSequence = result.errors.single(), other = "  - first: ")
        assertContains(charSequence = result.errors.single(), other = "  - second: ")
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }

    @Test
    fun `test aliased context types do not distinguish generated signatures`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class Settings
            class OtherSettings
            data class Source(val value: Int)
            data class Target(val value: String)
            typealias Alias = Settings

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                context(first: Settings)
                fun first(from: Source): Target

                @AutoMapper(reversible = false)
                context(second: Alias)
                fun second(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Conflicting generated mapping signature"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "Signature: ")
        assertContains(charSequence = result.errors.single(), other = "  - first: ")
        assertContains(charSequence = result.errors.single(), other = "  - second: ")
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }

    @Test
    fun `test unresolved converter context reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class Settings
            class OtherSettings
            data class Source(val value: Int)
            data class Target(val value: String)

            object Converter {

                @AutoConverter
                context(settings: MissingSettings)
                fun convert(value: Int): String = value.toString()
            }

            @AutoMapperModule(converters = [Converter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Cannot resolve signature of @AutoConverter function 'Converter.convert'"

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
    fun `test ambiguous generic context inference reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class Settings<T>
            data class Source(val value: Int)
            data class Target(val value: String)

            object Converter {

                @AutoConverter
                context(settings: Settings<T>)
                fun <T> convert(value: Int): String = value.toString()
            }

            @AutoMapperModule(converters = [Converter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                context(first: Settings<Int>, second: Settings<String>)
                fun map(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Ambiguous context type arguments for converter 'Converter.convert'"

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
    fun `test missing generic context does not silently fall back to built-in conversion`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class Settings<T>
            data class Source(val value: Int)
            data class Target(val value: String)

            object Converter {

                @AutoConverter
                context(settings: Settings<T>)
                fun <T> convert(value: Int): String = value.toString()
            }

            @AutoMapperModule(converters = [Converter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Cannot infer context type arguments for converter 'Converter.convert'"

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
    fun `test context subtypes at the same scope remain ambiguous`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            interface Settings
            class OtherSettings : Settings
            data class Source(val value: Int)
            data class Target(val value: String)

            object Converter {

                @AutoConverter
                context(settings: Settings)
                fun convert(value: Int): String = value.toString()
            }

            @AutoMapperModule(converters = [Converter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                context(first: Settings, second: OtherSettings)
                fun map(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "requires context 'Settings', but matching values are ambiguous"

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
    fun `test extension receiver and declared context at the same scope remain ambiguous`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            interface Settings
            class OtherSettings : Settings
            data class Source(val value: Int) : Settings
            data class Target(val value: String)

            object Converter {

                @AutoConverter
                context(settings: Settings)
                fun convert(value: Int): String = value.toString()
            }

            @AutoMapperModule(converters = [Converter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                context(settings: OtherSettings)
                fun map(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "requires context 'Settings', but matching values are ambiguous"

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
    fun `test reordered context parameters do not distinguish generated signatures`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class FirstSettings
            class SecondSettings
            data class Source(val value: Int)
            data class Target(val value: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                context(first: FirstSettings, second: SecondSettings)
                fun firstMapper(from: Source): Target

                @AutoMapper(reversible = false)
                context(second: SecondSettings, first: FirstSettings)
                fun secondMapper(from: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Conflicting generated mapping signature"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "Signature: ")
        assertContains(charSequence = result.errors.single(), other = "  - firstMapper: ")
        assertContains(charSequence = result.errors.single(), other = "  - secondMapper: ")
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }
}
