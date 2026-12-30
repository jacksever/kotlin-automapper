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

package io.github.jacksever.automapper.processor.collector

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeParameter
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.DefaultValueSource
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.extension.booleanArg
import io.github.jacksever.automapper.processor.extension.enumArg
import io.github.jacksever.automapper.processor.extension.getAnnotations
import io.github.jacksever.automapper.processor.extension.stringArg
import io.github.jacksever.automapper.processor.formatter.DiagnosticFormatter
import io.github.jacksever.automapper.processor.model.ContextParameterDefinition
import io.github.jacksever.automapper.processor.model.MapperDefinition
import io.github.jacksever.automapper.processor.resolver.MappingTypeResolver

/**
 * Reads the mapper declaration shared by signature lookup and function generation.
 */
internal interface MapperDefinitionCollector {

    /**
     * Reads a direction and the runtime parameters shared by lookup and code generation.
     *
     * @param types resolver for the current KSP round
     * @param function function declaration to process
     * @param mapperAnnotation specific `@AutoMapper` annotation instance
     * @return the declaration without converters or property renames, or null if validation fails
     */
    fun collectMapperDefinition(
        types: MappingTypeResolver,
        function: KSFunctionDeclaration,
        mapperAnnotation: KSAnnotation,
    ): MapperDefinition?
}

/**
 * Resolves root types, type parameters, contexts and defaults from an annotated method.
 * [MapperFileCollector] adds converters and property renames only for active modules.
 *
 * @property logger reports invalid declarations at the original mapper method
 */
internal class MapperDefinitionCollectorImpl(
    private val logger: KSPLogger,
) : MapperDefinitionCollector {

    override fun collectMapperDefinition(
        types: MappingTypeResolver,
        function: KSFunctionDeclaration,
        mapperAnnotation: KSAnnotation,
    ): MapperDefinition? = try {
        val parameters = function.parameters
        val functionName = function.simpleName.asString()
        val reversible = mapperAnnotation.booleanArg(name = "reversible", default = true)
        val defaultValues = mapperAnnotation.getAnnotations(name = "defaultValues")
            .map { annotation ->
                DefaultValue(
                    property = annotation.stringArg(name = "property"),
                    value = annotation.stringArg(name = "value"),
                    source = annotation.enumArg<DefaultValueSource>(
                        name = "source",
                        default = DefaultValueSource.INLINE,
                    ),
                )
            }
            .toList()

        val sourceParameter = parameters.singleOrNull()
            ?: throw MappingException(
                message = "Function '$functionName' annotated with @AutoMapper must have exactly one parameter representing the source object. Found ${parameters.size}",
                hint = "Declare one source parameter and use context parameters for dependencies.",
            )
        val sourceType = sourceParameter.type.resolve()
        val targetType = function.returnType?.resolve()
            ?: throw MappingException(
                message = "Function '$functionName' annotated with @AutoMapper must declare a return type representing the target object",
                hint = "Declare the target model after the parameter list, for example fun $functionName(source: Source): Target.",
            )

        val source = types.resolve(type = sourceType)
        val target = types.resolve(type = targetType)

        if (target.declaration.qualifiedName?.asString() == Unit::class.qualifiedName) {
            throw MappingException(
                message = "Mapper '$functionName' returns ${target.type}",
                hint = "Declare the target type explicitly, for example fun $functionName(source: ${source.type}): Target.",
            )
        }

        if (source.type.isMarkedNullable || target.type.isMarkedNullable) {
            throw MappingException(
                message = "Mapper '$functionName' must use non-nullable source and target types",
                details = "Mapping: ${source.type} -> ${target.type}",
                hint = "Remove ? from the root types. Individual properties may be nullable.",
            )
        }

        val contextParameters = function.contextParameters.map { parameter ->
            ContextParameterDefinition(
                name = parameter.name?.asString() ?: "_",
                type = types.expand(type = parameter.type.resolve()),
            )
        }
        val runtimeNames = defaultValues
            .filter { default -> default.source != DefaultValueSource.INLINE }
            .map { default -> default.property }
            .toSet()
        val conflictingContext = contextParameters.firstOrNull { parameter ->
            parameter.name != "_" && parameter.name in runtimeNames
        }

        if (conflictingContext != null) {
            throw MappingException(
                message = "Context parameter '${conflictingContext.name}' in mapper '$functionName' conflicts with a runtime default parameter",
                hint = "Rename the context parameter or use context(_: ${conflictingContext.type}).",
            )
        }

        val typeParameters = collectTypeParameters(
            function = function,
            source = source.type,
            target = target.type,
            contextParameters = contextParameters,
        )

        MapperDefinition(
            source = source,
            target = target,
            function = function,
            reversible = reversible,
            converters = emptyList(),
            defaultValues = defaultValues,
            propertyMappings = emptyList(),
            typeParameters = typeParameters,
            contextParameters = contextParameters,
        )
    } catch (failure: MappingException) {
        logger.error(
            message = DiagnosticFormatter.format(
                mapper = function,
                hint = failure.hint,
                message = failure.message,
                details = failure.details,
            ),
            symbol = function,
        )

        null
    }

    /**
     * Collects only variables referenced by the mapping signature or their upper bounds
     *
     * Unused enclosing module parameters must not become generated function parameters, because
     * callers would otherwise be unable to infer them from the receiver or result
     */
    private fun collectTypeParameters(
        source: KSType,
        target: KSType,
        function: KSFunctionDeclaration,
        contextParameters: List<ContextParameterDefinition>,
    ): List<KSTypeParameter> {
        val owners = generateSequence(seed = function.parentDeclaration) { declaration ->
            declaration.parentDeclaration
        }.toList().asReversed()
        val candidates = owners.filterIsInstance<KSClassDeclaration>()
            .flatMap { owner -> owner.typeParameters } + function.typeParameters
        val required = linkedSetOf<KSTypeParameter>()

        fun visit(type: KSType) {
            val parameter = type.declaration as? KSTypeParameter

            if (parameter != null && parameter in candidates && required.add(element = parameter)) {
                parameter.bounds.forEach { bound -> visit(type = bound.resolve()) }
            }

            type.arguments.forEach { argument ->
                argument.type?.resolve()?.let { argumentType -> visit(type = argumentType) }
            }
        }

        visit(type = source)
        visit(type = target)
        contextParameters.forEach { parameter -> visit(type = parameter.type) }

        return candidates.filter { parameter -> parameter in required }.distinct()
    }
}
