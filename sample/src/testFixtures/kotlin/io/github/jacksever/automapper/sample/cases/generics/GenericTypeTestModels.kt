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
data class GenericSource<T>(val payload: T)

/**
 * Used for testing generic type resolution
 */
data class GenericTarget<T>(val payload: T)

/**
 * Used for testing generic type resolution
 */
data class GenericCollectionSource<T>(val payload: List<T>)

/**
 * Used for testing generic type resolution
 */
data class GenericCollectionTarget<T>(val payload: MutableList<T>)

/**
 * Used for testing generic type resolution
 */
open class GenericBase<T>(val inherited: T)

/**
 * Used for testing generic type resolution
 */
data class GenericInheritedSource(val id: Int) : GenericBase<String>(inherited = "inherited")

/**
 * Used for testing generic type resolution
 */
data class GenericInheritedTarget(val id: Int, val inherited: String)

/**
 * Used for testing generic type resolution
 */
data class BoundedGenericSource<T : Number>(val payload: T)

/**
 * Used for testing generic type resolution
 */
data class BoundedGenericTarget<T : Number>(val payload: T)

/**
 * Used for testing generic type resolution
 */
data class ModuleGenericSource<T>(val payload: T)

/**
 * Used for testing generic type resolution
 */
data class ModuleGenericTarget<T>(val payload: T)

/**
 * Used for testing generic type resolution
 */
data class AliasGenericSource<T>(val payload: T)

/**
 * Used for testing generic type resolution
 */
data class AliasGenericTarget<T>(val payload: T)

/**
 * Used for testing generic type resolution
 */
typealias StringAliasSource = AliasGenericSource<String>

/**
 * Used for testing generic type resolution
 */
typealias StringAliasTarget = AliasGenericTarget<String>

/**
 * Used for testing unused generic module parameters
 */
data class IndependentGenericSource<T>(val payload: T)

/**
 * Used for testing unused generic module parameters
 */
data class IndependentGenericTarget<T>(val payload: T)

/**
 * Used for verifying opt-in propagation from instantiated generic converters
 */
@RequiresOptIn
annotation class ExperimentalGenericMappingApi
