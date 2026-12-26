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

package io.github.jacksever.automapper.sample.cases.converters

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * Verifies converter selection, null handling, reverse conversion, and propagated failures
 */
class ConverterMappingTest {

    @Test
    fun `test custom instant converter`() {
        // Given
        val instant = Instant.fromEpochMilliseconds(epochMilliseconds = 1234L)
        val source = InstantConverterSource(id = 1, createdAt = instant)

        // When
        val target = source.asInstantConverterTarget()

        // Then
        assertEquals(expected = source.id, actual = target.id)
        assertEquals(expected = instant.toEpochMilliseconds(), actual = target.createdAt)
    }

    @Test
    fun `test local converter overrides global`() {
        // Given
        val instant = Instant.fromEpochMilliseconds(epochMilliseconds = 1234L)
        val source = PrioritySource(id = 1, createdAt = instant)

        // When
        val target = source.asPriorityTarget()

        // Then
        assertEquals(expected = 999L, actual = target.createdAt)
    }

    @Test
    fun `test mapping with nullable converters`() {
        // Given
        val uuid = Uuid.parse(uuidString = "01234567-89ab-cdef-0123-456789abcdef")
        val source = NonNullToNullableConverterSource(uuid = uuid)

        // When
        val target = source.asNonNullToNullableConverterTarget()

        // Then
        assertEquals(expected = uuid.toString(), actual = target.uuid)
    }

    @Test
    fun `test nullable converter maps a present value to required target`() {
        // Given
        val uuid = Uuid.parse(uuidString = "01234567-89ab-cdef-0123-456789abcdef")
        val source = NullableToNonNullConverterSource(uuid = uuid)

        // When
        val target = source.asNullableToNonNullConverterTarget()

        // Then
        assertEquals(expected = uuid.toString(), actual = target.uuid)
    }

    @Test
    fun `test nullable converter uses fallback for required target`() {
        // Given
        val source = NullableToNonNullConverterSource(uuid = null)

        // When
        val target = source.asNullableToNonNullConverterTarget()

        // Then
        assertEquals(expected = "default-uuid", actual = target.uuid)
    }

    @Test
    fun `test nullable converter maps a present value to nullable target`() {
        // Given
        val uuid = Uuid.parse(uuidString = "01234567-89ab-cdef-0123-456789abcdef")
        val source = NullableToNullableConverterSource(uuid = uuid)

        // When
        val target = source.asNullableToNullableConverterTarget()

        // Then
        assertEquals(expected = uuid.toString(), actual = target.uuid)
    }

    @Test
    fun `test nullable converter preserves null for nullable target`() {
        // Given
        val source = NullableToNullableConverterSource(uuid = null)

        // When
        val target = source.asNullableToNullableConverterTarget()

        // Then
        assertNull(actual = target.uuid)
    }

    @Test
    fun `test nullable converter maps between required properties`() {
        // Given
        val uuid = Uuid.parse(uuidString = "01234567-89ab-cdef-0123-456789abcdef")
        val source = NonNullToNonNullConverterSource(uuid = uuid)

        // When
        val target = source.asNonNullToNonNullConverterTarget()

        // Then
        assertEquals(expected = uuid.toString(), actual = target.uuid)
    }

    @Test
    fun `test reversible mapping with converters`() {
        // Given
        val source = ReversibleWithConverterSource(
            id = 1,
            uuid = Uuid.parse(uuidString = "01234567-89ab-cdef-0123-456789abcdef"),
        )

        // When
        val target = source.asReversibleWithConverterTarget()
        val reversedSource = target.asReversibleWithConverterSource()

        // Then
        assertEquals(expected = source.id, actual = target.id)
        assertEquals(expected = source.uuid.toString(), actual = target.uuid)
        assertEquals(expected = target.id, actual = reversedSource.id)
        assertEquals(expected = source.uuid, actual = reversedSource.uuid)
        assertEquals(expected = target.uuid, actual = reversedSource.uuid.toString())
    }

    @Test
    fun `test module converter is used without local override`() {
        // Given
        val source =
            GlobalPrioritySource(createdAt = Instant.fromEpochMilliseconds(epochMilliseconds = 1234L))

        // When
        val target = source.asGlobalPriorityTarget()

        // Then
        assertEquals(expected = 111L, actual = target.createdAt)
    }

    @Test
    fun `test reverse mapping uses module converter`() {
        // Given
        val source = GlobalPriorityTarget(createdAt = 1234L)

        // When
        val target = source.asGlobalPrioritySource()

        // Then
        assertEquals(
            expected = Instant.fromEpochMilliseconds(epochMilliseconds = 111L),
            actual = target.createdAt
        )
    }

    @Test
    fun `test reverse mapping uses local converter before module converter`() {
        // Given
        val source = PriorityTarget(id = 7, createdAt = 1234L)

        // When
        val target = source.asPrioritySource()

        // Then
        assertEquals(
            expected = PrioritySource(
                id = 7,
                createdAt = Instant.fromEpochMilliseconds(epochMilliseconds = 999L)
            ),
            actual = target,
        )
    }

    @Test
    fun `test converter exception propagates to caller`() {
        // Given
        val source = ReversibleWithConverterTarget(id = 7, uuid = "invalid-uuid")

        // When
        val result = runCatching {
            source.asReversibleWithConverterSource()
        }

        // Then
        assertIs<IllegalArgumentException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test Unit remains a valid converter input`() {
        // Given
        val source = UnitInputSource(value = Unit)

        // When
        val target = source.asUnitInputTarget()

        // Then
        assertEquals(expected = UnitInputTarget(value = "kotlin.Unit"), actual = target)
    }

    @Test
    fun `test converter can return a user-defined type named Unit`() {
        // Given
        val source = UnitConverterSource(value = 7)

        // When
        val target = source.asCustomUnitTarget()

        // Then
        assertEquals(
            expected = CustomUnitTarget(value = CustomUnitTarget.Unit(value = 7)),
            actual = target
        )
    }

    @Test
    fun `test converter can return a collection containing Unit`() {
        // Given
        val source = UnitConverterSource(value = 2)

        // When
        val target = source.asUnitCollectionTarget()

        // Then
        assertEquals(expected = UnitCollectionTarget(value = listOf(Unit, Unit)), actual = target)
    }

    @Test
    fun `test registration order breaks ties only between the most specific converters`() {
        // Given
        val source = ConverterPrioritySource(value = 7)

        // When
        val numberFirst = source.asNumberPriorityTarget()
        val comparableFirst = source.asComparablePriorityTarget()

        // Then
        assertEquals(expected = 2L, actual = numberFirst.value)
        assertEquals(expected = 3L, actual = comparableFirst.value)
    }
}
