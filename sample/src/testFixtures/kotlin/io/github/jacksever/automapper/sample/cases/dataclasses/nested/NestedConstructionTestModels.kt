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

/**
 * Provides only the identifier for each constructed node.
 */
internal data class FlatSource(val id: Int)

/**
 * Ends a chain when the source has no next node.
 */
internal data class Node(
    val id: Int,
    val next: Node?,
)

/**
 * Uses a non-null sentinel to distinguish a constructor default from an assigned null.
 */
internal data class DefaultNode(
    val id: Int,
    val next: DefaultNode? = DefaultNode(id = -1, next = null),
)

/**
 * Supplies a ready-made tail that the mapper should reuse.
 */
internal data class NodeSource(
    val id: Int,
    val next: Node,
)

/**
 * Supplies the identifier of the next node for explicit conversion.
 */
internal data class LinkSource(
    val id: Int,
    val next: Int,
)

/**
 * Wraps a nested value whose concrete type determines the next constructor.
 */
internal data class Box<T>(val content: T)

/**
 * Reuses the same finite chain on two independent branches.
 */
internal data class Branches(
    val left: Box<Box<Node>>,
    val right: Box<Box<Node>>,
)

/**
 * Owns items that can only be created through a specific catalog instance.
 */
internal abstract class Catalog(val name: String) {

    /**
     * Keeps a reference to the catalog that issued the identifier.
     */
    inner class Item(val id: Int)
}

/**
 * Supplies both references when the mapper constructs a boxed selection.
 */
internal data class Selection(
    val catalog: Catalog,
    val item: Catalog.Item,
)
