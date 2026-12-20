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
sealed interface GenericSealedSource<out T> {
    /**
     * Used for testing the [GenericSealedSource] hierarchy
     */
    data class Value<T>(val payload: T) : GenericSealedSource<T>

    /**
     * Used for testing the [GenericSealedSource] hierarchy
     */
    data object Empty : GenericSealedSource<Nothing>
}

/**
 * Used for testing generic type resolution
 */
sealed interface GenericSealedTarget<out T> {
    /**
     * Used for testing the [GenericSealedTarget] hierarchy
     */
    data class Value<T>(val payload: T) : GenericSealedTarget<T>

    /**
     * Used for testing the [GenericSealedTarget] hierarchy
     */
    data object Empty : GenericSealedTarget<Nothing>
}

/**
 * Used for testing generic type resolution
 */
sealed interface ReorderedGenericSource<A, B> {
    /**
     * Used for testing the [ReorderedGenericSource] hierarchy
     */
    data class Value<X, Y>(val first: X, val second: Y) : ReorderedGenericSource<Y, X>
}

/**
 * Used for testing generic type resolution
 */
sealed interface ReorderedGenericTarget<A, B> {
    /**
     * Used for testing the [ReorderedGenericTarget] hierarchy
     */
    data class Value<X, Y>(val first: X, val second: Y) : ReorderedGenericTarget<Y, X>
}

/**
 * Used for testing substitution through indirect sealed inheritance
 */
sealed interface IndirectGenericSource<T> {
    /**
     * Used for testing the [IndirectGenericSource] hierarchy
     */
    sealed interface Middle<X> : IndirectGenericSource<List<X>> {
        /**
         * Used for testing the [IndirectGenericSource.Middle] hierarchy
         */
        data class Value<Y>(val payload: Y) : Middle<Y>
    }
}

/**
 * Used for testing substitution through indirect sealed inheritance
 */
sealed interface IndirectGenericTarget<T> {
    /**
     * Used for testing the [IndirectGenericTarget] hierarchy
     */
    sealed interface Middle<X> : IndirectGenericTarget<List<X>> {
        /**
         * Used for testing the [IndirectGenericTarget.Middle] hierarchy
         */
        data class Value<Y>(val payload: Y) : Middle<Y>
    }
}

/**
 * Used for testing sealed leaves with fixed generic arguments
 */
sealed interface SpecializedGenericSource<out T> {
    /**
     * Used for testing the [SpecializedGenericSource] hierarchy
     */
    data class Text(val payload: String) : SpecializedGenericSource<String>

    /**
     * Used for testing the [SpecializedGenericSource] hierarchy
     */
    data class Value<T>(val payload: T) : SpecializedGenericSource<T>
}

/**
 * Used for testing sealed leaves with fixed generic arguments
 */
sealed interface SpecializedGenericTarget<out T> {
    /**
     * Used for testing the [SpecializedGenericTarget] hierarchy
     */
    data class Text(val payload: String) : SpecializedGenericTarget<String>

    /**
     * Used for testing the [SpecializedGenericTarget] hierarchy
     */
    data class Value<T>(val payload: T) : SpecializedGenericTarget<T>
}
