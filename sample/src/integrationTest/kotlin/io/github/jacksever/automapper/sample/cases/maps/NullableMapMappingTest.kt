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
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * Verifies nullable maps, nullable entries, runtime and inline fallbacks, and required values
 */
class NullableMapMappingTest {

    @Test
    fun `test nullable map preserves null`() {
        // Given
        val source = NullableContainerMapSource(items = null)

        // When
        val target = source.asNullableConvertedMapTarget()

        // Then
        assertNull(actual = target.items)
    }

    @Test
    fun `test present nullable map converts both components`() {
        // Given
        val source = NullableContainerMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asNullableConvertedMapTarget()

        // Then
        assertEquals(expected = mapOf(1L to 2L), actual = target.items)
    }

    @Test
    fun `test nullable map can produce a mutable result`() {
        // Given
        val source = NullableContainerMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asNullableMutableMapTarget()
        val items = requireNotNull(value = target.items)
        items[3L] = 4L

        // Then
        assertEquals(expected = mapOf(1L to 2L, 3L to 4L), actual = items)
    }

    @Test
    fun `test null map without a fallback throws for a required target`() {
        // Given
        val source = NullableContainerMapSource(items = null)

        // When
        val result = runCatching { source.asRequiredConvertedMapTarget() }

        // Then
        assertIs<NullPointerException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test null map uses its runtime fallback by reference`() {
        // Given
        val source = NullableContainerMapSource(items = null)
        val fallback = mapOf(7L to 8L)

        // When
        val target = source.asRuntimeMapTarget(items = fallback)

        // Then
        assertSame(expected = fallback, actual = target.items)
    }

    @Test
    fun `test present map ignores its runtime fallback`() {
        // Given
        val source = NullableContainerMapSource(items = mapOf(1 to 2))
        val fallback = mapOf(7L to 8L)

        // When
        val target = source.asRuntimeMapTarget(items = fallback)

        // Then
        assertEquals(expected = mapOf(1L to 2L), actual = target.items)
        assertEquals(expected = mapOf(7L to 8L), actual = fallback)
    }

    @Test
    fun `test empty map does not trigger a fallback`() {
        // Given
        val source = NullableContainerMapSource(items = emptyMap())
        val fallback = mapOf(7L to 8L)

        // When
        val target = source.asRuntimeMapTarget(items = fallback)

        // Then
        assertEquals(expected = emptyMap(), actual = target.items)
    }

    @Test
    fun `test null map uses an inline fallback`() {
        // Given
        val source = NullableContainerMapSource(items = null)

        // When
        val target = source.asInlineMapTarget()

        // Then
        assertEquals(expected = emptyMap(), actual = target.items)
    }

    @Test
    fun `test null map uses an optional runtime default`() {
        // Given
        val source = NullableContainerMapSource(items = null)

        // When
        val target = source.asOptionalMapTarget()

        // Then
        assertEquals(expected = emptyMap(), actual = target.items)
    }

    @Test
    fun `test optional runtime fallback can be supplied explicitly`() {
        // Given
        val source = NullableContainerMapSource(items = null)
        val fallback = mapOf(7L to 8L)

        // When
        val target = source.asOptionalMapTarget(items = fallback)

        // Then
        assertSame(expected = fallback, actual = target.items)
    }

    @Test
    fun `test null map retains a mutable runtime fallback`() {
        // Given
        val source = NullableContainerMapSource(items = null)
        val fallback = mutableMapOf(7L to 8L)

        // When
        val target = source.asRuntimeMutableMapTarget(items = fallback)

        // Then
        assertSame(expected = fallback, actual = target.items)
    }

    @Test
    fun `test present map produces a mutable result before the fallback`() {
        // Given
        val source = NullableContainerMapSource(items = mapOf(1 to 2))
        val fallback = mutableMapOf(7L to 8L)

        // When
        val target = source.asRuntimeMutableMapTarget(items = fallback)
        target.items[3L] = 4L

        // Then
        assertEquals(expected = mapOf(1L to 2L, 3L to 4L), actual = target.items)
        assertEquals(expected = mapOf(7L to 8L), actual = fallback)
    }

    @Test
    fun `test nullable keys preserve null`() {
        // Given
        val source = NullableKeyMapSource(items = mapOf(null to 1, 2 to 3))

        // When
        val target = source.asNullableKeyMapTarget()

        // Then
        assertEquals(expected = mapOf(null to 1, 2L to 3), actual = target.items)
    }

    @Test
    fun `test null key fails for a required target key`() {
        // Given
        val source = NullableKeyMapSource(items = mapOf(null to 1))

        // When
        val result = runCatching { source.asRequiredKeyMapTarget() }

        // Then
        assertIs<NullPointerException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test nullable values preserve null`() {
        // Given
        val source = NullableValueMapSource(items = mapOf(1 to null, 2 to 3))

        // When
        val target = source.asNullableValueMapTarget()

        // Then
        assertEquals(expected = mapOf(1 to null, 2 to 3L), actual = target.items)
    }

    @Test
    fun `test null value fails for a required target value`() {
        // Given
        val source = NullableValueMapSource(items = mapOf(1 to null))

        // When
        val result = runCatching { source.asRequiredValueMapTarget() }

        // Then
        assertIs<NullPointerException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test nullable map with nullable keys and values converts correctly`() {
        // Given
        val source = NullableEntryMapSource(items = mapOf(null to null, 1 to 2))

        // When
        val target = source.asNullableEntryMapTarget()

        // Then
        assertEquals(expected = mapOf(null to null, 1L to 2L), actual = target.items)
    }
}
