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
import com.google.devtools.ksp.symbol.KSTypeArgument
import com.google.devtools.ksp.symbol.KSTypeParameter

/**
 * Checks potential member calls using a generated mapper's ordinary argument types.
 *
 * Positional prefixes are combined with named required arguments. Optional mapper arguments
 * may be omitted, while required member arguments must be supplied. Member defaults and varargs
 * can consume fewer or more values than the extension's declared parameter count.
 *
 * @property types type substitution and inference shared with mapping generation
 */
internal class MemberCallMatcher(private val types: MappingTypeResolver) {

    /**
     * Checks call shapes after substituting class parameters in declared or inherited members.
     */
    fun matches(
        receiver: KSType,
        arguments: List<Argument>,
        member: KSFunctionDeclaration,
    ): Boolean {
        val signature = member.asMemberOf(containing = receiver)

        if (signature.isError) return false

        val optional = member.optionalParameters()
        val parameters = member.parameters.mapIndexed { index, parameter ->
            Parameter(
                type = signature.parameterTypes[index] ?: return false,
                name = parameter.name?.asString(),
                vararg = parameter.isVararg,
                optional = optional[index],
            )
        }

        return (0..arguments.size).any { positionalCount ->
            val pairs = bind(
                arguments = arguments,
                parameters = parameters,
                positionalCount = positionalCount,
            ) ?: return@any false

            compatible(member = member, pairs = pairs)
        }
    }

    /**
     * Binds a positional prefix and the named arguments needed by either declaration.
     */
    private fun bind(
        parameters: List<Parameter>,
        arguments: List<Argument>,
        positionalCount: Int,
    ): List<TypePair>? {
        val pairs = mutableListOf<TypePair>()
        val assigned = mutableSetOf<Int>()
        var index = 0

        arguments
            .take(n = positionalCount)
            .forEach { argument ->
                val parameter = parameters.getOrNull(index = index) ?: return null

                pairs += TypePair(pattern = parameter.type, actual = argument.type)
                assigned += index

                if (!parameter.vararg) index++
            }

        arguments
            .drop(n = positionalCount)
            .forEach { argument ->
                val position =
                    parameters.indexOfFirst { parameter -> parameter.name == argument.name }
                val parameter = parameters.getOrNull(index = position)

                if (!argument.optional || (parameter != null && !parameter.optional && position !in assigned)) {
                    if (parameter == null || position in assigned) return null

                    val actual = if (parameter.vararg) {
                        types.arrayElementType(type = argument.type) ?: return null
                    } else {
                        argument.type
                    }

                    pairs += TypePair(pattern = parameter.type, actual = actual)
                    assigned += position
                }
            }

        val hasMissingArguments = parameters.withIndex().any { (position, parameter) ->
            !parameter.optional && position !in assigned
        }

        if (hasMissingArguments) return null

        return pairs
    }

    /**
     * Reuses mapping inference and checks substituted parameter types and known upper bounds.
     * Unbound return-only or context-only variables are left to the call site.
     */
    private fun compatible(member: KSFunctionDeclaration, pairs: List<TypePair>): Boolean {
        val parameters = member.typeParameters.toSet()
        val bindings = linkedMapOf<KSTypeParameter, KSTypeArgument>()

        pairs.forEach { pair ->
            types.infer(
                bindings = bindings,
                actual = pair.actual,
                pattern = pair.pattern,
                parameters = parameters,
            )
        }

        if (accepts(member = member, pairs = pairs, bindings = bindings)) return true

        val widened = bindings.toMutableMap()

        member.typeParameters.forEach { parameter ->
            val bound = parameter.bounds
                .map { reference ->
                    types.substitute(bindings = bindings, type = reference.resolve())
                }
                .firstOrNull { candidate ->
                    !candidate.hasUnboundParameter(parameters = parameters, bindings = bindings)
                }

            if (parameter in bindings && bound != null) widened[parameter] =
                types.argument(type = bound)
        }

        return accepts(member = member, pairs = pairs, bindings = widened)
    }

    /**
     * Checks one complete candidate; widening permits a common bound such as Number for Int and Double.
     * Invariant containers still have to accept every substituted argument type.
     */
    private fun accepts(
        pairs: List<TypePair>,
        member: KSFunctionDeclaration,
        bindings: Map<KSTypeParameter, KSTypeArgument>,
    ): Boolean {
        val argumentsMatch = pairs.all { pair ->
            val parameterType = types.substitute(type = pair.pattern, bindings = bindings)

            parameterType.isAssignableFrom(that = pair.actual)
        }

        return argumentsMatch && inferredBoundsMatch(member = member, bindings = bindings)
    }

    /**
     * Checks inferred arguments while leaving return-only or context-only variables unbound.
     */
    private fun inferredBoundsMatch(
        member: KSFunctionDeclaration,
        bindings: Map<KSTypeParameter, KSTypeArgument>,
    ): Boolean {
        val parameters = member.typeParameters.toSet()

        for (parameter in parameters) {
            val binding = bindings[parameter] ?: continue
            val actual = binding.type?.resolve() ?: return false
            val boundsMatch = parameter.bounds.all { reference ->
                boundAllows(
                    actual = actual,
                    bindings = bindings,
                    parameters = parameters,
                    bound = reference.resolve(),
                )
            }

            if (!boundsMatch) return false
        }

        return true
    }

    /**
     * Checks one substituted bound unless it still depends on call-site inference.
     */
    private fun boundAllows(
        bound: KSType,
        actual: KSType,
        parameters: Set<KSTypeParameter>,
        bindings: Map<KSTypeParameter, KSTypeArgument>,
    ): Boolean {
        val resolved = types.substitute(type = bound, bindings = bindings)

        return resolved.hasUnboundParameter(bindings = bindings, parameters = parameters)
                || resolved.isAssignableFrom(that = actual)
    }

    /**
     * Recognizes bounds that still require inference from the eventual call site.
     */
    private fun KSType.hasUnboundParameter(
        parameters: Set<KSTypeParameter>,
        bindings: Map<KSTypeParameter, KSTypeArgument>,
    ): Boolean =
        (declaration in parameters && declaration !in bindings) || arguments.any { argument ->
            argument.type?.resolve()
                ?.hasUnboundParameter(parameters = parameters, bindings = bindings) == true
        }

    /**
     * Retains defaults inherited by overriding methods even when the override omits their text.
     */
    private fun KSFunctionDeclaration.optionalParameters(): List<Boolean> {
        val inherited = (findOverridee() as? KSFunctionDeclaration)?.optionalParameters().orEmpty()

        return parameters.mapIndexed { index, parameter ->
            parameter.isVararg || parameter.hasDefault || inherited.getOrNull(index = index) == true
        }
    }

    /**
     * Describes one generated runtime fallback argument.
     *
     * @property name Kotlin parameter name available to named calls
     * @property type resolved target constructor parameter type
     * @property optional whether callers may omit this runtime fallback
     */
    internal data class Argument(
        val name: String,
        val type: KSType,
        val optional: Boolean,
    )

    /**
     * Describes a member parameter after receiver type substitution.
     */
    private data class Parameter(
        val name: String?,
        val type: KSType,
        val vararg: Boolean,
        val optional: Boolean,
    )

    /**
     * Associates a supplied argument type with the member pattern that must accept it.
     */
    private data class TypePair(val pattern: KSType, val actual: KSType)
}
