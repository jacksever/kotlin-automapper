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
import kotlin.test.assertSame

/**
 * Verifies open map arguments, aliases, projections, inherited properties, and generic converters
 */
class GenericMapMappingTest {

    @Test
    fun `test open map arguments retain nullable keys and values`() {
        // Given
        val source = OpenMapSource<String?, Int?>(items = mapOf(null to null, "a" to 2))

        // When
        val target = source.asOpenMapTarget()

        // Then
        assertSame(expected = source.items, actual = target.items)
    }

    @Test
    fun `test generic map value converters retain type arguments`() {
        // Given
        val source = GenericValueMapSource(items = mapOf(1 to MapBox(payload = 2)))

        // When
        val target = source.asGenericValueMapTarget()

        // Then
        assertEquals(expected = mapOf(1L to "2"), actual = target.items)
    }

    @Test
    fun `test generic map value converters accept nullable payloads`() {
        // Given
        val source = GenericValueMapSource<String?>(items = mapOf(1 to MapBox(payload = null)))

        // When
        val target = source.asGenericValueMapTarget()

        // Then
        assertEquals(expected = mapOf(1L to "null"), actual = target.items)
    }

    @Test
    fun `test map aliases preserve convertible arguments`() {
        // Given
        val source = AliasedMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asAliasedMapTarget()

        // Then
        assertEquals(expected = mapOf(1L to 2L), actual = target.items)
    }

    @Test
    fun `test star-projected source keys remain readable`() {
        // Given
        val source = StarKeyMapSource(items = mapOf(null to 1, "a" to 2))

        // When
        val target = source.asStarKeyMapTarget()

        // Then
        assertEquals(expected = mapOf<Any?, Long>(null to 1L, "a" to 2L), actual = target.items)
    }

    @Test
    fun `test star-projected source values retain references`() {
        // Given
        val payload = MapBox(payload = "value")
        val source = StarValueMapSource(items = mapOf(1 to payload, 2 to null))

        // When
        val target = source.asStarValueMapTarget()

        // Then
        assertSame(expected = payload, actual = target.items[1L])
        assertNull(actual = target.items[2L])
    }

    @Test
    fun `test target out-projected keys remain compatible`() {
        // Given
        val source = ProjectionMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asProjectedMapTarget()

        // Then
        assertEquals(expected = 2L, actual = target.items.values.single())
    }

    @Test
    fun `test projected mutable targets retain converted keys`() {
        // Given
        val source = ProjectionMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asMutableProjectedMapTarget()
        val value = target.items[1L]
        target.items.clear()

        // Then
        assertEquals(expected = 2, actual = value)
        assertEquals(expected = mapOf(1 to 2), actual = source.items)
    }

    @Test
    fun `test star-projected target keys allow value conversion`() {
        // Given
        val source = ProjectionMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asStarTargetMapTarget()

        // Then
        assertEquals(expected = 2L, actual = target.items.values.single())
    }

    @Test
    fun `test star-projected mutable target keys allow value conversion`() {
        // Given
        val source = ProjectionMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asMutableStarTargetMapTarget()
        val value = target.items.values.single()
        target.items.clear()

        // Then
        assertEquals(expected = 2L, actual = value)
        assertEquals(expected = mapOf(1 to 2), actual = source.items)
    }

    @Test
    fun `test inherited map properties substitute their owner arguments`() {
        // Given
        val source = InheritedMapSource(seed = 2)

        // When
        val target = source.asInheritedMapTarget()

        // Then
        assertEquals(expected = mapOf("id" to 2L), actual = target.items)
    }
}
