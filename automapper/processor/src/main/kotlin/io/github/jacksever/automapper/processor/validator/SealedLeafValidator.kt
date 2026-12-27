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

package io.github.jacksever.automapper.processor.validator

import com.google.devtools.ksp.getVisibility
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSDeclaration
import com.google.devtools.ksp.symbol.Modifier
import com.squareup.kotlinpoet.ksp.toTypeName
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.extension.isAccessibleFrom
import io.github.jacksever.automapper.processor.extension.isPublicApi
import io.github.jacksever.automapper.processor.model.MappingContext
import io.github.jacksever.automapper.processor.model.MappingType

/**
 * Validates a matched pair after generic filtering and leaf renaming.
 * Only the destination of the current mapping direction needs to be constructible.
 *
 * @property source leaf matched by the generated when branch
 * @property target leaf referenced or constructed by the branch
 * @property context generated function scope and visibility
 */
internal class SealedLeafValidator(
    private val source: MappingType,
    private val target: MappingType,
    private val context: MappingContext,
) {

    /**
     * Checks the selected singleton or constructor before the builder renders the branch.
     */
    fun validate() {
        validateKinds()

        generateSequence<KSDeclaration>(seed = target.declaration) { owner ->
            owner.parentDeclaration
        }.forEach { owner ->
            checkAccess(symbol = owner, label = "type '${owner.simpleName.asString()}'")
        }

        if (target.declaration.classKind != ClassKind.OBJECT) validateConstructor()
    }

    /**
     * Prevents singleton references from being substituted for constructor calls in either direction.
     */
    private fun validateKinds() {
        val sourceKind = source.declaration.classKind
        val targetKind = target.declaration.classKind
        val sourceIsObject = sourceKind == ClassKind.OBJECT
        val targetIsObject = targetKind == ClassKind.OBJECT

        if (sourceIsObject == targetIsObject) return

        throw MappingException(
            message = "Incompatible sealed leaf mapping from ${sourceKind.name.lowercase()} '${source.displayName()}' " +
                    "to ${targetKind.name.lowercase()} '${target.displayName()}'",
            hint = "Map objects to objects and classes to classes, or write an explicit mapping function.",
        )
    }

    /**
     * Checks the target kind before constructor visibility so enum and abstract leaves report the underlying cause.
     */
    private fun validateConstructor() {
        val declaration = target.declaration
        val concreteHint = "Select a concrete target class or write an explicit mapping function."

        when {
            declaration.classKind == ClassKind.ENUM_CLASS -> reject(
                reason = "an enum requires an explicit entry",
                hint = "Select an enum entry explicitly in a Kotlin when expression.",
            )

            declaration.classKind != ClassKind.CLASS -> reject(
                reason = "the target is an ${declaration.classKind.name.lowercase()} and cannot be instantiated",
                hint = concreteHint,
            )

            Modifier.ABSTRACT in declaration.modifiers -> reject(
                reason = "an abstract class cannot be instantiated",
                hint = concreteHint,
            )

            Modifier.INNER in declaration.modifiers -> reject(
                reason = "an inner class requires an enclosing instance",
                hint = concreteHint,
            )
        }

        val constructor = declaration.primaryConstructor ?: reject(
            reason = "the target class has no primary constructor",
            hint = "Declare a primary constructor with named parameters or map the leaf explicitly.",
        )

        checkAccess(symbol = constructor, label = "the primary constructor")
    }

    /**
     * Checks one declaration from the generated extension's package and inline scope.
     */
    private fun checkAccess(symbol: KSDeclaration, label: String) {
        if (!symbol.isAccessibleFrom(packageName = context.function.packageName.asString())) {
            reject(
                reason = "$label is ${symbol.getVisibility().name.lowercase()} and inaccessible from the generated file",
                hint = "Make $label accessible to the mapper or write an explicit mapping function.",
            )
        }

        if (context.isPublicInline && !symbol.isPublicApi()) {
            reject(
                reason = "a public inline mapping cannot access $label",
                hint = "Use public declarations, mark internal ones with @PublishedApi or use an internal mapper module.",
            )
        }
    }

    /**
     * Identifies both matched types, including substitutions and the actual mapping direction.
     */
    private fun reject(reason: String, hint: String): Nothing {
        val destination = target.displayName()

        throw MappingException(
            message = "Cannot map sealed leaf to '$destination': $reason",
            details = "Sealed leaf: ${source.displayName()} -> $destination",
            hint = hint,
        )
    }

    /**
     * Renders a qualified leaf type in the mapper's generic scope.
     */
    private fun MappingType.displayName(): String =
        type.toTypeName(typeParamResolver = context.typeParameters).toString()
}
