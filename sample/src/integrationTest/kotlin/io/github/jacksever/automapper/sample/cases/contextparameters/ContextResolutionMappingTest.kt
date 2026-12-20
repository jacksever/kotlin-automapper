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

@file:OptIn(ExperimentalContextApi::class)

package io.github.jacksever.automapper.sample.cases.contextparameters

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Verifies context type inference, inheritance, aliases, and implicit receiver resolution
 */
class ContextResolutionMappingTest {

    @Test
    fun `test multiple context dependencies reach a converter`() {
        // Given
        val settings = FormatSettings(prefix = "scaled:")
        val scale = ScaleSettings(multiplier = 3)
        val source = MultipleContextSource(value = 7)

        // When
        val target = with(receiver = settings) {
            with(receiver = scale) { source.asMultipleContextTarget() }
        }

        // Then
        assertEquals(expected = MultipleContextTarget(value = "scaled:21"), actual = target)
    }

    @Test
    fun `test nullable context receives null`() {
        // Given
        val settings: FormatSettings? = null
        val source = NullableContextSource(value = 7)

        // When
        val target = with(receiver = settings) { source.asNullableContextTarget() }

        // Then
        assertEquals(expected = NullableContextTarget(value = "default:7"), actual = target)
    }

    @Test
    fun `test nullable context receives a non-null dependency`() {
        // Given
        val settings = FormatSettings(prefix = "nullable:")
        val source = NullableContextSource(value = 7)

        // When
        val target = with(receiver = settings) { source.asNullableContextTarget() }

        // Then
        assertEquals(expected = NullableContextTarget(value = "nullable:7"), actual = target)
    }

    @Test
    fun `test a context subtype satisfies the converter service interface`() {
        // Given
        val formatter = DecimalFormatter(prefix = "subtype:")
        val source = SubtypeContextSource(value = 7)

        // When
        val target = with(receiver = formatter) { source.asSubtypeContextTarget() }

        // Then
        assertEquals(expected = SubtypeContextTarget(value = "subtype:7"), actual = target)
    }

    @Test
    fun `test the extension receiver can satisfy a converter context`() {
        // Given
        val source = ReceiverContextSource(value = 7, prefix = "receiver:")

        // When
        val target = source.asReceiverContextTarget()

        // Then
        assertEquals(expected = ReceiverContextTarget(value = "receiver:7"), actual = target)
    }

    @Test
    fun `test inherited converter context substitutes its owner type arguments`() {
        // Given
        val settings = GenericSettings<String>(marker = "inherited")
        val source = InheritedContextSource(value = 7)

        // When
        val target = with(receiver = settings) { source.asInheritedContextTarget() }

        // Then
        assertEquals(expected = InheritedContextTarget(value = "inherited:7"), actual = target)
    }

    @Test
    fun `test context type aliases match converter requirements`() {
        // Given
        val settings = FormatSettings(prefix = "alias:")
        val source = AliasedContextSource(value = 7)

        // When
        val target = with(receiver = settings) { source.asAliasedContextTarget() }

        // Then
        assertEquals(expected = AliasedContextTarget(value = "alias:7"), actual = target)
    }

    @Test
    fun `test module variables referenced only by context are retained`() {
        // Given
        val settings = GenericSettings<String>(marker = "unused")
        val source = ModuleContextSource(value = 7)

        // When
        val target = with(receiver = settings) { source.asModuleContextTarget<String>() }

        // Then
        assertEquals(expected = ModuleContextTarget(value = "7"), actual = target)
    }

    @Test
    fun `test converter type arguments can be inferred only from context`() {
        // Given
        val settings = GenericSettings<String>(marker = "inferred")
        val source = InferredContextSource(value = 7)

        // When
        val target = with(receiver = settings) { source.asInferredContextTarget() }

        // Then
        assertEquals(expected = InferredContextTarget(value = "inferred:7"), actual = target)
    }

    @Test
    fun `test context inference checks all alternatives against converter bounds`() {
        // Given
        val text = GenericSettings<String>(marker = "wrong")
        val number = GenericSettings<Int>(marker = "number")
        val source = BoundedContextSource(value = 7)

        // When
        val target = with(receiver = text) {
            with(receiver = number) { source.asBoundedContextTarget() }
        }

        // Then
        assertEquals(expected = BoundedContextTarget(value = "number:7"), actual = target)
    }

    @Test
    fun `test generic context overloads have distinct JVM signatures`() {
        // Given
        val text = GenericSettings<String>(marker = "text")
        val number = GenericSettings<Int>(marker = "number")
        val source = ErasedContextSource(value = 7)

        // When
        val textTarget = with(receiver = text) { source.asErasedContextTarget() }
        val numberTarget = with(receiver = number) { source.asErasedContextTarget() }

        // Then
        assertEquals(expected = ErasedContextTarget(value = "text:7"), actual = textTarget)
        assertEquals(expected = ErasedContextTarget(value = "number:7"), actual = numberTarget)
    }

    @Test
    fun `test mapper opt-in is propagated with context dependencies`() {
        // Given
        val settings = ExperimentalSettings(marker = "unused")
        val source = ExperimentalContextSource(value = 7)

        // When
        val target = with(receiver = settings) { source.asExperimentalContextTarget() }

        // Then
        assertEquals(expected = ExperimentalContextTarget(value = "7"), actual = target)
    }

    @Test
    fun `test context reaches conversion of an existing nested property in both directions`() {
        // Given
        val settings = FormatSettings(prefix = "nested:")
        val source = ContextContainerSource(nested = ContextSource(value = 7))

        // When
        val target = with(receiver = settings) { source.asContextContainerTarget() }
        val restored = with(receiver = settings) { target.asContextContainerSource() }

        // Then
        assertEquals(expected = ContextContainerTarget(nested = ContextTarget(value = "nested:7")), actual = target)
        assertEquals(expected = source, actual = restored)
    }

    @Test
    fun `test experimental generic context arguments propagate opt-ins`() {
        // Given
        val settings = GenericSettings<ExperimentalSettings>(marker = "unused")
        val source = ExperimentalArgumentSource(value = 7)

        // When
        val target = with(receiver = settings) { source.asExperimentalArgumentTarget() }

        // Then
        assertEquals(expected = ExperimentalArgumentTarget(value = "7"), actual = target)
    }

    @Test
    fun `test available converter is selected when another requires a missing context`() {
        // Given
        val source = AvailableConverterSource(value = 7)

        // When
        val target = source.asAvailableConverterTarget()

        // Then
        assertEquals(expected = AvailableConverterTarget(value = "available:7"), actual = target)
    }

    @Test
    fun `test local converter priority ignores context requirement order`() {
        // Given
        val settings = FormatSettings(prefix = "scaled:")
        val scale = ScaleSettings(multiplier = 3)
        val source = ContextPrioritySource(value = 7)

        // When
        val target = with(receiver = settings) {
            with(receiver = scale) { source.asContextPriorityTarget() }
        }

        // Then
        assertEquals(expected = ContextPriorityTarget(value = "local:scaled:21"), actual = target)
    }
}
