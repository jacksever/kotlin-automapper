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

import io.github.jacksever.automapper.sample.fixtures.Animal
import io.github.jacksever.automapper.sample.fixtures.Dog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/**
 * Verifies mutable collection assignment, element widening, and reference preservation
 */
class MutableCollectionAssignmentMappingTest {

    @Test
    fun `test mutable list can widen element type without mutating source`() {
        // Given
        val dog = Dog(id = 1)
        val source = MutableDogListSource(items = mutableListOf(dog))
        val other = object : Animal {}

        // When
        val target = source.asMutableAnimalListTarget()
        target.items.add(other)

        // Then
        assertEquals(expected = listOf(dog, other), actual = target.items)
        assertEquals(expected = listOf(dog), actual = source.items)
    }

    @Test
    fun `test mutable set can widen element type without mutating source`() {
        // Given
        val dog = Dog(id = 1)
        val source = MutableDogSetSource(items = mutableSetOf(dog))
        val other = object : Animal {}

        // When
        val target = source.asMutableAnimalSetTarget()
        target.items.add(other)

        // Then
        assertEquals(expected = setOf(dog, other), actual = target.items)
        assertEquals(expected = setOf(dog), actual = source.items)
    }

    @Test
    fun `test mutable list can widen element nullability without mutating source`() {
        // Given
        val source = MutableListSource(items = mutableListOf(1))

        // When
        val target = source.asMutableNullableElementListTarget()
        target.items.add(null)

        // Then
        assertEquals(expected = listOf(1, null), actual = target.items)
        assertEquals(expected = listOf(1), actual = source.items)
    }

    @Test
    fun `test directly assignable mutable collections preserve instance`() {
        // Given
        val list = mutableListOf(1)
        val set = mutableSetOf(1)
        val listSource = MutableListSource(items = list)
        val setSource = MutableSetSource(items = set)

        // When
        val listTarget = listSource.asMutableListTarget()
        val setTarget = setSource.asMutableSetTarget()

        // Then
        assertSame(expected = list, actual = listTarget.items)
        assertSame(expected = set, actual = setTarget.items)
    }

    @Test
    fun `test reverse mapping to readonly collection preserves instance`() {
        // Given
        val list = mutableListOf(1)
        val set = mutableSetOf(1)
        val listSource = MutableListTarget(items = list)
        val setSource = MutableSetTarget(items = set)

        // When
        val listTarget = listSource.asReadOnlyListSource()
        val setTarget = setSource.asReadOnlySetSource()

        // Then
        assertSame(expected = list, actual = listTarget.items)
        assertSame(expected = set, actual = setTarget.items)
    }
}
