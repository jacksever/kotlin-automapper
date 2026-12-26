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

package io.github.jacksever.automapper.sample.cases.converters.overloads

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Verifies that generated calls execute the annotated overload selected by the processor.
 */
internal class OverloadedConverterMappingTest {

    @Test
    fun `test annotated scalar converter wins over narrower unannotated overload`() {
        // Given
        val source =
            OverloadedSource(amount = 7, optional = null, items = emptyList(), totals = emptyMap())

        // When
        val target = source.asOverloadedTarget()

        // Then
        assertEquals(expected = 700L, actual = target.amount)
    }

    @Test
    fun `test nullable input uses annotated overload for a present value`() {
        // Given
        val source =
            OverloadedSource(amount = 0, optional = 7, items = emptyList(), totals = emptyMap())

        // When
        val target = source.asOverloadedTarget()

        // Then
        assertEquals(expected = 700L, actual = target.optional)
    }

    @Test
    fun `test nullable input preserves null without invoking an overload`() {
        // Given
        val source =
            OverloadedSource(amount = 0, optional = null, items = emptyList(), totals = emptyMap())

        // When
        val target = source.asOverloadedTarget()

        // Then
        assertEquals(expected = null, actual = target.optional)
    }

    @Test
    fun `test list elements use the annotated overload`() {
        // Given
        val source =
            OverloadedSource(amount = 0, optional = null, items = listOf(7, 2), totals = emptyMap())

        // When
        val target = source.asOverloadedTarget()

        // Then
        assertEquals(expected = listOf(700L, 200L), actual = target.items)
    }

    @Test
    fun `test map keys and values use the annotated overload`() {
        // Given
        val source = OverloadedSource(
            amount = 0,
            optional = null,
            items = emptyList(),
            totals = mapOf(7 to 2)
        )

        // When
        val target = source.asOverloadedTarget()

        // Then
        assertEquals(expected = mapOf(700L to 200L), actual = target.totals)
    }

    @Test
    fun `test present nullable value is converted before runtime fallback`() {
        // Given
        val source = OverloadedFallbackSource(amount = 7)

        // When
        val target = source.asOverloadedFallbackTarget(amount = 900L)

        // Then
        assertEquals(expected = 700L, actual = target.amount)
    }

    @Test
    fun `test null uses runtime fallback without invoking an overload`() {
        // Given
        val source = OverloadedFallbackSource(amount = null)

        // When
        val target = source.asOverloadedFallbackTarget(amount = 900L)

        // Then
        assertEquals(expected = 900L, actual = target.amount)
    }

    @Test
    fun `test annotated inherited converter wins over narrower child overload`() {
        // Given
        val source = InheritedOverloadSource(amount = 7)

        // When
        val target = source.asInheritedOverloadTarget()

        // Then
        assertEquals(expected = 700L, actual = target.amount)
    }

    @Test
    fun `test annotated generic converter wins over concrete unannotated overload`() {
        // Given
        val source = GenericOverloadSource(amount = 7)

        // When
        val target = source.asGenericOverloadTarget()

        // Then
        assertEquals(expected = 700L, actual = target.amount)
    }

    @Test
    fun `test contextual converter retains its dependency when overloaded`() {
        // Given
        val source = ContextOverloadSource(amount = 7)
        val scale = OverloadScale(multiplier = 300L)

        // When
        val target = with(scale) { source.asContextOverloadTarget() }

        // Then
        assertEquals(expected = 2100L, actual = target.amount)
    }

    @Test
    fun `test wider unannotated overload remains supported`() {
        // Given
        val source = WiderOverloadSource(amount = 7)

        // When
        val target = source.asWiderOverloadTarget()

        // Then
        assertEquals(expected = 700L, actual = target.amount)
    }

    @Test
    fun `test nullable annotated input retains a present value conversion`() {
        // Given
        val source = NullableOverloadSource(amount = 7)

        // When
        val target = source.asNullableOverloadTarget()

        // Then
        assertEquals(expected = 700L, actual = target.amount)
    }

    @Test
    fun `test nullable annotated input receives null`() {
        // Given
        val source = NullableOverloadSource(amount = null)

        // When
        val target = source.asNullableOverloadTarget()

        // Then
        assertEquals(expected = 900L, actual = target.amount)
    }

    @Test
    fun `test generic mapper retains the inferred converter type argument`() {
        // Given
        val source = OpenOverloadSource(amount = 7)

        // When
        val target = source.asOpenOverloadTarget()

        // Then
        assertEquals(expected = 700L, actual = target.amount)
    }

