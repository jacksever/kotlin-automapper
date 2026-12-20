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

package io.github.jacksever.automapper.sample.cases.collections.basic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

/**
 * Verifies collection shape conversion, nested element mapping, and compatible map assignment
 */
class CollectionMappingTest {

    @Test
    fun `test collection mapping with List to Set conversion`() {
        // Given
        val source = CollectionSource(
            id = 1L,
            items = listOf(
                ItemSource(id = 10, name = "A"),
                ItemSource(id = 20, name = "B"),
            )
        )
        val expectedItems = setOf(ItemTarget(id = 10, name = "A"), ItemTarget(id = 20, name = "B"))

        // When
        val target = source.asCollectionTarget()

        // Then
        assertIs<Set<*>>(value = target.items)
        assertEquals(expected = source.id, actual = target.id)
        assertEquals(expected = expectedItems, actual = target.items)
    }

    @Test
    fun `test collection mapping with Set to List conversion`() {
        // Given
        val source = CollectionTarget(
            id = 2L,
            items = setOf(
                ItemTarget(id = 30, name = "C"),
                ItemTarget(id = 40, name = "D"),
            )
        )
        val expectedItems = listOf(ItemSource(id = 30, name = "C"), ItemSource(id = 40, name = "D"))

        // When
        val target = source.asCollectionSource()

        // Then
        assertIs<List<*>>(value = target.items)
        assertEquals(expected = source.id, actual = target.id)
        assertEquals(expected = expectedItems, actual = target.items)
    }

    @Test
    fun `test compatible map assignment preserves instance`() {
        // Given
        val items = mapOf("first" to 1, "second" to 2)
        val source = MapSource(items = items)

        // When
        val target = source.asMapTarget()

        // Then
        assertSame(expected = items, actual = target.items)
    }

    @Test
    fun `test reverse compatible map assignment preserves instance`() {
        // Given
        val items = mapOf("first" to 1)
        val source = MapTarget(items = items)

        // When
        val target = source.asMapSource()

        // Then
        assertSame(expected = items, actual = target.items)
    }

    @Test
    fun `test empty nested object collection maps to empty set`() {
        // Given
        val source = CollectionSource(id = 7L, items = emptyList())

        // When
        val target = source.asCollectionTarget()

        // Then
        assertEquals(expected = CollectionTarget(id = 7L, items = emptySet()), actual = target)
    }
}
