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
 * Verifies nested generic construction and recursive mapper calls
 */
class GenericNestedMappingTest {

    @Test
    fun `test recursive construction resolves generic nested target`() {
        // Given
        val source = GenericNestedSource(payload = "nested")

        // When
        val target = source.asGenericNestedTarget()

        // Then
        assertEquals(
            expected = GenericNestedTarget(nested = GenericTarget(payload = "nested")),
            actual = target
        )
    }

    @Test
    fun `test bounded generic property uses nested object mapper`() {
        // Given
        val source = UpperBoundGenericSource(payload = GenericSealedSource.Value(payload = 7))

        // When
        val target = source.asUpperBoundGenericTarget()

        // Then
        assertEquals(expected = GenericSealedTarget.Value(payload = 7L), actual = target.payload)
    }

    @Test
    fun `test nested generic mapper retains converted type arguments`() {
        // Given
        val source = NestedObjectGenericSource(payload = GenericSource(payload = 7))

        // When
        val target = source.asNestedObjectGenericTarget()

        // Then
        assertEquals(
            expected = NestedObjectGenericTarget(payload = GenericTarget(payload = 7L)),
            actual = target
        )
    }
}
