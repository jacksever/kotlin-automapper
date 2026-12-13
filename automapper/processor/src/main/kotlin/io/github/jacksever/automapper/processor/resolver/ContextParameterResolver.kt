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

import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeArgument
import com.google.devtools.ksp.symbol.KSTypeParameter
import io.github.jacksever.automapper.processor.model.ContextParameterDefinition

/**
 * Resolves converter requirements against one generated function's implicit context scopes
 *
 * Context parameters and the extension receiver share the function scope. Generic inference keeps
 * alternative bindings until every requirement and bound has been checked by the converter resolver
 *
 * @param receiverType implicit extension receiver available to generated calls
 * @property types type substitution and inference shared by the current KSP round
 * @param parameters explicitly declared mapper context dependencies
 */
internal class ContextParameterResolver(
    receiverType: KSType,
    private val types: MappingTypeResolver,
    parameters: List<ContextParameterDefinition>,
) {

    /**
     * Implicit arguments available at the same function scope, including the extension receiver
     */
    private val availableTypes = parameters.map { parameter -> parameter.type } + receiverType

    /**
     * Finds every compatible value; a more specific subtype does not remove context ambiguity
     */
    fun matchingTypes(required: KSType): List<KSType> = availableTypes
        .filter { type -> required.isAssignableFrom(that = type) }

    /**
     * Checks whether each required type has exactly one implicit argument
     */
    fun satisfies(requirements: List<KSType>): Boolean = requirements.all { required ->
        matchingTypes(required = required).size == 1
    }

    /**
     * Infers remaining function arguments from context without selecting the first matching value
     *
     * Existing bindings are never overwritten. An unmatched requirement retains the bindings so
     * a concrete missing dependency can be reported when no alternative converter is applicable
     */
    fun inferBindings(
        requirements: List<KSType>,
        typeParameters: Set<KSTypeParameter>,
        bindings: Map<KSTypeParameter, KSTypeArgument>,
    ): List<Map<KSTypeParameter, KSTypeArgument>> =
        requirements.fold(initial = listOf(bindings)) { alternatives, pattern ->
            alternatives.flatMap { partial ->
                availableTypes.mapNotNull { actual ->
                    val inferred = LinkedHashMap(partial)

                    types.infer(
                        actual = actual,
                        pattern = pattern,
                        bindings = inferred,
                        parameters = typeParameters,
                    )

                    inferred.takeIf { candidate ->
                        types.substitute(type = pattern, bindings = candidate)
                            .isAssignableFrom(that = actual)
                    }
                }.ifEmpty { listOf(partial) }
            }.distinct()
        }
}