    @Test
    fun `test bounded generic overload remains more specific than unconstrained generic`() {
        // Given
        val source = GenericOverloadSource(amount = 7)

        // When
        val target = source.asBoundedOverloadTarget()

        // Then
        assertEquals(expected = 700L, actual = target.amount)
    }

    @Test
    fun `test fixed parameter converter wins over optional and vararg overloads`() {
        // Given
        val source = DefaultArgumentOverloadSource(amount = 7)

        // When
        val target = source.asDefaultArgumentOverloadTarget()

        // Then
        assertEquals(expected = 700L, actual = target.amount)
    }

    @Test
    fun `test contextual overload without an available context cannot replace ordinary converter`() {
        // Given
        val source = WiderOverloadSource(amount = 7)

        // When
        val target = source.asUnavailableContextOverloadTarget()

        // Then
        assertEquals(expected = 700L, actual = target.amount)
    }

    @Test
    fun `test contextual converter wins over wider ordinary overload by input type`() {
        // Given
        val source = ContextOverloadSource(amount = 7)
        val scale = OverloadScale(multiplier = 300L)

        // When
        val target = with(scale) { source.asWiderContextOverloadTarget() }

        // Then
        assertEquals(expected = 2100L, actual = target.amount)
    }

    @Test
    fun `test model method cannot intercept a scalar converter`() {
        // Given
        val source = PriceSource(amount = 7, items = emptyList())

        // When
        val target = source.asPriceTarget()

        // Then
        assertEquals(expected = 700L, actual = target.amount)
    }

    @Test
    fun `test model method cannot intercept a collection element converter`() {
        // Given
        val source = PriceSource(amount = 0, items = listOf(2, 7))

        // When
        val target = source.asPriceTarget()

        // Then
        assertEquals(expected = listOf(200L, 700L), actual = target.items)
    }

    @Test
    fun `test model property cannot shadow the converter object for a scalar`() {
        // Given
        val source = ShadowedPriceSource(amount = 7, items = emptyList(), CentsConverter = WeeklyRates())

        // When
        val target = source.asPriceTarget()

        // Then
        assertEquals(expected = 700L, actual = target.amount)
    }

    @Test
    fun `test model property cannot shadow the converter object for collection elements`() {
        // Given
        val source = ShadowedPriceSource(amount = 0, items = listOf(2, 7), CentsConverter = WeeklyRates())

        // When
        val target = source.asPriceTarget()

        // Then
        assertEquals(expected = listOf(200L, 700L), actual = target.items)
    }

    @Test
    fun `test inherited property and occupied aliases preserve both converters`() {
        // Given
        val source = InheritedPriceSource(
            amount = 7,
            label = "Total",
            MappingCentsConverter2 = WeeklyRates(),
        )

        // When
        val target = source.asLabeledPriceTarget()

        // Then
        assertEquals(expected = 700L, actual = target.amount)
        assertEquals(expected = "Total (cents)", actual = target.label)
    }

    @Test
    fun `test runtime parameter cannot shadow the converter object`() {
        // Given
        val rates = WeeklyRates()
        val source = RuntimePriceSource(amount = 7)

        // When
        val target = source.asRuntimePriceTarget(CentsConverter = rates)

        // Then
        assertEquals(expected = 700L, actual = target.amount)
        assertEquals(expected = rates, actual = target.CentsConverter)
    }

    @Test
    fun `test context parameter cannot shadow the converter object`() {
        // Given
        val rates = WeeklyRates()
        val source = ContextPriceSource(amount = 7, items = listOf(2))

        // When
        val target = with(rates) { source.asPriceTarget() }

        // Then
        assertEquals(expected = 700L, actual = target.amount)
        assertEquals(expected = listOf(200L), actual = target.items)
    }

    @Test
    fun `test model property cannot shadow the outer qualifier of a nested converter`() {
        // Given
        val source = NestedPriceSource(amount = 7, PriceRules = WeeklyRates())

        // When
        val target = source.asNestedPriceTarget()

        // Then
        assertEquals(expected = 700L, actual = target.amount)
    }

    @Test
    fun `test override with inherited default cannot intercept the annotated converter`() {
        // Given
        val source = InheritedDefaultSource(amount = 7)

        // When
        val direct = InheritedDefaultConverter.scale(amount = source.amount)
        val target = source.asDefaultArgumentOverloadTarget()

        // Then
        assertEquals(expected = 49L, actual = direct)
        assertEquals(expected = 700L, actual = target.amount)
    }
}
