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

package io.github.jacksever.automapper.sample.cases.generation

import io.github.jacksever.automapper.sample.cases.generation.first.Source as FirstSource
import io.github.jacksever.automapper.sample.cases.generation.first.Target as FirstTarget
import io.github.jacksever.automapper.sample.cases.generation.first.Summary
import io.github.jacksever.automapper.sample.cases.generation.first.asSource
import io.github.jacksever.automapper.sample.cases.generation.first.asSummary
import io.github.jacksever.automapper.sample.cases.generation.first.asTarget as asFirstTarget
import io.github.jacksever.automapper.sample.cases.generation.second.Source as SecondSource
import io.github.jacksever.automapper.sample.cases.generation.second.Target as SecondTarget
import io.github.jacksever.automapper.sample.cases.generation.second.asTarget as asSecondTarget
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Verifies mappings with matching generated file names in separate packages and grouped directions.
 */
class GeneratedFileMappingTest {

    @Test
    fun `test identical source file names remain usable in different packages`() {
        // Given
        val first = FirstSource(id = 7)
        val second = SecondSource(id = 9)

        // When
        val firstTarget = first.asFirstTarget()
        val secondTarget = second.asSecondTarget()

        // Then
        assertEquals(expected = FirstTarget(id = 7L), actual = firstTarget)
        assertEquals(expected = SecondTarget(id = "9"), actual = secondTarget)
    }

    @Test
    fun `test one source file keeps extensions for several targets`() {
        // Given
        val source = FirstSource(id = 12)

        // When
        val target = source.asFirstTarget()
        val summary = source.asSummary()

        // Then
        assertEquals(expected = FirstTarget(id = 12L), actual = target)
        assertEquals(expected = Summary(id = "12"), actual = summary)
    }

    @Test
    fun `test source file keeps its automatic reverse extension`() {
        // Given
        val target = FirstTarget(id = 15L)

        // When
        val source = target.asSource()

        // Then
        assertEquals(expected = FirstSource(id = 15), actual = source)
    }

    @Test
    fun `test nested mapping uses the extension from another package`() {
        // Given
        val source = EnvelopeDto(payload = FirstSource(id = 7))

        // When
        val target = source.asEnvelope()

        // Then
        assertEquals(expected = Envelope(payload = FirstTarget(id = 7L)), actual = target)
    }

    @Test
    fun `test reverse mapping uses the nested extension from another package`() {
        // Given
        val target = Envelope(payload = FirstTarget(id = 12L))

        // When
        val source = target.asEnvelopeDto()

        // Then
        assertEquals(expected = EnvelopeDto(payload = FirstSource(id = 12)), actual = source)
    }

    @Test
    fun `test same named extensions map list elements and both sides of a map`() {
        // Given
        val source = BatchDto(
            rows = listOf(FirstSource(id = 1), null),
            index = mapOf(
                FirstSource(id = 2) to SecondSource(id = 3),
                FirstSource(id = 4) to null,
            ),
        )

        // When
        val target = source.asBatch()

        // Then
        assertEquals(
            expected = Batch(
                rows = listOf(FirstTarget(id = 1L), null),
                index = mapOf(
                    FirstTarget(id = 2L) to SecondTarget(id = "3"),
                    FirstTarget(id = 4L) to null,
                ),
            ),
            actual = target,
        )
    }
}
