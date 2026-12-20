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

package io.github.jacksever.automapper.sample.cases.generics

/**
 * Used for testing generic type resolution
 */
data class GenericNullableSource<T>(val payload: T?)

/**
 * Used for testing generic type resolution
 */
data class GenericRequiredTarget<T>(val payload: T)

/**
 * Used for testing generic type resolution
 */
data class GenericRuntimeSource<T>(val id: Int)

/**
 * Used for testing generic type resolution
 */
data class GenericRuntimeTarget<T>(val id: Int, val payload: T)

/**
 * Used for testing generic converter inference and constraints
 */
data class InlineGenericSource<T>(val payload: T)

/**
 * Used for testing closed generic inline defaults
 */
data class InlineGenericTarget<T>(val payload: T, val label: T)

/**
 * Used for preserving existing non-generic overloads with runtime defaults
 */
data class OverloadedDefaultSource(val payload: String?)

/**
 * Used for preserving existing non-generic overloads with runtime defaults
 */
data class OverloadedDefaultTarget(val payload: String)
