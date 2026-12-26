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

import io.github.jacksever.automapper.annotation.AutoConverter

/**
 * Places an unannotated Int overload beside the registered Number conversion.
 */
internal object OverloadedAmountConverter {

    @AutoConverter
    fun scale(amount: Number): Long = amount.toLong() * 100L

    fun scale(amount: Int): Long = amount * 7L
}

/**
 * Declares the inherited conversion used by the registered child object.
 */
internal open class InheritedAmountConverter<T : Number> {

    @AutoConverter
    fun scale(amount: T): Long = amount.toLong() * 100L
}

/**
 * Adds an unannotated overload without changing the registered inherited conversion.
 */
internal object InheritedOverloadedConverter : InheritedAmountConverter<Number>() {

    fun scale(amount: Int): Long = amount * 7L
}

/**
 * Requires the generator to preserve the generic function selected during inference.
 */
internal object GenericOverloadedConverter {

    @AutoConverter
    fun <T : Number> scale(amount: T): Long = amount.toLong() * 100L

    fun scale(amount: Int): Long = amount * 7L
}

/**
 * Requires both the annotated overload and its caller-provided context.
 */
internal object ContextOverloadedConverter {

    @AutoConverter
    context(scale: OverloadScale)
    fun scale(amount: Number): Long = amount.toLong() * scale.multiplier

    fun scale(amount: Int): Long = amount * 7L
}

/**
 * Keeps an ordinary broader overload that must remain valid alongside the converter.
 */
internal object WiderOverloadedConverter {

    @AutoConverter
    fun scale(amount: Number): Long = amount.toLong() * 100L

    fun scale(amount: Any): Long = -1L
}

/**
 * Handles null explicitly while an unannotated nullable overload remains available.
 */
internal object NullableOverloadedConverter {

    @AutoConverter
    fun scale(amount: Number?): Long = amount?.let { value -> value.toLong() * 100L } ?: 900L

    fun scale(amount: Int?): Long = amount?.let { value -> value * 7L } ?: -1L
}

/**
 * Preserves a bounded generic overload beside a less specific generic declaration.
 */
internal object BoundedOverloadedConverter {

    @AutoConverter
    fun <T : Number> scale(amount: T): Long = amount.toLong() * 100L

    fun <T> scale(amount: T): Long = -1L
}

/**
 * Adds optional and vararg alternatives without replacing the single fixed parameter.
 */
internal object DefaultArgumentOverloadedConverter {

    @AutoConverter
    fun scale(amount: Number): Long = amount.toLong() * 100L

    fun scale(amount: Number, multiplier: Long = 7L): Long = amount.toLong() * multiplier

    fun scale(vararg amounts: Number): Long = -1L
}

/**
 * Keeps a narrower contextual overload separate from the annotated Number conversion.
 */
internal object UnavailableContextOverloadedConverter {

    @AutoConverter
    fun scale(amount: Number): Long = amount.toLong() * 100L

    context(scale: OverloadScale)
    fun scale(amount: Int): Long = amount * scale.multiplier
}

/**
 * Keeps an annotated contextual overload more specific through its ordinary parameter.
 */
internal object WiderContextOverloadedConverter {

    @AutoConverter
    context(scale: OverloadScale)
    fun scale(amount: Number): Long = amount.toLong() * scale.multiplier

    fun scale(amount: Any): Long = -1L
}

/**
 * Converts whole units to cents using the same method name as the source model.
 */
internal object CentsConverter {

    @AutoConverter
    fun scale(amount: Int): Long = amount * 100L
}

/**
 * Occupies the first alias candidate for [CentsConverter].
 */
internal object MappingCentsConverter {

    /**
     * Adds the price unit to the display label.
     */
    @AutoConverter
    fun label(value: String): String = "$value (cents)"
}

/**
 * Groups price conversions under a shared qualifier.
 */
internal object PriceRules {

    /**
     * Converts a whole price to cents.
     */
    internal object Cents {

        @AutoConverter
        fun scale(amount: Int): Long = amount * 100L
    }
}

/**
 * Supplies a default multiplier that overrides inherit from the base declaration.
 */
internal open class BaseRates {

    open fun scale(amount: Int, multiplier: Int = 7): Long = amount.toLong() * multiplier
}

/**
 * Competes with an override that Kotlin can still call with one argument.
 */
internal object InheritedDefaultConverter : BaseRates() {

    override fun scale(amount: Int, multiplier: Int): Long = amount.toLong() * multiplier

    @AutoConverter
    fun scale(amount: Number): Long = amount.toLong() * 100L
}
