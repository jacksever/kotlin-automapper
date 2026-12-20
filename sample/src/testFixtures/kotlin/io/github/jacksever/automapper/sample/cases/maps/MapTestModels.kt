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
 * Used for primitive map mapping
 */
data class PrimitiveMapSource(val items: Map<Int, Int>)

/**
 * Used for mutable primitive map mapping
 */
data class MutablePrimitiveMapSource(val items: MutableMap<Int, Int>)

/**
 * Used for exact map mapping
 */
data class ExactMapTarget(val items: Map<Int, Int>)

/**
 * Used for key map mapping
 */
data class KeyMapTarget(val items: Map<Long, Int>)

/**
 * Used for value map mapping
 */
data class ValueMapTarget(val items: Map<Int, Long>)

/**
 * Used for converted map mapping
 */
data class ConvertedMapTarget(val items: Map<Long, Long>)

/**
 * Used for mutable map mapping
 */
data class MutableMapTarget(val items: MutableMap<Int, Int>)

/**
 * Used for mutable key map mapping
 */
data class MutableKeyMapTarget(val items: MutableMap<Long, Int>)

/**
 * Used for mutable value map mapping
 */
data class MutableValueMapTarget(val items: MutableMap<Int, Long>)

/**
 * Used for converted mutable map mapping
 */
data class ConvertedMutableMapTarget(val items: MutableMap<Long, Long>)

/**
 * Used for string key map mapping
 */
data class StringKeyMapSource(val items: Map<String, Int>)

/**
 * Used for parsed key map mapping
 */
data class ParsedKeyMapTarget(val items: Map<Int, Long>)

/**
 * Used for dog value map mapping
 */
data class DogValueMapSource(val items: Map<Int, MapDog>)

/**
 * Used for animal value map mapping
 */
data class AnimalValueMapTarget(val items: Map<Int, MapAnimal>)

/**
 * Used for mutable dog value map mapping
 */
data class MutableDogValueMapSource(val items: MutableMap<Int, MapDog>)

/**
 * Used for mutable animal value map mapping
 */
data class MutableAnimalValueMapTarget(val items: MutableMap<Int, MapAnimal>)

/**
 * Used for dog key map mapping
 */
data class DogKeyMapSource(val items: Map<MapDog, Int>)

/**
 * Used for animal key map mapping
 */
data class AnimalKeyMapTarget(val items: Map<MapAnimal, Int>)

/**
 * Used for mutable animal key map mapping
 */
data class MutableAnimalKeyMapTarget(val items: MutableMap<MapAnimal, Int>)

/**
 * Common type used for compatible map entry widening
 */
interface MapAnimal

/**
 * Concrete type used for compatible map entry widening
 */
data class MapDog(val name: String) : MapAnimal
