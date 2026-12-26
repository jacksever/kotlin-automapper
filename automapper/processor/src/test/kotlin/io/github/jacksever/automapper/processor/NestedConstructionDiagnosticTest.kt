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

/**
 * Verifies that constructing missing properties stops on recursive paths.
 */
class NestedConstructionDiagnosticTest {

    /**
     * Isolates KSP sources and generated files for each test.
     */
    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test required self reference reports the recursive property`() {
        // Given
        val source = mapperSource(
            target = "Node",
            models = "data class Node(val id: Int, val next: Node)",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Recursive nested construction",
        )
        assertContains(charSequence = result.errors.single(), other = "Node.next")
    }

    @Test
    fun `test mutually recursive constructors report the full property path`() {
        // Given
        val source = mapperSource(
            target = "A",
            models = """
                data class A(val b: B)
                data class B(val a: A)
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Recursive nested construction",
        )
        assertContains(charSequence = result.errors.single(), other = "A.b.a")
    }

    @Test
    fun `test generic cycle stops when the substituted type repeats`() {
        // Given
        val source = mapperSource(
            target = "Link<Int, String>",
            models = "data class Link<A, B>(val next: Link<B, A>)",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Recursive nested construction",
        )
        assertContains(charSequence = result.errors.single(), other = "Property: Link.next.next\n")
    }

    @Test
    fun `test growing generic arguments report a bounded construction depth`() {
        // Given
        val source = mapperSource(
            target = "Chain<Int>",
            models = "data class Chain<T>(val next: Chain<List<T>>)",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Nested construction depth limit",
        )
        assertContains(charSequence = result.errors.single(), other = ".next.next")
    }

    @Test
    fun `test sibling properties can construct the same nested type independently`() {
        // Given
        val source = mapperSource(
            target = "PairTarget",
            models = """
                data class Item(val id: Int)
                data class PairTarget(val first: Item, val second: Item)
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "first = Item(")
        assertContains(charSequence = generated, other = "second = Item(")
    }

    @Test
    fun `test construction accepts exactly 32 nested constructors`() {
        // Given
        val source = chainSource(depth = 32)

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "next = Level32(")
    }

    @Test
    fun `test construction rejects the first constructor beyond the limit`() {
        // Given
        val source = chainSource(depth = 33)

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Nested construction depth limit of 32 exceeded",
        )
        assertContains(charSequence = result.errors.single(), other = "Property: Level0" + ".next".repeat(n = 33))
    }

    /**
     * Generates a finite chain with a distinct type at every level.
     */
    private fun chainSource(depth: Int): String {
        val models = buildString {
            repeat(times = depth) { level ->
                appendLine("data class Level$level(val next: Level${level + 1})")
            }
            append("data class Level$depth(val id: Int)")
        }

        return mapperSource(target = "Level0", models = models)
    }

    /**
     * Maps a flat source into the supplied constructor graph in one direction.
     */
    private fun mapperSource(target: String, models: String): String = """
        package example

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule

        data class Source(val id: Int)
        ${models.trimIndent().replace(oldValue = "\n", newValue = "\n        ")}

        @AutoMapperModule
        internal interface MapperModule {

            @AutoMapper(reversible = false)
            fun map(source: Source): $target
        }
    """.trimIndent()
}
