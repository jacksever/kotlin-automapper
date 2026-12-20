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

package io.github.jacksever.automapper.sample.orders.demo

import io.github.jacksever.automapper.sample.orders.OrderReader
import io.github.jacksever.automapper.sample.orders.api.ApiPage
import io.github.jacksever.automapper.sample.orders.api.OrderDto
import io.github.jacksever.automapper.sample.orders.api.PaymentDto
import io.github.jacksever.automapper.sample.orders.api.StockDto
import io.github.jacksever.automapper.sample.orders.domain.Currency
import io.github.jacksever.automapper.sample.orders.domain.Order

/**
 * Prints shared mappings and compares the common and direct platform calls in one process.
 *
 * [mapOnPlatform] calls the generated extension from the source set named by [platform].
 */
internal fun runOrderDemo(platform: String, mapOnPlatform: (OrderDto, Currency) -> Order) {
    val response = sampleOrderDto()
    val currency = Currency(code = "EUR")
    val reader = OrderReader(currency = currency)
    val commonOrder = reader.readOrder(response = response)
    val platformOrder = mapOnPlatform(response, currency)

    check(commonOrder == platformOrder) { "commonMain and $platform produced different orders" }
    println("commonMain: $commonOrder")
    println("$platform: $platformOrder")
    println("Common and platform calls produced the same order.")
    println("Page: ${reader.readPage(response = ApiPage(data = listOf(response), nextCursor = null))}")
    println("Payment: ${reader.readPayment(response = PaymentDto.Authorized(transactionId = "TX-42", lastFour = "4242"))}")
    println("Stock: ${reader.readStock(response = StockDto(warehouses = mapOf("101" to listOf(3, null))))}")
}
