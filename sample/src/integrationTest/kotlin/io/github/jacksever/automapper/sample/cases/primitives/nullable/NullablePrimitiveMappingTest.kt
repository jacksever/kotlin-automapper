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

package io.github.jacksever.automapper.sample.cases.primitives.nullable

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Verifies primitive conversion with nullable sources and fallback policies
 */
class NullablePrimitiveMappingTest {

    @Test
    fun `test conversion without fallback preserves non-null value`() {
        // Given
        val source = NullablePrimitiveSource(id = 7)

        // When
        val target = source.asPrimitiveWithoutDefaultTarget()

        // Then
        assertEquals(expected = PrimitiveWithoutDefaultTarget(id = 7L), actual = target)
    }

    @Test
    fun `test conversion without fallback throws for null`() {
        // Given
        val source = NullablePrimitiveSource(id = null)

        // When
        val result = runCatching {
            source.asPrimitiveWithoutDefaultTarget()
        }

        // Then
        assertIs<NullPointerException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test inline fallback preserves non-null value`() {
        // Given
        val source = NullablePrimitiveSource(id = 7)

        // When
        val target = source.asPrimitiveInlineDefaultTarget()

        // Then
        assertEquals(expected = PrimitiveInlineDefaultTarget(id = 7L), actual = target)
    }

    @Test
    fun `test inline fallback replaces null`() {
        // Given
        val source = NullablePrimitiveSource(id = null)

        // When
        val target = source.asPrimitiveInlineDefaultTarget()

        // Then
        assertEquals(expected = PrimitiveInlineDefaultTarget(id = 0L), actual = target)
    }

    @Test
    fun `test required runtime fallback preserves non-null value`() {
        // Given
        val source = NullablePrimitiveSource(id = 7)

        // When
        val target = source.asPrimitiveRequiredDefaultTarget(id = 123L)

        // Then
        assertEquals(expected = PrimitiveRequiredDefaultTarget(id = 7L), actual = target)
    }

    @Test
    fun `test required runtime fallback replaces null`() {
        // Given
        val source = NullablePrimitiveSource(id = null)

        // When
        val target = source.asPrimitiveRequiredDefaultTarget(id = 123L)

        // Then
        assertEquals(expected = PrimitiveRequiredDefaultTarget(id = 123L), actual = target)
    }

    @Test
    fun `test optional runtime fallback preserves non-null value`() {
        // Given
        val source = NullablePrimitiveSource(id = 7)

        // When
        val target = source.asPrimitiveOptionalDefaultTarget()

        // Then
        assertEquals(expected = PrimitiveOptionalDefaultTarget(id = 7L), actual = target)
    }

    @Test
    fun `test optional runtime fallback replaces null with default`() {
        // Given
        val source = NullablePrimitiveSource(id = null)

        // When
        val target = source.asPrimitiveOptionalDefaultTarget()

        // Then
        assertEquals(expected = PrimitiveOptionalDefaultTarget(id = 0L), actual = target)
    }

    @Test
    fun `test explicit optional runtime fallback preserves non-null value`() {
        // Given
        val source = NullablePrimitiveSource(id = 7)

        // When
        val target = source.asPrimitiveOptionalDefaultTarget(id = 123L)

        // Then
        assertEquals(expected = PrimitiveOptionalDefaultTarget(id = 7L), actual = target)
    }

    @Test
    fun `test explicit optional runtime fallback replaces null`() {
        // Given
        val source = NullablePrimitiveSource(id = null)

        // When
        val target = source.asPrimitiveOptionalDefaultTarget(id = 123L)

        // Then
        assertEquals(expected = PrimitiveOptionalDefaultTarget(id = 123L), actual = target)
    }
}
