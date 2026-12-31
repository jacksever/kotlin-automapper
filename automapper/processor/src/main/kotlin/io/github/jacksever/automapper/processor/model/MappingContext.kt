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

import com.google.devtools.ksp.symbol.KSDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.squareup.kotlinpoet.ksp.TypeParameterResolver
import io.github.jacksever.automapper.processor.resolver.ContextParameterResolver
import io.github.jacksever.automapper.processor.resolver.ConverterCallResolver
import io.github.jacksever.automapper.processor.resolver.ConverterResolver
import io.github.jacksever.automapper.processor.resolver.MappingTypeResolver
import io.github.jacksever.automapper.processor.resolver.NestedMapperResolver
import io.github.jacksever.automapper.processor.validator.ModelAccessValidator

/**
 * Holds resolution state for one generated mapping function.
 *
 * Forward and reverse mappings receive separate contexts. Converter usage recorded while building
 * an expression is later consumed by the opt-in collector, including converters used in collections.
 * Contexts and their KSP symbols are never retained between processing rounds.
 *
 * @property types shared resolver for the current round
 * @property mapping resolved direction and original declaration
 * @property isPublicInline whether the generated body must use public API declarations
 * @property nestedMappers nested mapper lookup shared by the current processing round
 * @property runtimeParameterNames names of the runtime parameters in the generated declaration
 * @property typeParameters KotlinPoet scope for the generated function's type variables and bounds
 */
internal class MappingContext(
    val types: MappingTypeResolver,
    val mapping: MappingFunction,
    val isPublicInline: Boolean,
    val nestedMappers: NestedMapperResolver,
    val runtimeParameterNames: List<String>,
    val typeParameters: TypeParameterResolver,
) {

    /**
     * Original mapper method used for diagnostics in both generated directions.
     */
    val function: KSFunctionDeclaration = mapping.definition.function

    /**
     * Return type of the current direction, including its type arguments.
     */
    val targetType: KSType = mapping.definition.target.type

    /**
     * Extension receiver available as an implicit argument in the generated body.
     */
    val receiverType: KSType = mapping.definition.source.type

    /**
     * Declared context parameters available to nested mappers and converters.
     */
    val contextParameters = mapping.definition.contextParameters

    /**
     * Tracks the current target property path for diagnostics within this mapping function.
     */
    val path = MappingPath()

    /**
     * Checks constructor calls and property reads for the current mapping direction.
     */
    val modelAccess = ModelAccessValidator(
        packageName = function.packageName.asString(),
        isPublicInline = isPublicInline,
    )

    /**
     * Tracks active constructor calls independently for each mapping direction.
     */
    val construction = NestedConstructionGuard()

    /**
     * Resolves implicit arguments available to generated converter calls.
     */
    val contextParameterResolver = ContextParameterResolver(
        types = types,
        receiverType = receiverType,
        parameters = contextParameters,
    )

    /**
     * Resolves converter signatures before checking their applicability.
     */
    val converterResolver = ConverterResolver(types = types, contexts = contextParameterResolver)

    /**
     * Preserves selected overloads and reuses their candidate declarations within this function.
     */
    val converterCallResolver = ConverterCallResolver(context = this)

    /**
     * Parameter names in scope that can shadow properties of the extension receiver.
     */
    val parameterNames: Set<String> =
        (runtimeParameterNames + contextParameters.map { parameter -> parameter.name }).toSet()

    /**
     * Collects receiver properties in scope, including smart-cast sealed branches.
     */
    val receiverPropertyNames = mutableSetOf<String>()

    /**
     * Tracks model types, constructor calls and property reads for opt-in collection in this direction.
     */
    val usedModelDeclarations = linkedSetOf<KSDeclaration>()

    /**
     * Declarations of converters actually used by this function.
     */
    val usedConverters = linkedSetOf<ConverterDefinition>()
}
