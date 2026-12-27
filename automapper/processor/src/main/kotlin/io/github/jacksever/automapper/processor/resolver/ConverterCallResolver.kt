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

package io.github.jacksever.automapper.processor.resolver

import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeParameter
import com.google.devtools.ksp.symbol.Modifier
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.extension.converterFunctions
import io.github.jacksever.automapper.processor.extension.isAccessibleFrom
import io.github.jacksever.automapper.processor.formatter.DiagnosticFormatter
import io.github.jacksever.automapper.processor.model.ConverterCall
import io.github.jacksever.automapper.processor.model.ConverterDefinition
import io.github.jacksever.automapper.processor.model.MappingContext
import io.github.jacksever.automapper.processor.model.ResolvedConverter
import io.github.jacksever.automapper.processor.validator.ConverterCallValidator

/**
 * Preserves a selected converter when its owner exposes overloaded functions.
 *
 * The call pins the input type and inferred function arguments. Overload checks use
 * those fixed types; generic inference and specificity remain in ConverterResolver.
 *
 * @property context shared type resolvers and the mapper used for diagnostics
 */
internal class ConverterCallResolver(private val context: MappingContext) {

    /**
     * Caches candidate declarations within one generated function, never between KSP rounds.
     * Call types are still checked separately for each property or container element.
     */
    private val overloadsByConverter =
        mutableMapOf<ConverterDefinition, List<KSFunctionDeclaration>>()

    /**
     * Keeps ordinary calls unchanged and checks overloaded calls before rendering.
     */
    fun resolve(
        sourceType: KSType,
        converter: ResolvedConverter,
    ): ConverterCall {
        if (context.isPublicInline) {
            ConverterCallValidator.validatePublicInline(
                converter = converter.definition,
                path = context.path.toString(),
            )
        }

        val overloads = findOverloads(converter = converter)

        if (overloads.isEmpty()) return ConverterCall()

        overloads.asSequence()
            .filter { function -> function.acceptsTypeArguments(arguments = converter.typeArguments) }
            .firstOrNull { function ->
                canReplaceSelected(converter = converter, function = function)
            }?.let { conflict ->
                reportConflict(converter = converter, overload = conflict)
            }

        val argumentType =
            if (converter.from.isMarkedNullable) sourceType else sourceType.makeNotNullable()

        return ConverterCall(
            inputType = converter.from.takeUnless { type -> type == argumentType },
            typeArguments = converter.typeArguments,
        )
    }

    /**
     * Finds callable methods with the same name, including unannotated inherited methods.
     */
    private fun findOverloads(converter: ResolvedConverter): List<KSFunctionDeclaration> =
        overloadsByConverter.getOrPut(key = converter.definition) {
            val selected = converter.definition.function

            converter.definition.owner.converterFunctions()
                .filter { function -> function != selected && function.simpleName == selected.simpleName }
                .filter { function -> Modifier.JAVA_STATIC !in selected.modifiers || Modifier.JAVA_STATIC in function.modifiers }
                .filter { function -> function.isAccessible() && function.acceptsSingleArgument() }
                .toList()
        }

    /**
     * Checks eligible declarations against the pinned input and generic arguments.
     * An unreadable signature is treated conservatively as a possible conflict.
     */
    private fun canReplaceSelected(
        converter: ResolvedConverter,
        function: KSFunctionDeclaration,
    ): Boolean {
        val declared = readOverload(converter = converter, function = function)

        return when {
            declared == null -> true
            converter.typeArguments.isEmpty() && function.typeParameters.isNotEmpty() ->
                hasGenericReceiverConflict(converter = converter, overload = declared)

            else -> pinArguments(overload = declared, arguments = converter.typeArguments)
                ?.let { fixed ->
                    fixed.from.isAssignableFrom(that = converter.from) &&
                            !selectedWins(converter = converter, declared = declared, fixed = fixed)
                } ?: false
        }
    }

    /**
     * Reads input and context types in the registered owner's scope.
     *
     * A common result type prevents return types from influencing overload specificity.
     * An unresolved signature is retained as a conflict rather than silently ignored.
     */
    private fun readOverload(
        converter: ResolvedConverter,
        function: KSFunctionDeclaration,
    ): ConverterDefinition? {
        val owner = converter.definition.owner
        val signature = function.asMemberOf(containing = owner.asStarProjectedType())
            .takeUnless { member -> member.isError }
            ?: return null
        val input = signature.parameterTypes.firstOrNull()
            ?.takeUnless { type -> type.isError }
            ?: return null
        val requirements = function.contextParameters
            .map { parameter -> parameter.type.resolve() }
            .takeUnless { types -> types.any { type -> type.isError } }
            ?: return null

        return ConverterDefinition(
            from = input,
            owner = owner,
            to = converter.to,
            function = function,
            contextTypes = requirements.map { type ->
                context.types.memberType(type = type, owner = owner)
            },
        )
    }

