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

/**
 * Supplies scalar and container values whose Int type can select an unannotated overload.
 */
internal data class OverloadedSource(
    val amount: Int,
    val optional: Int?,
    val items: List<Int>,
    val totals: Map<Int, Int>,
)

/**
 * Receives values scaled by the annotated Number converter.
 */
internal data class OverloadedTarget(
    val amount: Long,
    val optional: Long?,
    val items: List<Long>,
    val totals: Map<Long, Long>,
)

/**
 * Supplies an optional amount to a required target with a runtime fallback.
 */
internal data class OverloadedFallbackSource(val amount: Int?)

/**
 * Receives a converted amount or the runtime fallback when the source is null.
 */
internal data class OverloadedFallbackTarget(val amount: Long)

/**
 * Supplies an Int to a converter inherited from a superclass.
 */
internal data class InheritedOverloadSource(val amount: Int)

/**
 * Receives the result of the inherited annotated converter.
 */
internal data class InheritedOverloadTarget(val amount: Long)

/**
 * Supplies an Int to a generic annotated converter beside a concrete overload.
 */
internal data class GenericOverloadSource(val amount: Int)

/**
 * Receives the result of the generic annotated converter.
 */
internal data class GenericOverloadTarget(val amount: Long)

/**
 * Supplies an Int to an annotated converter with an implicit dependency.
 */
internal data class ContextOverloadSource(val amount: Int)

/**
 * Receives the result computed with the caller's scale.
 */
internal data class ContextOverloadTarget(val amount: Long)

/**
 * Supplies the multiplier required by the contextual converter.
 */
internal data class OverloadScale(val multiplier: Long)

/**
 * Supplies an Int where the annotated overload is more specific than an Any overload.
 */
internal data class WiderOverloadSource(val amount: Int)

/**
 * Receives the result of a safely distinguishable overload.
 */
internal data class WiderOverloadTarget(val amount: Long)

/**
 * Supplies null or a value to a nullable annotated overload.
 */
internal data class NullableOverloadSource(val amount: Int?)

/**
 * Receives either the converted amount or the converter's own null representation.
 */
internal data class NullableOverloadTarget(val amount: Long)

/**
 * Retains a mapper type parameter while calling a generic converter.
 */
internal data class OpenOverloadSource<T : Number>(val amount: T)

/**
 * Receives a converted amount from an open generic source.
 */
internal data class OpenOverloadTarget(val amount: Long)

/**
 * Receives the result of the more specific bounded generic overload.
 */
internal data class BoundedOverloadTarget(val amount: Long)

/**
 * Supplies a value beside overloads with extra optional arguments.
 */
internal data class DefaultArgumentOverloadSource(val amount: Int)

/**
 * Receives the result from the single fixed parameter converter.
 */
internal data class DefaultArgumentOverloadTarget(val amount: Long)

/**
 * Receives an ordinary conversion without introducing a context required by another overload.
 */
internal data class UnavailableContextOverloadTarget(val amount: Long)

/**
 * Receives the result from a contextual overload with a more specific ordinary input.
 */
internal data class WiderContextOverloadTarget(val amount: Long)

/**
 * Exposes a model method that competes with the imported converter.
 */
internal data class PriceSource(
    val amount: Int,
    val items: List<Int>,
) {

    /**
     * Calculates a weekly amount from a daily rate.
     */
    fun scale(amount: Int): Long = amount * 7L
}

/**
 * Receives prices in cents for both the total and individual items.
 */
internal data class PriceTarget(
    val amount: Long,
    val items: List<Long>,
)

/**
 * Calculates weekly totals using the same signature as the registered converter.
 */
internal class WeeklyRates {

    /**
     * Converts a daily rate to a weekly total.
     */
    fun scale(amount: Int): Long = amount * 7L
}

/**
 * Exposes a property whose name matches the registered converter object.
 */
internal data class ShadowedPriceSource(
    val amount: Int,
    val items: List<Int>,
    val CentsConverter: WeeklyRates,
)

/**
 * Supplies a rate through a property inherited by the mapping receiver.
 */
internal interface RateProvider {
    val CentsConverter: WeeklyRates
        get() = WeeklyRates()
}

/**
 * Reserves the second alias while a second converter already owns the first.
 */
internal data class InheritedPriceSource(
    val amount: Int,
    val label: String,
    val MappingCentsConverter2: WeeklyRates,
) : RateProvider

/**
 * Receives values from two distinct converter objects.
 */
internal data class LabeledPriceTarget(
    val amount: Long,
    val label: String,
)

/**
 * Supplies an amount while the caller provides the rate separately.
 */
internal data class RuntimePriceSource(val amount: Int)

/**
 * Keeps the caller's rate alongside the converted amount.
 */
internal data class RuntimePriceTarget(
    val amount: Long,
    val CentsConverter: WeeklyRates,
)

/**
 * Supplies prices in a mapping with a named context parameter.
 */
internal data class ContextPriceSource(
    val amount: Int,
    val items: List<Int>,
)

/**
 * Hides the outer qualifier of a nested converter.
 */
internal data class NestedPriceSource(
    val amount: Int,
    val PriceRules: WeeklyRates,
)

/**
 * Receives the result of the nested converter.
 */
internal data class NestedPriceTarget(val amount: Long)

/**
 * Supplies an integer accepted by both the converter and its narrower overload.
 */
internal data class InheritedDefaultSource(val amount: Int)
