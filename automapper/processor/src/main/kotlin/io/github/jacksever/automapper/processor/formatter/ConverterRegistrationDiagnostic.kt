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

import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import io.github.jacksever.automapper.processor.model.ConverterDefinition

/**
 * Explains how registrations with the same declared signature were resolved.
 */
internal object ConverterRegistrationDiagnostic {

    /**
     * Records where a converter was registered for the current mapper.
     *
     * @property converter registered method and its owner
     * @property scope annotation that supplied the registration
     */
    data class Registration(val converter: ConverterDefinition, val scope: String) {

        override fun toString(): String =
            "${converter.owner.simpleName.asString()}.${converter.function.simpleName.asString()} ($scope)"
    }

    /**
     * Separates repeated registrations of the same declaration from competing converters.
     * The diagnostic uses the original registration order without changing the selected call.
     */
    fun format(mapper: KSFunctionDeclaration, group: List<Registration>): String {
        val selected = group.first()
        val converter = selected.converter
        val seen = mutableSetOf(converter)

        val (ignored, repeated) = group.drop(n = 1).partition { registration ->
            seen.add(element = registration.converter)
        }

        val signature = "${converter.from} -> ${converter.to}"
        val message = if (ignored.isEmpty()) {
            "Repeated converter registration for $signature"
        } else {
            "Found multiple converters for $signature"
        }

        val details = buildString {
            append("Selected: $selected")

            if (ignored.isNotEmpty()) append("\nIgnored: ${ignored.joinToString()}")
            if (repeated.isNotEmpty()) append("\nRepeated: ${repeated.distinct().joinToString()}")
        }

        return DiagnosticFormatter.format(
            mapper = mapper,
            message = message,
            details = details,
            hint = registrationHint(group = group, hasRepeats = repeated.isNotEmpty()),
        )
    }

    /**
     * Explains scope priority and ordering independently, including ties in an overridden scope.
     */
    private fun registrationHint(group: List<Registration>, hasRepeats: Boolean): String {
        val selected = group.first()
        val byScope = group.distinct().groupBy { registration -> registration.scope }

        return buildList {
            if (byScope.size > 1) add("Method registrations take priority.")

            byScope.forEach { (scope, registrations) ->
                if (registrations.size > 1) {
                    if (scope == selected.scope) {
                        add("The first registration wins within $scope.")
                    }

                    add("Keep only one converter for this signature in $scope.")
                }
            }

            if (hasRepeats) add("Remove repeated registrations of the same converter.")
        }.joinToString(separator = " ")
    }
}
