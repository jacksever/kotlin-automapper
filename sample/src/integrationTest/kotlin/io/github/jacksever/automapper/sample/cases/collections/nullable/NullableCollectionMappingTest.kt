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
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * Verifies nullable list-to-set conversion and required collection targets
 */
class NullableCollectionMappingTest {

    @Test
    fun `test nullable list to set preserves null`() {
        // Given
        val source = NullableCollectionSource(items = null)

        // When
        val target = source.asNullableCollectionTarget()

        // Then
        assertNull(actual = target.items)
    }

    @Test
    fun `test nullable list to set converts elements and removes duplicates`() {
        // Given
        val source = NullableCollectionSource(items = listOf(1, 1, 2))

        // When
        val target = source.asNullableCollectionTarget()

        // Then
        assertEquals(expected = NullableCollectionTarget(items = setOf(1L, 2L)), actual = target)
    }

    @Test
    fun `test nullable list to set preserves an empty collection`() {
        // Given
        val source = NullableCollectionSource(items = emptyList())

        // When
        val target = source.asNullableCollectionTarget()

        // Then
        assertEquals(expected = NullableCollectionTarget(items = emptySet()), actual = target)
    }

    @Test
    fun `test nullable set to list preserves null`() {
        // Given
        val source = NullableCollectionTarget(items = null)

        // When
        val target = source.asNullableCollectionSource()

        // Then
        assertNull(actual = target.items)
    }

    @Test
    fun `test nullable set to list converts elements in iteration order`() {
        // Given
        val source = NullableCollectionTarget(items = linkedSetOf(2L, 1L))

        // When
        val target = source.asNullableCollectionSource()

        // Then
        assertEquals(expected = NullableCollectionSource(items = listOf(2, 1)), actual = target)
    }

    @Test
    fun `test required set without fallback converts non-null values`() {
        // Given
        val source = NullableCollectionSource(items = listOf(1, 1, 2))

        // When
        val target = source.asRequiredCollectionTarget()

        // Then
        assertEquals(expected = RequiredCollectionTarget(items = setOf(1L, 2L)), actual = target)
    }

    @Test
    fun `test required set without fallback throws for null`() {
        // Given
        val source = NullableCollectionSource(items = null)

        // When
        val result = runCatching {
            source.asRequiredCollectionTarget()
        }

        // Then
        assertIs<NullPointerException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test nullable container conversion without element conversion preserves null`() {
        // Given
        val source = NullableUnconvertedCollectionSource(items = null)

        // When
        val target = source.asNullableUnconvertedCollectionTarget()

        // Then
        assertNull(actual = target.items)
    }

    @Test
    fun `test nullable container conversion without element conversion removes duplicates`() {
        // Given
        val source = NullableUnconvertedCollectionSource(items = listOf(1, 1, 2))

        // When
        val target = source.asNullableUnconvertedCollectionTarget()

        // Then
        assertEquals(
            expected = NullableUnconvertedCollectionTarget(items = setOf(1, 2)),
            actual = target
        )
    }
}
