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
 * Payment response whose variants and fields use API-specific names.
 */
internal sealed interface PaymentDto {

    /**
     * Successful card authorization returned by the payment provider.
     */
    data class Authorized(
        val lastFour: String,
        val transactionId: String,
    ) : PaymentDto

    /**
     * Failed authorization with the provider's error code and explanation.
     */
    data class Declined(
        val code: String,
        val message: String,
    ) : PaymentDto

    /**
     * Payment for which an authorization result is not yet available.
     */
    data object Pending : PaymentDto
}
