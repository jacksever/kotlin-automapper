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

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Checks that runtime overloads compile together and fill only the selected property.
 */
class RuntimeOverloadMappingTest {

    @Test
    fun `test omitted runtime argument uses the optional list fallback`() {
        // Given
        val source = RuntimeOverloadSource(id = 7)

        // When
        val target = source.asRuntimeOverloadTarget()

        // Then
        assertEquals(expected = RuntimeOverloadTarget(id = 7), actual = target)
    }

    @Test
    fun `test integer list override`() {
        // Given
        val source = RuntimeOverloadSource(id = 7)
        val ids = listOf(1)

        // When
        val target = source.asRuntimeOverloadTarget(ids = ids)

        // Then
        assertEquals(expected = RuntimeOverloadTarget(id = 7, ids = ids), actual = target)
    }

    @Test
    fun `test aliased string list`() {
        // Given
        val source = RuntimeOverloadSource(id = 7)
        val words = listOf("one")

        // When
        val target = source.asRuntimeOverloadTarget(words = words)

        // Then
        assertEquals(expected = RuntimeOverloadTarget(id = 7, words = words), actual = target)
    }

    @Test
    fun `test mutable long list`() {
        // Given
        val source = RuntimeOverloadSource(id = 7)
        val codes = mutableListOf(2L)

        // When
        val target = source.asRuntimeOverloadTarget(codes = codes)

        // Then
        assertEquals(expected = RuntimeOverloadTarget(id = 7, codes = codes), actual = target)
    }

    @Test
    fun `test integer map keys`() {
        // Given
        val source = RuntimeOverloadSource(id = 7)
        val names = mapOf(1 to "one")

        // When
        val target = source.asRuntimeOverloadTarget(names = names)

        // Then
        assertEquals(expected = RuntimeOverloadTarget(id = 7, names = names), actual = target)
    }

    @Test
    fun `test string map keys`() {
        // Given
        val source = RuntimeOverloadSource(id = 7)
        val indexes = mapOf("one" to 1)

        // When
        val target = source.asRuntimeOverloadTarget(indexes = indexes)

        // Then
        assertEquals(expected = RuntimeOverloadTarget(id = 7, indexes = indexes), actual = target)
    }

    @Test
    fun `test nested integer lists`() {
        // Given
        val source = RuntimeOverloadSource(id = 7)
        val idRows = listOf(listOf(1))

        // When
        val target = source.asRuntimeOverloadTarget(idRows = idRows)

        // Then
        assertEquals(expected = RuntimeOverloadTarget(id = 7, idRows = idRows), actual = target)
    }

    @Test
    fun `test nested string lists`() {
        // Given
        val source = RuntimeOverloadSource(id = 7)
        val wordRows = listOf(listOf("one"))

        // When
        val target = source.asRuntimeOverloadTarget(wordRows = wordRows)

        // Then
        assertEquals(expected = RuntimeOverloadTarget(id = 7, wordRows = wordRows), actual = target)
    }

    @Test
    fun `test boxed integer`() {
        // Given
        val source = RuntimeOverloadSource(id = 7)
        val number = RuntimeBox(item = 7)

        // When
        val target = source.asRuntimeOverloadTarget(number = number)

        // Then
        assertEquals(expected = RuntimeOverloadTarget(id = 7, number = number), actual = target)
    }

    @Test
    fun `test boxed string`() {
        // Given
        val source = RuntimeOverloadSource(id = 7)
        val label = RuntimeBox(item = "seven")

        // When
        val target = source.asRuntimeOverloadTarget(label = label)

        // Then
        assertEquals(expected = RuntimeOverloadTarget(id = 7, label = label), actual = target)
    }

    @Test
    fun `test unrelated set overload`() {
        // Given
        val source = RuntimeOverloadSource(id = 7)
        val tags = setOf("one")

        // When
        val target = source.asRuntimeOverloadTarget(tags = tags)

        // Then
        assertEquals(expected = RuntimeOverloadTarget(id = 7, tags = tags), actual = target)
    }
}
