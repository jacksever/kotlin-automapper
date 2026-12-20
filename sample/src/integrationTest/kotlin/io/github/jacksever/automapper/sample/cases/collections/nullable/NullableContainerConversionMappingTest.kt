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

package io.github.jacksever.automapper.sample.cases.collections.nullable

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Verifies nullable list and set element conversions for read-only and mutable containers
 */
class NullableContainerConversionMappingTest {

    @Test
    fun `test nullable list conversion handles null container`() {
        // Given
        val source = NullableListConversionSource(items = null)

        // When
        val target = source.asNullableListConversionTarget()

        // Then
        assertNull(actual = target.items)
    }

    @Test
    fun `test nullable list conversion handles empty container`() {
        // Given
        val source = NullableListConversionSource(items = emptyList())

        // When
        val target = source.asNullableListConversionTarget()

        // Then
        assertEquals(expected = NullableListConversionTarget(items = emptyList()), actual = target)
    }

    @Test
    fun `test nullable list conversion handles present container`() {
        // Given
        val source = NullableListConversionSource(items = listOf(2, 1))

        // When
        val target = source.asNullableListConversionTarget()

        // Then
        assertEquals(
            expected = NullableListConversionTarget(items = listOf(2L, 1L)),
            actual = target
        )
    }

    @Test
    fun `test reverse nullable list conversion`() {
        // Given
        val source = NullableListConversionTarget(items = listOf(2L, 1L))

        // When
        val target = source.asNullableListConversionSource()

        // Then
        assertEquals(expected = NullableListConversionSource(items = listOf(2, 1)), actual = target)
    }

    @Test
    fun `test nullable set conversion handles null container`() {
        // Given
        val source = NullableSetConversionSource(items = null)

        // When
        val target = source.asNullableSetConversionTarget()

        // Then
        assertNull(actual = target.items)
    }

    @Test
    fun `test nullable set conversion handles empty container`() {
        // Given
        val source = NullableSetConversionSource(items = emptySet())

        // When
        val target = source.asNullableSetConversionTarget()

        // Then
        assertEquals(expected = NullableSetConversionTarget(items = emptySet()), actual = target)
    }

    @Test
    fun `test nullable set conversion handles present container`() {
        // Given
        val source = NullableSetConversionSource(items = setOf(2, 1))

        // When
        val target = source.asNullableSetConversionTarget()

        // Then
        assertEquals(expected = NullableSetConversionTarget(items = setOf(2L, 1L)), actual = target)
    }

    @Test
    fun `test reverse nullable set conversion`() {
        // Given
        val source = NullableSetConversionTarget(items = setOf(2L, 1L))

        // When
        val target = source.asNullableSetConversionSource()

        // Then
        assertEquals(expected = NullableSetConversionSource(items = setOf(2, 1)), actual = target)
    }

    @Test
    fun `test nullable mutable list conversion handles null container`() {
        // Given
        val source = NullableMutableListConversionSource(items = null)

        // When
        val target = source.asNullableMutableListConversionTarget()

        // Then
        assertNull(actual = target.items)
    }

    @Test
    fun `test nullable mutable list conversion handles empty container`() {
        // Given
        val source = NullableMutableListConversionSource(items = mutableListOf())

        // When
        val target = source.asNullableMutableListConversionTarget()

        // Then
        assertEquals(
            expected = NullableMutableListConversionTarget(items = mutableListOf()),
            actual = target
        )
    }

    @Test
    fun `test nullable mutable list conversion handles present container`() {
        // Given
        val source = NullableMutableListConversionSource(items = mutableListOf(2, 1))

        // When
        val target = source.asNullableMutableListConversionTarget()

        // Then
        assertEquals(
            expected = NullableMutableListConversionTarget(items = mutableListOf(2L, 1L)),
            actual = target
        )
    }

    @Test
    fun `test reverse nullable mutable list conversion`() {
        // Given
        val source = NullableMutableListConversionTarget(items = mutableListOf(2L, 1L))

        // When
        val target = source.asNullableMutableListConversionSource()

        // Then
        assertEquals(
            expected = NullableMutableListConversionSource(items = mutableListOf(2, 1)),
            actual = target
        )
    }

    @Test
    fun `test nullable mutable set conversion handles null container`() {
        // Given
        val source = NullableMutableSetConversionSource(items = null)

        // When
        val target = source.asNullableMutableSetConversionTarget()

        // Then
        assertNull(actual = target.items)
    }

    @Test
    fun `test nullable mutable set conversion handles empty container`() {
        // Given
        val source = NullableMutableSetConversionSource(items = mutableSetOf())

        // When
        val target = source.asNullableMutableSetConversionTarget()

        // Then
        assertEquals(
            expected = NullableMutableSetConversionTarget(items = mutableSetOf()),
            actual = target
        )
    }

    @Test
    fun `test nullable mutable set conversion handles present container`() {
        // Given
        val source = NullableMutableSetConversionSource(items = mutableSetOf(2, 1))

        // When
        val target = source.asNullableMutableSetConversionTarget()

        // Then
        assertEquals(
            expected = NullableMutableSetConversionTarget(items = mutableSetOf(2L, 1L)),
            actual = target
        )
    }

    @Test
    fun `test reverse nullable mutable set conversion`() {
        // Given
        val source = NullableMutableSetConversionTarget(items = mutableSetOf(2L, 1L))

        // When
        val target = source.asNullableMutableSetConversionSource()

        // Then
        assertEquals(
            expected = NullableMutableSetConversionSource(items = mutableSetOf(2, 1)),
            actual = target
        )
    }
}
