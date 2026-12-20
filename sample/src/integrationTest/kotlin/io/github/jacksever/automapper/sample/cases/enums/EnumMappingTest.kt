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

package io.github.jacksever.automapper.sample.cases.enums

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Verifies enum matching, renamed entries, reverse mappings, and unmatched entries
 */
class EnumMappingTest {

    @Test
    fun `test simple enum mapping`() {
        // Given
        val sourceA = SimpleEnumSource.A
        val sourceB = SimpleEnumSource.B

        // When
        val targetA = sourceA.asSimpleEnumTarget()
        val targetB = sourceB.asSimpleEnumTarget()

        // Then
        assertEquals(expected = SimpleEnumTarget.A, actual = targetA)
        assertEquals(expected = SimpleEnumTarget.B, actual = targetB)
    }

    @Test
    fun `test enum mapping with renaming`() {
        // Given
        val sourceActive = RenameEnumSource.USER_ACTIVE
        val sourcePending = RenameEnumSource.PENDING_APPROVAL

        // When
        val targetActive = sourceActive.asRenameEnumTarget()
        val targetPending = sourcePending.asRenameEnumTarget()

        // Then
        assertEquals(expected = RenameEnumTarget.ACTIVE, actual = targetActive)
        assertEquals(expected = RenameEnumTarget.PENDING, actual = targetPending)
    }

    @Test
    fun `test unmapped enum constant throws exception`() {
        // Given
        val unmappedSource = UnmappedEnumSource.UNMAPPED

        // When
        val result = runCatching {
            unmappedSource.asUnmappedEnumTarget()
        }

        // Then
        assertIs<IllegalArgumentException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test default value for enum property`() {
        // Given
        val source = EnumDefaultValueSource(id = 1)

        // When
        val target = source.asEnumDefaultValueTarget()

        // Then
        assertEquals(expected = source.id, actual = target.id)
        assertEquals(expected = Priority.HIGH, actual = target.priority)
    }

    @Test
    fun `test reverse simple enum mapping`() {
        // Given
        val sourceA = SimpleEnumTarget.A
        val sourceB = SimpleEnumTarget.B
        val sourceC = SimpleEnumTarget.C

        // When
        val targetA = sourceA.asSimpleEnumSource()
        val targetB = sourceB.asSimpleEnumSource()
        val targetC = sourceC.asSimpleEnumSource()

        // Then
        assertEquals(expected = SimpleEnumSource.A, actual = targetA)
        assertEquals(expected = SimpleEnumSource.B, actual = targetB)
        assertEquals(expected = SimpleEnumSource.C, actual = targetC)
    }

    @Test
    fun `test reverse enum mapping restores renamed constants`() {
        // Given
        val active = RenameEnumTarget.ACTIVE
        val pending = RenameEnumTarget.PENDING

        // When
        val activeTarget = active.asRenameEnumSource()
        val pendingTarget = pending.asRenameEnumSource()

        // Then
        assertEquals(expected = RenameEnumSource.USER_ACTIVE, actual = activeTarget)
        assertEquals(expected = RenameEnumSource.PENDING_APPROVAL, actual = pendingTarget)
    }

    @Test
    fun `test matched enum constant works in partial mapping`() {
        // Given
        val source = UnmappedEnumSource.MAPPED

        // When
        val target = source.asUnmappedEnumTarget()

        // Then
        assertEquals(expected = UnmappedEnumTarget.MAPPED, actual = target)
    }

    @Test
    fun `test last enum constant maps by name`() {
        // Given
        val source = SimpleEnumSource.C

        // When
        val target = source.asSimpleEnumTarget()

        // Then
        assertEquals(expected = SimpleEnumTarget.C, actual = target)
    }
}
