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

package io.github.jacksever.automapper.sample.cases.generation.overloads

import io.github.jacksever.automapper.sample.cases.generation.overloads.provider.Item
import io.github.jacksever.automapper.sample.cases.generation.overloads.provider.ItemDto
import io.github.jacksever.automapper.sample.cases.generation.overloads.provider.LegacyItemDto

/**
 * Isolates each nested call by leaving the other inputs empty.
 */
internal data class OrderDto(
    val item: ItemDto? = null,
    val items: List<ItemDto> = emptyList(),
    val index: Map<String, ItemDto> = emptyMap(),
)

/**
 * Exposes the selected item mapper's result for each call site.
 */
internal data class Order(
    val item: Item?,
    val items: List<Item>,
    val index: Map<String, Item>,
)

/**
 * Associates current items with optional replacements from a legacy catalog.
 */
internal data class SubstitutionsDto(val replacements: Map<ItemDto, LegacyItemDto?>)

/**
 * Both keys and values use `asItem()` from the same package with different receivers.
 */
internal data class Substitutions(val replacements: Map<Item, Item?>)
