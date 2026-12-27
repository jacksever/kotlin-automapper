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
import com.google.devtools.ksp.symbol.Origin
import com.google.devtools.ksp.symbol.Visibility
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.extension.findAnnotation
import io.github.jacksever.automapper.processor.formatter.DiagnosticFormatter
import io.github.jacksever.automapper.processor.model.ConverterDefinition

/**
 * Checks calls of the form Owner.method(input) from a generated top-level extension.
 */
internal object ConverterCallValidator {

    /**
     * Returns a diagnostic for a registration that cannot supply a callable converter.
     * Inherited methods use the registered owner as their dispatch receiver.
     */
    fun registrationError(converter: ConverterDefinition, packageName: String): String? {
        val owner = converter.owner
        val function = converter.function
        val name =
            "${DiagnosticFormatter.localName(declaration = owner)}.${function.simpleName.asString()}"

        fun invalid(reason: String, hint: String): String = DiagnosticFormatter.format(
            message = "Cannot call registered converter '$name': $reason",
            hint = hint,
        )

        if (Modifier.SUSPEND in function.modifiers) {
            return invalid(
                reason = "suspend functions require a coroutine.",
                hint = "Use a non-suspend converter or perform the asynchronous work before mapping.",
            )
        }

        if (function.extensionReceiver != null) {
            return invalid(
                reason = "the method requires an extension receiver.",
                hint = "Pass the source as the only ordinary parameter of a non-extension function.",
            )
        }

        if (owner.classKind != ClassKind.OBJECT && Modifier.JAVA_STATIC !in function.modifiers) {
            return invalid(
                reason = "the method requires an instance of ${owner.simpleName.asString()}.",
                hint = "Register an object or companion object that exposes the conversion.",
            )
        }

        val inaccessible = converter.callDeclarations().firstOrNull { declaration ->
            !isAccessible(declaration = declaration, packageName = packageName)
        } ?: return null

        return invalid(
            reason = "'${inaccessible.simpleName.asString()}' is ${inaccessible.getVisibility().name.lowercase()}.",
            hint = "Make the owner and method accessible from the generated file or register a public wrapper.",
        )
    }

    /**
     * Checks visibility from the generated file, including Java package access and library boundaries.
     */
    fun isAccessible(declaration: KSDeclaration, packageName: String): Boolean =
        when (declaration.getVisibility()) {
            Visibility.PUBLIC -> true
            Visibility.INTERNAL -> declaration.origin != Origin.KOTLIN_LIB
            Visibility.JAVA_PACKAGE -> declaration.packageName.asString() == packageName
            Visibility.PROTECTED -> (declaration.origin == Origin.JAVA || declaration.origin == Origin.JAVA_LIB) &&
                    declaration.packageName.asString() == packageName

            else -> false
        }

    /**
     * Checks only converters actually selected for a public inline body.
     * Publishing an internal method does not publish an enclosing internal owner.
     */
    fun validatePublicInline(converter: ConverterDefinition, path: String) {
        val hidden = converter.callDeclarations().firstOrNull { declaration ->
            declaration.getVisibility() != Visibility.PUBLIC &&
                    declaration.findAnnotation<PublishedApi>() == null
        } ?: return

        throw MappingException(
            message = "Cannot call converter '${DiagnosticFormatter.localName(declaration = converter.function)}' " +
                    "from a public inline mapping.",
            details = "'${DiagnosticFormatter.localName(declaration = hidden)}' is outside the public API.",
            hint = "Make the converter public, mark internal declarations with @PublishedApi, " +
                    "or use an internal mapper module.",
            path = path,
        )
    }

    /**
     * Includes the visible receiver chain even when the method is inherited from another class.
     */
    private fun ConverterDefinition.callDeclarations(): Sequence<KSDeclaration> =
        sequenceOf(element = function) + generateSequence<KSDeclaration>(seed = owner) { declaration ->
            declaration.parentDeclaration
        }
}
