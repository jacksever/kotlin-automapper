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

package io.github.jacksever.automapper.sample.cases.sealedclasses

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/**
 * Verifies leaf selection after generic filtering and repeated inheritance paths.
 */
class SealedLeafMappingTest {

    @Test
    fun `test same named source leaves map to one unique target`() {
        // Given
        val left: MergedLeafSource = MergedLeafSource.Left.Item(value = 7)
        val right: MergedLeafSource = MergedLeafSource.Right.Item(value = 11)

        // When
        val leftTarget = left.asMergedLeafTarget()
        val rightTarget = right.asMergedLeafTarget()

        // Then
        assertEquals(expected = MergedLeafTarget.Item(value = 7), actual = leftTarget)
        assertEquals(expected = MergedLeafTarget.Item(value = 11), actual = rightTarget)
    }

    @Test
    fun `test unused duplicate target names do not affect a unique match`() {
        // Given
        val source: UnusedLeafSource = UnusedLeafSource.Ready

        // When
        val target = source.asUnusedLeafTarget()

        // Then
        assertSame(expected = UnusedLeafTarget.Ready, actual = target)
    }

    @Test
    fun `test diamond inheritance resolves one data leaf in each direction`() {
        // Given
        val source: DiamondLeafSource = DiamondLeafSource.Value(value = 7)

        // When
        val target = source.asDiamondLeafTarget()
        val reversedSource = target.asDiamondLeafSource()

        // Then
        assertEquals(expected = DiamondLeafTarget.Value(value = 7), actual = target)
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test diamond inheritance resolves one object leaf in each direction`() {
        // Given
        val source: DiamondLeafSource = DiamondLeafSource.Empty

        // When
        val target = source.asDiamondLeafTarget()
        val reversedSource = target.asDiamondLeafSource()

        // Then
        assertSame(expected = DiamondLeafTarget.Empty, actual = target)
        assertSame(expected = source, actual = reversedSource)
    }

    @Test
    fun `test generic arguments select the numeric leaf before checking duplicate names`() {
        // Given
        val source: FilteredLeafSource<Int> = FilteredLeafSource.Number.Value(payload = 7)

        // When
        val target = source.asFilteredLeafTarget()
        val reversedSource = target.asFilteredLeafSource()

        // Then
        assertEquals(expected = FilteredLeafTarget.Number.Value(payload = 7L), actual = target)
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test generic arguments select the text leaf before checking duplicate names`() {
        // Given
        val source: FilteredLeafSource<String> = FilteredLeafSource.Text.Value(payload = "text")

        // When
        val target = source.asFilteredLeafTarget()
        val reversedSource = target.asFilteredLeafSource()

        // Then
        assertEquals(expected = FilteredLeafTarget.Text.Value(payload = "text"), actual = target)
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test renamed object and class leaves preserve their kinds in both directions`() {
        // Given
        val loading: RequestState = RequestState.Loading
        val loaded: RequestState = RequestState.Loaded(id = 7)

        // When
        val pending = loading.asResponseState()
        val ready = loaded.asResponseState()
        val restoredLoading = pending.asRequestState()
        val restoredLoaded = ready.asRequestState()

        // Then
        assertSame(expected = ResponseState.Pending, actual = pending)
        assertEquals(expected = ResponseState.Ready(id = 7L), actual = ready)
        assertSame(expected = loading, actual = restoredLoading)
        assertEquals(expected = loaded, actual = restoredLoaded)
    }
}
