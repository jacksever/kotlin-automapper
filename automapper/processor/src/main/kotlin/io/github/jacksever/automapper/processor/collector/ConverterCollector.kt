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
import io.github.jacksever.automapper.processor.extension.converterFunctions
import io.github.jacksever.automapper.processor.extension.findAnnotation
import io.github.jacksever.automapper.processor.extension.getArgument
import io.github.jacksever.automapper.processor.formatter.DiagnosticFormatter
import io.github.jacksever.automapper.processor.model.ConverterDefinition
import io.github.jacksever.automapper.processor.resolver.MappingTypeResolver
import io.github.jacksever.automapper.processor.validator.ConverterCallValidator

/**
 * A common interface for collecting converters from annotations
 */
internal interface ConverterCollector {

    /**
     * Parses a list of converter classes from an `@AutoMapperModule` or `@AutoMapper` annotation.
     *
     * @param packageName package containing the generated mapper file
     * @param annotation annotation instance to process
     * @param types shared resolver for context types and inherited owner arguments
     * @return registered converters or null if the registration cannot be called
     */
    fun collectConverters(
        packageName: String,
        annotation: KSAnnotation,
        types: MappingTypeResolver,
    ): List<ConverterDefinition>?
}

/**
 * This class encapsulates the logic for finding all converters from an annotation
 */
internal class ConverterCollectorImpl(
    private val logger: KSPLogger,
) : ConverterCollector {

    override fun collectConverters(
        packageName: String,
        annotation: KSAnnotation,
        types: MappingTypeResolver,
    ): List<ConverterDefinition>? {
        val converterTypes = (annotation.getArgument(name = "converters") as? List<*>)
            ?.filterIsInstance<KSType>()
            .orEmpty()

        if (converterTypes.isEmpty()) return emptyList()

        logger.info(message = "Found ${converterTypes.size} converter classes in annotation")

        val converters = converterTypes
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

        val errors = converters.mapNotNull { converter ->
            ConverterCallValidator.registrationError(
                converter = converter,
                packageName = packageName,
            )
        }

        errors.forEach { message -> logger.error(message = message, symbol = annotation) }

        return converters.takeIf { errors.isEmpty() }
    }

    /**
     * Finds annotated functions on a registered owner and warns when none are found
     */
    private fun collectFromConverterClass(
        types: MappingTypeResolver,
        converterClass: KSClassDeclaration,
        registration: KSAnnotation,
    ): List<ConverterDefinition> {
        val functions = converterClass.converterFunctions()
            .filter { function -> function.findAnnotation<AutoConverter>() != null }
            .toList()

        if (functions.isEmpty()) {
            val ownerName =
                converterClass.qualifiedName?.asString() ?: converterClass.simpleName.asString()

            val hint = if (converterClass.containingFile == null) {
                "If the dependency used SOURCE retention, rebuild it with BINARY retention " +
                        "or register a local annotated wrapper."
            } else {
                "Annotate a callable function with @AutoConverter or remove this registration."
            }

            logger.warn(
                message = DiagnosticFormatter.format(
                    message = "No @AutoConverter functions found in registered converter owner '$ownerName'",
                    hint = hint,
                ),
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
        val name = DiagnosticFormatter.localName(declaration = function)

        if (function.parameters.size != 1) {
            logger.error(
                symbol = function,
                message = DiagnosticFormatter.format(
                    message = "Invalid @AutoConverter function '$name': must have exactly one parameter. Found ${function.parameters.size}",
                    hint = "Keep one input parameter and pass dependencies through context parameters.",
                ),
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
            val problem = when {
                contextTypes.any { type -> type.isError } -> "context parameter types"
                fromType == null || fromType.isError -> "input type"
                returnType == null || returnType.isError -> "return type"

                else -> "inherited generic arguments"
            }

            val registration = if (function.parentDeclaration != owner) {
                "Registered owner: ${owner.qualifiedName?.asString()}"
            } else {
                null
            }

            logger.error(
                symbol = function,
                message = DiagnosticFormatter.format(
                    message = "Cannot resolve signature of @AutoConverter function '$name'",
                    details = registration,
                    hint = "Check the $problem and the corresponding imports.",
                ),
            )

            return null
        }

        val returnDeclaration = returnType.declaration
        val actualReturnDeclaration =
            (returnDeclaration as? KSTypeAlias)?.findActualType() ?: returnDeclaration

        if (actualReturnDeclaration.qualifiedName?.asString() == Unit::class.qualifiedName) {
            logger.error(
                symbol = function,
                message = DiagnosticFormatter.format(
                    message = "Invalid @AutoConverter function '$name': must have a non-Unit return type. Found $returnType",
                    hint = "Return the converted value and declare its result type.",
                ),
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
