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

package io.github.jacksever.automapper.sample.cases.contextparameters

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Verifies explicit mapper contexts and their use by converters across mapping kinds
 */
class ContextParameterMappingTest {

    @Test
    fun `test context is supplied to forward and reverse converters`() {
        // Given
        val settings = FormatSettings(prefix = "item:")
        val source = ContextSource(value = 7)

        // When
        val target = with(receiver = settings) { source.asContextTarget() }
        val reversedSource = with(receiver = settings) { target.asContextSource() }

        // Then
        assertEquals(expected = ContextTarget(value = "item:7"), actual = target)
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test different calls use their own context instance`() {
        // Given
        val first = FormatSettings(prefix = "first:")
        val second = FormatSettings(prefix = "second:")
        val source = ContextSource(value = 7)

        // When
        val firstTarget = with(receiver = first) { source.asContextTarget() }
        val secondTarget = with(receiver = second) { source.asContextTarget() }

        // Then
        assertEquals(expected = "first:7", actual = firstTarget.value)
        assertEquals(expected = "second:7", actual = secondTarget.value)
    }

    @Test
    fun `test context reaches nullable collection elements`() {
        // Given
        val settings = FormatSettings(prefix = "item:")
        val source = ContextCollectionSource(values = listOf(1, null, 1, 2))

        // When
        val target = with(receiver = settings) { source.asContextCollectionTarget() }
        val reversedSource = with(receiver = settings) { target.asContextCollectionSource() }

        // Then
        assertEquals(expected = ContextCollectionTarget(values = setOf("item:1", null, "item:2")), actual = target)
        assertEquals(expected = ContextCollectionSource(values = listOf(1, null, 2)), actual = reversedSource)
    }

    @Test
    fun `test contextual collection mapping preserves null container`() {
        // Given
        val settings = FormatSettings(prefix = "item:")
        val source = ContextCollectionSource(values = null)

        // When
        val target = with(receiver = settings) { source.asContextCollectionTarget() }

        // Then
        assertNull(actual = target.values)
    }

    @Test
    fun `test context reaches recursively constructed objects`() {
        // Given
        val settings = FormatSettings(prefix = "nested:")
        val source = ContextNestedSource(value = 7)

        // When
        val target = with(receiver = settings) { source.asContextNestedTarget() }

        // Then
        assertEquals(expected = ContextNestedTarget(nested = ContextTarget(value = "nested:7")), actual = target)
    }

    @Test
    fun `test context is retained for sealed branches in both directions`() {
        // Given
        val settings = FormatSettings(prefix = "sealed:")
        val source = ContextSealedSource.Value(value = 7)
        val empty = ContextSealedSource.Empty

        // When
        val target = with(receiver = settings) { source.asContextSealedTarget() }
        val reversedSource = with(receiver = settings) { target.asContextSealedSource() }
        val emptyTarget = with(receiver = settings) { empty.asContextSealedTarget() }

        // Then
        assertEquals(expected = ContextSealedTarget.Value(value = "sealed:7"), actual = target)
        assertEquals(expected = source, actual = reversedSource)
        assertEquals(expected = ContextSealedTarget.Empty, actual = emptyTarget)
    }

    @Test
    fun `test context is retained for enum mapping`() {
        // Given
        val settings = FormatSettings(prefix = "unused:")
        val source = ContextEnumSource.SECOND

        // When
        val target = with(receiver = settings) { source.asContextEnumTarget() }
        val reversedSource = with(receiver = settings) { target.asContextEnumSource() }

        // Then
        assertEquals(expected = ContextEnumTarget.SECOND, actual = target)
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test context name does not shadow a source property`() {
        // Given
        val settings = FormatSettings(prefix = "unused:")
        val source = ContextShadowSource(settings = 7)

        // When
        val target = with(receiver = settings) { source.asContextShadowTarget() }

        // Then
        assertEquals(expected = ContextShadowTarget(settings = 7), actual = target)
    }

    @Test
    fun `test context survives a collection lambda with the same name`() {
        // Given
        val settings = FormatSettings(prefix = "value:")
        val source = ContextValueSource(value = listOf(1, 2))

        // When
        val target = with(receiver = settings) { source.asContextValueTarget() }

        // Then
        assertEquals(expected = ContextValueTarget(value = listOf("value:1", "value:2")), actual = target)
    }

    @Test
    fun `test anonymous context is preserved`() {
        // Given
        val settings = FormatSettings(prefix = "anonymous:")
        val source = AnonymousContextSource(value = 7)

        // When
        val target = with(receiver = settings) { source.asAnonymousContextTarget() }

        // Then
        assertEquals(expected = AnonymousContextTarget(value = "anonymous:7"), actual = target)
    }

    @Test
    fun `test context coexists with a runtime fallback`() {
        // Given
        val settings = FormatSettings(prefix = "default:")
        val source = ContextDefaultSource(value = 7, name = null)

        // When
        val target = with(receiver = settings) { source.asContextDefaultTarget(name = "fallback") }

        // Then
        assertEquals(expected = ContextDefaultTarget(value = "default:7", name = "fallback"), actual = target)
    }

    @Test
    fun `test type variable used only by context is retained`() {
        // Given
        val settings = GenericSettings<String>(marker = "unused")
        val source = ContextOnlyGenericSource(value = 7)

        // When
        val target = with(receiver = settings) { source.asContextOnlyGenericTarget<String>() }

        // Then
        assertEquals(expected = ContextOnlyGenericTarget(value = "7"), actual = target)
    }

    @Test
    fun `test generic converter context retains type arguments`() {
        // Given
        val settings = GenericSettings<Int>(marker = "generic")
        val source = GenericContextSource(value = 7)

        // When
        val target = with(receiver = settings) { source.asGenericContextTarget() }

        // Then
        assertEquals(expected = GenericContextTarget(value = "generic:7"), actual = target)
    }

    @Test
    fun `test context distinguishes overloads and converter candidates`() {
        // Given
        val left = LeftSettings(prefix = "left:")
        val right = RightSettings(prefix = "right:")
        val source = OverloadedContextSource(value = 7)

        // When
        val leftTarget = with(receiver = left) { source.asOverloadedContextTarget() }
        val rightTarget = with(receiver = right) { source.asOverloadedContextTarget() }

        // Then
        assertEquals(expected = OverloadedContextTarget(value = "left:7"), actual = leftTarget)
        assertEquals(expected = OverloadedContextTarget(value = "right:7"), actual = rightTarget)
    }
}
