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
 * Used for preserving open map key and value arguments
 */
data class OpenMapSource<K, V>(val items: Map<K, V>)

/**
 * Used for preserving open map key and value arguments
 */
data class OpenMapTarget<K, V>(val items: Map<K, V>)

/**
 * Used for generic map value converters
 */
data class GenericValueMapSource<T>(val items: Map<Int, MapBox<T>>)

/**
 * Used for generic map value converters
 */
data class GenericValueMapTarget(val items: Map<Long, String>)

/**
 * Alias used for normalized map key and value arguments
 */
typealias IntMapAlias = Map<Int, Int>

/**
 * Alias used for normalized map key and value arguments
 */
typealias LongMapAlias = Map<Long, Long>

/**
 * Used for map type alias expansion
 */
data class AliasedMapSource(val items: IntMapAlias)

/**
 * Used for map type alias expansion
 */
data class AliasedMapTarget(val items: LongMapAlias)

/**
 * Used for readable star-projected map keys
 */
data class StarKeyMapSource(val items: Map<*, Int>)

/**
 * Used for readable star-projected map keys
 */
data class StarKeyMapTarget(val items: Map<Any?, Long>)

/**
 * Used for readable star-projected map values
 */
data class StarValueMapSource(val items: Map<Int, *>)

/**
 * Used for readable star-projected map values
 */
data class StarValueMapTarget(val items: Map<Long, Any?>)

/**
 * Used for projected target map arguments
 */
data class ProjectionMapSource(val items: Map<Int, Int>)

/**
 * Used for projected target map arguments
 */
data class ProjectedMapTarget(val items: Map<out Number, Long>)

/**
 * Used for projected mutable target map arguments
 */
data class MutableProjectedMapTarget(val items: MutableMap<in Long, out Number>)

/**
 * Used for star-projected target map keys
 */
data class StarTargetMapTarget(val items: Map<*, Long>)

/**
 * Used for star-projected mutable target map keys
 */
data class MutableStarTargetMapTarget(val items: MutableMap<*, Long>)

/**
 * Generic owner of an inherited map property
 */
open class InheritedMapBase<T>(val items: Map<String, T>)

/**
 * Used for resolving inherited map value arguments
 */
data class InheritedMapSource(val seed: Int) : InheritedMapBase<Int>(items = mapOf("id" to seed))

/**
 * Used for resolving inherited map value arguments
 */
data class InheritedMapTarget(val items: Map<String, Long>)
