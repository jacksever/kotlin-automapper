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

package io.github.jacksever.automapper.sample.cases.rules

/**
 * Supplies distinct values for an explicit exchange of property names.
 */
internal data class ReverseSwapSource(
    val last: String,
    val first: String,
)

/**
 * Receives explicitly exchanged values without an implicit competing assignment.
 */
internal data class ReverseSwapTarget(
    val last: String,
    val first: String,
)

/**
 * Supplies entries whose matching names are overridden by explicit swaps.
 */
internal enum class ReverseSwapStateSource {
    OLD,
    NEW,
    ;
}

/**
 * Receives the swapped entries with a uniquely defined inverse.
 */
internal enum class ReverseSwapStateTarget {
    OLD,
    NEW,
    ;
}

/**
 * Supplies one value intentionally copied into two fields by a one-way declaration.
 */
internal data class OneWayReverseSource(val name: String)

/**
 * Supports a separately declared reverse that explicitly chooses one of its fields.
 */
internal data class OneWayReverseTarget(
    val name: String,
    val displayName: String,
)

/**
 * Supplies an explicit and a same-named entry for an intentional one-way merge.
 */
internal enum class OneWayReverseStateSource {
    OLD,
    NEW,
    ;
}

/**
 * Uses one representation with a separately declared canonical reverse.
 */
internal enum class OneWayReverseStateTarget {
    NEW,
    ;
}

/**
 * Supplies the only constructor value used by a renamed target.
 */
internal data class ComputedReverseSource(val name: String)

/**
 * Exposes a same-named body property that is not populated by forward constructor mapping.
 */
internal data class ComputedReverseTarget(val displayName: String) {
    val name: String = "Computed"
}

/**
 * Supplies a renamed property alongside an implicitly matched numeric value.
 */
internal data class NumericReverseSource(
    val id: Int,
    val name: String,
)

/**
 * Allows numeric narrowing in the reverse direction without a name-assignment conflict.
 */
internal data class NumericReverseTarget(
    val id: Long,
    val label: String,
)

/**
 * Restricts same-named leaves to different concrete generic roots.
 */
internal sealed interface FilteredReverseSource<T> {

    /**
     * Supplies the only compatible leaf for an integer mapping.
     */
    data class Legacy(val value: Int) : FilteredReverseSource<Int>

    /**
     * Shares its name with the target leaf but is incompatible with the integer root.
     */
    data class Current(val value: String) : FilteredReverseSource<String>
}

/**
 * Receives a renamed compatible leaf while retaining its concrete generic argument.
 */
internal sealed interface FilteredReverseTarget<T> {

    /**
     * Receives the value from the compatible legacy source leaf.
     */
    data class Current<T>(val value: T) : FilteredReverseTarget<T>
}

/**
 * Supplies same-named properties in independent sealed receiver types.
 */
internal sealed interface ScopedReverseSource {

    /**
     * Supplies a property consumed by an explicit rename.
     */
    data class First(val name: String) : ScopedReverseSource

    /**
     * Supplies a property consumed by an implicit name match.
     */
    data class Second(val name: String) : ScopedReverseSource
}

/**
 * Keeps assignments from separate leaf pairs independent during reverse validation.
 */
internal sealed interface ScopedReverseTarget {

    /**
     * Receives the explicitly renamed property from the first source leaf.
     */
    data class First(val displayName: String) : ScopedReverseTarget

    /**
     * Receives the second leaf's name and exposes its alias for the shared reverse rule.
     */
    data class Second(val name: String) : ScopedReverseTarget {
        val displayName: String get() = name
    }
}

/**
 * Supplies a property for an explicit identity rule.
 */
internal data class IdentityReverseSource(val name: String)

/**
 * Receives an explicit identity assignment without introducing a second candidate.
 */
internal data class IdentityReverseTarget(val name: String)
