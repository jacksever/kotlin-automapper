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
import kotlin.test.assertSame

/**
 * Verifies type substitution and inference across generic sealed hierarchies
 */
class GenericSealedMappingTest {

    @Test
    fun `test generic sealed leaf preserves payload and reverse mapping`() {
        // Given
        val source: GenericSealedSource<String> = GenericSealedSource.Value(payload = "sealed")

        // When
        val target = source.asGenericSealedTarget()
        val reversedSource = target.asGenericSealedSource()

        // Then
        assertEquals(expected = GenericSealedTarget.Value(payload = "sealed"), actual = target)
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test generic sealed object remains exhaustive`() {
        // Given
        val source: GenericSealedSource<String> = GenericSealedSource.Empty

        // When
        val target = source.asGenericSealedTarget()

        // Then
        assertSame(expected = GenericSealedTarget.Empty, actual = target)
    }

    @Test
    fun `test sealed leaf resolves reordered type parameters`() {
        // Given
        val source: ReorderedGenericSource<Int, String> =
            ReorderedGenericSource.Value(first = "first", second = 7)

        // When
        val target = source.asReorderedGenericTarget()
        val reversedSource = target.asReorderedGenericSource()

        // Then
        assertEquals(
            expected = ReorderedGenericTarget.Value(first = "first", second = 7),
            actual = target
        )
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test generic sealed leaf converts concrete arguments`() {
        // Given
        val source: GenericSealedSource<Int> = GenericSealedSource.Value(payload = 7)

        // When
        val target = source.asGenericSealedTarget()

        // Then
        assertEquals(expected = GenericSealedTarget.Value(payload = 7L), actual = target)
    }

    @Test
    fun `test indirect sealed inheritance resolves type arguments`() {
        // Given
        val source: IndirectGenericSource<List<String>> =
            IndirectGenericSource.Middle.Value(payload = "indirect")

        // When
        val target = source.asIndirectGenericTarget()
        val reversedSource = target.asIndirectGenericSource()

        // Then
        assertEquals(
            expected = IndirectGenericTarget.Middle.Value(payload = "indirect"),
            actual = target
        )
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test incompatible specialized sealed leaf is excluded`() {
        // Given
        val source: SpecializedGenericSource<Int> = SpecializedGenericSource.Value(payload = 7)

        // When
        val target = source.asSpecializedGenericTarget()

        // Then
        assertEquals(expected = SpecializedGenericTarget.Value(payload = 7L), actual = target)
    }
}
