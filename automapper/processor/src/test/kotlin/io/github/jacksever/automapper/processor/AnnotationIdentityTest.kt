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
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

/** Verifies that only the library annotations participate in mapper generation */
class AnnotationIdentityTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test foreign module and mapper annotations are ignored`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            object ForeignAnnotations {
                annotation class AutoMapperModule
                annotation class AutoMapper
            }

            data class Source(val value: Int)
            data class Target(val value: Int)

            @ForeignAnnotations.AutoMapperModule
            internal interface ForeignModule {

                @AutoMapper(reversible = false)
                fun ignored(): Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @ForeignAnnotations.AutoMapper
                fun ignored(): Target

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test library annotations retain their arguments alongside same named annotations`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            object ForeignAnnotations {
                annotation class AutoMapperModule
                annotation class AutoMapper
            }

            data class Source(val amount: Int)
            data class Target(val amount: Long)

            object Converters {

                @AutoConverter
                fun scale(amount: Int): Long = amount * 100L
            }

            @ForeignAnnotations.AutoMapperModule
            @AutoMapperModule(converters = [Converters::class])
            internal interface MapperModule {

                @ForeignAnnotations.AutoMapper
                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)

        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "amount = Converters.scale(amount)")
        assertFalse(actual = "fun Target.asSource(" in generated)
    }
}
