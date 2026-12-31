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

package io.github.jacksever.automapper.sample.cases.dataclasses

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Verifies constructor mapping, renaming, and source property selection.
 */
class DataClassMappingTest {

    @Test
    fun `test simple 1-to-1 mapping`() {
        // Given
        val source = SimpleSource(id = 1, name = "test")

        // When
        val target = source.asSimpleTarget()

        // Then
        assertEquals(expected = source.id, actual = target.id)
        assertEquals(expected = source.name, actual = target.name)
    }

    @Test
    fun `test property renaming`() {
        // Given
        val source = RenameSource(sourceId = 10, sourceName = "Renamed")

        // When
        val target = source.asRenameTarget()

        // Then
        assertEquals(expected = source.sourceId, actual = target.targetId)
        assertEquals(expected = source.sourceName, actual = target.targetName)
    }

    @Test
    fun `test reversible property renaming`() {
        // Given
        val source = ReversibleSource(originalId = 15, name = "Reversible")

        // When
        val target = source.asReversibleTarget()
        val reversedSource = target.asReversibleSource()

        // Then
        assertEquals(expected = source.name, actual = target.name)
        assertEquals(expected = source.originalId, actual = target.mappedId)
        assertEquals(expected = target.name, actual = reversedSource.name)
        assertEquals(expected = target.mappedId, actual = reversedSource.originalId)
    }

    @Test
    fun `test complex mapping with multiple rules`() {
        // Given
        val source = ComplexSource(legacyId = "99", content = null, statusNum = 1)

        // When
        val target = source.asComplexTarget()

        // Then
        assertEquals(expected = 99L, actual = target.id) // Type conversion + rename
        assertEquals(expected = "1", actual = target.statusText) // Type conversion + rename
        assertEquals(expected = "Empty", actual = target.content) // Default value
    }

    @Test
    fun `test missing constructor arguments use default and null`() {
        // Given
        val source = MissingConstructorValueSource(id = 7)

        // When
        val target = source.asConstructorDefaultsTarget()

        // Then
        assertEquals(
            expected = ConstructorDefaultsTarget(id = 7, title = "Untitled", note = null),
            actual = target
        )
    }

    @Test
    fun `test matching source property overrides constructor default`() {
        // Given
        val source = PresentConstructorValueSource(id = 7, title = "Source")

        // When
        val target = source.asConstructorDefaultsTarget()

        // Then
        assertEquals(
            expected = ConstructorDefaultsTarget(id = 7, title = "Source", note = null),
            actual = target
        )
    }

    @Test
    fun `test present nullable source property overrides constructor default`() {
        // Given
        val source = NullableConstructorValueSource(id = 7, title = "Present")

        // When
        val target = source.asConstructorDefaultsTarget()

        // Then
        assertEquals(
            expected = ConstructorDefaultsTarget(id = 7, title = "Present", note = null),
            actual = target
        )
    }

    @Test
    fun `test constructor default does not replace matching null source property`() {
        // Given
        val source = NullableConstructorValueSource(id = 7, title = null)

        // When
        val result = runCatching {
            source.asConstructorDefaultsTarget()
        }

        // Then
        assertIs<NullPointerException>(value = result.exceptionOrNull())
    }

    @Test
    fun `test source properties do not overwrite target body initializers`() {
        // Given
        val source = ExtraPropertySource(id = 7, extra = "Source")

        // When
        val target = source.asBodyPropertyTarget()

        // Then
        assertEquals(expected = 7, actual = target.id)
        assertEquals(expected = "initializer", actual = target.extra)
    }

    @Test
    fun `test reverse simple mapping`() {
        // Given
        val source = SimpleTarget(id = 7, name = "Reverse")

        // When
        val target = source.asSimpleSource()

        // Then
        assertEquals(expected = SimpleSource(id = 7, name = "Reverse"), actual = target)
    }

    @Test
    fun `test one way mapping reads the public id and initializes a private target property`() {
        // Given
        val source = Account.open(id = 7, email = "owner@example.com")

        // When
        val target = source.asAccountSummary()

        // Then
        assertEquals(expected = "Account #7", actual = target.label)
    }
}
