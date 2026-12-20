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

/**
 * Verifies generic converter inference, bounds, ranking, and reified arguments
 */
class GenericConverterMappingTest {

    @Test
    fun `test generic converter infers its type argument`() {
        // Given
        val source = GenericConvertedSource(payload = GenericConverterValue(payload = 7))

        // When
        val target = source.asGenericConvertedTarget()

        // Then
        assertEquals(
            expected = GenericConvertedTarget(payload = GenericTarget(payload = 7)),
            actual = target
        )
    }

    @Test
    fun `test generic converter resolves collection elements`() {
        // Given
        val source = GenericConvertedCollectionSource(
            payload = listOf(GenericConverterValue(payload = "converted"))
        )

        // When
        val target = source.asGenericConvertedCollectionTarget()

        // Then
        assertEquals(
            expected = listOf(GenericTarget(payload = "converted")),
            actual = target.payload
        )
    }

    @Test
    fun `test generic converter infers from collection supertype`() {
        // Given
        val source = SupertypeConverterSource(payload = listOf("supertype"))

        // When
        val target = source.asSupertypeConverterTarget()

        // Then
        assertEquals(expected = "supertype", actual = target.payload)
    }

    @Test
    fun `test generic converter accepts compatible upper bound`() {
        // Given
        val source = BoundedConverterSource(payload = 7)

        // When
        val target = source.asBoundedConverterTarget()

        // Then
        assertEquals(expected = "number:7", actual = target.payload)
    }

    @Test
    fun `test generic converter ignores incompatible upper bound`() {
        // Given
        val source = RejectedBoundConverterSource(payload = "unchanged")

        // When
        val target = source.asRejectedBoundConverterTarget()

        // Then
        assertEquals(expected = "unchanged", actual = target.payload)
    }

    @Test
    fun `test inherited converter resolves owner type arguments`() {
        // Given
        val source = InheritedConverterSource(payload = 7)

        // When
        val target = source.asInheritedConverterTarget()

        // Then
        assertEquals(expected = "inherited:7", actual = target.payload)
    }

    @Test
    fun `test generic converter preserves nullable input`() {
        // Given
        val sourceWithValue =
            NullableGenericConverterSource(payload = GenericConverterValue(payload = 7))
        val sourceWithNull = NullableGenericConverterSource(payload = null)

        // When
        val targetWithValue = sourceWithValue.asNullableGenericConverterTarget()
        val targetWithNull = sourceWithNull.asNullableGenericConverterTarget()

        // Then
        assertEquals(expected = GenericTarget(payload = 7), actual = targetWithValue.payload)
        assertNull(actual = targetWithNull.payload)
    }

    @Test
    fun `test concrete converter takes priority over generic candidates`() {
        // Given
        val source = RankedGenericIntSource(payload = 7)

        // When
        val target = source.asRankedGenericTarget()

        // Then
        assertEquals(expected = "exact:7", actual = target.payload)
    }

    @Test
    fun `test bounded generic converter takes priority over unconstrained converter`() {
        // Given
        val source = RankedGenericLongSource(payload = 7L)

        // When
        val target = source.asRankedGenericTarget()

        // Then
        assertEquals(expected = "number:7", actual = target.payload)
    }

    @Test
    fun `test converter infers parameter from expected result`() {
        // Given
        val source = ReturnOnlyGenericSource(payload = 7)

        // When
        val target = source.asReturnOnlyGenericTarget()

        // Then
        assertEquals(expected = emptyList(), actual = target.payload)
    }

    @Test
    fun `test bounded generic converter uses safe call for nullable input`() {
        // Given
        val sourceWithValue = NullableBoundedGenericSource(payload = 7)
        val sourceWithNull = NullableBoundedGenericSource(payload = null)

        // When
        val targetWithValue = sourceWithValue.asNullableBoundedGenericTarget()
        val targetWithNull = sourceWithNull.asNullableBoundedGenericTarget()

        // Then
        assertEquals(expected = "number:7", actual = targetWithValue.payload)
        assertNull(actual = targetWithNull.payload)
    }

    @Test
    fun `test generic converter infers arguments through source upper bound`() {
        // Given
        val source = UpperBoundConverterSource(payload = listOf("bounded-source"))

        // When
        val target = source.asUpperBoundConverterTarget()

        // Then
        assertEquals(expected = "bounded-source", actual = target.payload)
    }

    @Test
    fun `test reified mapper parameter is preserved for inline converter`() {
        // Given
        val source = ReifiedGenericSource(payload = "value")

        // When
        val target = source.asReifiedGenericTarget()

        // Then
        assertEquals(expected = "String", actual = target.payload)
    }

    @Test
    fun `test reified converter accepts list with non-reified element parameter`() {
        // Given
        val source = ReifiedContainerSource(payload = listOf("first", "second"))

        // When
        val target = source.asReifiedGenericTarget()

        // Then
        assertEquals(expected = "List", actual = target.payload)
    }

    @Test
    fun `test reified converter accepts array with concrete element type`() {
        // Given
        val source = ReifiedContainerSource(payload = arrayOf("first", "second"))

        // When
        val target = source.asReifiedGenericTarget()

        // Then
        assertEquals(expected = "Array", actual = target.payload)
    }
}
