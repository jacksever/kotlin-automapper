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

package io.github.jacksever.automapper.sample.cases.dataclasses.defaults

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Verifies inline and runtime fallbacks and the precedence of source values
 */
class DefaultValueMappingTest {

    @Test
    fun `test inline default value for nullable to non-nullable`() {
        // Given
        val source = InlineDefaultValueSource(id = 20, description = null)

        // When
        val target = source.asInlineDefaultValueTarget()

        // Then
        assertEquals(expected = source.id, actual = target.id)
        assertEquals(expected = "Default", actual = target.description)
    }

    @Test
    fun `test runtime required default value`() {
        // Given
        val source = RuntimeRequiredDefaultValueSource(id = 1)

        // When
        val target = source.asRuntimeRequiredDefaultValueTarget(description = "RuntimeValue")

        // Then
        assertEquals(expected = 1, actual = target.id)
        assertEquals(expected = "RuntimeValue", actual = target.description)
    }

    @Test
    fun `test runtime optional default value`() {
        // Given
        val source = RuntimeOptionalDefaultValueSource(id = 1, description = null)

        // When
        val target = source.asRuntimeOptionalDefaultValueTarget()

        // Then
        assertEquals(expected = 1, actual = target.id)
        assertEquals(expected = "OptionalDefault", actual = target.description)
    }

    @Test
    fun `test runtime optional fallback can be overridden`() {
        // Given
        val source = RuntimeOptionalDefaultValueSource(id = 1, description = null)

        // When
        val target =
            source.asRuntimeOptionalDefaultValueTarget(description = "RuntimeOptionalValue")

        // Then
        assertEquals(expected = 1, actual = target.id)
        assertEquals(expected = "RuntimeOptionalValue", actual = target.description)
    }

    @Test
    fun `test source value takes priority over optional default`() {
        // Given
        val source = RuntimeOptionalDefaultValueSource(id = 1, description = "SourceValue")

        // When
        val target = source.asRuntimeOptionalDefaultValueTarget()

        // Then
        assertEquals(expected = 1, actual = target.id)
        assertEquals(expected = "SourceValue", actual = target.description)
    }

    @Test
    fun `test source value takes priority over explicit optional fallback`() {
        // Given
        val source = RuntimeOptionalDefaultValueSource(id = 1, description = "SourceValue")

        // When
        val target = source.asRuntimeOptionalDefaultValueTarget(description = "ShouldBeIgnored")

        // Then
        assertEquals(expected = 1, actual = target.id)
        assertEquals(expected = "SourceValue", actual = target.description)
    }

    @Test
    fun `test source value takes priority over inline fallback`() {
        // Given
        val source = InlineDefaultValueSource(id = 20, description = "Source")

        // When
        val target = source.asInlineDefaultValueTarget()

        // Then
        assertEquals(
            expected = InlineDefaultValueTarget(id = 20, description = "Source"),
            actual = target
        )
    }

    @Test
    fun `test required fallback preserves source property reads`() {
        // Given
        val source = RuntimeFallbackSource(name = "SourceName", nick = null)

        // When
        val target = source.asRequiredRuntimeFallbackTarget(name = "FallbackName")

        // Then
        assertEquals(
            expected = RequiredRuntimeFallbackTarget(
                name = "FallbackName",
                first = "SourceName",
                nested = RuntimeFallbackNestedTarget(name = RuntimeFallbackName(value = "SourceName")),
            ),
            actual = target,
        )
    }

    @Test
    fun `test omitted optional fallback preserves null source property`() {
        // Given
        val source = RuntimeFallbackSource(name = null, nick = null)

        // When
        val target = source.asOptionalRuntimeFallbackTarget()

        // Then
        assertEquals(
            expected = OptionalRuntimeFallbackTarget(name = "DefaultName", first = null),
            actual = target,
        )
    }

    @Test
    fun `test explicit optional fallback preserves source property reads`() {
        // Given
        val source = RuntimeFallbackSource(name = "SourceName", nick = "Nickname")

        // When
        val target = source.asOptionalRuntimeFallbackTarget(name = "FallbackName")

        // Then
        assertEquals(
            expected = OptionalRuntimeFallbackTarget(name = "Nickname", first = "SourceName"),
            actual = target,
        )
    }
}
