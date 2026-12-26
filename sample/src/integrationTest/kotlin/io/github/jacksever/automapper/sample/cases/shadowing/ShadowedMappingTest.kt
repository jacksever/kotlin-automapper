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

package io.github.jacksever.automapper.sample.cases.shadowing

import io.github.jacksever.automapper.sample.cases.shadowing.asShadowedTarget
import io.github.jacksever.automapper.sample.cases.shadowing.asShadowedTarget as generatedAsShadowedTarget
import io.github.jacksever.automapper.sample.cases.shadowing.asOptionalTarget
import io.github.jacksever.automapper.sample.cases.shadowing.asOptionalTarget as generatedAsOptionalTarget
import io.github.jacksever.automapper.sample.cases.shadowing.asGenericCommonTarget
import io.github.jacksever.automapper.sample.cases.shadowing.asGenericCommonTarget as generatedAsGenericCommonTarget
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Verifies Kotlin member priority and explicit calls to generated extensions on every test platform.
 */
class ShadowedMappingTest {

    @Test
    fun `test an import alias selects the generated mapping instead of the model member`() {
        // Given
        val source = ShadowedSource(id = 1)

        // When
        val memberTarget = source.asShadowedTarget()
        val generatedTarget = source.generatedAsShadowedTarget()

        // Then
        assertEquals(expected = ShadowedTarget(id = 101), actual = memberTarget)
        assertEquals(expected = ShadowedTarget(id = 1), actual = generatedTarget)
    }

    @Test
    fun `test an explicit converter selects the generated nested mapping`() {
        // Given
        val source = ShadowedWrapperSource(item = ShadowedSource(id = 2))

        // When
        val ordinaryTarget = source.asShadowedWrapperTarget()
        val convertedTarget = source.asConvertedWrapperTarget()

        // Then
        assertEquals(expected = ShadowedWrapperTarget(item = ShadowedTarget(id = 102)), actual = ordinaryTarget)
        assertEquals(expected = ConvertedWrapperTarget(item = ShadowedTarget(id = 2)), actual = convertedTarget)
    }

    @Test
    fun `test an incompatible member overload leaves generated runtime calls available`() {
        // Given
        val source = RuntimeOverloadSource(id = 3)

        // When
        val positionalTarget = source.asRuntimeOverloadTarget(7)
        val namedTarget = source.asRuntimeOverloadTarget(value = 8)

        // Then
        assertEquals(expected = RuntimeOverloadTarget(id = 3, value = 7), actual = positionalTarget)
        assertEquals(expected = RuntimeOverloadTarget(id = 3, value = 8), actual = namedTarget)
    }

    @Test
    fun `test a model member shadows only the omitted optional runtime argument`() {
        // Given
        val source = OptionalSource(id = 4)

        // When
        val memberTarget = source.asOptionalTarget()
        val explicitTarget = source.asOptionalTarget(value = 9)
        val generatedTarget = source.generatedAsOptionalTarget()

        // Then
        assertEquals(expected = OptionalTarget(id = 104, value = 0), actual = memberTarget)
        assertEquals(expected = OptionalTarget(id = 4, value = 9), actual = explicitTarget)
        assertEquals(expected = OptionalTarget(id = 4, value = 7), actual = generatedTarget)
    }

    @Test
    fun `test a generic member accepts runtime arguments through a common numeric bound`() {
        // Given
        val source = GenericCommonSource(id = 5)

        // When
        val memberTarget = source.asGenericCommonTarget(first = 3, second = 4.5)
        val generatedTarget = source.generatedAsGenericCommonTarget(first = 3, second = 4.5)

        // Then
        assertEquals(expected = GenericCommonTarget(id = 105, first = 3, second = 4.5), actual = memberTarget)
        assertEquals(expected = GenericCommonTarget(id = 5, first = 3, second = 4.5), actual = generatedTarget)
    }
}
