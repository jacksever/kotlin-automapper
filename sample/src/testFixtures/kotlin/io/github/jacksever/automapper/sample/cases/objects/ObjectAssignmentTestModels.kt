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

package io.github.jacksever.automapper.sample.cases.objects

import io.github.jacksever.automapper.sample.fixtures.Animal
import io.github.jacksever.automapper.sample.fixtures.Dog

/**
 * Used for testing compatible object assignment and reference preservation
 */
data class Child(val id: Int)

/**
 * Used for testing compatible object assignment and reference preservation
 */
data class ObjectSource(val child: Child)

/**
 * Used for testing compatible object assignment and reference preservation
 */
data class NullableObjectSource(val child: Child?)

/**
 * Used for testing compatible object assignment and reference preservation
 */
data class ObjectTarget(val child: Child)

/**
 * Used for testing compatible object assignment and reference preservation
 */
data class NullableObjectTarget(val child: Child?)

/**
 * Used for testing compatible object assignment and reference preservation
 */
data class ObjectFallbackTarget(val child: Child)

/**
 * Used for testing compatible object assignment and reference preservation
 */
data class DogSource(val animal: Dog)

/**
 * Used for testing compatible object assignment and reference preservation
 */
data class NullableDogSource(val animal: Dog?)

/**
 * Used for testing compatible object assignment and reference preservation
 */
data class AnimalTarget(val animal: Animal)

/**
 * Used for testing compatible object assignment and reference preservation
 */
data class NullableAnimalTarget(val animal: Animal?)

/**
 * Used for testing compatible object assignment and reference preservation
 */
data class ConvertedAnimalTarget(val animal: Animal)
