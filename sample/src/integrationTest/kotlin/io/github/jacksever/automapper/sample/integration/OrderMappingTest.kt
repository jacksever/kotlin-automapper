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

import io.github.jacksever.automapper.sample.orders.OrderReader
import io.github.jacksever.automapper.sample.orders.api.ApiPage
import io.github.jacksever.automapper.sample.orders.api.OrderStatusDto
import io.github.jacksever.automapper.sample.orders.api.PaymentDto
import io.github.jacksever.automapper.sample.orders.api.StockDto
import io.github.jacksever.automapper.sample.orders.demo.sampleOrderDto
import io.github.jacksever.automapper.sample.orders.domain.Currency
import io.github.jacksever.automapper.sample.orders.domain.OrderStatus
import io.github.jacksever.automapper.sample.orders.domain.Page
import io.github.jacksever.automapper.sample.orders.domain.Payment
import io.github.jacksever.automapper.sample.orders.mapper.asOrderStatus
import io.github.jacksever.automapper.sample.orders.mapper.asOrderStatusDto
import io.github.jacksever.automapper.sample.orders.mapper.asPaymentDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Verifies shared order mappings on JVM, Node.js, iOS, and macOS.
 */
internal class OrderMappingTest {

    @Test
    fun `test order mapping with nested items and defaults`() {
        // Given
        val source = sampleOrderDto()
        val reader = OrderReader(currency = Currency(code = "EUR"))

        // When
        val target = reader.readOrder(response = source)

        // Then
        assertEquals(expected = expectedOrder(), actual = target)
    }

    @Test
    fun `test renamed delivery status in both directions`() {
        // Given
        val source = OrderStatusDto.IN_TRANSIT
        val target = OrderStatus.SHIPPED

        // When
        val forward = source.asOrderStatus()
        val reverse = target.asOrderStatusDto()

        // Then
        assertEquals(expected = OrderStatus.SHIPPED, actual = forward)
        assertEquals(expected = OrderStatusDto.IN_TRANSIT, actual = reverse)
    }

    @Test
    fun `test renamed sealed payment variants and properties`() {
        // Given
        val reader = OrderReader(currency = Currency(code = "EUR"))
        val authorized = PaymentDto.Authorized(transactionId = "TX-42", lastFour = "4242")
        val declined = PaymentDto.Declined(code = "insufficient_funds", message = "Try another card")
        val pending = PaymentDto.Pending

        // When
        val card = reader.readPayment(response = authorized)
        val failed = reader.readPayment(response = declined)
        val waiting = reader.readPayment(response = pending)
        val reversed = card.asPaymentDto()

        // Then
        assertEquals(expected = Payment.Card(reference = "TX-42", lastFour = "4242"), actual = card)
        assertEquals(
            expected = Payment.Failed(reasonCode = "insufficient_funds", description = "Try another card"),
            actual = failed,
        )
        assertEquals(expected = Payment.Pending, actual = waiting)
        assertEquals(expected = authorized, actual = reversed)
    }

    @Test
    fun `test stock mapping creates independent nested mutable containers`() {
        // Given
        val source = StockDto(warehouses = mapOf("101" to listOf(3, null), "102" to emptyList()))
        val reader = OrderReader(currency = Currency(code = "EUR"))

        // When
        val target = reader.readStock(response = source)
        val initialStock = target.stockByWarehouse.mapValues { entry -> entry.value.toList() }
        target.stockByWarehouse.getValue(key = 101L).add(element = 8L)
        target.stockByWarehouse[103L] = mutableListOf(5L)

        // Then
        assertEquals(expected = mapOf(101L to listOf(3L, null), 102L to emptyList()), actual = initialStock)
        assertEquals(expected = listOf(3L, null, 8L), actual = target.stockByWarehouse.getValue(key = 101L).toList())
        assertEquals(expected = listOf<Long?>(5L), actual = target.stockByWarehouse.getValue(key = 103L).toList())
        assertEquals(expected = mapOf("101" to listOf(3, null), "102" to emptyList()), actual = source.warehouses)
    }

    @Test
    fun `test generic page mapping propagates context to nested orders`() {
        // Given
        val source = ApiPage(data = listOf(sampleOrderDto()), nextCursor = null)
        val reader = OrderReader(currency = Currency(code = "EUR"))

        // When
        val target = reader.readPage(response = source)

        // Then
        assertEquals(expected = Page(items = listOf(expectedOrder()), nextCursor = null), actual = target)
        assertNull(actual = target.nextCursor)
    }

    @Test
    fun `test caller currency reaches totals and nested prices independently`() {
        // Given
        val source = sampleOrderDto()
        val euroReader = OrderReader(currency = Currency(code = "EUR"))
        val dollarReader = OrderReader(currency = Currency(code = "USD"))

        // When
        val euroOrder = euroReader.readOrder(response = source)
        val dollarOrder = dollarReader.readOrder(response = source)

        // Then
        assertEquals(expected = expectedOrder(currency = Currency(code = "EUR")), actual = euroOrder)
        assertEquals(expected = expectedOrder(currency = Currency(code = "USD")), actual = dollarOrder)
    }
}
