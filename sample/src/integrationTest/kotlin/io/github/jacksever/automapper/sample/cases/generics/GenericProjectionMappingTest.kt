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

/**
 * Verifies supported star, covariant, and contravariant projections
 */
class GenericProjectionMappingTest {

    @Test
    fun `test star projections preserve values`() {
        // Given
        val source: StarGenericSource<*> = StarGenericSource(payload = "star")

        // When
        val target = source.asStarGenericTarget()

        // Then
        assertEquals(expected = "star", actual = target.payload)
    }

    @Test
    fun `test use-site projections preserve values`() {
        // Given
        val source: ProjectedGenericSource<out Number> = ProjectedGenericSource(payload = 7)

        // When
        val target = source.asProjectedGenericTarget()

        // Then
        assertEquals(expected = 7, actual = target.payload)
    }

    @Test
    fun `test contravariant target projection can be constructed`() {
        // Given
        val source = ContravariantGenericSource(payload = "contravariant")

        // When
        val target = source.asContravariantGenericTarget()

        // Then
        assertEquals(expected = "contravariant", actual = target.payload)
    }
}
