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

package io.github.jacksever.automapper.sample.cases.dataclasses.nested

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame

/**
 * Verifies nested construction, reference reuse and values that terminate recursive models.
 */
internal class NestedConstructionMappingTest {

    @Test
    fun `test nested construction reuses the catalog and its inner item`() {
        // Given
        val catalog = object : Catalog(name = "Books") {}
        val item = catalog.Item(id = 7)
        val source = Selection(catalog = catalog, item = item)

        // When
        val target = source.asBox()

        // Then
        assertNotSame(illegal = source, actual = target.content)
        assertSame(expected = catalog, actual = target.content.catalog)
        assertSame(expected = item, actual = target.content.item)
    }

    @Test
    fun `test sibling generic chains terminate at a nullable property`() {
        // Given
        val source = FlatSource(id = 7)
        val leaf = Node(id = 7, next = null)

        // When
        val target = source.asBranches()

        // Then
        assertEquals(expected = leaf, actual = target.left.content.content)
        assertEquals(expected = leaf, actual = target.right.content.content)
    }

    @Test
    fun `test constructor default takes precedence over a nullable fallback`() {
        // Given
        val source = FlatSource(id = 7)

        // When
        val target = source.asDefaultNode()

        // Then
        assertEquals(expected = DefaultNode(id = -1, next = null), actual = target.next)
    }

    @Test
    fun `test runtime default supplies the next node`() {
        // Given
        val source = FlatSource(id = 7)
        val tail = Node(id = 8, next = null)

        // When
        val target = source.asNode(next = tail)

        // Then
        assertSame(expected = tail, actual = target.next)
    }

    @Test
    fun `test existing source node is reused`() {
        // Given
        val tail = Node(id = 8, next = null)
        val source = NodeSource(id = 7, next = tail)

        // When
        val target = source.asNode()

        // Then
        assertSame(expected = tail, actual = target.next)
    }

    @Test
    fun `test converter supplies the next node`() {
        // Given
        val source = LinkSource(id = 7, next = 8)

        // When
        val target = source.asNode()

        // Then
        assertEquals(expected = Node(id = 8, next = null), actual = target.next)
    }
}