    /**
     * Substitutes the same explicit arguments into a competing generic declaration.
     */
    private fun pinArguments(
        arguments: List<KSType>,
        overload: ConverterDefinition,
    ): ConverterDefinition? {
        val types = context.types
        val typeArguments = arguments.map { type -> types.argument(type = type) }
        val bindings = overload.function.typeParameters.zip(other = typeArguments).toMap()

        return overload.takeIf { candidate ->
            types.boundsSatisfied(
                bindings = bindings,
                parameters = candidate.function.typeParameters,
            )
        }?.copy(
            from = types.expand(type = types.substitute(type = overload.from, bindings = bindings)),
            contextTypes = overload.contextTypes.map { type ->
                types.expand(type = types.substitute(type = type, bindings = bindings))
            },
        )
    }

    /**
     * Recognizes cases where the selected declaration remains more specific.
     */
    private fun selectedWins(
        fixed: ConverterDefinition,
        converter: ResolvedConverter,
        declared: ConverterDefinition,
    ): Boolean {
        val selected = converter.definition.function

        return when {
            declared.function.extensionReceiver != null || selected.parameters.single().isVararg -> false
            converter.typeArguments.isEmpty() ->
                fixed.from != converter.from || declared.function.usesExtraArguments()

            else -> context.converterResolver.isMoreSpecific(
                first = converter.definition.copy(to = converter.to, contextTypes = emptyList()),
                second = declared.copy(contextTypes = emptyList()),
            )
        }
    }

    /**
     * Handles generic extension receivers beside a fixed non-generic input.
     *
     * A plain inferred generic overload loses to the fixed parameter. Extension receivers
     * also participate in Kotlin specificity, whereas context requirements do not.
     */
    private fun hasGenericReceiverConflict(
        converter: ResolvedConverter,
        overload: ConverterDefinition,
    ): Boolean {
        val function = overload.function
        val hasExtensionReceiver = function.extensionReceiver != null

        return when {
            !hasExtensionReceiver && !converter.definition.function.parameters.single().isVararg -> false

            overload.from.declaration is KSTypeParameter -> true
            else -> context.types.classDeclaration(type = overload.from)
                ?.asStarProjectedType()
                ?.let { type ->
                    val input = if (overload.from.isMarkedNullable) type.makeNullable() else type

                    input.isAssignableFrom(that = converter.from)
                } ?: true
        }
    }

    /**
     * Reports both declarations when the selected call cannot be guaranteed.
     */
    private fun reportConflict(
        converter: ResolvedConverter,
        overload: KSFunctionDeclaration,
    ): Nothing {
        val selected = converter.definition.function.describe()

        throw MappingException(
            message = "Cannot safely invoke selected converter '$selected'",
            details = "Conflicting overload: ${overload.describe()}",
            hint = "Use distinct converter function names to make the intended call unambiguous.",
        )
    }

    /**
     * Excludes methods that cannot be called from the generated consumer source.
     */
    private fun KSFunctionDeclaration.isAccessible(): Boolean =
        isAccessibleFrom(packageName = context.function.packageName.asString())

    /**
     * Checks whether one positional value can satisfy all ordinary parameters.
     */
    private fun KSFunctionDeclaration.acceptsSingleArgument(): Boolean =
        parameters.isNotEmpty() && parameters.drop(n = 1)
            .all { parameter -> parameter.hasDefault || parameter.isVararg }

    /**
     * Explicit type arguments exclude non-generic overloads and generic overloads of another arity.
     */
    private fun KSFunctionDeclaration.acceptsTypeArguments(arguments: List<KSType>): Boolean =
        arguments.isEmpty() || typeParameters.size == arguments.size

    /**
     * Distinguishes optional or vararg alternatives from one fixed ordinary parameter.
     */
    private fun KSFunctionDeclaration.usesExtraArguments(): Boolean =
        parameters.size > 1 || parameters.first().isVararg

    /**
     * Identifies ordinary parameters and context requirements without depending on imports.
     */
    private fun KSFunctionDeclaration.describe(): String = buildString {
        if (contextParameters.isNotEmpty()) {
            append(
                contextParameters.joinToString(prefix = "context(", postfix = ") ") { parameter ->
                    parameter.type.resolve().toString()
                }
            )
        }

        append(DiagnosticFormatter.localName(declaration = this@describe))
        append(parameters.joinToString(prefix = "(", postfix = ")") { parameter ->
            parameter.type.resolve().toString()
        })
    }
}
