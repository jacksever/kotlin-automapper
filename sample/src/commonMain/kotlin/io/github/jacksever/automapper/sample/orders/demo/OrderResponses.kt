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

import io.github.jacksever.automapper.sample.orders.api.OrderDto
import io.github.jacksever.automapper.sample.orders.api.OrderLineDto
import io.github.jacksever.automapper.sample.orders.api.OrderStatusDto

/**
 * Creates a reproducible order response without a network dependency.
 *
 * The absent customer name exercises the configured fallback; the missing note stays null.
 */
internal fun sampleOrderDto(): OrderDto = OrderDto(
    note = null,
    orderId = "ORD-1042",
    totalMinor = 4998L,
    placedAtMillis = 1234L,
    customerName = null,
    status = OrderStatusDto.IN_TRANSIT,
    lines = listOf(
        OrderLineDto(
            sku = "KB-01",
            quantity = 2,
            unitPriceMinor = 2499L,
        ),
    ),
)
