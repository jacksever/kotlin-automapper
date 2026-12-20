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

package io.github.jacksever.automapper.sample.cases.collections.basic

/**
 * Used for collection mapping tests
 */
data class ItemSource(val id: Int, val name: String)

/**
 * Used for collection mapping tests
 */
data class ItemTarget(val id: Int, val name: String)

/**
 * Used for collection mapping tests
 */
data class CollectionSource(val id: Long, val items: List<ItemSource>)

/**
 * Used for collection mapping tests
 */
data class CollectionTarget(val id: Long, val items: Set<ItemTarget>)

/**
 * Used for testing direct assignment of compatible maps
 */
data class MapSource(val items: Map<String, Int>)

/**
 * Used for testing direct assignment of compatible maps
 */
data class MapTarget(val items: Map<String, Int>)
