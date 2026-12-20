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
 * Verifies typed generic fallbacks and generated overloads
 */
class GenericDefaultMappingTest {

    @Test
    fun `test generic nullable property uses typed runtime fallback`() {
        // Given
        val sourceWithNull = GenericNullableSource<String>(payload = null)
        val sourceWithValue = GenericNullableSource(payload = 7)

        // When
        val targetWithNull = sourceWithNull.asGenericRequiredTarget(payload = "fallback")
        val targetWithValue = sourceWithValue.asGenericRequiredTarget(payload = 99)

        // Then
        assertEquals(
            expected = GenericRequiredTarget(payload = "fallback"),
            actual = targetWithNull
        )
        assertEquals(expected = GenericRequiredTarget(payload = 7), actual = targetWithValue)
    }

    @Test
    fun `test missing generic property becomes typed runtime parameter`() {
        // Given
        val value = Any()
        val source = GenericRuntimeSource<Any>(id = 7)

        // When
        val target = source.asGenericRuntimeTarget(payload = value)

        // Then
        assertEquals(expected = 7, actual = target.id)
        assertSame(expected = value, actual = target.payload)
    }

    @Test
    fun `test inline default uses substituted generic type`() {
        // Given
        val source = InlineGenericSource(payload = "source")

        // When
        val target = source.asInlineGenericTarget()

        // Then
        assertEquals(
            expected = InlineGenericTarget(payload = "source", label = "inline"),
            actual = target
        )
    }

    @Test
    fun `test runtime defaults remain valid non-generic overloads`() {
        // Given
        val source = OverloadedDefaultSource(payload = null)

        // When
        val inlineTarget = source.asOverloadedDefaultTarget()
        val runtimeTarget = source.asOverloadedDefaultTarget(payload = "runtime")

        // Then
        assertEquals(expected = "default", actual = inlineTarget.payload)
        assertEquals(expected = "runtime", actual = runtimeTarget.payload)
    }
}
