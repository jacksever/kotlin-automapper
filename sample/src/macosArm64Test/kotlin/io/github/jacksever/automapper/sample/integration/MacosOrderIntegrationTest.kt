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

import io.github.jacksever.automapper.sample.mapOrderInMacos
import io.github.jacksever.automapper.sample.mapOrderInNative
import io.github.jacksever.automapper.sample.orders.OrderReader
import io.github.jacksever.automapper.sample.orders.demo.sampleOrderDto
import io.github.jacksever.automapper.sample.orders.domain.Currency
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Verifies calls to the shared generated mapper from commonMain, nativeMain, and macosArm64Main.
 */
internal class MacosOrderIntegrationTest {

    @Test
    fun `test common and platform calls use shared generated order mapper`() {
        // Given
        val source = sampleOrderDto()
        val currency = Currency(code = "EUR")
        val reader = OrderReader(currency = currency)

        // When
        val commonOrder = reader.readOrder(response = source)
        val nativeOrder = mapOrderInNative(response = source, currency = currency)
        val platformOrder = mapOrderInMacos(response = source, currency = currency)

        // Then
        assertEquals(expected = expectedOrder(), actual = commonOrder)
        assertEquals(expected = expectedOrder(), actual = nativeOrder)
        assertEquals(expected = expectedOrder(), actual = platformOrder)
    }
}
