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

/**
 * Names a character type without changing literal formatting.
 */
internal typealias DefaultChar = Char

/**
 * Supplies an identifier while character values come from configured defaults.
 */
internal data class CharDefaultSource(val id: Int)

/**
 * Receives correctly escaped inline character defaults.
 */
internal data class CharDefaultTarget(
    val id: Int,
    val nul: Char,
    val tab: Char,
    val alias: DefaultChar,
    val plain: Char,
    val quote: Char,
    val slash: Char,
    val space: Char,
    val dollar: Char,
    val delete: Char,
    val quoted: Char,
    val unicode: Char,
    val lineFeed: Char,
    val formFeed: Char,
    val nullable: Char?,
    val backspace: Char,
    val c1Control: Char,
    val separator: Char,
    val doubleQuote: Char,
    val quotedQuote: Char,
    val lowSurrogate: Char,
    val highSurrogate: Char,
    val carriageReturn: Char,
    val paragraphSeparator: Char,
)

/**
 * Receives optional character parameters with correctly escaped defaults.
 */
internal data class RuntimeCharDefaultTarget(
    val id: Int,
    val nul: Char,
    val tab: Char,
    val alias: DefaultChar,
    val plain: Char,
    val quote: Char,
    val slash: Char,
    val space: Char,
    val dollar: Char,
    val delete: Char,
    val quoted: Char,
    val unicode: Char,
    val lineFeed: Char,
    val formFeed: Char,
    val nullable: Char?,
    val backspace: Char,
    val c1Control: Char,
    val separator: Char,
    val doubleQuote: Char,
    val quotedQuote: Char,
    val lowSurrogate: Char,
    val highSurrogate: Char,
    val carriageReturn: Char,
    val paragraphSeparator: Char,
)

/**
 * Supplies a present or missing character for source-value precedence checks.
 */
internal data class NullableCharDefaultSource(val marker: Char?)

/**
 * Receives an inline character fallback when the source is null.
 */
internal data class InlineCharFallbackTarget(val marker: Char)

/**
 * Receives a caller-overridable character fallback when the source is null.
 */
internal data class OptionalCharFallbackTarget(val marker: Char)

/**
 * Receives a required character parameter without formatting its unused value string.
 */
internal data class RequiredCharFallbackTarget(val marker: Char)
