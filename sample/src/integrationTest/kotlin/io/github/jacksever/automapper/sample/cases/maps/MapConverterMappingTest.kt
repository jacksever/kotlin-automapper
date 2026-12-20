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

/**
 * Verifies custom map conversions, context dependencies, nullable results, and whole-map priority
 */
class MapConverterMappingTest {

    @Test
    fun `test custom converters handle keys and values in both directions`() {
        // Given
        val source = ConvertedEntryMapSource(items = mapOf(MapKey(code = "a") to MapPayload(number = 2)))

        // When
        val target = source.asConvertedEntryMapTarget()
        val restored = target.asConvertedEntryMapSource()

        // Then
        assertEquals(expected = mapOf("a" to 2L), actual = target.items)
        assertEquals(expected = source, actual = restored)
    }

    @Test
    fun `test entry converters run for otherwise identical map types`() {
        // Given
        val source = NormalizedMapSource(items = mapOf("a" to "first"))

        // When
        val target = source.asNormalizedMapTarget()

        // Then
        assertEquals(expected = mapOf("A" to "FIRST"), actual = target.items)
        assertEquals(expected = mapOf("a" to "first"), actual = source.items)
    }

    @Test
    fun `test last normalized value wins when converter results share a key`() {
        // Given
        val source = NormalizedMapSource(items = linkedMapOf("a" to "first", "A" to "last"))

        // When
        val target = source.asNormalizedMapTarget()

        // Then
        assertEquals(expected = mapOf("A" to "LAST"), actual = target.items)
    }

    @Test
    fun `test whole-map converter takes priority over entry converters`() {
        // Given
        val source = WholeConvertedMapSource(items = mapOf(1 to 2))

        // When
        val target = source.asWholeConvertedMapTarget()

        // Then
        assertEquals(expected = mapOf(99L to 1L), actual = target.items)
    }

    @Test
    fun `test nullable value converter receives null directly`() {
        // Given
        val source = NullableConvertedValueMapSource(items = mapOf("a" to null, "b" to 2))

        // When
        val target = source.asNullableConvertedValueMapTarget()

        // Then
        assertEquals(expected = mapOf("a" to "missing", "b" to "2"), actual = target.items)
    }

    @Test
    fun `test nullable converter results are retained in map values`() {
        // Given
        val source = NullableResultMapSource(items = mapOf("a" to MapPayload(number = 0), "b" to MapPayload(number = 2)))

        // When
        val target = source.asNullableResultMapTarget()

        // Then
        assertEquals(expected = mapOf("a" to null, "b" to "2"), actual = target.items)
    }

    @Test
    fun `test nullable converted keys collide using the last source value`() {
        // Given
        val source = NullableResultKeyMapSource(items = linkedMapOf(-1 to 10, 0 to 20, 1 to 30))

        // When
        val target = source.asNullableResultKeyMapTarget()

        // Then
        assertEquals(expected = mapOf(null to 20, "1" to 30), actual = target.items)
    }

    @Test
    fun `test nullable whole-map converter runs before a runtime fallback`() {
        // Given
        val source = NullableWholeMapSource(items = null)
        val fallback = mapOf(9L to 10L)

        // When
        val target = source.asNullableWholeMapTarget(items = fallback)

        // Then
        assertEquals(expected = mapOf(7L to 8L), actual = target.items)
    }

    @Test
    fun `test map value converter failures propagate to the caller`() {
        // Given
        val source = ThrowingMapSource(items = mapOf("a" to MapPayload(number = -1)))

        // When
        val result = runCatching { source.asThrowingMapTarget() }

        // Then
        assertIs<IllegalArgumentException>(value = result.exceptionOrNull())
        assertEquals(expected = "Negative map value", actual = result.exceptionOrNull()?.message)
    }

    @Test
    fun `test context dependencies reach keys and generic values`() {
        // Given
        val settings = MapSettings(prefix = "ctx:")
        val source = ContextMapSource(items = mapOf(MapKey(code = "a") to MapBox(payload = 2)))

        // When
        val target = with(receiver = settings) { source.asContextMapTarget() }

        // Then
        assertEquals(expected = mapOf("ctx:a" to "ctx:2"), actual = target.items)
    }

    @Test
    fun `test experimental map value converter propagates its opt-in`() {
        // Given
        val source = ExperimentalMapSource(items = mapOf("a" to MapPayload(number = 2)))

        // When
        val target = source.asExperimentalMapTarget()

        // Then
        assertEquals(expected = mapOf("a" to "2"), actual = target.items)
    }
}
