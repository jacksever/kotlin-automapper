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

package io.github.jacksever.automapper.processor.formatter

import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.ksp.toClassName
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.extension.isEnum
import io.github.jacksever.automapper.processor.extension.isSealed

/**
 * Formats default value strings into typed [CodeBlock]s.
 *
 * This object inspects the target type and formats the provided string value accordingly
 * e.g. adding quotes for strings, or resolving enum/sealed class members.
 */
internal object DefaultValueFormatter {

    /**
     * Formats an inline value or an optional runtime parameter default for its target type.
     *
     * @param targetType resolved target property type
     * @param defaultValue annotation supplying the value and property name for diagnostics
     * @throws MappingException if a Char value does not contain one UTF-16 code unit
     */
    fun format(targetType: KSType, defaultValue: DefaultValue): CodeBlock =
        when {
            targetType.isKotlinString() -> {
                CodeBlock.of("%S", defaultValue.value.removeSurrounding(delimiter = "\""))
            }

            targetType.isKotlinChar() -> formatChar(defaultValue = defaultValue)

            targetType.isEnum() || targetType.isSealed() -> {
                val entry = defaultValue.value.substringAfterLast(delimiter = '.')
                val className = (targetType.declaration as KSClassDeclaration).toClassName()

                CodeBlock.of("%T.%N", className, entry)
            }

            else -> CodeBlock.of("%L", defaultValue.value)
        }

    /**
     * Accepts one raw character or one character enclosed in a single pair of quotes.
     *
     * Annotation strings are already decoded by Kotlin; textual escape sequences are not parsed.
     */
    private fun formatChar(defaultValue: DefaultValue): CodeBlock {
        val value = defaultValue.value.removeSurrounding(delimiter = "'")
        val character = value.singleOrNull()
            ?: throw MappingException(
                message = "Invalid Char default value for property '${defaultValue.property}': " +
                        "expected one UTF-16 code unit, optionally enclosed in single quotes; got ${value.length}",
                hint = "Use one Char such as 'A'. Use String for longer text, including emoji that need two UTF-16 units.",
            )

        return CodeBlock.of("'%L'", character.toLiteralBody())
    }

    /**
     * Escapes one UTF-16 code unit without the surrounding single quotes.
     *
     * Controls use named or hexadecimal escapes. Surrogates and Unicode line separators use
     * hexadecimal escapes so the generated source remains valid UTF-8.
     */
    private fun Char.toLiteralBody(): String = when (this) {
        '\'' -> "\\'"
        '\\' -> "\\\\"
        '\b' -> "\\b"
        '\t' -> "\\t"
        '\n' -> "\\n"
        '\r' -> "\\r"
        else -> when {
            isISOControl() || isSurrogate() || this == '\u2028' || this == '\u2029' ->
                "\\u${code.toString(radix = 16).padStart(length = 4, padChar = '0')}"

            else -> toString()
        }
    }

    /**
     * Checks if the [KSType] represents the built-in `kotlin.String` type.
     */
    private fun KSType.isKotlinString(): Boolean =
        declaration.qualifiedName?.asString() == "kotlin.String"

    /**
     * Checks if the [KSType] represents the primitive `kotlin.Char` type.
     */
    private fun KSType.isKotlinChar(): Boolean =
        declaration.qualifiedName?.asString() == "kotlin.Char"
}
