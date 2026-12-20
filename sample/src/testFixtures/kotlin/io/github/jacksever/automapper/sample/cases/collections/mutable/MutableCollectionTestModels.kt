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

package io.github.jacksever.automapper.sample.cases.collections.mutable

import io.github.jacksever.automapper.sample.fixtures.Animal
import io.github.jacksever.automapper.sample.fixtures.ConverterItem
import io.github.jacksever.automapper.sample.fixtures.Dog

/**
 * Used for testing mutable collection construction and assignment
 */
data class ReadOnlyListSource(val items: List<Int>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class ReadOnlySetSource(val items: Set<Int>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class MutableListSource(val items: MutableList<Int>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class MutableSetSource(val items: MutableSet<Int>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class MutableListTarget(val items: MutableList<Int>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class MutableSetTarget(val items: MutableSet<Int>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class ConvertedMutableListTarget(val items: MutableList<Long>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class ConvertedMutableSetTarget(val items: MutableSet<Long>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class NullableReadOnlyListSource(val items: List<Int>?)

/**
 * Used for testing mutable collection construction and assignment
 */
data class NullableMutableListTarget(val items: MutableList<Int>?)

/**
 * Used for testing mutable collection construction and assignment
 */
data class MutableListFallbackTarget(val items: MutableList<Int>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class NestedMutableListSource(val items: List<List<Int>>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class NestedMutableListTarget(val items: MutableList<MutableList<Long>>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class MutableItemListTarget(val items: MutableList<String>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class MutableItemSetTarget(val items: MutableSet<String>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class MutableDogListSource(val items: MutableList<Dog>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class MutableAnimalListTarget(val items: MutableList<Animal>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class MutableDogSetSource(val items: MutableSet<Dog>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class MutableAnimalSetTarget(val items: MutableSet<Animal>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class MutableNullableElementListTarget(val items: MutableList<Int?>)

/**
 * Used for testing mutable collection construction and assignment
 */
data class MutableItemCollectionSource(val items: List<ConverterItem>)
