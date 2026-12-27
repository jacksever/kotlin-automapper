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
 * Checks whether generated extensions can call the selected converter.
 */
class ConverterCallabilityDiagnosticTest {

    /**
     * Isolates the processor inputs and generated Kotlin sources for each test.
     */
    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test suspend converter requires a coroutine`() {
        // Given
        val source = source(modifier = "suspend ")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Parser.parse")
        assertContains(charSequence = error, other = "suspend")
        val registration = source.trimIndent().lines().indexOfFirst { line -> "@AutoMapperModule" in line }

        assertEquals(expected = registration + 1, actual = result.errorLocations.single()?.lineNumber)
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test private converter is inaccessible from the generated file`() {
        // Given
        val source = source(modifier = "private ")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Parser.parse")
        assertContains(charSequence = error, other = "private")
    }

    @Test
    fun `test instance converter requires a receiver`() {
        // Given
        val source = source(owner = "class Parser")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Parser.parse")
        assertContains(charSequence = error, other = "instance")
    }

    @Test
    fun `test public inline mapping cannot call an internal owner`() {
        // Given
        val source = inlineSource(owner = "internal object Parser")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Parser.parse")
        assertContains(charSequence = error, other = "public inline")
        assertContains(charSequence = error, other = "Property: View.amount")
        assertContains(charSequence = error, other = "@PublishedApi")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/BoxMapper.kt").exists())
    }

    @Test
    fun `test public inline mapping cannot call an internal method`() {
        // Given
        val source = inlineSource(modifier = "internal ")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Parser.parse")
        assertContains(charSequence = error, other = "public inline")
        assertContains(charSequence = error, other = "Property: View.amount")
        assertContains(charSequence = error, other = "@PublishedApi")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/BoxMapper.kt").exists())
    }

    @Test
    fun `test internal object supports ordinary mapping`() {
        // Given
        val source = source(owner = "internal object Parser")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "Parser.parse(")
    }

    @Test
    fun `test published internal object supports public inline mapping`() {
        // Given
        val source = inlineSource(owner = "@PublishedApi internal object Parser")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/BoxMapper.kt").readText()

        assertContains(charSequence = generated, other = "Parser.parse(")
    }

    @Test
    fun `test internal inline mapping can use an internal object`() {
        // Given
        val source = inlineSource(owner = "internal object Parser", module = "internal interface MapperModule")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/BoxMapper.kt").readText()

        assertContains(charSequence = generated, other = "Parser.parse(")
    }

    @Test
    fun `test invalid local registration does not suppress an unrelated mapper`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val amount: String)
            data class Target(val amount: Int)
            data class Receipt(val amount: Int)

            object Parser {

                @AutoConverter
                suspend fun parse(text: String): Int = text.toInt()
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, converters = [Parser::class])
                fun invalid(source: Source): Target

                @AutoMapper(reversible = false)
                fun valid(source: Target): Receipt
            }
            """.trimIndent()
        val registration = source.lines().indexOfFirst { line -> "converters =" in line }

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = registration + 1, actual = result.errorLocations.single()?.lineNumber)
        assertContains(charSequence = result.errors.single(), other = "Parser.parse")
        val generated = workingDirectory.resolve("output/kotlin/example/TargetMapper.kt").readText()

        assertContains(charSequence = generated, other = "Target.asReceipt()")
    }

    @Test
    fun `test private converter owner is inaccessible from another file`() {
        // Given
        val source = source(owner = "private object Parser")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "private")
    }

    @Test
    fun `test member extension requires an additional receiver`() {
        // Given
        val source = source(method = "String.parse")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "extension receiver")
    }

    @Test
    fun `test protected inherited method cannot be called through an object`() {
        // Given
        val source = source(
            converter = inheritedParser(modifier = "protected "),
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "protected")
    }

    @Test
    fun `test public inline mapping checks enclosing objects`() {
        // Given
        val source = inlineSource(
            converter = """
                internal object Outer {

                    object Parser {

                        @AutoConverter
                        fun parse(text: String): Int = text.toInt()
                    }
                }
            """,
            registration = "Outer.Parser",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "Outer")
    }

    @Test
    fun `test public inline mapping reports nested element path`() {
        // Given
        val source = inlineSource(owner = "internal object Parser", input = "List<String>", output = "List<Int>")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "Property: View.amount[]")
    }

    @Test
    fun `test published internal method supports public inline mapping`() {
        // Given
        val source = inlineSource(modifier = "@PublishedApi internal ")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/BoxMapper.kt").readText()

        assertContains(charSequence = generated, other = "parse(")
    }

    @Test
    fun `test unused internal converter does not affect a public inline mapping`() {
        // Given
        val source = inlineSource(owner = "internal object Parser", output = "String")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/BoxMapper.kt").readText()

        assertFalse(actual = "Parser" in generated)
    }

    @Test
    fun `test registered companion supplies the converter receiver`() {
        // Given
        val source = source(
            converter = """
                class Factory {

                    companion object {

                        @AutoConverter
                        fun parse(text: String): Int = text.toInt()
                    }
                }
            """,
            registration = "Factory.Companion",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "parse(")
    }

    @Test
    fun `test inherited method uses the registered object as receiver`() {
        // Given
        val source = source(converter = inheritedParser())

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "parse(")
    }

    /**
     * Provides the receiver through a concrete object while keeping the annotated method inherited.
     */
    private fun inheritedParser(modifier: String = ""): String = """
        open class Base {

            @AutoConverter
            ${modifier}fun parse(text: String): Int = text.toInt()
        }

        object Parser : Base()
        """

    /**
     * Varies the registered owner and method while keeping the conversion applicable.
     */
    private fun source(
        owner: String = "object Parser",
        modifier: String = "",
        method: String = "parse",
        converter: String = "$owner { @AutoConverter ${modifier}fun $method(text: String): Int = text.toInt() }",
        registration: String = "Parser",
    ): String = """
        package example

        import io.github.jacksever.automapper.annotation.AutoConverter
        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule

        data class Source(val amount: String)
        data class Target(val amount: Int)

        $converter

        @AutoMapperModule(converters = [$registration::class])
        internal interface MapperModule {

            @AutoMapper(reversible = false)
            fun map(source: Source): Target
        }
        """

    /**
     * Uses a private reified declaration so only the generated extension exposes an inline API.
     */
    private fun inlineSource(
        owner: String = "object Parser",
        modifier: String = "",
        module: String = "interface MapperModule",
        input: String = "String",
        output: String = "Int",
        converter: String = "$owner { @AutoConverter ${modifier}fun parse(text: String): Int = text.toInt() }",
        registration: String = "Parser",
    ): String = """
        package example

        import io.github.jacksever.automapper.annotation.AutoConverter
        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule

        data class Box<T>(val item: T, val amount: $input)
        data class View<T>(val item: T, val amount: $output)

        $converter

        @AutoMapperModule(converters = [$registration::class])
        $module {

            @AutoMapper(reversible = false)
            private inline fun <reified T> map(source: Box<T>): View<T> =
                error(message = "This method only declares a mapping")
        }
        """
}
