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

package io.github.jacksever.automapper.sample.cases.dataclasses

/**
 * Used for simple 1-to-1 mapping test
 */
data class SimpleSource(val id: Int, val name: String)

/**
 * Used for simple 1-to-1 mapping test
 */
data class SimpleTarget(val id: Int, val name: String)

/**
 * Used for testing property renaming
 */
data class RenameSource(val sourceId: Int, val sourceName: String)

/**
 * Used for testing property renaming
 */
data class RenameTarget(val targetId: Int, val targetName: String)

/**
 * Used for testing a complex case combining multiple features
 */
data class ComplexSource(val legacyId: String, val content: String?, val statusNum: Int)

/**
 * Used for testing a complex case combining multiple features
 */
data class ComplexTarget(val id: Long, val content: String, val statusText: String)

/**
 * Used for testing reversible mapping with property renaming
 */
data class ReversibleSource(val originalId: Int, val name: String)

/**
 * Used for testing reversible mapping with property renaming
 */
data class ReversibleTarget(val mappedId: Int, val name: String)

/**
 * Used for testing missing constructor arguments
 */
data class MissingConstructorValueSource(val id: Int)

/**
 * Used for testing constructor defaults and missing nullable arguments
 */
data class ConstructorDefaultsTarget(val id: Int, val title: String = "Untitled", val note: String?)

/**
 * Used for testing matching source values and constructor defaults
 */
data class PresentConstructorValueSource(val id: Int, val title: String)

/**
 * Used for testing nullable source values and constructor defaults
 */
data class NullableConstructorValueSource(val id: Int, val title: String?)

/**
 * Used for testing extra source properties
 */
data class ExtraPropertySource(val id: Int, val extra: String)

/**
 * Used for testing that only primary constructor properties are mapped
 */
data class BodyPropertyTarget(val id: Int) {
    val extra: String = "initializer"
}

/**
 * Exposes an identifier while keeping the constructor and email address private.
 */
@ConsistentCopyVisibility
internal data class Account private constructor(
    val id: Int,
    private val email: String,
) {

    /**
     * Provides the public entry point for account creation.
     */
    companion object {

        /**
         * Opens an account with the supplied identifier and email address.
         */
        fun open(id: Int, email: String): Account = Account(id = id, email = email)
    }
}

/**
 * Accepts an identifier through the constructor and keeps the property private.
 */
internal data class AccountSummary(private val id: Int) {

    /**
     * Displays the identifier supplied to the constructor.
     */
    val label: String = "Account #$id"
}
