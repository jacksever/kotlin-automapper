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

package io.github.jacksever.automapper.sample.orders.converter

import io.github.jacksever.automapper.annotation.AutoConverter
import io.github.jacksever.automapper.sample.orders.domain.Currency
import io.github.jacksever.automapper.sample.orders.domain.Money
import io.github.jacksever.automapper.sample.orders.domain.OrderId
import io.github.jacksever.automapper.sample.orders.domain.ProductSku
import kotlin.time.Instant

/**
 * Conversions shared by the order mapper and its nested line mapper.
 */
internal object OrderConverters {

    /**
     * Wraps an API order identifier in its domain type.
     */
    @AutoConverter
    fun toOrderId(value: String): OrderId = OrderId(value = value)

    /**
     * Wraps an API product identifier in its domain type.
     */
    @AutoConverter
    fun toProductSku(value: String): ProductSku = ProductSku(value = value)

    /**
     * Associates a minor-unit amount with the currency supplied by the caller.
     */
    @AutoConverter
    context(currency: Currency)
    fun toMoney(value: Long): Money = Money(minorUnits = value, currency = currency)

    /**
     * Interprets an API timestamp as milliseconds since the Unix epoch.
     */
    @AutoConverter
    fun toInstant(value: Long): Instant = Instant.fromEpochMilliseconds(epochMilliseconds = value)
}
