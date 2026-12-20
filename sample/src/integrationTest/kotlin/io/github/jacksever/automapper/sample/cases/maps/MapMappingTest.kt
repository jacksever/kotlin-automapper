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
import kotlin.test.assertSame

/**
 * Verifies key/value conversion, reverse mapping, collisions, order, and compatible assignment
 */
class MapMappingTest {

    @Test
    fun `test map keys convert independently`() {
        // Given
        val source = PrimitiveMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asKeyMapTarget()

        // Then
        assertEquals(expected = mapOf(1L to 2), actual = target.items)
        assertEquals(expected = mapOf(1 to 2), actual = source.items)
    }

    @Test
    fun `test map values convert independently`() {
        // Given
        val source = PrimitiveMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asValueMapTarget()

        // Then
        assertEquals(expected = mapOf(1 to 2L), actual = target.items)
        assertEquals(expected = mapOf(1 to 2), actual = source.items)
    }

    @Test
    fun `test map keys and values convert together`() {
        // Given
        val source = PrimitiveMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asConvertedMapTarget()

        // Then
        assertEquals(expected = mapOf(1L to 2L), actual = target.items)
        assertEquals(expected = mapOf(1 to 2), actual = source.items)
    }

    @Test
    fun `test converted map can be mapped back`() {
        // Given
        val source = PrimitiveMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asConvertedMapTarget()
        val restored = target.asPrimitiveMapSource()

        // Then
        assertEquals(expected = source, actual = restored)
    }

    @Test
    fun `test compatible map retains its reference`() {
        // Given
        val source = PrimitiveMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asExactMapTarget()

        // Then
        assertSame(expected = source.items, actual = target.items)
    }

    @Test
    fun `test empty map remains empty after conversion`() {
        // Given
        val source = PrimitiveMapSource(items = emptyMap())

        // When
        val target = source.asConvertedMapTarget()

        // Then
        assertEquals(expected = emptyMap(), actual = target.items)
    }

    @Test
    fun `test last value wins when converted keys collide`() {
        // Given
        val source = StringKeyMapSource(items = linkedMapOf("01" to 10, "1" to 20, "2" to 30))

        // When
        val target = source.asParsedKeyMapTarget()

        // Then
        assertEquals(expected = mapOf(1 to 20L, 2 to 30L), actual = target.items)
        assertEquals(expected = listOf(1, 2), actual = target.items.keys.toList())
    }

    @Test
    fun `test map conversion preserves source iteration order`() {
        // Given
        val source = PrimitiveMapSource(items = linkedMapOf(3 to 30, 1 to 10, 2 to 20))

        // When
        val target = source.asConvertedMapTarget()

        // Then
        assertEquals(expected = listOf(3L, 1L, 2L), actual = target.items.keys.toList())
    }

    @Test
    fun `test compatible map values preserve subtype references`() {
        // Given
        val dog = MapDog(name = "Rex")
        val source = DogValueMapSource(items = mapOf(1 to dog))

        // When
        val target = source.asAnimalValueMapTarget()

        // Then
        assertSame(expected = source.items, actual = target.items)
        assertSame(expected = dog, actual = target.items[1])
    }

    @Test
    fun `test widened map keys produce a compatible container`() {
        // Given
        val dog = MapDog(name = "Rex")
        val source = DogKeyMapSource(items = mapOf(dog to 1))

        // When
        val target = source.asAnimalKeyMapTarget()

        // Then
        assertEquals(expected = mapOf<MapAnimal, Int>(dog to 1), actual = target.items)
        assertSame(expected = dog, actual = target.items.keys.single())
    }
}
