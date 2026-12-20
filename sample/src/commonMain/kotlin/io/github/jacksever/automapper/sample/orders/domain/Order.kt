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

package io.github.jacksever.automapper.sample.orders.domain

import kotlin.jvm.JvmInline
import kotlin.time.Instant

/**
 * Order ready for shared business logic, independent of API field names.
 */
internal data class Order(
    val id: OrderId,
    val note: String?,
    val total: Money,
    val customer: String,
    val placedAt: Instant,
    val status: OrderStatus,
    val items: List<OrderLine>,
)

/**
 * Purchased item with a typed product identifier and currency-aware price.
 */
internal data class OrderLine(
    val quantity: Long,
    val sku: ProductSku,
    val unitPrice: Money,
)

/**
 * Store order identifier, kept distinct from arbitrary strings.
 */
@JvmInline
internal value class OrderId(val value: String)

/**
 * Product stock-keeping unit used by the domain model.
 */
@JvmInline
internal value class ProductSku(val value: String)

/**
 * Order states used by business logic across all platforms.
 */
internal enum class OrderStatus {
    NEW,
    PAID,
    SHIPPED,
    DELIVERED,
    CANCELLED,
    ;
}
