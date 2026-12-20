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

package io.github.jacksever.automapper.sample.cases.collections.converters

import io.github.jacksever.automapper.sample.fixtures.ConverterItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * Verifies element and whole-collection converters and their nullability rules
 */
class CollectionConverterMappingTest {

    @Test
    fun `test item converter maps list elements`() {
        // Given
        val source =
            ConverterListSource(items = listOf(ConverterItem(id = 1), ConverterItem(id = 2)))

        // When
        val target = source.asConverterListTarget()

        // Then
        assertEquals(expected = listOf("item:1", "item:2"), actual = target.items)
    }

    @Test
    fun `test item converter preserves empty collection`() {
        // Given
        val source = ConverterListSource(items = emptyList())

        // When
        val target = source.asConverterListTarget()

        // Then
        assertEquals(expected = emptyList(), actual = target.items)
    }

    @Test
    fun `test reverse mapping uses item converter`() {
        // Given
        val source = ConverterListTarget(items = listOf("item:1", "item:2"))

        // When
        val target = source.asConverterListSource()

        // Then
        assertEquals(
            expected = listOf(ConverterItem(id = 1), ConverterItem(id = 2)),
            actual = target.items
        )
    }

    @Test
    fun `test item converter maps list to set`() {
        // Given
        val source = ConverterListSource(
            items = listOf(
                ConverterItem(id = 1),
                ConverterItem(id = 1),
                ConverterItem(id = 2),
            )
        )

        // When
        val target = source.asConverterSetTarget()

        // Then
        assertEquals(expected = setOf("item:1", "item:2"), actual = target.items)
    }

    @Test
    fun `test item converter maps set to list`() {
        // Given
        val source =
            ConverterSetSource(items = linkedSetOf(ConverterItem(id = 1), ConverterItem(id = 2)))

        // When
        val target = source.asConverterListTarget()

        // Then
        assertEquals(expected = listOf("item:1", "item:2"), actual = target.items)
    }

    @Test
    fun `test item converter maps nested collections`() {
        // Given
        val source = NestedConverterListSource(
            items = listOf(
                listOf(ConverterItem(id = 1)),
                listOf(ConverterItem(id = 2)),
            )
        )

        // When
        val target = source.asNestedConverterListTarget()

        // Then
        assertEquals(expected = listOf(listOf("item:1"), listOf("item:2")), actual = target.items)
    }

    @Test
    fun `test local item converter overrides global converter`() {
        // Given
        val source = ConverterListSource(items = listOf(ConverterItem(id = 1)))

        // When
        val target = source.asLocalConverterListTarget()

        // Then
        assertEquals(expected = listOf("local:1"), actual = target.items)
    }

    @Test
    fun `test whole collection converter takes priority over item converter`() {
        // Given
        val source =
            ConverterListSource(items = listOf(ConverterItem(id = 1), ConverterItem(id = 2)))

        // When
        val target = source.asWholeConverterListTarget()

        // Then
        assertEquals(expected = listOf("whole:2"), actual = target.items)
    }

    @Test
    fun `test item converter is used when element types are identical`() {
        // Given
        val source = ConverterListSource(items = listOf(ConverterItem(id = 1)))

        // When
        val target = source.asSameTypeCollectionTarget()

        // Then
        assertEquals(expected = listOf(ConverterItem(id = 101)), actual = target.items)
    }

    @Test
    fun `test nullable input converter receives null elements`() {
        // Given
        val source = NullableConverterListSource(items = listOf(ConverterItem(id = 1), null))

        // When
        val target = source.asConverterListTarget()

        // Then
        assertEquals(expected = listOf("nullable:1", "missing"), actual = target.items)
    }

    @Test
    fun `test nullable output converter preserves null results`() {
        // Given
        val source =
            ConverterListSource(items = listOf(ConverterItem(id = 1), ConverterItem(id = -1)))

        // When
        val target = source.asNullableConverterListTarget()

        // Then
        assertEquals(expected = listOf("item:1", null), actual = target.items)
    }

    @Test
    fun `test null converter result throws for non-null element target`() {
        // Given
        val source = ConverterListSource(items = listOf(ConverterItem(id = -1)))

        // When
        val result = runCatching {
            source.asConverterListTarget()
        }

        // Then
        assertIs<NullPointerException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test null element throws for converter requiring non-null input`() {
        // Given
        val source = NullableConverterListSource(items = listOf(null))

        // When
        val result = runCatching {
            source.asUnsafeConverterListTarget()
        }

        // Then
        assertIs<NullPointerException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test nullable collection and elements preserve nullability`() {
        // Given
        val source = NullableCollectionConverterSource(items = listOf(ConverterItem(id = 1), null))

        // When
        val target = source.asNullableCollectionConverterTarget()

        // Then
        assertEquals(expected = listOf("item:1", null), actual = target.items)
    }

    @Test
    fun `test collection fallback replaces null collection`() {
        // Given
        val source = NullableCollectionConverterSource(items = null)
        val fallback = listOf("fallback")

        // When
        val target = source.asCollectionFallbackTarget(items = fallback)

        // Then
        assertSame(expected = fallback, actual = target.items)
    }

    @Test
    fun `test collection fallback preserves converted non-null collection`() {
        // Given
        val source = NullableCollectionConverterSource(items = listOf(ConverterItem(id = 1)))

        // When
        val target = source.asCollectionFallbackTarget(items = listOf("fallback"))

        // Then
        assertEquals(expected = listOf("item:1"), actual = target.items)
    }

    @Test
    fun `test collection fallback does not replace null elements`() {
        // Given
        val source = NullableCollectionConverterSource(items = listOf(null))

        // When
        val result = runCatching {
            source.asCollectionFallbackTarget(items = listOf("fallback"))
        }

        // Then
        assertIs<NullPointerException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test item converter takes priority over primitive conversion`() {
        // Given
        val source = NumberCollectionSource(items = listOf(1, 2))

        // When
        val target = source.asNumberCollectionTarget()

        // Then
        assertEquals(expected = listOf(101L, 102L), actual = target.items)
    }

    @Test
    fun `test nullable converter collection preserves null container`() {
        // Given
        val source = NullableCollectionConverterSource(items = null)

        // When
        val target = source.asNullableCollectionConverterTarget()

        // Then
        assertNull(actual = target.items)
    }
}
