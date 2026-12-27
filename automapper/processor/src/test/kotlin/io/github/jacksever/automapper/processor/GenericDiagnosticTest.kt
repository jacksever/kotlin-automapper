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
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Verifies diagnostics for unresolved generic arguments, projections, and conflicting signatures.
 */
class GenericDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test underdetermined sealed type parameter reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            sealed interface Source<T> {
                data class Value<T>(val payload: T) : Source<T>
            }
            sealed interface Target<T> {
                data class Value<A, B>(val payload: A, val extra: B) : Target<A>
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source<String>): Target<String>
            }
            """.trimIndent()
        val expectedMessage = "Cannot infer type arguments for sealed subclass 'example.Target.Value'"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            expectedMessage = expectedMessage,
            workingDirectory = workingDirectory,
        )
        assertContains(charSequence = result.errors.single(), other = "Mapping: Source<String> -> Target<String>")
        assertContains(charSequence = result.errors.single(), other = "Unresolved: B")
        assertContains(charSequence = result.errors.single(), other = "Hint: Expose the missing type parameters")
    }

    @Test
    fun `test unconstructible projected target reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val payload: Int)
            data class Target<T : Comparable<T>>(val payload: T)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target<*>
            }
            """.trimIndent()
        val expectedMessage = "Hint: Use concrete target type arguments"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            expectedMessage = expectedMessage,
            workingDirectory = workingDirectory,
        )
        assertContains(charSequence = result.errors.single(), other = "Constructor: Target<*>\nBounds: T: Comparable<T>")
    }

    @Test
    fun `test generic mappings with conflicting receiver report a diagnostic`() {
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
                fun first(source: Source<String>): Target<String>

                @AutoMapper(reversible = false)
                fun second(source: Source<String>): Target<Long>
            }
            """.trimIndent()
        val expectedMessage = "Conflicting generated mapping signature"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "Signature: Source<String>.asTarget()")
        assertContains(charSequence = result.errors.single(), other = "  - first: ")
        assertContains(charSequence = result.errors.single(), other = "  - second: ")
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
    }

    @Test
    fun `test unrelated generic parameters report missing conversion`() {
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
                fun <T, U> map(source: Source<T>): Target<U>
            }
            """.trimIndent()
        val expectedMessage = "No conversion available from 'T' to 'U'"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertTrue(
            actual = result.errors.any { message -> expectedMessage in message },
            message = "Expected diagnostic '$expectedMessage', got:\n${result.errors.joinToString(separator = "\n")}",
        )
        assertContains(charSequence = result.errors.single(), other = "Use the same type parameter for both properties")
    }

    @Test
    fun `test reified converter rejects non-reified mapper argument`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source<T>(val payload: T)
            data class Target(val payload: String)

            object Converter {

                @AutoConverter
                inline fun <reified T> convert(value: T): String = T::class.simpleName.orEmpty()
            }

            @AutoMapperModule(converters = [Converter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun <T> map(source: Source<T>): Target
            }
            """.trimIndent()
        val expectedMessage = "No conversion available from 'T' to 'String'"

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
    fun `test reified converter rejects array with non-reified element parameter`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source<T>(val payload: Array<T>)
            data class Target(val payload: String)

            object Converter {

                @AutoConverter
                inline fun <reified R> convert(value: R): String = R::class.simpleName.orEmpty()
            }

            @AutoMapperModule(converters = [Converter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun <T> map(source: Source<T>): Target
            }
            """.trimIndent()
        val expectedMessage = "No conversion available from 'Array<T>' to 'String'"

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
