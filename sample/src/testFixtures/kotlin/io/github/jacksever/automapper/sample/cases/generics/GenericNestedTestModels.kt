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

package io.github.jacksever.automapper.sample.cases.generics

/**
 * Used for testing generic type resolution
 */
data class GenericNestedSource<T>(val payload: T)

/**
 * Used for testing generic type resolution
 */
data class GenericNestedTarget<T>(val nested: GenericTarget<T>)

/**
 * Used for testing object conversion through a type parameter upper bound
 */
data class UpperBoundGenericSource<T : GenericSealedSource<Int>>(val payload: T)

/**
 * Used for testing object conversion through a type parameter upper bound
 */
data class UpperBoundGenericTarget(val payload: GenericSealedTarget<Long>)

/**
 * Used for testing nested generic mapper calls
 */
data class NestedObjectGenericSource(val payload: GenericSource<Int>)

/**
 * Used for testing nested generic mapper calls
 */
data class NestedObjectGenericTarget(val payload: GenericTarget<Long>)
