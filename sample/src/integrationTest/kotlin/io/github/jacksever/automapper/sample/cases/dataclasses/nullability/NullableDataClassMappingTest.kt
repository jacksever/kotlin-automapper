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

package io.github.jacksever.automapper.sample.cases.dataclasses.nullability

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * Verifies nullable property assignment and required target values
 */
class NullableDataClassMappingTest {

    @Test
    fun `test unsafe mapping for nullable to non-nullable`() {
        // Given
        val invalidSource = UnsafeSource(id = 31, description = null)

        // When
        val result = runCatching {
            invalidSource.asUnsafeTarget()
        }

        // Then
        assertIs<NullPointerException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test nullable to nullable mapping`() {
        // Given
        val source = NullabilitySource(id = 50, description = null)

        // When
        val target = source.asNullabilityTarget()

        // Then
        assertEquals(expected = 50, actual = target.id)
        assertNull(actual = target.description)
    }

    @Test
    fun `test nullable mapping retains present source value`() {
        // Given
        val source = NullabilitySource(id = 51, description = "Has Value")

        // When
        val target = source.asNullabilityTarget()

        // Then
        assertEquals(
            expected = NullabilityTarget(id = 51, description = "Has Value"),
            actual = target
        )
    }

    @Test
    fun `test required property accepts present nullable source value`() {
        // Given
        val source = UnsafeSource(id = 31, description = "Present")

        // When
        val target = source.asUnsafeTarget()

        // Then
        assertEquals(expected = UnsafeTarget(id = 31, description = "Present"), actual = target)
    }
}
