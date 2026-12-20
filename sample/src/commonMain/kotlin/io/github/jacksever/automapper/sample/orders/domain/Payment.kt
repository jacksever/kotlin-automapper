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

/**
 * Payment state exposed to shared business logic.
 */
internal sealed interface Payment {

    /**
     * Authorized card payment with the transaction reference and masked card suffix.
     */
    data class Card(
        val lastFour: String,
        val reference: String,
    ) : Payment

    /**
     * Rejected payment with a reason suitable for further application handling.
     */
    data class Failed(
        val reasonCode: String,
        val description: String,
    ) : Payment

    /**
     * Payment awaiting authorization.
     */
    data object Pending : Payment
}
