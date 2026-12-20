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

package io.github.jacksever.automapper.sample.cases.generics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * Verifies generic arguments, bounds, aliases, inheritance, and function type parameters
 */
class GenericTypeMappingTest {

    @Test
    fun `test concrete generic string mapping`() {
        // Given
        val source = GenericSource(payload = "text")

        // When
        val target = source.asGenericTarget()

        // Then
        assertEquals(expected = GenericTarget(payload = "text"), actual = target)
    }

    @Test
    fun `test concrete generic primitive conversion and reverse mapping`() {
        // Given
        val source = GenericSource(payload = 7)

        // When
        val target = source.asGenericTarget()
        val reversedSource = target.asGenericSource()

        // Then
        assertEquals(expected = GenericTarget(payload = 7L), actual = target)
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test generic function retains its type parameter`() {
        // Given
        val value = Any()
        val sourceWithValue = GenericSource(payload = value)
        val sourceWithNull = GenericSource<String?>(payload = null)

        // When
        val targetWithValue = sourceWithValue.asGenericTarget()
        val targetWithNull = sourceWithNull.asGenericTarget()
        val reversedSource = targetWithValue.asGenericSource()

        // Then
        assertSame(expected = value, actual = targetWithValue.payload)
        assertSame(expected = value, actual = reversedSource.payload)
        assertNull(actual = targetWithNull.payload)
    }

    @Test
    fun `test generic collection elements are resolved and remain mutable`() {
        // Given
        val source = GenericCollectionSource(payload = listOf(1, 2))

        // When
        val target = source.asGenericCollectionTarget()
        target.payload.add(3L)
        val reversedSource = target.asGenericCollectionSource()

        // Then
        assertEquals(expected = listOf(1L, 2L, 3L), actual = target.payload)
        assertEquals(expected = listOf(1, 2, 3), actual = reversedSource.payload)
    }

    @Test
    fun `test inherited generic property is resolved`() {
        // Given
        val source = GenericInheritedSource(id = 7)

        // When
        val target = source.asGenericInheritedTarget()

        // Then
        assertEquals(
            expected = GenericInheritedTarget(id = 7, inherited = "inherited"),
            actual = target
        )
    }

    @Test
    fun `test function bounds are preserved`() {
        // Given
        val source = BoundedGenericSource(payload = 7)

        // When
        val target = source.asBoundedGenericTarget()
        val reversedSource = target.asBoundedGenericSource()

        // Then
        assertEquals(expected = BoundedGenericTarget(payload = 7), actual = target)
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test module type parameters are declared on generated function`() {
        // Given
        val source = ModuleGenericSource(payload = "module")

        // When
        val target = source.asModuleGenericTarget()

        // Then
        assertEquals(expected = ModuleGenericTarget(payload = "module"), actual = target)
    }

    @Test
    fun `test generic type aliases retain type arguments`() {
        // Given
        val source = StringAliasSource(payload = "alias")

        // When
        val target = source.asAliasGenericTarget()
        val reversedSource = target.asAliasGenericSource()

        // Then
        assertEquals(expected = StringAliasTarget(payload = "alias"), actual = target)
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test unused module parameter does not prevent type inference`() {
        // Given
        val source = IndependentGenericSource(payload = "independent")

        // When
        val target = source.asIndependentGenericTarget()

        // Then
        assertEquals(expected = IndependentGenericTarget(payload = "independent"), actual = target)
    }

    @Test
    fun `test repeated generic parameter requires compatible arguments`() {
        // Given
        val source = RepeatedGenericSource(payload = 7 to "text")

        // When
        val target = source.asRepeatedGenericTarget()

        // Then
        assertEquals(expected = "mixed:7:text", actual = target.payload)
    }
}
