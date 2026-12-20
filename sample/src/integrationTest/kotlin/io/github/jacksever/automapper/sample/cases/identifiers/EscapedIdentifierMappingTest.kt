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

package io.github.jacksever.automapper.sample.cases.identifiers

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * Verifies generated access to keywords and identifiers containing spaces
 */
class EscapedIdentifierMappingTest {

    @Test
    fun `test escaped properties preserve source values`() {
        // Given
        val instant = Instant.fromEpochMilliseconds(epochMilliseconds = 456L)
        val uuid = Uuid.parse(uuidString = "01234567-89ab-cdef-0123-456789abcdef")
        val source = EscapedPropertySource(
            `when` = 7,
            `source value` = "renamed",
            `object` = "source",
            `is` = instant,
            `as` = uuid,
        )

        // When
        val target = source.asEscapedPropertyTarget(`class` = "runtime")

        // Then
        assertEquals(
            expected = EscapedPropertyTarget(
                `when` = 7L,
                `target value` = "renamed",
                `object` = "source",
                `is` = 456L,
                `as` = uuid.toString(),
                `class` = "runtime",
            ),
            actual = target
        )
    }

    @Test
    fun `test escaped properties use default values for null`() {
        // Given
        val source = EscapedPropertySource(
            `when` = null,
            `source value` = "renamed",
            `object` = null,
            `is` = null,
            `as` = null,
        )

        // When
        val target = source.asEscapedPropertyTarget(`class` = "runtime")

        // Then
        assertEquals(
            expected = EscapedPropertyTarget(
                `when` = 99L,
                `target value` = "renamed",
                `object` = "fallback",
                `is` = 123L,
                `as` = "missing",
                `class` = "runtime",
            ),
            actual = target
        )
    }

    @Test
    fun `test escaped runtime fallback parameters can be overridden`() {
        // Given
        val source = EscapedPropertySource(
            `when` = null,
            `source value` = "renamed",
            `object` = null,
            `is` = null,
            `as` = null,
        )

        // When
        val target = source.asEscapedPropertyTarget(`when` = 8L, `is` = 9L, `class` = "runtime")

        // Then
        assertEquals(
            expected = EscapedPropertyTarget(
                `when` = 8L,
                `target value` = "renamed",
                `object` = "fallback",
                `is` = 9L,
                `as` = "missing",
                `class` = "runtime",
            ),
            actual = target
        )
    }

    @Test
    fun `test escaped target properties support defaults and recursive mapping`() {
        // Given
        val source = EscapedDefaultSource(id = 7)

        // When
        val target = source.asEscapedDefaultTarget()

        // Then
        assertEquals(
            expected = EscapedDefaultTarget(
                `object` = "inline",
                `when` = EscapedEnumTarget.`when`,
                `is` = null,
                `class` = EscapedNestedTarget(id = 7),
            ),
            actual = target
        )
    }

    @Test
    fun `test escaped enum constant maps by name`() {
        // Given
        val source = EscapedEnumSource.`when`

        // When
        val target = source.asEscapedEnumTarget()

        // Then
        assertEquals(expected = EscapedEnumTarget.`when`, actual = target)
    }

    @Test
    fun `test escaped enum constant can be renamed`() {
        // Given
        val source = EscapedEnumSource.`class`

        // When
        val target = source.asEscapedEnumTarget()

        // Then
        assertEquals(expected = EscapedEnumTarget.`object`, actual = target)
    }

    @Test
    fun `test unmapped escaped enum constant throws exception`() {
        // Given
        val source = EscapedEnumSource.`else`

        // When
        val result = runCatching {
            source.asEscapedEnumTarget()
        }

        // Then
        assertIs<IllegalArgumentException>(value = result.exceptionOrNull())
    }
}
