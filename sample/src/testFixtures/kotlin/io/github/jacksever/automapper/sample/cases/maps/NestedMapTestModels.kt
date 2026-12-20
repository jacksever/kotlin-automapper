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
 * Used for nested list map mapping
 */
data class NestedListMapSource(val items: Map<Int, List<Int?>>)

/**
 * Used for nested list map mapping
 */
data class NestedListMapTarget(val items: Map<Long, MutableList<Long?>>)

/**
 * Used for nested map mapping
 */
data class NestedMapSource(val items: Map<Int, Map<Int?, Int?>>?)

/**
 * Used for nested map mapping
 */
data class NestedMapTarget(val items: Map<Long, MutableMap<Long?, Long?>>?)

/**
 * Used for list of maps mapping
 */
data class ListOfMapsSource(val items: List<Map<Int, Int>?>)

/**
 * Used for list of maps mapping
 */
data class ListOfMapsTarget(val items: List<MutableMap<Long, Long>?>)

/**
 * Used for nullable inner map mapping
 */
data class NullableInnerMapSource(val items: Map<Int, Map<Int, Int>?>)

/**
 * Used for nullable inner map mapping
 */
data class NullableInnerMapTarget(val items: Map<Long, Map<Long, Long>?>)

/**
 * Used for object value map mapping
 */
data class ObjectValueMapSource(val items: Map<Int, MapItemSource>)

/**
 * Used for object value map mapping
 */
data class ObjectValueMapTarget(val items: Map<Int, MapItemTarget>)

/**
 * Used for object key map mapping
 */
data class ObjectKeyMapSource(val items: Map<MapItemSource, Int>)

/**
 * Used for object key map mapping
 */
data class ObjectKeyMapTarget(val items: Map<MapItemTarget, Int>)

/**
 * Used for nested map entry object conversion
 */
data class MapItemSource(val id: Int)

/**
 * Used for nested map entry object conversion
 */
data class MapItemTarget(val id: Long)
