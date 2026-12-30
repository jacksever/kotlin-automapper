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

package io.github.jacksever.automapper.processor.builder

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.Modifier
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.KModifier
import io.github.jacksever.automapper.processor.exception.withMappingContext
import io.github.jacksever.automapper.processor.model.MapperFileDefinition
import io.github.jacksever.automapper.processor.model.MappingFunction
import io.github.jacksever.automapper.processor.resolver.ConverterImportResolver
import io.github.jacksever.automapper.processor.resolver.JvmNameResolver
import io.github.jacksever.automapper.processor.resolver.MappingSignatureResolver
import io.github.jacksever.automapper.processor.resolver.MappingTypeResolver
import io.github.jacksever.automapper.processor.resolver.NestedMapperResolver
import io.github.jacksever.automapper.processor.validator.AutomaticReverseValidator
import io.github.jacksever.automapper.processor.validator.MappingRuleValidator
import io.github.jacksever.automapper.processor.validator.MappingShadowingValidator

/**
 * Defines the contract for building an in-memory mapper [FileSpec].
 *
 * Implementations assemble extension functions for the configured mapping directions.
 * Writing the resulting source file and tracking KSP dependencies remain the caller's responsibility.
 */
internal interface MapperFileBuilder {

    /**
     * Resolves Kotlin signatures for active files and files used only for lookup.
     * Only active files need mapping rule checks and JVM names for code generation.
     */
    fun resolveMappings(
        file: MapperFileDefinition,
        types: MappingTypeResolver,
    ): List<MappingFunction>

    /**
     * Renders the validated functions with the module visibility and source header.
     */
    fun buildMapperFile(
        file: MapperFileDefinition,
        types: MappingTypeResolver,
        mappings: List<MappingFunction>,
        nestedMappers: NestedMapperResolver,
    ): FileSpec
}

/**
 * Prepares mapping signatures separately from rendering the generated file.
 *
 * @property logger reports file assembly and warnings from generated functions
 */
internal class MapperFileBuilderImpl(private val logger: KSPLogger) : MapperFileBuilder {

    /**
     * Checks property mappings and defaults for each direction before rendering.
     */
    private val ruleValidator = MappingRuleValidator()

    /**
     * Checks that the forward rules support the requested automatic reverse mapping.
     */
    private val reverseValidator = AutomaticReverseValidator()

    /**
     * Warns when Kotlin can prefer a receiver member over the generated extension.
     */
    private val shadowingValidator = MappingShadowingValidator(logger = logger)

    /**
     * Normalizes Kotlin signatures for both file-local and package-wide overload checks.
     */
    private val signatureResolver = MappingSignatureResolver()

    /**
     * Builds each validated direction using the imports shared by the output file.
     */
    private val functionBuilder = MapperFunctionBuilder(logger = logger)

    override fun resolveMappings(
        file: MapperFileDefinition,
        types: MappingTypeResolver,
    ): List<MappingFunction> {
        val definitions = buildList {
            file.mappers.forEach { definition ->
                add(element = definition)

                if (definition.reversible) add(element = definition.reversed())
            }
        }

        if (file.isActive) {
            definitions.forEach { definition ->
                definition.withMappingContext {
                    ruleValidator.validate(definition = definition, types = types)
                }
            }

            file.mappers.forEach { definition ->
                definition.withMappingContext {
                    reverseValidator.validate(definition = definition, types = types)
                }
            }
        }

        val functions = signatureResolver.resolve(module = file.module, definitions = definitions)

        if (!file.isActive) return functions

        return JvmNameResolver(types = types).resolve(functions = functions)
    }

    override fun buildMapperFile(
        file: MapperFileDefinition,
        types: MappingTypeResolver,
        mappings: List<MappingFunction>,
        nestedMappers: NestedMapperResolver,
    ): FileSpec {
        logger.info(message = "AutoMapperProcessor: Building '${file.path}'")

        val module = file.module
        val visibility =
            if (Modifier.INTERNAL in module.modifiers) KModifier.INTERNAL else KModifier.PUBLIC

        val imports = ConverterImportResolver()
        val functions = mappings.map { mapping ->
            mapping.definition.withMappingContext {
                val function = functionBuilder.build(
                    types = types,
                    imports = imports,
                    mapping = mapping,
                    visibility = visibility,
                    nestedMappers = nestedMappers,
                )

                shadowingValidator.warn(mapping = mapping, types = types)
                function
            }
        }

        return FileSpec.builder(fileName = file.fileName, packageName = file.packageName)
            .indent(indent = "    ")
            .addFileComment(
                format = "Generated by AutoMapperProcessor. Do not edit.\nSource: %L\nFile: %L",
                module.qualifiedName?.asString() ?: module.simpleName.asString(),
                module.containingFile?.fileName ?: "Unknown",
            )
            .addFunctions(funSpecs = functions)
            .apply { imports.applyTo(file = this) }
            .build()
    }
}
