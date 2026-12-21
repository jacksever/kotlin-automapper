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

package io.github.jacksever.automapper.sample.cases.annotations

/**
 * Input for a mapping declared using import aliases
 */
data class ImportedAnnotationSource(val amount: Int)

/**
 * Target of a mapping declared using import aliases
 */
data class ImportedAnnotationTarget(val amount: Long)

/**
 * Input with values handled by an aliased converter and a built-in conversion
 */
data class TypeAliasAnnotationSource(
    val label: String,
    val amount: Int,
)

/**
 * Target of a mapping declared using type aliases
 */
data class TypeAliasAnnotationTarget(
    val label: Int,
    val amount: Long,
)
