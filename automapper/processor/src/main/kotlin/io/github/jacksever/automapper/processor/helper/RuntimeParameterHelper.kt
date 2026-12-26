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

package io.github.jacksever.automapper.processor.helper

import com.google.devtools.ksp.symbol.Modifier
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ksp.TypeParameterResolver
import com.squareup.kotlinpoet.ksp.toTypeName
import io.github.jacksever.automapper.annotation.DefaultValueSource.INLINE
import io.github.jacksever.automapper.annotation.DefaultValueSource.PARAMETER_WITH_DEFAULT
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.formatter.DefaultValueFormatter.format
import io.github.jacksever.automapper.processor.model.MapperDefinition
import io.github.jacksever.automapper.processor.model.MappingPath

/**
 * A helper that adds runtime parameters to a mapper function specification
 */
internal interface RuntimeParameterHelper {

    /**
     * Adds parameters to the function spec builder based on runtime default values
     *
     * @param funSpecBuilder the builder for the mapper function
     * @param definition the definition of the mapper
     * @param typeParameters generic scope used by the generated function
     */
    fun addRuntimeParameters(
        funSpecBuilder: FunSpec.Builder,
        definition: MapperDefinition,
        typeParameters: TypeParameterResolver,
    )
}

/**
 * This class handles the logic for adding parameters to the generated mapper function
 */
internal class RuntimeParameterHelperImpl : RuntimeParameterHelper {

    override fun addRuntimeParameters(
        funSpecBuilder: FunSpec.Builder,
        definition: MapperDefinition,
        typeParameters: TypeParameterResolver,
    ) {
        val runtimeDefaults =
            definition.defaultValues.filter { default -> default.source != INLINE }

        if (runtimeDefaults.isEmpty()) return

        if (Modifier.DATA !in definition.target.declaration.modifiers) {
            throw MappingException(
                message = "Runtime default values are only supported for data classes",
                details = "Runtime defaults: ${runtimeDefaults.joinToString { default -> default.property }}",
                hint = "Use INLINE for a sealed leaf property or declare a separate data class mapper.",
            )
        }

        val constructorParams = definition.target.declaration.primaryConstructor?.parameters
            ?.associateBy { parameter -> parameter.name?.asString() }
            ?: throw MappingException(
                message = "Runtime defaults require a primary constructor",
                hint = "Declare the fallback property as a primary constructor parameter on ${definition.target.type}.",
            )

        val path = MappingPath()

        runtimeDefaults.forEach { defaultValue ->
            val propertyName = defaultValue.property
            val targetParameter = constructorParams[propertyName]
                ?: throw MappingException(
                    message = "DefaultValue specified for non-existent property '$propertyName' in ${definition.target.type}",
                    hint = "Use the name of a target constructor parameter.",
                )

            val resolvedType = definition.target.parameterType(parameter = targetParameter)
            val parameterType = resolvedType.toTypeName(typeParamResolver = typeParameters)

            val parameter = ParameterSpec.builder(name = propertyName, type = parameterType)
                .apply {
                    if (defaultValue.source == PARAMETER_WITH_DEFAULT) {
                        defaultValue(
                            codeBlock = path.at(segment = ".$propertyName") {
                                format(targetType = resolvedType, defaultValue = defaultValue)
                            }
                        )
                    }
                }
                .build()

            funSpecBuilder.addParameter(parameterSpec = parameter)
        }
    }
}
