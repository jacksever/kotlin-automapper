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
import io.github.jacksever.automapper.sample.cases.generation.overloads.provider.asItem
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Checks registered overloads, explicit converters and direct calls against the same providers.
 */
class NestedOverloadMappingTest {

    @Test
    fun `test registered overloads map keys and nullable values without a converter`() {
        // Given
        val source = SubstitutionsDto(
            replacements = mapOf(
                ItemDto(id = 1) to LegacyItemDto(id = 2),
                ItemDto(id = 3) to null,
            ),
        )

        // When
        val target = source.asSubstitutions()

        // Then
        assertEquals(
            expected = mapOf(
                Item(id = 1, tag = "base") to Item(id = 2, tag = "legacy"),
                Item(id = 3, tag = "base") to null,
            ),
            actual = target.replacements,
        )
    }

    @Test
    fun `test adapter selects the intended overload for a nested property`() {
        // Given
        val source = OrderDto(item = ItemDto(id = 1))

        // When
        val target = source.asOrder()

        // Then
        assertEquals(expected = Item(id = 1, tag = "chosen"), actual = target.item)
    }

    @Test
    fun `test adapter selects the intended overload for a list element`() {
        // Given
        val source = OrderDto(items = listOf(ItemDto(id = 2)))

        // When
        val target = source.asOrder()

        // Then
        assertEquals(expected = listOf(Item(id = 2, tag = "chosen")), actual = target.items)
    }

    @Test
    fun `test adapter selects the intended overload for a map value`() {
        // Given
        val source = OrderDto(index = mapOf("key" to ItemDto(id = 3)))

        // When
        val target = source.asOrder()

        // Then
        assertEquals(expected = mapOf("key" to Item(id = 3, tag = "chosen")), actual = target.index)
    }

    @Test
    fun `test direct calls still select the reverse overload or accept an explicit tag`() {
        // Given
        val source = ItemDto(id = 4)

        // When
        val reverse = source.asItem()
        val explicit = source.asItem(tag = "custom")

        // Then
        assertEquals(expected = Item(id = 4, tag = "base"), actual = reverse)
        assertEquals(expected = Item(id = 4, tag = "custom"), actual = explicit)
    }
}
