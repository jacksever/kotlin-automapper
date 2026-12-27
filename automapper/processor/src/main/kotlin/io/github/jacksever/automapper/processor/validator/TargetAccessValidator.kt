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
import io.github.jacksever.automapper.processor.extension.isAccessibleFrom
import io.github.jacksever.automapper.processor.extension.isPublicApi
import io.github.jacksever.automapper.processor.model.MappingContext

/**
 * Checks access to a nested target or a sealed branch from a generated extension.
 */
internal object TargetAccessValidator {

    /**
     * Checks enclosing types as well as the constructor used by the generated call.
     * Singleton references only require access to the object and its owners.
     *
     * @param target selected model declaration
     * @param context scope of the generated extension
     * @param reject reports the reason and hint in the caller's mapping diagnostic
     */
    fun validate(
        target: KSClassDeclaration,
        context: MappingContext,
        reject: (reason: String, hint: String) -> Nothing,
    ) {
        fun checkAccess(symbol: KSDeclaration, label: String) {
            if (!symbol.isAccessibleFrom(packageName = context.function.packageName.asString())) {
                reject(
                    "$label is ${symbol.getVisibility().name.lowercase()} and inaccessible from the generated file",
                    "Make $label accessible to the mapper or write an explicit mapping function.",
                )
            }

            if (context.isPublicInline && !symbol.isPublicApi()) {
                reject(
                    "a public inline mapping cannot access $label",
                    "Use public declarations, mark internal ones with @PublishedApi or use an internal mapper module.",
                )
            }
        }

        generateSequence<KSDeclaration>(seed = target) { owner -> owner.parentDeclaration }
            .forEach { owner ->
                checkAccess(
                    symbol = owner,
                    label = "type '${owner.simpleName.asString()}'"
                )
            }

        if (target.classKind == ClassKind.OBJECT) return

        target.primaryConstructor?.let { constructor ->
            checkAccess(symbol = constructor, label = "the primary constructor")
        }
    }
}
