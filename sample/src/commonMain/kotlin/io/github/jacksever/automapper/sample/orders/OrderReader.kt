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

package io.github.jacksever.automapper.sample.orders

import io.github.jacksever.automapper.sample.orders.api.ApiPage
import io.github.jacksever.automapper.sample.orders.api.OrderDto
import io.github.jacksever.automapper.sample.orders.api.PaymentDto
import io.github.jacksever.automapper.sample.orders.api.StockDto
import io.github.jacksever.automapper.sample.orders.domain.Currency
import io.github.jacksever.automapper.sample.orders.domain.Inventory
import io.github.jacksever.automapper.sample.orders.domain.Order
import io.github.jacksever.automapper.sample.orders.domain.Page
import io.github.jacksever.automapper.sample.orders.domain.Payment
import io.github.jacksever.automapper.sample.orders.mapper.asInventory
import io.github.jacksever.automapper.sample.orders.mapper.asOrder
import io.github.jacksever.automapper.sample.orders.mapper.asPage
import io.github.jacksever.automapper.sample.orders.mapper.asPayment

/**
 * Maps API responses at the boundary of shared business logic.
 *
 * The same generated extensions are also callable directly from platform source sets.
 * [currency] supplies the context required for order totals and nested item prices.
 */
internal class OrderReader(private val currency: Currency) {

    /**
     * Reads an order using the currency selected for this reader.
     */
    fun readOrder(response: OrderDto): Order = with(currency) { response.asOrder() }

    /**
     * Reads a generic page and maps each nested order with the same currency context.
     */
    fun readPage(response: ApiPage<OrderDto>): Page<Order> = with(currency) { response.asPage() }

    /**
     * Reads any supported payment variant, including pending payments.
     */
    fun readPayment(response: PaymentDto): Payment = response.asPayment()

    /**
     * Reads an independently editable stock snapshot from nested read-only containers.
     */
    fun readStock(response: StockDto): Inventory = response.asInventory()
}
