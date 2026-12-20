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
data class GenericConverterValue<T>(val payload: T)

/**
 * Used for testing generic type resolution
 */
data class GenericConvertedSource(val payload: GenericConverterValue<Int>)

/**
 * Used for testing generic type resolution
 */
data class GenericConvertedTarget(val payload: GenericTarget<Int>)

/**
 * Used for testing generic type resolution
 */
data class GenericConvertedCollectionSource(val payload: List<GenericConverterValue<String>>)

/**
 * Used for testing generic type resolution
 */
data class GenericConvertedCollectionTarget(val payload: List<GenericTarget<String>>)

/**
 * Used for testing generic converters on collection supertypes
 */
data class SupertypeConverterSource(val payload: List<String>)

/**
 * Used for testing generic converters on collection supertypes
 */
data class SupertypeConverterTarget(val payload: String)

/**
 * Used for testing generic converter bounds
 */
data class BoundedConverterSource(val payload: Int)

/**
 * Used for testing generic converter bounds
 */
data class BoundedConverterTarget(val payload: String)

/**
 * Used for testing incompatible generic converter bounds
 */
data class RejectedBoundConverterSource(val payload: String)

/**
 * Used for testing incompatible generic converter bounds
 */
data class RejectedBoundConverterTarget(val payload: String)

/**
 * Used for testing inherited converter type arguments
 */
data class InheritedConverterSource(val payload: Int)

/**
 * Used for testing inherited converter type arguments
 */
data class InheritedConverterTarget(val payload: String)

/**
 * Used for testing generic converters with nullable input
 */
data class NullableGenericConverterSource(val payload: GenericConverterValue<Int>?)

/**
 * Used for testing generic converters with nullable input
 */
data class NullableGenericConverterTarget(val payload: GenericTarget<Int>?)

/**
 * Used for testing generic converter inference and constraints
 */
data class RankedGenericIntSource(val payload: Int)

/**
 * Used for testing generic converter inference and constraints
 */
data class RankedGenericLongSource(val payload: Long)

/**
 * Used for testing generic converter inference and constraints
 */
data class RankedGenericTarget(val payload: String)

/**
 * Used for testing generic converter inference and constraints
 */
data class RepeatedGenericSource(val payload: Pair<Int, String>)

/**
 * Used for testing generic converter inference and constraints
 */
data class RepeatedGenericTarget(val payload: String)

/**
 * Used for testing generic converter inference and constraints
 */
data class ReturnOnlyGenericSource(val payload: Int)

/**
 * Used for testing generic converter inference and constraints
 */
data class ReturnOnlyGenericTarget(val payload: List<String>)

/**
 * Used for testing generic converter inference and constraints
 */
data class NullableBoundedGenericSource(val payload: Int?)

/**
 * Used for testing generic converter inference and constraints
 */
data class NullableBoundedGenericTarget(val payload: String?)

/**
 * Used for inferring converter arguments through a mapper parameter upper bound
 */
data class UpperBoundConverterSource<T : Iterable<String>>(val payload: T)

/**
 * Used for inferring converter arguments through a mapper parameter upper bound
 */
data class UpperBoundConverterTarget(val payload: String)

/**
 * Used for preserving reified parameters on inline mapper declarations
 */
data class ReifiedGenericSource<T>(val payload: T)

/**
 * Used for preserving reified parameters on inline mapper declarations
 */
data class ReifiedGenericTarget(val payload: String)

/**
 * Used for passing parameterized types to reified converters
 */
data class ReifiedContainerSource<T>(val payload: T)
