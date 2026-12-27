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
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * Checks opt-in requirements of declarations actually referenced by generated extensions.
 */
class OptInUsageTest {

    /**
     * Isolates the source and mapper generated for each test.
     */
    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test target primary constructor requires opt in`() {
        // Given
        val source = mappingSource(
            models = """
                data class Source(val id: Int)

                data class Target @ExperimentalCtor constructor(val id: Int)
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "ExperimentalCtor::class")
    }

    @Test
    fun `test reading a marked computed property requires opt in`() {
        // Given
        val source = mappingSource(
            models = """
                data class Source(val raw: Int) {

                    @ExperimentalRead
                    val id: Int
                        get() = raw
                }

                data class Target(val id: Int)
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "ExperimentalRead::class")
    }

    @Test
    fun `test nested construction requires both the constructor and the source property`() {
        // Given
        val source = mappingSource(
            models = """
                data class Source(val id: Int, @ExperimentalRead val city: String)

                data class Address @ExperimentalCtor constructor(val city: String)

                data class Target(val id: Int, val address: Address)
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "ExperimentalCtor::class")
        assertContains(charSequence = generated, other = "ExperimentalRead::class")
    }

    @Test
    fun `test sealed branch requires both the constructor and the source property`() {
        // Given
        val source = mappingSource(
            models = """
                sealed interface Source {
                    data class Item(@ExperimentalRead val id: Int) : Source
                }

                sealed interface Target {
                    data class Item @ExperimentalCtor constructor(val id: Int) : Target
                }
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "ExperimentalCtor::class")
        assertContains(charSequence = generated, other = "ExperimentalRead::class")
    }

    @Test
    fun `test sealed mapping only opts in to referenced objects`() {
        // Given
        val source = mappingSource(
            models = """
                @RequiresOptIn
                annotation class ExperimentalObject

                @RequiresOptIn
                annotation class ExperimentalExtra

                sealed interface Source {
                    data object Ready : Source
                }

                sealed interface Target {
                    @ExperimentalObject
                    data object Ready : Target

                    @ExperimentalExtra
                    data object Extra : Target
                }
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "ExperimentalObject::class")
        assertFalse(actual = "ExperimentalExtra::class" in generated)
    }

    @Test
    fun `test reverse mapping only opts in to the constructor and property it uses`() {
        // Given
        val source = mappingSource(
            models = """
                data class Source @ExperimentalCtor constructor(val id: Int)

                data class Target(@ExperimentalRead val id: Int)
            """,
            reversible = true,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        val forward = generated.substringBefore(delimiter = "fun Source.asTarget(")
        val reverse = generated.substringAfter(delimiter = "fun Source.asTarget(")
            .substringBefore(delimiter = "fun Target.asSource(")

        assertFalse(actual = "@OptIn" in forward)
        assertContains(charSequence = reverse, other = "ExperimentalCtor::class")
        assertContains(charSequence = reverse, other = "ExperimentalRead::class")
    }

    @Test
    fun `test local getter opt in and source constructor do not require opt in`() {
        // Given
        val source = mappingSource(
            models = """
                data class Source @ExperimentalCtor constructor(val raw: Int) {

                    @ExperimentalRead
                    private fun read(): Int = raw

                    val id: Int
                        @OptIn(ExperimentalRead::class)
                        get() = read()
                }

                data class Target(val id: Int)
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertFalse(actual = "@OptIn" in generated)
    }

    @Test
    fun `test unused source property does not require opt in`() {
        // Given
        val source = mappingSource(
            models = """
                data class Source(val id: Int, @ExperimentalRead val extra: Int)

                data class Target(val id: Int)
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertFalse(actual = "@OptIn" in generated)
    }

    @Test
    fun `test used source property keeps its opt in`() {
        // Given
        val source = mappingSource(
            models = """
                data class Source(@ExperimentalRead val id: Int)

                data class Target(val id: Int)
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "ExperimentalRead::class")
    }

    /**
     * Keeps the roots and mapper unmarked to isolate requirements introduced by the body.
     */
    private fun mappingSource(models: String, reversible: Boolean = false): String = """
        package example

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule

        @RequiresOptIn
        @Retention(AnnotationRetention.BINARY)
        @kotlin.annotation.Target(AnnotationTarget.CONSTRUCTOR)
        annotation class ExperimentalCtor

        @RequiresOptIn
        @Retention(AnnotationRetention.BINARY)
        @kotlin.annotation.Target(AnnotationTarget.PROPERTY, AnnotationTarget.FUNCTION)
        annotation class ExperimentalRead

        $models

        @AutoMapperModule
        internal interface MapperModule {

            @AutoMapper(reversible = $reversible)
            fun map(source: Source): Target
        }
        """
}
