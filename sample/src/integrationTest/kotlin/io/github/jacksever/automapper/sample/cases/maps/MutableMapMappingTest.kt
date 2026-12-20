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
import kotlin.test.assertNotSame
import kotlin.test.assertSame

/**
 * Verifies mutable map copies, converted entries, type widening, and reference contracts
 */
class MutableMapMappingTest {

    @Test
    fun `test readonly map produces a mutable copy`() {
        // Given
        val source = PrimitiveMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asMutableMapTarget()
        target.items[3] = 4

        // Then
        assertEquals(expected = mapOf(1 to 2, 3 to 4), actual = target.items)
        assertEquals(expected = mapOf(1 to 2), actual = source.items)
        assertNotSame<Any>(illegal = source.items, actual = target.items)
    }

    @Test
    fun `test converted map keys remain mutable`() {
        // Given
        val source = PrimitiveMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asMutableKeyMapTarget()
        target.items[3L] = 4

        // Then
        assertEquals(expected = mapOf(1L to 2, 3L to 4), actual = target.items)
        assertEquals(expected = mapOf(1 to 2), actual = source.items)
        assertNotSame<Any>(illegal = source.items, actual = target.items)
    }

    @Test
    fun `test converted map values remain mutable`() {
        // Given
        val source = PrimitiveMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asMutableValueMapTarget()
        target.items[3] = 4L

        // Then
        assertEquals(expected = mapOf(1 to 2L, 3 to 4L), actual = target.items)
        assertEquals(expected = mapOf(1 to 2), actual = source.items)
        assertNotSame<Any>(illegal = source.items, actual = target.items)
    }

    @Test
    fun `test converted map entries remain mutable`() {
        // Given
        val source = PrimitiveMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asConvertedMutableMapTarget()
        target.items[3L] = 4L

        // Then
        assertEquals(expected = mapOf(1L to 2L, 3L to 4L), actual = target.items)
        assertEquals(expected = mapOf(1 to 2), actual = source.items)
        assertNotSame<Any>(illegal = source.items, actual = target.items)
    }

    @Test
    fun `test mutable source with converted keys is copied`() {
        // Given
        val source = MutablePrimitiveMapSource(items = mutableMapOf(1 to 2))

        // When
        val target = source.asMutableKeyMapTarget()
        target.items[3L] = 4

        // Then
        assertEquals(expected = mapOf(1L to 2, 3L to 4), actual = target.items)
        assertEquals(expected = mapOf(1 to 2), actual = source.items)
        assertNotSame<Any>(illegal = source.items, actual = target.items)
    }

    @Test
    fun `test mutable source with converted values is copied`() {
        // Given
        val source = MutablePrimitiveMapSource(items = mutableMapOf(1 to 2))

        // When
        val target = source.asMutableValueMapTarget()
        target.items[3] = 4L

        // Then
        assertEquals(expected = mapOf(1 to 2L, 3 to 4L), actual = target.items)
        assertEquals(expected = mapOf(1 to 2), actual = source.items)
        assertNotSame<Any>(illegal = source.items, actual = target.items)
    }

    @Test
    fun `test mutable source with converted entries is copied`() {
        // Given
        val source = MutablePrimitiveMapSource(items = mutableMapOf(1 to 2))

        // When
        val target = source.asConvertedMutableMapTarget()
        target.items[3L] = 4L

        // Then
        assertEquals(expected = mapOf(1L to 2L, 3L to 4L), actual = target.items)
        assertEquals(expected = mapOf(1 to 2), actual = source.items)
        assertNotSame<Any>(illegal = source.items, actual = target.items)
    }

    @Test
    fun `test exact mutable map retains its reference`() {
        // Given
        val source = MutablePrimitiveMapSource(items = mutableMapOf(1 to 2))

        // When
        val target = source.asMutableMapTarget()

        // Then
        assertSame(expected = source.items, actual = target.items)
    }

    @Test
    fun `test mutable map can be exposed through a readonly reference`() {
        // Given
        val source = MutablePrimitiveMapSource(items = mutableMapOf(1 to 2))

        // When
        val target = source.asExactMapTarget()

        // Then
        assertSame(expected = source.items, actual = target.items)
    }

    @Test
    fun `test empty mutable target can accept new entries`() {
        // Given
        val source = PrimitiveMapSource(items = emptyMap())

        // When
        val target = source.asConvertedMutableMapTarget()
        target.items[1L] = 2L

        // Then
        assertEquals(expected = mapOf(1L to 2L), actual = target.items)
        assertEquals(expected = emptyMap(), actual = source.items)
    }

    @Test
    fun `test widened mutable map values produce an independent container`() {
        // Given
        val dog = MapDog(name = "Rex")
        val source = MutableDogValueMapSource(items = mutableMapOf(1 to dog))

        // When
        val target = source.asMutableAnimalValueMapTarget()
        target.items[2] = MapDog(name = "Ada")

        // Then
        assertEquals(expected = 1, actual = source.items.size)
        assertEquals(expected = 2, actual = target.items.size)
        assertSame(expected = dog, actual = target.items[1])
        assertNotSame<Any>(illegal = source.items, actual = target.items)
    }

    @Test
    fun `test widened mutable map keys produce an independent container`() {
        // Given
        val dog = MapDog(name = "Rex")
        val source = DogKeyMapSource(items = mapOf(dog to 1))

        // When
        val target = source.asMutableAnimalKeyMapTarget()
        target.items[MapDog(name = "Ada")] = 2

        // Then
        assertEquals(expected = 1, actual = source.items.size)
        assertEquals(expected = 2, actual = target.items.size)
        assertSame(expected = dog, actual = target.items.keys.first())
    }
}
