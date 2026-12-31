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
 * Checks which nested objects can be constructed and where recursive construction stops.
 */
class NestedConstructionDiagnosticTest {

    /**
     * Isolates KSP sources and generated files for each test.
     */
    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test abstract class cannot be constructed from flat properties`() {
        // Given
        val source = mapperSource(
            target = "Out",
            models = """
                abstract class AbstractDetails(val id: Int)
                data class Out(val details: AbstractDetails)
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot construct 'example.AbstractDetails': an abstract class cannot be instantiated",
        )
        assertContains(charSequence = result.errors.single(), other = "Property: Out.details")
    }

    @Test
    fun `test inner class requires an enclosing instance`() {
        // Given
        val source = mapperSource(
            target = "Out",
            models = """
                class Owner {
                    inner class Details(val id: Int)
                }

                data class Out(val details: Owner.Details)
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot construct 'example.Owner.Details': an inner class requires an enclosing instance",
        )
        assertContains(charSequence = result.errors.single(), other = "Property: Out.details")
        assertContains(charSequence = result.errors.single(), other = "Hint: Supply an existing instance")
    }

    @Test
    fun `test sealed class requires a concrete subtype at the nested path`() {
        // Given
        val source = mapperSource(
            target = "Out",
            models = """
                sealed class Details(val id: Int)
                data class Payload(val details: Details)
                data class Out(val payload: Payload)
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot construct 'example.Details': a sealed class cannot be instantiated",
        )
        assertContains(charSequence = result.errors.single(), other = "Property: Out.payload.details")
    }

    @Test
    fun `test reverse construction reports the original mapper and the reverse target path`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            abstract class Details(val id: Int)
            data class Source(val id: Int, val details: Details)
            data class Flat(val id: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper
                fun map(source: Source): Flat
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot construct 'example.Details': an abstract class cannot be instantiated",
        )
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Mapping: Flat -> Source")
        assertContains(charSequence = error, other = "Property: Source.details")
    }

    @Test
    fun `test converter and fallbacks bypass nested construction`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            abstract class Details(val id: Int)
            class Item(id: Int) : Details(id = id)

            class Owner {
                inner class Entry(val id: Int)
            }

            object Converters {

                @AutoConverter
                fun convert(id: Int): Details = Item(id = id)
            }

            data class Source(val details: Int)
            data class Out(
                val details: Details,
                val entry: Owner.Entry?,
                val fallback: Details = Item(id = 0),
            )

            @AutoMapperModule(converters = [Converters::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Out
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "convert(details)")
        assertContains(charSequence = generated, other = "entry = null")
        assertFalse(actual = "fallback =" in generated)
    }

    @Test
    fun `test existing abstract sealed and inner values are assigned directly`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            abstract class Details(val id: Int)
            sealed class Status(val id: Int)

            class Owner {
                inner class Item(val id: Int)
            }

            data class Source(val details: Details, val status: Status, val item: Owner.Item)
            data class Out(val details: Details, val status: Status, val item: Owner.Item)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Out
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "details = details,")
        assertContains(charSequence = generated, other = "status = status,")
        assertContains(charSequence = generated, other = "item = item,")
    }

    @Test
    fun `test regular nested class can be constructed without an enclosing instance`() {
        // Given
        val source = mapperSource(
            target = "Out",
            models = """
                class Owner {
                    class Details(val id: Int)
                }

                data class Out(val details: Owner.Details)
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "details = Owner.Details(")
        assertContains(charSequence = generated, other = "id = id")
    }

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
