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

package io.github.jacksever.automapper.sample.orders.mapper

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.PropertyMapping
import io.github.jacksever.automapper.sample.orders.api.ApiPage
import io.github.jacksever.automapper.sample.orders.api.OrderDto
import io.github.jacksever.automapper.sample.orders.api.OrderLineDto
import io.github.jacksever.automapper.sample.orders.api.OrderStatusDto
import io.github.jacksever.automapper.sample.orders.api.PaymentDto
import io.github.jacksever.automapper.sample.orders.api.StockDto
import io.github.jacksever.automapper.sample.orders.converter.OrderConverters
import io.github.jacksever.automapper.sample.orders.domain.Currency
import io.github.jacksever.automapper.sample.orders.domain.Inventory
import io.github.jacksever.automapper.sample.orders.domain.Order
import io.github.jacksever.automapper.sample.orders.domain.OrderLine
import io.github.jacksever.automapper.sample.orders.domain.OrderStatus
import io.github.jacksever.automapper.sample.orders.domain.Page
import io.github.jacksever.automapper.sample.orders.domain.Payment

@AutoMapperModule(converters = [OrderConverters::class])
internal interface OrderMapperModule {

    @AutoMapper(
        reversible = false,
        propertyMappings = [
            PropertyMapping(from = "orderId", to = "id"),
            PropertyMapping(from = "customerName", to = "customer"),
            PropertyMapping(from = "lines", to = "items"),
            PropertyMapping(from = "placedAtMillis", to = "placedAt"),
            PropertyMapping(from = "totalMinor", to = "total"),
        ],
        defaultValues = [DefaultValue(property = "customer", value = "Guest")],
    )
    context(currency: Currency)
    fun orderMapper(source: OrderDto): Order

    @AutoMapper(
        reversible = false,
        propertyMappings = [PropertyMapping(from = "unitPriceMinor", to = "unitPrice")],
    )
    context(currency: Currency)
    fun lineMapper(source: OrderLineDto): OrderLine

    @AutoMapper(propertyMappings = [PropertyMapping(from = "IN_TRANSIT", to = "SHIPPED")])
    fun statusMapper(source: OrderStatusDto): OrderStatus

    @AutoMapper(
        propertyMappings = [
            PropertyMapping(from = "Authorized", to = "Card"),
            PropertyMapping(from = "transactionId", to = "reference"),
            PropertyMapping(from = "Declined", to = "Failed"),
            PropertyMapping(from = "code", to = "reasonCode"),
            PropertyMapping(from = "message", to = "description"),
        ],
    )
    fun paymentMapper(source: PaymentDto): Payment

    @AutoMapper(
        reversible = false,
        propertyMappings = [PropertyMapping(from = "data", to = "items")],
    )
    context(currency: Currency)
    fun pageMapper(source: ApiPage<OrderDto>): Page<Order>

    @AutoMapper(
        reversible = false,
        propertyMappings = [PropertyMapping(from = "warehouses", to = "stockByWarehouse")],
    )
    fun stockMapper(source: StockDto): Inventory
}
