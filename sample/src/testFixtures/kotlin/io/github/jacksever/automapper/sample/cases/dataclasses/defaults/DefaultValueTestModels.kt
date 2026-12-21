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
 * Used for testing inline default value mapping
 */
data class InlineDefaultValueSource(val id: Int, val description: String?)

/**
 * Used for testing inline default value mapping
 */
data class InlineDefaultValueTarget(val id: Int, val description: String)

/**
 * Used for testing runtime required default values
 */
data class RuntimeRequiredDefaultValueSource(val id: Int)

/**
 * Used for testing runtime required default values
 */
data class RuntimeRequiredDefaultValueTarget(val id: Int, val description: String)

/**
 * Used for testing runtime optional default values
 */
data class RuntimeOptionalDefaultValueSource(val id: Int, val description: String?)

/**
 * Used for testing runtime optional default values
 */
data class RuntimeOptionalDefaultValueTarget(val id: Int, val description: String)

/**
 * A source whose name is also the name of the generated fallback parameter
 */
data class RuntimeFallbackSource(
    val name: String?,
    val nick: String?,
)

/**
 * Reads the source name both directly and when constructing a missing nested value
 */
data class RequiredRuntimeFallbackTarget(
    val name: String,
    val first: String?,
    val nested: RuntimeFallbackNestedTarget,
)

/**
 * A nested target constructed from the same source properties
 */
data class RuntimeFallbackNestedTarget(val name: RuntimeFallbackName?)

/**
 * A converted source name in the nested target
 */
data class RuntimeFallbackName(val value: String)

/**
 * A target whose runtime fallback can be supplied or omitted
 */
data class OptionalRuntimeFallbackTarget(
    val name: String,
    val first: String?,
)
