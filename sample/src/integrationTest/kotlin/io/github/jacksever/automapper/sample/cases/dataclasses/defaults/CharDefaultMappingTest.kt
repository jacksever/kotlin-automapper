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
import kotlin.test.assertNull

/**
 * Verifies compilation, character values, overrides, and source precedence for generated defaults.
 */
class CharDefaultMappingTest {

    @Test
    fun `test inline line feed default preserves its character`() {
        // Given
        val source = CharDefaultSource(id = 7)

        // When
        val target = source.asCharDefaultTarget()

        // Then
        assertEquals(expected = 7, actual = target.id)
        assertEquals(expected = '\n', actual = target.lineFeed)
    }

    @Test
    fun `test ordinary quoted alias and Unicode character defaults preserve values`() {
        // Given
        val source = CharDefaultSource(id = 7)

        // When
        val inline = source.asCharDefaultTarget()
        val optional = source.asRuntimeCharDefaultTarget()

        // Then
        assertEquals(expected = 'A', actual = inline.plain)
        assertEquals(expected = 'A', actual = optional.plain)
        assertEquals(expected = 'Q', actual = inline.quoted)
        assertEquals(expected = 'Q', actual = optional.quoted)
        assertEquals(expected = ' ', actual = inline.space)
        assertEquals(expected = ' ', actual = optional.space)
        assertEquals(expected = 'Z', actual = inline.alias)
        assertEquals(expected = 'Z', actual = optional.alias)
        assertEquals(expected = '\u0416', actual = inline.unicode)
        assertEquals(expected = '\u0416', actual = optional.unicode)
        assertEquals(expected = '\t', actual = inline.nullable)
        assertEquals(expected = '\t', actual = optional.nullable)
    }

    @Test
    fun `test raw and quoted apostrophe defaults preserve the apostrophe`() {
        // Given
        val source = CharDefaultSource(id = 7)

        // When
        val inline = source.asCharDefaultTarget()
        val optional = source.asRuntimeCharDefaultTarget()

        // Then
        assertEquals(expected = '\'', actual = inline.quote)
        assertEquals(expected = '\'', actual = optional.quote)
        assertEquals(expected = '\'', actual = inline.quotedQuote)
        assertEquals(expected = '\'', actual = optional.quotedQuote)
    }

    @Test
    fun `test backslash double quote and dollar defaults preserve values`() {
        // Given
        val source = CharDefaultSource(id = 7)

        // When
        val inline = source.asCharDefaultTarget()
        val optional = source.asRuntimeCharDefaultTarget()

        // Then
        assertEquals(expected = '\\', actual = inline.slash)
        assertEquals(expected = '\\', actual = optional.slash)
        assertEquals(expected = '\u0022', actual = inline.doubleQuote)
        assertEquals(expected = '\u0022', actual = optional.doubleQuote)
        assertEquals(expected = '$', actual = inline.dollar)
        assertEquals(expected = '$', actual = optional.dollar)
    }

    @Test
    fun `test standard control character defaults preserve values`() {
        // Given
        val source = CharDefaultSource(id = 7)

        // When
        val inline = source.asCharDefaultTarget()
        val optional = source.asRuntimeCharDefaultTarget()

        // Then
        assertEquals(expected = '\t', actual = inline.tab)
        assertEquals(expected = '\t', actual = optional.tab)
        assertEquals(expected = '\n', actual = inline.lineFeed)
        assertEquals(expected = '\n', actual = optional.lineFeed)
        assertEquals(expected = '\r', actual = inline.carriageReturn)
        assertEquals(expected = '\r', actual = optional.carriageReturn)
        assertEquals(expected = '\b', actual = inline.backspace)
        assertEquals(expected = '\b', actual = optional.backspace)
        assertEquals(expected = '\u000c', actual = inline.formFeed)
        assertEquals(expected = '\u000c', actual = optional.formFeed)
    }

