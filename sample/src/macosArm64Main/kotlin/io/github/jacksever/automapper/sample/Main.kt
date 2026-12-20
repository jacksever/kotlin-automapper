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

package io.github.jacksever.automapper.sample

import io.github.jacksever.automapper.sample.orders.api.OrderDto
import io.github.jacksever.automapper.sample.orders.demo.runOrderDemo
import io.github.jacksever.automapper.sample.orders.domain.Currency
import io.github.jacksever.automapper.sample.orders.domain.Order
import io.github.jacksever.automapper.sample.orders.mapper.asOrder

/**
 * Calls the shared generated order mapper directly from macosArm64Main.
 */
internal fun mapOrderInMacos(response: OrderDto, currency: Currency): Order = with(currency) {
    response.asOrder()
}

/**
 * Runs the common and macosArm64Main order mappings and prints their results.
 */
fun main() {
    runOrderDemo(platform = "macosArm64Main", mapOnPlatform = ::mapOrderInMacos)
}
