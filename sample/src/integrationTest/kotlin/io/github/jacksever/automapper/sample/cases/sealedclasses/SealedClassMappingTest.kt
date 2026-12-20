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

package io.github.jacksever.automapper.sample.cases.sealedclasses

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * Verifies sealed branches, nested hierarchies, renaming, defaults, and delegation
 */
class SealedClassMappingTest {

    @Test
    fun `test simple sealed mapping`() {
        // Given
        val sourceA = SimpleSealedSource.A
        val sourceB = SimpleSealedSource.B(value = 10)

        // When
        val targetA = sourceA.asSimpleSealedTarget()
        val targetB = sourceB.asSimpleSealedTarget()

        // Then
        assertEquals(expected = SimpleSealedTarget.A, actual = targetA)
        assertEquals(expected = SimpleSealedTarget.B(value = 10), actual = targetB)
    }

    @Test
    fun `test sealed mapping with leaf and property renaming`() {
        // Given
        val source = ComplexSealedSource.LeafSource(sourceName = "test")

        // When
        val target = source.asComplexSealedTarget()

        // Then
        assertTrue(actual = target is ComplexSealedTarget.LeafTarget)
        assertEquals(expected = "test", actual = target.targetName)
    }

    @Test
    fun `test default value for sealed class property`() {
        // Given
        val source = SourceWithMissingState(id = "task-123")

        // When
        val target = source.asTargetWithDefaultState()

        // Then
        assertEquals(expected = source.id, actual = target.id)
        assertEquals(expected = TaskState.Default, actual = target.state)
    }

    @Test
    fun `test default value for property inside sealed leaf`() {
        // Given
        val source = SealedWithDefaultSource.B(id = 1, description = null)

        // When
        val target = source.asSealedWithDefaultTarget()

        // Then
        assertEquals(
            expected = SealedWithDefaultTarget.B(
                id = 1,
                description = "Default Description"
            ), actual = target
        )
    }

    @Test
    fun `test present sealed leaf property takes priority over default`() {
        // Given
        val source = SealedWithDefaultSource.B(id = 2, description = "Not Default")

        // When
        val target = source.asSealedWithDefaultTarget()

        // Then
        assertEquals(
            expected = SealedWithDefaultTarget.B(id = 2, description = "Not Default"),
            actual = target
        )
    }

    @Test
    fun `test nested sealed class mapping`() {
        // Given
        val sourceChild = NestedSealedSource.Child(value = 10)
        val sourceNestedChild = NestedSealedSource.Nested.NestedChild(name = "test")

        // When
        val targetChild = sourceChild.asNestedSealedTarget()
        val targetNestedChild = sourceNestedChild.asNestedSealedTarget()

        // Then
        assertIs<NestedSealedTarget.Child>(value = targetChild)
        assertEquals(expected = 10, actual = targetChild.value)
        assertIs<NestedSealedTarget.Nested.NestedChild>(value = targetNestedChild)
        assertEquals(expected = "test", actual = targetNestedChild.name)
    }

    @Test
    fun `test complex nested sealed class mapping with delegation and custom converters`() {
        // Given
        val entity = MeasurementEntity(
            id = "test-id",
            value = 120,
            timestamp = Instant.fromEpochSeconds(epochSeconds = 1672531200),
            attribute = AttributeEntity.External(sourceName = "third-party-app")
        )

        // When
        val domain = entity.asMeasurementAttributed()
        val revertedEntity = domain.asMeasurementEntity()

        // Then
        assertNotNull(actual = domain)
        assertIs<Attribute.External>(value = domain.attribute)
        assertEquals(expected = entity.id, actual = domain.id)
        assertEquals(expected = entity.value, actual = domain.value)
        assertEquals(expected = entity.timestamp, actual = domain.timestamp)
        assertEquals(expected = "third-party-app", actual = domain.attribute.sourceName)
        assertEquals(expected = entity, actual = revertedEntity)
    }

    @Test
    fun `test reverse sealed mapping supports objects and data classes`() {
        // Given
        val objectSource = SimpleSealedTarget.A
        val dataSource = SimpleSealedTarget.B(value = 10)

        // When
        val objectTarget = objectSource.asSimpleSealedSource()
        val dataTarget = dataSource.asSimpleSealedSource()

        // Then
        assertEquals(expected = SimpleSealedSource.A, actual = objectTarget)
        assertEquals(expected = SimpleSealedSource.B(value = 10), actual = dataTarget)
    }

    @Test
    fun `test reverse sealed mapping restores leaf and property names`() {
        // Given
        val source = ComplexSealedTarget.LeafTarget(targetName = "Reverse")

        // When
        val target = source.asComplexSealedSource()

        // Then
        assertEquals(
            expected = ComplexSealedSource.LeafSource(sourceName = "Reverse"),
            actual = target
        )
    }

    @Test
    fun `test reverse nested sealed mapping`() {
        // Given
        val childSource = NestedSealedTarget.Child(value = 10)
        val nestedSource = NestedSealedTarget.Nested.NestedChild(name = "Reverse")

        // When
        val childTarget = childSource.asNestedSealedSource()
        val nestedTarget = nestedSource.asNestedSealedSource()

        // Then
        assertEquals(expected = NestedSealedSource.Child(value = 10), actual = childTarget)
        assertEquals(
            expected = NestedSealedSource.Nested.NestedChild(name = "Reverse"),
            actual = nestedTarget
        )
    }
}