    @Test
    fun `test nonprinting Unicode and surrogate defaults preserve code units`() {
        // Given
        val source = CharDefaultSource(id = 7)

        // When
        val inline = source.asCharDefaultTarget()
        val optional = source.asRuntimeCharDefaultTarget()

        // Then
        assertEquals(expected = '\u0000', actual = inline.nul)
        assertEquals(expected = '\u0000', actual = optional.nul)
        assertEquals(expected = '\u007f', actual = inline.delete)
        assertEquals(expected = '\u007f', actual = optional.delete)
        assertEquals(expected = '\u0085', actual = inline.c1Control)
        assertEquals(expected = '\u0085', actual = optional.c1Control)
        assertEquals(expected = '\u2028', actual = inline.separator)
        assertEquals(expected = '\u2028', actual = optional.separator)
        assertEquals(expected = '\u2029', actual = inline.paragraphSeparator)
        assertEquals(expected = '\u2029', actual = optional.paragraphSeparator)
        assertEquals(expected = '\ud800', actual = inline.highSurrogate)
        assertEquals(expected = '\ud800', actual = optional.highSurrogate)
        assertEquals(expected = '\udfff', actual = inline.lowSurrogate)
        assertEquals(expected = '\udfff', actual = optional.lowSurrogate)
    }

    @Test
    fun `test optional character parameters can override escaped defaults`() {
        // Given
        val source = CharDefaultSource(id = 7)

        // When
        val target = source.asRuntimeCharDefaultTarget(lineFeed = 'X', quote = 'Y', nullable = null)

        // Then
        assertEquals(expected = 7, actual = target.id)
        assertEquals(expected = 'X', actual = target.lineFeed)
        assertEquals(expected = 'Y', actual = target.quote)
        assertEquals(expected = '\\', actual = target.slash)
        assertNull(actual = target.nullable)
    }

    @Test
    fun `test null character source uses the inline apostrophe fallback`() {
        // Given
        val source = NullableCharDefaultSource(marker = null)

        // When
        val target = source.asInlineCharFallbackTarget()

        // Then
        assertEquals(expected = '\'', actual = target.marker)
    }

    @Test
    fun `test present character source wins over the inline fallback`() {
        // Given
        val source = NullableCharDefaultSource(marker = 'P')

        // When
        val target = source.asInlineCharFallbackTarget()

        // Then
        assertEquals(expected = 'P', actual = target.marker)
    }

    @Test
    fun `test null character source uses the optional backslash fallback`() {
        // Given
        val source = NullableCharDefaultSource(marker = null)

        // When
        val target = source.asOptionalCharFallbackTarget()

        // Then
        assertEquals(expected = '\\', actual = target.marker)
    }

    @Test
    fun `test optional character fallback can be supplied by the caller`() {
        // Given
        val source = NullableCharDefaultSource(marker = null)

        // When
        val target = source.asOptionalCharFallbackTarget(marker = '\t')

        // Then
        assertEquals(expected = '\t', actual = target.marker)
    }

    @Test
    fun `test present character source wins over an explicit optional fallback`() {
        // Given
        val source = NullableCharDefaultSource(marker = 'P')

        // When
        val target = source.asOptionalCharFallbackTarget(marker = '\t')

        // Then
        assertEquals(expected = 'P', actual = target.marker)
    }

    @Test
    fun `test required character fallback ignores its unused value text`() {
        // Given
        val source = NullableCharDefaultSource(marker = null)

        // When
        val target = source.asRequiredCharFallbackTarget(marker = 'R')

        // Then
        assertEquals(expected = 'R', actual = target.marker)
    }

    @Test
    fun `test present character source wins over a required fallback`() {
        // Given
        val source = NullableCharDefaultSource(marker = 'P')

        // When
        val target = source.asRequiredCharFallbackTarget(marker = 'R')

        // Then
        assertEquals(expected = 'P', actual = target.marker)
    }
}
