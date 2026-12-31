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
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSDeclaration
import com.google.devtools.ksp.symbol.KSPropertyDeclaration
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.extension.isAccessibleFrom
import io.github.jacksever.automapper.processor.extension.isPublicApi

/**
 * Checks the declarations a generated extension accesses in one mapping direction.
 *
 * @property packageName package containing the generated file
 * @property isPublicInline whether the generated body must use public API declarations
 */
internal class ModelAccessValidator(
    private val packageName: String,
    private val isPublicInline: Boolean,
) {

    /**
     * The receiver must be visible, but reading an existing instance never calls its constructor.
     */
    fun validateSource(source: KSClassDeclaration) {
        validateType(type = source) { reason, hint ->
            throw MappingException(
                message = "Cannot use source type '${source.qualifiedName?.asString()}': $reason",
                hint = hint,
            )
        }
    }

    /**
     * Reports inaccessible constructors consistently for root and nested targets.
     */
    fun validateTarget(target: KSClassDeclaration) {
        validateTarget(target = target) { reason, hint ->
            throw MappingException(
                message = "Cannot construct '${target.qualifiedName?.asString()}': $reason",
                hint = hint,
            )
        }
    }

    /**
     * Allows sealed mappings to identify both leaves in their diagnostic.
     * Singleton references only require access to the object and its owners.
     */
    fun validateTarget(
        target: KSClassDeclaration,
        reject: (reason: String, hint: String) -> Nothing,
    ) {
        validateType(type = target, reject = reject)

        if (target.classKind == ClassKind.OBJECT) return

        target.primaryConstructor?.let { constructor ->
            checkAccess(symbol = constructor, label = "the primary constructor", reject = reject)
        }
    }

    /**
     * Checks only the selected property. A restricted setter does not prevent reading its value.
     */
    fun validateRead(property: KSPropertyDeclaration) {
        checkAccess(symbol = property, label = "the property") { reason, hint ->
            throw MappingException(
                message = "Cannot read '${property.qualifiedName?.asString()}': $reason",
                hint = hint,
            )
        }
    }

    /**
     * A public nested type can still be hidden by an enclosing declaration.
     */
    private fun validateType(
        type: KSClassDeclaration,
        reject: (reason: String, hint: String) -> Nothing,
    ) {
        generateSequence<KSDeclaration>(seed = type) { owner -> owner.parentDeclaration }
            .forEach { owner ->
                checkAccess(
                    symbol = owner,
                    reject = reject,
                    label = "type '${owner.simpleName.asString()}'",
                )
            }
    }

    /**
     * Public inline bodies must also be callable from outside the mapper module.
     */
    private fun checkAccess(
        symbol: KSDeclaration,
        label: String,
        reject: (reason: String, hint: String) -> Nothing,
    ) {
        if (!symbol.isAccessibleFrom(packageName = packageName)) {
            val visibility = symbol.getVisibility().name.lowercase()
            val hint = if (symbol is KSPropertyDeclaration) {
                "Expose a readable property or use PropertyMapping to select an accessible one."
            } else {
                "Make $label accessible to the mapper or write an explicit mapping function."
            }

            reject("$label is $visibility and inaccessible from the generated file", hint)
        }

        if (isPublicInline && !symbol.isPublicApi()) {
            reject(
                "a public inline mapping cannot access $label",
                "Use public declarations, mark internal ones with @PublishedApi or use an internal mapper module.",
            )
        }
    }
}
