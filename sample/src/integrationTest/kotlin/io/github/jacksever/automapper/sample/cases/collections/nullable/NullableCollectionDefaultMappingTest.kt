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
import kotlin.test.assertSame

/**
 * Verifies inline and runtime fallbacks for nullable collection properties
 */
class NullableCollectionDefaultMappingTest {

    @Test
    fun `test inline set fallback replaces null`() {
        // Given
        val source = NullableCollectionSource(items = null)

        // When
        val target = source.asCollectionInlineDefaultTarget()

        // Then
        assertEquals(expected = CollectionInlineDefaultTarget(items = emptySet()), actual = target)
    }

    @Test
    fun `test inline set fallback preserves non-null values`() {
        // Given
        val source = NullableCollectionSource(items = listOf(1, 1, 2))

        // When
        val target = source.asCollectionInlineDefaultTarget()

        // Then
        assertEquals(
            expected = CollectionInlineDefaultTarget(items = setOf(1L, 2L)),
            actual = target
        )
    }

    @Test
    fun `test runtime set fallback replaces null without copying`() {
        // Given
        val source = NullableCollectionSource(items = null)
        val fallback = setOf(7L)

        // When
        val target = source.asCollectionRuntimeDefaultTarget(items = fallback)

        // Then
        assertSame(expected = fallback, actual = target.items)
    }

    @Test
    fun `test runtime set fallback preserves non-null values`() {
        // Given
        val source = NullableCollectionSource(items = listOf(1, 1, 2))

        // When
        val target = source.asCollectionRuntimeDefaultTarget(items = setOf(7L))

        // Then
        assertEquals(
            expected = CollectionRuntimeDefaultTarget(items = setOf(1L, 2L)),
            actual = target
        )
    }

    @Test
    fun `test optional set fallback replaces null with its default`() {
        // Given
        val source = NullableCollectionSource(items = null)

        // When
        val target = source.asCollectionOptionalDefaultTarget()

        // Then
        assertEquals(
            expected = CollectionOptionalDefaultTarget(items = emptySet()),
            actual = target
        )
    }

    @Test
    fun `test explicit optional set fallback replaces null`() {
        // Given
        val source = NullableCollectionSource(items = null)

        // When
        val target = source.asCollectionOptionalDefaultTarget(items = setOf(7L))

        // Then
        assertEquals(expected = CollectionOptionalDefaultTarget(items = setOf(7L)), actual = target)
    }

    @Test
    fun `test explicit optional set fallback preserves non-null values`() {
        // Given
        val source = NullableCollectionSource(items = listOf(1, 1, 2))

        // When
        val target = source.asCollectionOptionalDefaultTarget(items = setOf(7L))

        // Then
        assertEquals(
            expected = CollectionOptionalDefaultTarget(items = setOf(1L, 2L)),
            actual = target
        )
    }

    @Test
    fun `test empty collection takes priority over runtime fallback`() {
        // Given
        val source = NullableCollectionSource(items = emptyList())
        val fallback = setOf(7L)

        // When
        val target = source.asCollectionRuntimeDefaultTarget(items = fallback)

        // Then
        assertEquals(expected = emptySet(), actual = target.items)
    }

    @Test
    fun `test empty collection takes priority over explicit optional fallback`() {
        // Given
        val source = NullableCollectionSource(items = emptyList())

        // When
        val target = source.asCollectionOptionalDefaultTarget(items = setOf(7L))

        // Then
        assertEquals(expected = emptySet(), actual = target.items)
    }
}
