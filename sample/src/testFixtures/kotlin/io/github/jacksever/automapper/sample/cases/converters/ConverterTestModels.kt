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

package io.github.jacksever.automapper.sample.cases.converters

import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * Used for testing custom type converters with [Instant]
 */
data class InstantConverterSource(val id: Int, val createdAt: Instant)

/**
 * Used for testing custom type converters with [Instant]
 */
data class InstantConverterTarget(val id: Int, val createdAt: Long)

/**
 * Used for testing local vs. global converter priority
 */
data class PrioritySource(val id: Int, val createdAt: Instant)

/**
 * Used for testing local vs. global converter priority
 */
data class PriorityTarget(val id: Int, val createdAt: Long)

/**
 * Used for testing custom type converters with [Uuid]
 */
data class ReversibleWithConverterSource(val id: Int, val uuid: Uuid)

/**
 * Used for testing custom type converters with [Uuid]
 */
data class ReversibleWithConverterTarget(val id: Int, val uuid: String)

/**
 * Used for testing converter mapping from a non-nullable property to a nullable property
 */
data class NonNullToNullableConverterSource(val uuid: Uuid)

/**
 * Used for testing converter mapping from a non-nullable property to a nullable property
 */
data class NonNullToNullableConverterTarget(val uuid: String?)

/**
 * Used for testing converter mapping from a nullable property to a non-nullable property
 */
data class NullableToNonNullConverterSource(val uuid: Uuid?)

/**
 * Used for testing converter mapping from a nullable property to a non-nullable property
 */
data class NullableToNonNullConverterTarget(val uuid: String)

/**
 * Used for testing converter mapping between nullable properties
 */
data class NullableToNullableConverterSource(val uuid: Uuid?)

/**
 * Used for testing converter mapping between nullable properties
 */
data class NullableToNullableConverterTarget(val uuid: String?)

/**
 * Used for testing converter mapping between non-nullable properties
 */
data class NonNullToNonNullConverterSource(val uuid: Uuid)

/**
 * Used for testing converter mapping between non-nullable properties
 */
data class NonNullToNonNullConverterTarget(val uuid: String)

/**
 * Used for testing module-level converter selection
 */
data class GlobalPrioritySource(val createdAt: Instant)

/**
 * Used for testing module-level converter selection
 */
data class GlobalPriorityTarget(val createdAt: Long)

/**
 * Used for testing that Unit remains a valid converter input
 */
data class UnitInputSource(val value: Unit)

/**
 * Used for testing that Unit remains a valid converter input
 */
data class UnitInputTarget(val value: String)

/**
 * Used for testing valid converter results named Unit or containing Unit
 */
data class UnitConverterSource(val value: Int)

/**
 * Used for testing a user-defined return type named Unit
 */
data class CustomUnitTarget(val value: Unit) {

    /**
     * A user-defined result type distinct from kotlin.Unit
     */
    data class Unit(val value: Int)
}

/**
 * Used for testing a collection result containing Unit elements
 */
data class UnitCollectionTarget(val value: List<Unit>)

/**
 * Supplies a value accepted by both Number and Comparable<Int>.
 */
data class ConverterPrioritySource(val value: Int)

/**
 * Captures the result when Number precedes Comparable<Int>.
 */
data class NumberPriorityTarget(val value: Long)

/**
 * Captures the result when Comparable<Int> precedes Number.
 */
data class ComparablePriorityTarget(val value: Long)
