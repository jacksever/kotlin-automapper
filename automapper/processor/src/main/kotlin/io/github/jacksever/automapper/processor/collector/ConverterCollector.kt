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

import com.google.devtools.ksp.findActualType
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeAlias
import io.github.jacksever.automapper.annotation.AutoConverter
import io.github.jacksever.automapper.processor.extension.findAnnotation
import io.github.jacksever.automapper.processor.extension.getArgument
import io.github.jacksever.automapper.processor.model.ConverterDefinition
import io.github.jacksever.automapper.processor.resolver.MappingTypeResolver

/**
 * A common interface for collecting converters from annotations
 */
internal interface ConverterCollector {

    /**
     * Parses a list of converter classes from an `@AutoMapperModule` or `@AutoMapper` annotation
     *
     * @param annotation annotation instance to process
     * @param types shared resolver for context types and inherited owner arguments
     * @return List of [ConverterDefinition]s
     */
    fun collectConverters(
        annotation: KSAnnotation,
        types: MappingTypeResolver,
    ): List<ConverterDefinition>
}

/**
 * This class encapsulates the logic for finding all converters from an annotation
 */
internal class ConverterCollectorImpl(
    private val logger: KSPLogger,
) : ConverterCollector {

    override fun collectConverters(
        annotation: KSAnnotation,
        types: MappingTypeResolver,
    ): List<ConverterDefinition> {
        val converterTypes = (annotation.getArgument(name = "converters") as? List<*>)
            ?.filterIsInstance<KSType>()
            .orEmpty()

        if (converterTypes.isEmpty()) return emptyList()

        logger.info(message = "Found ${converterTypes.size} converter classes in annotation")

        return converterTypes
            .asSequence()
            .map(transform = KSType::declaration)
            .filterIsInstance<KSClassDeclaration>()
            .flatMap { declaration ->
                collectFromConverterClass(
                    types = types,
                    registration = annotation,
                    converterClass = declaration,
                )
            }
            .toList()
    }

    /**
     * Finds annotated functions on a registered owner and warns when none are found
     */
    private fun collectFromConverterClass(
        types: MappingTypeResolver,
        converterClass: KSClassDeclaration,
        registration: KSAnnotation,
    ): List<ConverterDefinition> {
        val functions = converterClass.getAllFunctions()
            .filter { function -> function.findAnnotation<AutoConverter>() != null }
            .toList()

        if (functions.isEmpty()) {
            val ownerName =
                converterClass.qualifiedName?.asString() ?: converterClass.simpleName.asString()

            logger.warn(
                message = "No @AutoConverter functions found in registered converter owner '$ownerName'. " +
                        "Annotate a callable converter function. If the dependency was compiled with SOURCE retention, " +
                        "rebuild it with BINARY retention or register a local annotated wrapper.",
                symbol = registration,
            )
        }

        return functions.mapNotNull { function ->
            validateAndBuildConverter(
                types = types,
                function = function,
                owner = converterClass,
            )
        }
    }

    /**
     * Validates a function annotated with `@AutoConverter` and builds a [ConverterDefinition] if it's valid
     *
     * A valid converter function must:
     * 1. Have exactly one ordinary parameter (the source type); contexts are separate dependencies
     * 2. Have a return type other than `Unit` or `Unit?`, including aliases (the target type)
     *
     * Inherited class parameters are substituted in the registered owner's scope. Function type
     * parameters remain available for inference when the converter is selected for a property.
     * Unresolved member signatures are reported against the converter function and skipped
     */
    private fun validateAndBuildConverter(
        owner: KSClassDeclaration,
        types: MappingTypeResolver,
        function: KSFunctionDeclaration,
    ): ConverterDefinition? {
        if (function.parameters.size != 1) {
            logger.error(
                message = "Invalid @AutoConverter function '${function.qualifiedName?.asString()}': must have exactly one parameter and a non-Unit return type",
                symbol = function
            )

            return null
        }

        val signature = function.asMemberOf(containing = owner.asStarProjectedType())
        val fromType = signature.parameterTypes.singleOrNull()
        val returnType = signature.returnType
        val contextTypes = function.contextParameters.map { parameter -> parameter.type.resolve() }

        if (signature.isError || fromType == null || returnType == null || fromType.isError ||
            returnType.isError || contextTypes.any { type -> type.isError }
        ) {
            logger.error(
                message = "Cannot resolve signature of @AutoConverter function '${function.qualifiedName?.asString()}' in registered converter '${owner.qualifiedName?.asString()}'. Check the parameter and return types, including inherited generic arguments",
                symbol = function,
            )

            return null
        }

        val returnDeclaration = returnType.declaration
        val actualReturnDeclaration =
            (returnDeclaration as? KSTypeAlias)?.findActualType() ?: returnDeclaration

        if (actualReturnDeclaration.qualifiedName?.asString() == Unit::class.qualifiedName) {
            logger.error(
                message = "Invalid @AutoConverter function '${function.qualifiedName?.asString()}': must have a non-Unit return type",
                symbol = function
            )

            return null
        }

        logger.info(message = "Found converter: ${function.qualifiedName?.asString()} from ${fromType.declaration.simpleName.asString()} to ${returnType.declaration.simpleName.asString()}")

        return ConverterDefinition(
            owner = owner,
            from = fromType,
            to = returnType,
            function = function,
            contextTypes = contextTypes.map { type ->
                types.memberType(type = type, owner = owner)
            },
        )
    }
}
