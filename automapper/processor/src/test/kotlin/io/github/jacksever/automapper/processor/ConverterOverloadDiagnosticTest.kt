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

/**
 * Verifies diagnostics when a selected converter cannot be invoked unambiguously.
 */
class ConverterOverloadDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test overlapping generic contextual overload reports both declarations`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Scale(val multiplier: Long)
            data class Source(val amount: Int)
            data class Target(val amount: Long)

            object Converters {

                @AutoConverter
                fun <T : Number> scale(amount: T): Long = amount.toLong() * 100L

                context(scale: Scale)
                fun <T : Number> scale(amount: T): Long = amount.toLong() * scale.multiplier
            }

            @AutoMapperModule(converters = [Converters::class])
            interface MapperModule {

                @AutoMapper(reversible = false)
                context(scale: Scale)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR,
            actual = result.exitCode
        )
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(
            expected = 1,
            actual = result.errors.size,
            message = result.errors.joinToString(separator = "\n"),
        )
        assertContains(
            charSequence = result.errors.single(),
            other = "Cannot safely invoke selected converter"
        )
        assertContains(charSequence = result.errors.single(), other = "example.Converters.scale(T)")
        assertContains(
            charSequence = result.errors.single(),
            other = "context(Scale) example.Converters.scale(T)"
        )
    }

    @Test
    fun `test unannotated contextual overload cannot intercept a selected ordinary converter`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Scale(val multiplier: Long)
            data class Source(val amount: Int)
            data class Target(val amount: Long)

            object Converters {

                @AutoConverter
                fun scale(amount: Number): Long = amount.toLong() * 100L

                context(scale: Scale)
                fun scale(amount: Number): Long = amount.toLong() * scale.multiplier
            }

            @AutoMapperModule(converters = [Converters::class])
            interface MapperModule {

                @AutoMapper(reversible = false)
                context(scale: Scale)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR,
            actual = result.exitCode
        )
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(
            expected = 1,
            actual = result.errors.size,
            message = result.errors.joinToString(separator = "\n"),
        )
        assertContains(
            charSequence = result.errors.single(),
            other = "Cannot safely invoke selected converter"
        )
        assertContains(charSequence = result.errors.single(), other = "context(Scale)")
        assertContains(
            charSequence = result.errors.single(),
            other = "Use distinct converter function names"
        )
    }

    @Test
    fun `test context only overload conflict is reported without an available context`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Scale(val multiplier: Long)
            data class Source(val amount: Int)
            data class Target(val amount: Long)

            object Converters {

                @AutoConverter
                fun scale(amount: Number): Long = amount.toLong() * 100L

                context(scale: Scale)
                fun scale(amount: Number): Long = amount.toLong() * scale.multiplier
            }

            @AutoMapperModule(converters = [Converters::class])
            interface MapperModule {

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
        assertContains(charSequence = result.errors.single(), other = "Cannot safely invoke selected converter")
        assertContains(charSequence = result.errors.single(), other = "context(Scale) example.Converters.scale(Number)")
    }
}
