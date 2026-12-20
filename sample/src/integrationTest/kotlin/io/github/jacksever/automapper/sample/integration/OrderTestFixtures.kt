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

package io.github.jacksever.automapper.sample.integration

import io.github.jacksever.automapper.sample.orders.domain.Currency
import io.github.jacksever.automapper.sample.orders.domain.Money
import io.github.jacksever.automapper.sample.orders.domain.Order
import io.github.jacksever.automapper.sample.orders.domain.OrderId
import io.github.jacksever.automapper.sample.orders.domain.OrderLine
import io.github.jacksever.automapper.sample.orders.domain.OrderStatus
import io.github.jacksever.automapper.sample.orders.domain.ProductSku
import kotlin.time.Instant

/**
 * Defines the expected sample order independently of generated mapping functions.
 */
internal fun expectedOrder(currency: Currency = Currency(code = "EUR")): Order = Order(
    id = OrderId(value = "ORD-1042"),
    note = null,
    total = Money(minorUnits = 4998L, currency = currency),
    customer = "Guest",
    placedAt = Instant.fromEpochMilliseconds(epochMilliseconds = 1234L),
    status = OrderStatus.SHIPPED,
    items = listOf(
        OrderLine(
            quantity = 2L,
            sku = ProductSku(value = "KB-01"),
            unitPrice = Money(minorUnits = 2499L, currency = currency),
        ),
    ),
)
