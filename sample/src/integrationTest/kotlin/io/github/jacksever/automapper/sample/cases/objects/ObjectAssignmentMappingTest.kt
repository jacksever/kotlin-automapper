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

package io.github.jacksever.automapper.sample.cases.objects

import io.github.jacksever.automapper.sample.fixtures.Dog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * Verifies compatible object assignment, subtype widening, and reference preservation
 */
class ObjectAssignmentMappingTest {

    @Test
    fun `test nullable object preserves non-null instance`() {
        // Given
        val child = Child(id = 7)
        val source = NullableObjectSource(child = child)

        // When
        val target = source.asObjectTarget()

        // Then
        assertSame(expected = child, actual = target.child)
    }

    @Test
    fun `test nullable object without fallback throws for null`() {
        // Given
        val source = NullableObjectSource(child = null)

        // When
        val result = runCatching {
            source.asObjectTarget()
        }

        // Then
        assertIs<NullPointerException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test object can be assigned to nullable property`() {
        // Given
        val child = Child(id = 7)
        val source = ObjectSource(child = child)

        // When
        val target = source.asNullableObjectTarget()

        // Then
        assertSame(expected = child, actual = target.child)
    }

    @Test
    fun `test reverse mapping preserves non-null object instance`() {
        // Given
        val child = Child(id = 7)
        val source = NullableObjectTarget(child = child)

        // When
        val target = source.asObjectSource()

        // Then
        assertSame(expected = child, actual = target.child)
    }

    @Test
    fun `test object runtime fallback preserves source instance`() {
        // Given
        val child = Child(id = 7)
        val fallback = Child(id = 99)
        val source = NullableObjectSource(child = child)

        // When
        val target = source.asObjectFallbackTarget(child = fallback)

        // Then
        assertSame(expected = child, actual = target.child)
    }

    @Test
    fun `test object runtime fallback replaces null`() {
        // Given
        val fallback = Child(id = 99)
        val source = NullableObjectSource(child = null)

        // When
        val target = source.asObjectFallbackTarget(child = fallback)

        // Then
        assertSame(expected = fallback, actual = target.child)
    }

    @Test
    fun `test subtype can be assigned to interface property`() {
        // Given
        val dog = Dog(id = 7)
        val source = DogSource(animal = dog)

        // When
        val target = source.asAnimalTarget()

        // Then
        assertSame(expected = dog, actual = target.animal)
    }

    @Test
    fun `test nullable subtype preserves non-null instance`() {
        // Given
        val dog = Dog(id = 7)
        val source = NullableDogSource(animal = dog)

        // When
        val target = source.asAnimalTarget()

        // Then
        assertSame(expected = dog, actual = target.animal)
    }

    @Test
    fun `test nullable subtype without fallback throws for null`() {
        // Given
        val source = NullableDogSource(animal = null)

        // When
        val result = runCatching {
            source.asAnimalTarget()
        }

        // Then
        assertIs<NullPointerException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test subtype can be assigned to nullable interface property`() {
        // Given
        val dog = Dog(id = 7)
        val source = DogSource(animal = dog)

        // When
        val target = source.asNullableAnimalTarget()

        // Then
        assertSame(expected = dog, actual = target.animal)
    }

    @Test
    fun `test nullable subtype assigned to nullable interface preserves nullability`() {
        // Given
        val dog = Dog(id = 7)
        val sourceWithValue = NullableDogSource(animal = dog)
        val sourceWithNull = NullableDogSource(animal = null)

        // When
        val nonNullTarget = sourceWithValue.asNullableAnimalTarget()
        val nullTarget = sourceWithNull.asNullableAnimalTarget()

        // Then
        assertSame(expected = dog, actual = nonNullTarget.animal)
        assertNull(actual = nullTarget.animal)
    }

    @Test
    fun `test explicit converter takes priority over compatible assignment`() {
        // Given
        val source = DogSource(animal = Dog(id = 7))

        // When
        val target = source.asConvertedAnimalTarget()

        // Then
        assertEquals(expected = Dog(id = 8), actual = target.animal)
    }
}
