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
 * Supplies one readable property for several explicit target assignments.
 */
internal data class SharedRuleSource(val name: String)

/**
 * Receives two copies of one source value in a one-way mapping.
 */
internal data class SharedRuleTarget(
    val login: String,
    val displayName: String,
)

/**
 * Supplies a nullable value for renaming with an inline fallback.
 */
internal data class FallbackRuleSource(val name: String?)

/**
 * Combines an explicit fallback with an independent constructor default.
 */
internal data class FallbackRuleTarget(
    val label: String = "Constructor",
    val displayName: String,
)

/**
 * Exposes an inherited property outside the source's primary constructor.
 */
internal open class RulePropertyBase {
    val name: String = "Inherited"
}

/**
 * Inherits a readable property used by an explicit rename.
 */
internal data class InheritedRuleSource(val id: Int) : RulePropertyBase()

/**
 * Receives an inherited value alongside an implicitly matched property.
 */
internal data class InheritedRuleTarget(
    val id: Int,
    val displayName: String,
)

/**
 * Supplies a generic value for a reversible property rename.
 */
internal data class GenericRuleSource<T>(val payload: T)

/**
 * Receives a generic value under a different property name.
 */
internal data class GenericRuleTarget<T>(val value: T)

/**
 * Supplies a concrete value for a mapping to a target type alias.
 */
internal data class AliasRuleSource(val payload: String)

/**
 * Names the concrete target without changing its constructor properties.
 */
internal typealias StringRuleTarget = GenericRuleTarget<String>

/**
 * Supplies two entries that intentionally share one target representation.
 */
internal enum class SourceRuleState {
    NEW,
    QUEUED,
    DONE,
    ;
}

/**
 * Receives the merged entries and one implicitly matched entry.
 */
internal enum class TargetRuleState {
    PENDING,
    DONE,
    ;
}

/**
 * Supplies constructor and object leaves for rules shared across a sealed hierarchy.
 */
internal sealed interface RuleSealedSource {

    /**
     * Supplies a value used only by the renamed class leaf.
     */
    data class Loaded(val label: String?) : RuleSealedSource

    /**
     * Maps without consuming the class leaf's property rules or defaults.
     */
    data object Idle : RuleSealedSource

    /**
     * Supplies only an identifier so the shared fallback can provide the name.
     */
    data class Pending(val id: Int) : RuleSealedSource
}

/**
 * Receives a variant rename, a property rename, and defaults scoped to one leaf.
 */
internal sealed interface RuleSealedTarget {

    /**
     * Receives the mapped value and a missing-property default.
     */
    data class Ready(
        val name: String,
        val note: String,
    ) : RuleSealedTarget

    /**
     * Matches by name without consuming unrelated property rules.
     */
    data object Idle : RuleSealedTarget

    /**
     * Receives the default name when the source has neither label nor name.
     */
    data class Pending(val id: Int, val name: String) : RuleSealedTarget
}

/**
 * Supplies flat properties for an explicitly renamed field and a nested constructor.
 */
internal data class NestedRuleSource(
    val city: String,
    val sourceId: Int,
)

/**
 * Receives a renamed root property and an independently constructed nested value.
 */
internal data class NestedRuleTarget(
    val key: Int,
    val address: RuleAddress,
)

/**
 * Receives a flat source property through recursive constructor mapping.
 */
internal data class RuleAddress(val city: String)

/**
 * Supplies generic and object leaves for shared constructor rules.
 */
internal sealed interface GenericRuleSealedSource<out T> {

    /**
     * Carries a generic property used by an explicit rename.
     */
    data class Value<T>(val label: T) : GenericRuleSealedSource<T>

    /**
     * Maps without applying the class leaf's rules.
     */
    data object Empty : GenericRuleSealedSource<Nothing>
}

/**
 * Receives generic values and a fallback on the matching class leaf.
 */
internal sealed interface GenericRuleSealedTarget<out T> {

    /**
     * Receives the renamed value and the missing-property default.
     */
    data class Value<T>(
        val name: T,
        val note: String,
    ) : GenericRuleSealedTarget<T>

    /**
     * Preserves the object variant independently of the generic class leaf.
     */
    data object Empty : GenericRuleSealedTarget<Nothing>
}
