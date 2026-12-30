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

package io.github.jacksever.automapper.sample.cases.generation.overloads.provider

/**
 * Supplies the identifier shared by both mapping directions.
 */
internal data class ItemDto(val id: Int)

/**
 * Shares the item identifier but requires a different mapping default.
 */
internal data class LegacyItemDto(val id: Int)

/**
 * Uses a distinct constructor default to reveal which overload ran.
 */
internal data class Item(
    val id: Int,
    val tag: String = "base",
)
