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

package io.github.jacksever.automapper.sample.cases.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/**
 * Verifies that explicit rule validation preserves supported mappings and values.
 */
class MappingRuleTest {

    @Test
    fun `test one source property can populate several target properties`() {
        // Given
        val source = SharedRuleSource(name = "Ada")

        // When
        val target = source.asSharedRuleTarget()

        // Then
        assertEquals(
            expected = SharedRuleTarget(login = "Ada", displayName = "Ada"),
            actual = target
        )
    }

    @Test
    fun `test renamed present value wins over an explicit fallback`() {
        // Given
        val source = FallbackRuleSource(name = "Ada")

        // When
        val target = source.asFallbackRuleTarget()

        // Then
        assertEquals(
            expected = FallbackRuleTarget(label = "Constructor", displayName = "Ada"),
            actual = target
        )
    }

    @Test
    fun `test renamed null value uses its fallback and preserves constructor defaults`() {
        // Given
        val source = FallbackRuleSource(name = null)

        // When
        val target = source.asFallbackRuleTarget()

        // Then
        assertEquals(
            expected = FallbackRuleTarget(label = "Constructor", displayName = "Guest"),
            actual = target
        )
    }

    @Test
    fun `test a rename can read an inherited source property`() {
        // Given
        val source = InheritedRuleSource(id = 7)

        // When
        val target = source.asInheritedRuleTarget()

        // Then
        assertEquals(
            expected = InheritedRuleTarget(id = 7, displayName = "Inherited"),
            actual = target
        )
    }

    @Test
    fun `test a generic rename works in both directions`() {
        // Given
        val source = GenericRuleSource(payload = listOf("Ada", "Grace"))

        // When
        val target = source.asGenericRuleTarget()
        val reversedSource = target.asGenericRuleSource()

        // Then
        assertEquals(expected = GenericRuleTarget(value = listOf("Ada", "Grace")), actual = target)
        assertEquals(expected = source, actual = reversedSource)
    }

    @Test
    fun `test a target type alias retains valid constructor property names`() {
        // Given
        val source = AliasRuleSource(payload = "alias")

        // When
        val target = source.asGenericRuleTarget()

        // Then
        assertEquals(expected = GenericRuleTarget(value = "alias"), actual = target)
    }

    @Test
    fun `test distinct enum entries can share one target entry in a one way mapping`() {
        // Given
        val newState = SourceRuleState.NEW
        val queuedState = SourceRuleState.QUEUED
        val doneState = SourceRuleState.DONE

        // When
        val newTarget = newState.asTargetRuleState()
        val queuedTarget = queuedState.asTargetRuleState()
        val doneTarget = doneState.asTargetRuleState()

        // Then
        assertSame(expected = TargetRuleState.PENDING, actual = newTarget)
        assertSame(expected = TargetRuleState.PENDING, actual = queuedTarget)
        assertSame(expected = TargetRuleState.DONE, actual = doneTarget)
    }

    @Test
    fun `test sealed rules can apply to one class leaf and skip an object leaf`() {
        // Given
        val loaded: RuleSealedSource = RuleSealedSource.Loaded(label = "Ada")
        val idle: RuleSealedSource = RuleSealedSource.Idle

        // When
        val loadedTarget = loaded.asRuleSealedTarget()
        val idleTarget = idle.asRuleSealedTarget()
        val reversedLoaded = loadedTarget.asRuleSealedSource()
        val reversedIdle = idleTarget.asRuleSealedSource()

        // Then
        assertEquals(
            expected = RuleSealedTarget.Ready(name = "Ada", note = "Note"),
            actual = loadedTarget
        )
        assertSame(expected = RuleSealedTarget.Idle, actual = idleTarget)
        assertEquals(expected = loaded, actual = reversedLoaded)
        assertSame(expected = idle, actual = reversedIdle)
    }

    @Test
    fun `test sealed defaults apply only to compatible constructor properties`() {
        // Given
        val source: RuleSealedSource = RuleSealedSource.Loaded(label = null)

        // When
        val target = source.asRuleSealedTarget()

        // Then
        assertEquals(
            expected = RuleSealedTarget.Ready(name = "Guest", note = "Note"),
            actual = target
        )
    }

    @Test
    fun `test shared rename allows a fallback when neither source property exists`() {
        // Given
        val source: RuleSealedSource = RuleSealedSource.Pending(id = 7)

        // When
        val target = source.asRuleSealedTarget()
        val restored = target.asRuleSealedSource()

        // Then
        assertEquals(expected = RuleSealedTarget.Pending(id = 7, name = "Guest"), actual = target)
        assertEquals(expected = source, actual = restored)
    }

    @Test
    fun `test root property rules preserve recursive nested construction`() {
        // Given
        val source = NestedRuleSource(city = "Oslo", sourceId = 7)

        // When
        val target = source.asNestedRuleTarget()

        // Then
        assertEquals(
            expected = NestedRuleTarget(key = 7, address = RuleAddress(city = "Oslo")),
            actual = target
        )
    }

    @Test
    fun `test generic sealed rules support class and object leaves in both directions`() {
        // Given
        val source: GenericRuleSealedSource<Int> = GenericRuleSealedSource.Value(label = 7)
        val empty: GenericRuleSealedSource<Int> = GenericRuleSealedSource.Empty

        // When
        val target = source.asGenericRuleSealedTarget()
        val emptyTarget = empty.asGenericRuleSealedTarget()
        val reversedSource = target.asGenericRuleSealedSource()
        val reversedEmpty = emptyTarget.asGenericRuleSealedSource()

        // Then
        assertEquals(expected = GenericRuleSealedTarget.Value(name = 7, note = "Generic"), actual = target)
        assertSame(expected = GenericRuleSealedTarget.Empty, actual = emptyTarget)
        assertEquals(expected = source, actual = reversedSource)
        assertSame(expected = empty, actual = reversedEmpty)
    }
}
