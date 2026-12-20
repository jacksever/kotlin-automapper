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
 * Verifies null and empty containers within nested collection mappings
 */
class NestedNullableCollectionMappingTest {

    @Test
    fun `test nested nullable collections preserve a null outer collection`() {
        // Given
        val source = NullableNestedCollectionSource(items = null)

        // When
        val target = source.asNullableNestedCollectionTarget()

        // Then
        assertNull(actual = target.items)
    }

    @Test
    fun `test nested nullable collections preserve null and empty inner collections`() {
        // Given
        val source = NullableNestedCollectionSource(
            items = listOf(listOf(1, 1, 2), null, emptyList(), listOf(1, 2)),
        )

        // When
        val target = source.asNullableNestedCollectionTarget()

        // Then
        assertEquals(
            expected = NullableNestedCollectionTarget(
                items = setOf(setOf(1L, 2L), null, emptySet())
            ),
            actual = target,
        )
    }

    @Test
    fun `test nested nullable set to list preserves null inner collections`() {
        // Given
        val source =
            NullableNestedCollectionTarget(items = linkedSetOf(null, emptySet(), setOf(1L, 2L)))

        // When
        val target = source.asNullableNestedCollectionSource()

        // Then
        assertEquals(
            expected = NullableNestedCollectionSource(
                items = listOf(null, emptyList(), listOf(1, 2))
            ),
            actual = target,
        )
    }
}
