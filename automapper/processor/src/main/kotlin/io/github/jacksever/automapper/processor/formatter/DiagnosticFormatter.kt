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

import com.google.devtools.ksp.symbol.KSDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import io.github.jacksever.automapper.processor.model.MapperDefinition

/**
 * Renders diagnostics in reading order. KSP supplies the severity and source location.
 */
internal object DiagnosticFormatter {

    /**
     * Keeps the owner chain while omitting the package for a single declaration.
     */
    fun localName(declaration: KSDeclaration): String =
        declaration.qualifiedName?.asString()
            ?.removePrefix(prefix = "${declaration.packageName.asString()}.")
            ?: declaration.simpleName.asString()

    /**
     * Shows the annotation syntax without assuming a particular target variant exists.
     */
    fun renameHint(kind: String): String =
        "Add a matching $kind or use @AutoMapper(propertyMappings = " +
                "[PropertyMapping(from = \"SourceName\", to = \"TargetName\")])."

    /**
     * Describes the actual direction, including automatically generated reverse mappings.
     */
    fun mapping(
        definition: MapperDefinition,
        message: String,
        path: String = "",
        details: String? = null,
        hint: String? = null,
    ): String = format(
        message = message,
        mapper = definition.function,
        source = definition.source.type,
        target = definition.target.type,
        path = path,
        details = details,
        hint = hint,
    )

    /**
     * Includes only information available at the point of failure.
     */
    fun format(
        message: String,
        mapper: KSFunctionDeclaration? = null,
        source: KSType? = null,
        target: KSType? = null,
        path: String = "",
        details: String? = null,
        hint: String? = null,
    ): String = buildString {
        append(message)

        if (!message.endsWith(char = '.')) append('.')

        if (mapper != null) {
            val owner = mapper.parentDeclaration?.simpleName?.asString()
            append("\nMapper: ")

            if (owner != null) append("$owner.")

            append(mapper.simpleName.asString())
        }

        if (source != null && target != null) {
            val qualify = source.declaration != target.declaration &&
                    source.declaration.simpleName == target.declaration.simpleName

            append("\nMapping: ${source.display(qualify = qualify)} -> ${target.display(qualify = qualify)}")

            if (path.isNotEmpty()) append("\nProperty: ${target.declaration.simpleName.asString()}$path")
        }

        if (details != null) append("\n$details")
        if (hint != null) append("\nHint: $hint")
    }

    /**
     * Qualifies homonymous declarations while preserving type arguments and nullability.
     */
    private fun KSType.display(qualify: Boolean): String {
        if (!qualify) return toString()

        val name = declaration.qualifiedName?.asString() ?: return toString()
        val suffix = toString().substringAfter(delimiter = '<', missingDelimiterValue = "")

        return when {
            suffix.isNotEmpty() -> "$name<$suffix"
            isMarkedNullable -> "$name?"

            else -> name
        }
    }
}
