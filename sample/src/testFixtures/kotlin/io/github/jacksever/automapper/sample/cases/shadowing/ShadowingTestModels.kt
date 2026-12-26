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

package io.github.jacksever.automapper.sample.cases.shadowing

/**
 * Exposes a member with the generated extension's name and deliberately different behavior.
 */
internal data class ShadowedSource(val id: Int) {

    /**
     * Adds an offset to distinguish member dispatch from the generated mapping.
     */
    fun asShadowedTarget(): ShadowedTarget = ShadowedTarget(id = id + 100)
}

/**
 * Receives either the original identifier or the model member's offset identifier.
 */
internal data class ShadowedTarget(val id: Int)

/**
 * Supplies a nested object whose mapping extension is shadowed by a member.
 */
internal data class ShadowedWrapperSource(val item: ShadowedSource)

/**
 * Receives the ordinary nested mapping call, which follows Kotlin member priority.
 */
internal data class ShadowedWrapperTarget(val item: ShadowedTarget)

/**
 * Receives a nested mapping explicitly delegated to the generated extension.
 */
internal data class ConvertedWrapperTarget(val item: ShadowedTarget)

/**
 * Exposes an incompatible member overload that must not shadow integer runtime arguments.
 */
internal data class RuntimeOverloadSource(val id: Int) {

    /**
     * Accepts a String while the generated mapper requires an Int fallback.
     */
    fun asRuntimeOverloadTarget(value: String): RuntimeOverloadTarget =
        RuntimeOverloadTarget(id = id + 100, value = value.length)
}

/**
 * Receives an integer supplied as a required runtime fallback.
 */
internal data class RuntimeOverloadTarget(
    val id: Int,
    val value: Int,
)

/**
 * Shadows only calls that omit the generated mapper's optional runtime parameter.
 */
internal data class OptionalSource(val id: Int) {

    /**
     * Handles the empty call independently of the generated optional fallback.
     */
    fun asOptionalTarget(): OptionalTarget = OptionalTarget(id = id + 100, value = 0)
}

/**
 * Receives the optional fallback when the generated extension is selected.
 */
internal data class OptionalTarget(
    val id: Int,
    val value: Int,
)

/**
 * Exposes a member whose type argument can be inferred as a common numeric supertype.
 */
internal data class GenericCommonSource(val id: Int) {

    /**
     * Accepts differently typed numeric arguments through one inferred type parameter.
     */
    fun <T : Number> asGenericCommonTarget(first: T, second: T): GenericCommonTarget =
        GenericCommonTarget(id = id + 100, first = first.toInt(), second = second.toDouble())
}

/**
 * Receives distinct numeric fallback types from the generated extension or generic member.
 */
internal data class GenericCommonTarget(
    val id: Int,
    val first: Int,
    val second: Double,
)
