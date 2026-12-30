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

package io.github.jacksever.automapper.processor.model

import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeParameter
import com.google.devtools.ksp.symbol.Variance
import io.github.jacksever.automapper.processor.exception.MappingException

/**
 * Records a call after converter selection and null handling. The caller signature
 * distinguishes overloaded methods and automatic reverse directions across rounds.
 *
 * @property path target property path, including any collection or map components
 * @property module qualified name used to find the calling module in a later round
 * @property source expanded receiver type after null handling
 * @property target expected result type used for generic inference
 * @property caller signature of the generated extension containing the call
 * @property selected signature of the registered extension chosen for the nested value
 */
internal data class NestedCall(
    val path: String,
    val module: String,
    val source: CallType,
    val target: CallType,
    val caller: KotlinSignature,
    val selected: KotlinSignature,
)

/**
 * Expanded call-site type without KSP symbols. Type variables refer to the current
 * caller's signature by position, including variables from enclosing modules.
 */
internal sealed interface CallType {

    /**
     * Restores this type using declarations from the current round and type variables from [caller].
     */
    fun resolve(resolver: Resolver, caller: MapperDefinition): KSType

    /**
     * A reference to a type parameter in the caller's ordered parameter list.
     * The use site can have different nullability from the occurrence in the declaration.
     *
     * @property index position in [MapperDefinition.typeParameters]
     * @property nullable whether the type parameter is marked nullable at the call site
     */
    private class Variable(private val index: Int, private val nullable: Boolean) : CallType {

        override fun resolve(resolver: Resolver, caller: MapperDefinition): KSType {
            val parameter = caller.typeParameters[index]
            val roots = listOf(caller.source.type, caller.target.type) +
                    caller.contextParameters.map { context -> context.type }

            val variable = roots.firstNotNullOfOrNull { root ->
                root.findParameter(parameter = parameter)
            } ?: throw MappingException(
                message = "Cannot resolve nested type parameter '${parameter.name.asString()}'",
            )

            return when {
                nullable -> variable.makeNullable()
                variable.isMarkedNullable -> variable.makeNotNullable()

                else -> variable
            }
        }

        /**
         * Finds a use of the parameter by declaration identity, including nested generic arguments.
         */
        private fun KSType.findParameter(parameter: KSTypeParameter): KSType? {
            if (declaration == parameter) return this

            return arguments.firstNotNullOfOrNull { argument ->
                argument.type?.resolve()?.findParameter(parameter = parameter)
            }
        }
    }

    /**
     * Describes one argument of a parameterized class.
     *
     * @property variance projection recorded at the call site
     * @property type nested type, or null to retain the class's star projection
     */
    private class Argument(val variance: Variance, val type: CallType?)

    /**
     * Restores a class by qualified name and replaces its projections with the recorded arguments.
     *
     * @property name qualified name after type alias expansion
     * @property nullable whether this occurrence is marked nullable
     * @property arguments type arguments in declaration order
     */
    private class Model(
        private val name: String,
        private val nullable: Boolean,
        private val arguments: List<Argument>,
    ) : CallType {

        override fun resolve(resolver: Resolver, caller: MapperDefinition): KSType {
            val declaration =
                resolver.getClassDeclarationByName(name = resolver.getKSNameFromString(name))
                    ?: throw MappingException(message = "Cannot resolve nested type '$name'")

            val projected = declaration.asStarProjectedType()
            val resolved = arguments.mapIndexed { index, argument ->
                val nested = argument.type ?: return@mapIndexed projected.arguments[index]
                val type = nested.resolve(resolver = resolver, caller = caller)

                resolver.getTypeArgument(
                    variance = argument.variance,
                    typeRef = resolver.createKSTypeReferenceFromKSType(type = type),
                )
            }

            val type = projected.replace(arguments = resolved)

            return if (nullable) type.makeNullable() else type
        }
    }

    companion object {

        /**
         * Captures an expanded [type] using the type parameter order of [caller].
         * Only the resulting description survives the current KSP round.
         */
        fun capture(type: KSType, caller: MapperDefinition): CallType {
            val declaration = type.declaration

            if (declaration is KSTypeParameter) {
                val index = caller.typeParameters.indexOf(element = declaration)

                if (index < 0) throw MappingException(message = "Unknown nested type parameter '$type'")

                return Variable(index = index, nullable = type.isMarkedNullable)
            }

            return Model(
                nullable = type.isMarkedNullable,
                name = checkNotNull(declaration.qualifiedName).asString(),
                arguments = type.arguments.map { argument ->
                    val nested =
                        if (argument.variance == Variance.STAR) null else argument.type?.resolve()

                    Argument(
                        variance = argument.variance,
                        type = nested?.let { value -> capture(type = value, caller = caller) },
                    )
                },
            )
        }
    }
}
