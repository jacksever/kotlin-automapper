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
 * Used for testing star-projected source and target types
 */
data class StarGenericSource<T>(val payload: T)

/**
 * Used for testing star-projected source and target types
 */
data class StarGenericTarget<T>(val payload: T)

/**
 * Used for testing use-site projections
 */
data class ProjectedGenericSource<T>(val payload: T)

/**
 * Used for testing use-site projections
 */
data class ProjectedGenericTarget<T>(val payload: T)

/**
 * Used for testing contravariant target projections
 */
data class ContravariantGenericSource<T>(val payload: T)

/**
 * Used for testing contravariant target projections
 */
data class ContravariantGenericTarget<T>(val payload: T)
