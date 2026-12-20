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

package io.github.jacksever.automapper.sample.cases.collections.nullable

/**
 * Used for nullable list-to-set mapping tests
 */
data class NullableCollectionSource(val items: List<Int>?)

/**
 * Used for nullable list-to-set mapping tests
 */
data class NullableCollectionTarget(val items: Set<Long>?)

/**
 * Used for nullable collection mappings without a fallback
 */
data class RequiredCollectionTarget(val items: Set<Long>)

/**
 * Used for nullable collection mappings with an inline fallback
 */
data class CollectionInlineDefaultTarget(val items: Set<Long>)

/**
 * Used for nullable collection mappings with a required runtime fallback
 */
data class CollectionRuntimeDefaultTarget(val items: Set<Long>)

/**
 * Used for nullable collection mappings with an optional runtime fallback
 */
data class CollectionOptionalDefaultTarget(val items: Set<Long>)

/**
 * Used for nested nullable list-to-set mapping tests
 */
data class NullableNestedCollectionSource(val items: List<List<Int>?>?)

/**
 * Used for nested nullable list-to-set mapping tests
 */
data class NullableNestedCollectionTarget(val items: Set<Set<Long>?>?)

/**
 * Used for nullable container conversions without element conversion
 */
data class NullableUnconvertedCollectionSource(val items: List<Int>?)

/**
 * Used for nullable container conversions without element conversion
 */
data class NullableUnconvertedCollectionTarget(val items: Set<Int>?)

/**
 * Used for testing nullable List element conversions
 */
data class NullableListConversionSource(val items: List<Int>?)

/**
 * Used for testing nullable List element conversions
 */
data class NullableListConversionTarget(val items: List<Long>?)

/**
 * Used for testing nullable Set element conversions
 */
data class NullableSetConversionSource(val items: Set<Int>?)

/**
 * Used for testing nullable Set element conversions
 */
data class NullableSetConversionTarget(val items: Set<Long>?)

/**
 * Used for testing nullable MutableList element conversions
 */
data class NullableMutableListConversionSource(val items: MutableList<Int>?)

/**
 * Used for testing nullable MutableList element conversions
 */
data class NullableMutableListConversionTarget(val items: MutableList<Long>?)

/**
 * Used for testing nullable MutableSet element conversions
 */
data class NullableMutableSetConversionSource(val items: MutableSet<Int>?)

/**
 * Used for testing nullable MutableSet element conversions
 */
data class NullableMutableSetConversionTarget(val items: MutableSet<Long>?)
