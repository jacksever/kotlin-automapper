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

package io.github.jacksever.automapper.sample.cases.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/**
 * Verifies valid name assignments and intentionally separate reverse declarations.
 */
class AutomaticReverseMappingTest {

    @Test
    fun `test explicit property swaps override both name matches`() {
        // Given
        val source = ReverseSwapSource(last = "Lovelace", first = "Ada")

        // When
        val target = source.asReverseSwapTarget()
        val reversedSource = target.asReverseSwapSource()

        // Then
        assertEquals(expected = source, actual = reversedSource)
        assertEquals(
            expected = ReverseSwapTarget(last = "Ada", first = "Lovelace"),
            actual = target
        )
    }

    @Test
    fun `test explicit enum swaps override both name matches`() {
        // Given
        val oldState = ReverseSwapStateSource.OLD
        val newState = ReverseSwapStateSource.NEW

        // When
        val oldTarget = oldState.asReverseSwapStateTarget()
        val newTarget = newState.asReverseSwapStateTarget()
        val reversedOld = oldTarget.asReverseSwapStateSource()
        val reversedNew = newTarget.asReverseSwapStateSource()

        // Then
        assertSame(expected = oldState, actual = reversedOld)
        assertSame(expected = newState, actual = reversedNew)
        assertSame(expected = ReverseSwapStateTarget.NEW, actual = oldTarget)
        assertSame(expected = ReverseSwapStateTarget.OLD, actual = newTarget)
    }

    @Test
    fun `test separate one way declarations choose the reverse property explicitly`() {
        // Given
        val source = OneWayReverseSource(name = "Ada")
        val editedTarget = OneWayReverseTarget(name = "Other", displayName = "Chosen")

        // When
        val target = source.asOneWayReverseTarget()
        val reversedSource = editedTarget.asOneWayReverseSource()

        // Then
        assertEquals(
            expected = OneWayReverseTarget(name = "Ada", displayName = "Ada"),
            actual = target
        )
        assertEquals(expected = OneWayReverseSource(name = "Chosen"), actual = reversedSource)
    }

    @Test
    fun `test separate one way enum declarations define a canonical reverse`() {
        // Given
        val oldState = OneWayReverseStateSource.OLD
        val newState = OneWayReverseStateSource.NEW

        // When
        val oldTarget = oldState.asOneWayReverseStateTarget()
        val newTarget = newState.asOneWayReverseStateTarget()
        val reversedSource = newTarget.asOneWayReverseStateSource()

        // Then
        assertSame(expected = OneWayReverseStateTarget.NEW, actual = oldTarget)
        assertSame(expected = OneWayReverseStateTarget.NEW, actual = newTarget)
        assertSame(expected = OneWayReverseStateSource.OLD, actual = reversedSource)
    }

    @Test
    fun `test target body property does not create an implicit forward assignment`() {
        // Given
        val source = ComputedReverseSource(name = "Ada")

        // When
        val target = source.asComputedReverseTarget()
        val reversedSource = target.asComputedReverseSource()

        // Then
        assertEquals(expected = ComputedReverseTarget(displayName = "Ada"), actual = target)
        assertEquals(expected = "Computed", actual = target.name)
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test independent explicit and implicit property assignments remain reversible`() {
        // Given
        val source = NumericReverseSource(id = 7, name = "Ada")

        // When
        val target = source.asNumericReverseTarget()
        val reversedSource = target.asNumericReverseSource()

        // Then
        assertEquals(expected = NumericReverseTarget(id = 7L, label = "Ada"), actual = target)
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test numeric narrowing remains allowed without a name assignment conflict`() {
        // Given
        val target = NumericReverseTarget(id = Int.MAX_VALUE.toLong() + 1L, label = "Narrowed")

        // When
        val source = target.asNumericReverseSource()

        // Then
        assertEquals(
            expected = NumericReverseSource(id = Int.MIN_VALUE, name = "Narrowed"),
            actual = source
        )
    }

    @Test
    fun `test incompatible generic sealed leaf does not create an implicit collision`() {
        // Given
        val source: FilteredReverseSource<Int> = FilteredReverseSource.Legacy(value = 7)

        // When
        val target = source.asFilteredReverseTarget()
        val reversedSource = target.asFilteredReverseSource()

        // Then
        assertEquals(expected = FilteredReverseTarget.Current(value = 7), actual = target)
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test assignments in different sealed leaf pairs remain independent`() {
        // Given
        val first: ScopedReverseSource = ScopedReverseSource.First(name = "First")
        val second: ScopedReverseSource = ScopedReverseSource.Second(name = "Second")

        // When
        val firstTarget = first.asScopedReverseTarget()
        val secondTarget = second.asScopedReverseTarget()
        val reversedFirst = firstTarget.asScopedReverseSource()
        val reversedSecond = secondTarget.asScopedReverseSource()

        // Then
        assertEquals(
            expected = ScopedReverseTarget.First(displayName = "First"),
            actual = firstTarget
        )
        assertEquals(expected = ScopedReverseTarget.Second(name = "Second"), actual = secondTarget)
        assertEquals(expected = first, actual = reversedFirst)
        assertEquals(expected = second, actual = reversedSecond)
    }

    @Test
    fun `test explicit identity rule represents one assignment`() {
        // Given
        val source = IdentityReverseSource(name = "Ada")

        // When
        val target = source.asIdentityReverseTarget()
        val reversedSource = target.asIdentityReverseSource()

        // Then
        assertEquals(expected = IdentityReverseTarget(name = "Ada"), actual = target)
        assertEquals(expected = source, actual = reversedSource)
    }
}
