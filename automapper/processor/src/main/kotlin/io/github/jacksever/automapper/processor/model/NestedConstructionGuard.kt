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

package io.github.jacksever.automapper.processor.model

import com.google.devtools.ksp.symbol.KSType
import io.github.jacksever.automapper.processor.exception.MappingException

/**
 * Tracks fully substituted target types along one constructor path.
 * A growing type such as `Chain<List<T>>` may never repeat, so depth is bounded too.
 */
internal class NestedConstructionGuard {

    /**
     * Contains the root and all unfinished constructors on the current branch.
     * Each type is removed when its constructor arguments have been processed.
     */
    private val active = mutableSetOf<KSType>()

    /**
     * Builds constructor arguments within the current branch.
     *
     * @param type target type with its actual type arguments
     * @param build constructor argument builder
     * @throws MappingException if the type is already active or the branch exceeds the depth limit
     */
    fun <T> construct(type: KSType, build: () -> T): T {
        if (active.size > MAX_NESTED_DEPTH) {
            throw MappingException(
                message = "Nested construction depth limit of $MAX_NESTED_DEPTH exceeded",
                hint = "Split the mapping or supply the nested value from a source property.",
            )
        }

        if (!active.add(element = type)) {
            throw MappingException(
                message = "Recursive nested construction of '$type'",
                hint = "Supply a matching source property, give the parameter a constructor default " +
                        "or make it nullable.",
            )
        }

        try {
            return build()
        } finally {
            active.remove(element = type)
        }
    }

    private companion object {

        /**
         * Limits nested constructors below the root when generic arguments keep growing
         * and no two resolved types are equal.
         */
        private const val MAX_NESTED_DEPTH = 32
    }
}
