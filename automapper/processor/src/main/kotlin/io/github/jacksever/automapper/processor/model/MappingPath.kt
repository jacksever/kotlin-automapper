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

import io.github.jacksever.automapper.processor.exception.MappingException

/**
 * Tracks nested properties and container components within a single generated function.
 * Only diagnostics need to materialize the complete path.
 */
internal class MappingPath {

    private val segments = ArrayDeque<String>()

    /**
     * Restores the parent path after each component, including failed conversions.
     */
    fun <T> at(segment: String, build: () -> T): T {
        segments.addLast(element = segment)

        try {
            return build()
        } catch (failure: MappingException) {
            if (failure.path.isNotEmpty()) throw failure

            throw MappingException(
                path = toString(),
                hint = failure.hint,
                symbol = failure.symbol,
                details = failure.details,
                message = failure.message,
            )
        } finally {
            segments.removeLast()
        }
    }

    override fun toString(): String = segments.joinToString(separator = "")
}
