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

package io.github.jacksever.automapper.sample.cases.dataclasses.defaults

/**
 * Exercises alias expansion before erasing a runtime parameter.
 */
internal typealias Words = List<String>

/**
 * Represents a user-defined generic fallback.
 */
internal data class RuntimeBox<T>(val item: T)

/**
 * Supplies the shared receiver for every overload.
 */
internal data class RuntimeOverloadSource(val id: Int)

/**
 * Keeps unselected properties at their constructor defaults.
 */
internal data class RuntimeOverloadTarget(
    val id: Int,
    val words: Words = emptyList(),
    val ids: List<Int> = emptyList(),
    val tags: Set<String> = emptySet(),
    val names: Map<Int, String> = emptyMap(),
    val idRows: List<List<Int>> = emptyList(),
    val indexes: Map<String, Int> = emptyMap(),
    val codes: MutableList<Long> = mutableListOf(),
    val wordRows: List<List<String>> = emptyList(),
    val number: RuntimeBox<Int> = RuntimeBox(item = 0),
    val label: RuntimeBox<String> = RuntimeBox(item = ""),
)
