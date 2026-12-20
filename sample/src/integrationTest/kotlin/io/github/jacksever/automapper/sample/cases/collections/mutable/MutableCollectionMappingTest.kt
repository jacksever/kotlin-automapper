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

package io.github.jacksever.automapper.sample.cases.collections.mutable

import io.github.jacksever.automapper.sample.fixtures.ConverterItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * Verifies mutable collection construction, element conversion, and fallback handling
 */
class MutableCollectionMappingTest {

    @Test
    fun `test readonly lists produce mutable copies for all sizes`() {
        // Given
        val sources = listOf(
            ReadOnlyListSource(items = emptyList()),
            ReadOnlyListSource(items = listOf(1)),
            ReadOnlyListSource(items = listOf(1, 2)),
        )

        // When
        val targets = sources.map { source -> source.asMutableListTarget() }
        targets.forEach { target -> target.items.add(99) }

        // Then
        assertEquals(
            expected = listOf(listOf(99), listOf(1, 99), listOf(1, 2, 99)),
            actual = targets.map { target -> target.items },
        )
        assertEquals(
            expected = listOf(emptyList(), listOf(1), listOf(1, 2)),
            actual = sources.map { source -> source.items },
        )
    }

    @Test
    fun `test readonly sets produce mutable copies for all sizes`() {
        // Given
        val sources = listOf(
            ReadOnlySetSource(items = emptySet()),
            ReadOnlySetSource(items = setOf(1)),
            ReadOnlySetSource(items = setOf(1, 2)),
        )

        // When
        val targets = sources.map { source -> source.asMutableSetTarget() }
        targets.forEach { target -> target.items.add(99) }

        // Then
        assertEquals(
            expected = listOf(setOf(99), setOf(1, 99), setOf(1, 2, 99)),
            actual = targets.map { target -> target.items },
        )
        assertEquals(
            expected = listOf(emptySet(), setOf(1), setOf(1, 2)),
            actual = sources.map { source -> source.items },
        )
    }

    @Test
    fun `test list to mutable set removes duplicates`() {
        // Given
        val source = ReadOnlyListSource(items = listOf(1, 1, 2))

        // When
        val target = source.asMutableSetTarget()
        target.items.add(3)

        // Then
        assertEquals(expected = setOf(1, 2, 3), actual = target.items)
        assertEquals(expected = listOf(1, 1, 2), actual = source.items)
    }

    @Test
    fun `test set to mutable list preserves iteration order`() {
        // Given
        val source = ReadOnlySetSource(items = linkedSetOf(2, 1))

        // When
        val target = source.asMutableListTarget()
        target.items.add(3)

        // Then
        assertEquals(expected = listOf(2, 1, 3), actual = target.items)
    }

    @Test
    fun `test converted list remains mutable`() {
        // Given
        val source = ReadOnlyListSource(items = listOf(1, 2))

        // When
        val target = source.asConvertedMutableListTarget()
        target.items.add(3L)

        // Then
        assertEquals(expected = listOf(1L, 2L, 3L), actual = target.items)
    }

    @Test
    fun `test converted set remains mutable and removes duplicates`() {
        // Given
        val source = ReadOnlyListSource(items = listOf(1, 1, 2))

        // When
        val target = source.asConvertedMutableSetTarget()
        target.items.add(3L)

        // Then
        assertEquals(expected = setOf(1L, 2L, 3L), actual = target.items)
    }

    @Test
    fun `test mutable list with converted elements remains mutable`() {
        // Given
        val source = MutableListSource(items = mutableListOf(1, 2))

        // When
        val target = source.asConvertedMutableListTarget()
        target.items.add(3L)

        // Then
        assertEquals(expected = listOf(1L, 2L, 3L), actual = target.items)
        assertEquals(expected = listOf(1, 2), actual = source.items)
    }

    @Test
    fun `test mutable set with converted elements remains mutable`() {
        // Given
        val source = MutableSetSource(items = mutableSetOf(1, 2))

        // When
        val target = source.asConvertedMutableSetTarget()
        target.items.add(3L)

        // Then
        assertEquals(expected = setOf(1L, 2L, 3L), actual = target.items)
    }

    @Test
    fun `test custom converter produces mutable list`() {
        // Given
        val source = MutableItemCollectionSource(items = listOf(ConverterItem(id = 1)))

        // When
        val target = source.asMutableItemListTarget()
        target.items.add("added")

        // Then
        assertEquals(expected = listOf("item:1", "added"), actual = target.items)
    }

    @Test
    fun `test custom converter produces mutable set`() {
        // Given
        val source = MutableItemCollectionSource(
            items = listOf(
                ConverterItem(id = 1),
                ConverterItem(id = 1)
            )
        )

        // When
        val target = source.asMutableItemSetTarget()
        target.items.add("added")

        // Then
        assertEquals(expected = setOf("item:1", "added"), actual = target.items)
    }

    @Test
    fun `test nested collections remain mutable at both levels`() {
        // Given
        val source = NestedMutableListSource(items = listOf(listOf(1)))

        // When
        val target = source.asNestedMutableListTarget()
        target.items[0].add(2L)
        target.items.add(mutableListOf(3L))

        // Then
        assertEquals(expected = listOf(listOf(1L, 2L), listOf(3L)), actual = target.items)
    }

    @Test
    fun `test nullable collection preserves null`() {
        // Given
        val source = NullableReadOnlyListSource(items = null)

        // When
        val target = source.asNullableMutableListTarget()

        // Then
        assertNull(actual = target.items)
    }

    @Test
    fun `test nullable collection converts non-null value to mutable list`() {
        // Given
        val source = NullableReadOnlyListSource(items = listOf(1))

        // When
        val target = source.asNullableMutableListTarget()
        val items = requireNotNull(value = target.items)
        items.add(2)

        // Then
        assertEquals(expected = listOf(1, 2), actual = items)
    }

    @Test
    fun `test null collection without fallback throws for required mutable target`() {
        // Given
        val source = NullableReadOnlyListSource(items = null)

        // When
        val result = runCatching {
            source.asMutableListTarget()
        }

        // Then
        assertIs<NullPointerException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test null collection uses mutable runtime fallback`() {
        // Given
        val fallback = mutableListOf(7)
        val source = NullableReadOnlyListSource(items = null)

        // When
        val target = source.asMutableListFallbackTarget(items = fallback)

        // Then
        assertSame(expected = fallback, actual = target.items)
    }

    @Test
    fun `test non-null collection ignores fallback and produces mutable copy`() {
        // Given
        val fallback = mutableListOf(7)
        val source = NullableReadOnlyListSource(items = listOf(1))

        // When
        val target = source.asMutableListFallbackTarget(items = fallback)
        target.items.add(2)

        // Then
        assertEquals(expected = listOf(1, 2), actual = target.items)
        assertEquals(expected = listOf(7), actual = fallback)
    }
}
