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

package io.github.jacksever.automapper.sample.orders.api

/**
 * Order response received from a store API.
 *
 * Prices use minor currency units; the currency is supplied by the caller when mapping.
 */
internal data class OrderDto(
    val note: String?,
    val orderId: String,
    val totalMinor: Long,
    val placedAtMillis: Long,
    val customerName: String?,
    val status: OrderStatusDto,
    val lines: List<OrderLineDto>,
)

/**
 * Purchased product with its quantity and unit price in minor currency units.
 */
internal data class OrderLineDto(
    val sku: String,
    val quantity: Int,
    val unitPriceMinor: Long,
)

/**
 * Delivery states used by the API, including its transport-specific IN_TRANSIT name.
 */
internal enum class OrderStatusDto {
    NEW,
    PAID,
    IN_TRANSIT,
    DELIVERED,
    CANCELLED,
    ;
}
