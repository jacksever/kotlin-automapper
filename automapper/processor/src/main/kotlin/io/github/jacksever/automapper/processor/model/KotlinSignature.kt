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

package io.github.jacksever.automapper.processor.model

/**
 * Identifies an extension in its output package without retaining KSP symbols.
 * Type variables are normalized and return types do not distinguish overloads.
 *
 * @property name generated extension name
 * @property receiver source type including its type arguments
 * @property packageName package containing the generated extension
 * @property contextTypes sorted context types without parameter names
 * @property parameterTypes ordinary runtime parameter types in declaration order
 * @property typeParameterBounds normalized bounds for each type variable
 */
internal data class KotlinSignature(
    val name: String,
    val receiver: String,
    val packageName: String,
    val contextTypes: List<String>,
    val parameterTypes: List<String>,
    val typeParameterBounds: List<List<String>>,
) {
    /**
     * Keeps normalized type variables consistent across the receiver and parameters.
     * Package shortening applies only to the rendered diagnostic.
     */
    fun describe(): String = buildString {
        if (contextTypes.isNotEmpty()) {
            append("context(${contextTypes.joinToString()}) ")
        }

        val shortReceiver = receiver.removePrefix(prefix = "$packageName.")

        append("$shortReceiver.$name(${parameterTypes.joinToString()})")
    }.replace(regex = builtinPrefix, replacement = "")

    private companion object {

        /**
         * Removes common Kotlin package prefixes only when rendering diagnostics.
         */
        private val builtinPrefix = Regex(pattern = """(?<![\w.])kotlin\.(?:collections\.)?(?=[A-Z])""")
    }
}
