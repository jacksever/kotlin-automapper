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

package io.github.jacksever.automapper.sample.cases.maps

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Verifies nested maps, list/map combinations, and mapper calls for custom entry types
 */
class NestedMapMappingTest {

    @Test
    fun `test map values can contain converted mutable lists`() {
        // Given
        val source = NestedListMapSource(items = mapOf(1 to listOf(2, null)))

        // When
        val target = source.asNestedListMapTarget()
        val values = requireNotNull(value = target.items[1L])
        values.add(3L)

        // Then
        assertEquals(expected = mapOf(1L to listOf(2L, null, 3L)), actual = target.items)
        assertEquals(expected = mapOf(1 to listOf(2, null)), actual = source.items)
    }

    @Test
    fun `test nested maps convert keys and values without shadowing outer entries`() {
        // Given
        val source = NestedMapSource(items = mapOf(1 to mapOf(null to null, 2 to 3)))

        // When
        val target = source.asNestedMapTarget()
        val items = requireNotNull(value = target.items)

        // Then
        assertEquals(expected = mapOf(1L to mapOf(null to null, 2L to 3L)), actual = items)
    }

    @Test
    fun `test nullable nested map preserves a null outer container`() {
        // Given
        val source = NestedMapSource(items = null)

        // When
        val target = source.asNestedMapTarget()

        // Then
        assertNull(actual = target.items)
    }

    @Test
    fun `test lists can contain nullable converted maps`() {
        // Given
        val source = ListOfMapsSource(items = listOf(mapOf(1 to 2), null))

        // When
        val target = source.asListOfMapsTarget()

        // Then
        assertEquals(expected = listOf(mapOf(1L to 2L), null), actual = target.items)
    }

    @Test
    fun `test map values can contain nullable maps`() {
        // Given
        val source = NullableInnerMapSource(items = mapOf(1 to mapOf(2 to 3), 4 to null))

        // When
        val target = source.asNullableInnerMapTarget()

        // Then
        assertEquals(expected = mapOf(1L to mapOf(2L to 3L), 4L to null), actual = target.items)
    }

    @Test
    fun `test map object values use a declared nested mapper`() {
        // Given
        val source = ObjectValueMapSource(items = mapOf(1 to MapItemSource(id = 2)))

        // When
        val target = source.asObjectValueMapTarget()

        // Then
        assertEquals(expected = mapOf(1 to MapItemTarget(id = 2L)), actual = target.items)
    }

    @Test
    fun `test map object keys use a declared nested mapper`() {
        // Given
        val source = ObjectKeyMapSource(items = mapOf(MapItemSource(id = 1) to 2))

        // When
        val target = source.asObjectKeyMapTarget()

        // Then
        assertEquals(expected = mapOf(MapItemTarget(id = 1L) to 2), actual = target.items)
    }
}
