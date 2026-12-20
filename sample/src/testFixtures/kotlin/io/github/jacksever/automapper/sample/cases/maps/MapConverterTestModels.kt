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

package io.github.jacksever.automapper.sample.cases.maps

/**
 * Used for map key converters
 */
data class MapKey(val code: String)

/**
 * Used for map value converters
 */
data class MapPayload(val number: Int)

/**
 * Used for custom forward and reverse entry conversion
 */
data class ConvertedEntryMapSource(val items: Map<MapKey, MapPayload>)

/**
 * Used for custom forward and reverse entry conversion
 */
data class ConvertedEntryMapTarget(val items: Map<String, Long>)

/**
 * Used for entry converters on an otherwise identical map type
 */
data class NormalizedMapSource(val items: Map<String, String>)

/**
 * Used for entry converters on an otherwise identical map type
 */
data class NormalizedMapTarget(val items: Map<String, String>)

/**
 * Used for whole-map converter priority
 */
data class WholeConvertedMapSource(val items: Map<Int, Int>)

/**
 * Used for whole-map converter priority
 */
data class WholeConvertedMapTarget(val items: Map<Long, Long>)

/**
 * Used for converters that accept nullable map values
 */
data class NullableConvertedValueMapSource(val items: Map<String, Int?>)

/**
 * Used for converters that accept nullable map values
 */
data class NullableConvertedValueMapTarget(val items: Map<String, String>)

/**
 * Used for nullable converter results in map values
 */
data class NullableResultMapSource(val items: Map<String, MapPayload>)

/**
 * Used for nullable converter results in map values
 */
data class NullableResultMapTarget(val items: Map<String, String?>)

/**
 * Used for nullable converter results in map keys
 */
data class NullableResultKeyMapSource(val items: Map<Int, Int>)

/**
 * Used for nullable converter results in map keys
 */
data class NullableResultKeyMapTarget(val items: Map<String?, Int>)

/**
 * Used for whole-map conversion of a null source before a runtime fallback
 */
data class NullableWholeMapSource(val items: Map<Int, Int>?)

/**
 * Used for whole-map conversion of a null source before a runtime fallback
 */
data class NullableWholeMapTarget(val items: Map<Long, Long>)

/**
 * Used for propagation of converter failures from map values
 */
data class ThrowingMapSource(val items: Map<String, MapPayload>)

/**
 * Used for propagation of converter failures from map values
 */
data class ThrowingMapTarget(val items: Map<String, String>)

/**
 * Dependency shared by contextual key and value converters
 */
data class MapSettings(val prefix: String)

/**
 * Generic payload used by reusable map converters
 */
data class MapBox<T>(val payload: T)

/**
 * Used for generic contextual map key and value conversion
 */
data class ContextMapSource<T>(val items: Map<MapKey, MapBox<T>>)

/**
 * Used for generic contextual map key and value conversion
 */
data class ContextMapTarget(val items: Map<String, String>)

/**
 * Opt-in marker used by a map value converter
 */
@RequiresOptIn
annotation class ExperimentalMapApi

/**
 * Used for opt-in propagation from map value converters
 */
data class ExperimentalMapSource(val items: Map<String, MapPayload>)

/**
 * Used for opt-in propagation from map value converters
 */
data class ExperimentalMapTarget(val items: Map<String, String>)
