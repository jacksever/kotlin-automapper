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

import com.google.devtools.ksp.ApiFeatures
import com.google.devtools.ksp.KspExperimental
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.validate
import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.PropertyMapping
import io.github.jacksever.automapper.processor.extension.findAnnotation
import io.github.jacksever.automapper.processor.extension.getAnnotations
import io.github.jacksever.automapper.processor.extension.getArgument
import io.github.jacksever.automapper.processor.extension.stringArg
import io.github.jacksever.automapper.processor.formatter.ConverterRegistrationDiagnostic
import io.github.jacksever.automapper.processor.formatter.ConverterRegistrationDiagnostic.Registration
import io.github.jacksever.automapper.processor.formatter.DiagnosticFormatter
import io.github.jacksever.automapper.processor.model.ConverterDefinition
import io.github.jacksever.automapper.processor.model.MapperFileDefinition
import io.github.jacksever.automapper.processor.resolver.MappingTypeResolver

/**
 * Collects source groups needed to check output ownership and generate the active modules.
 */
internal interface MapperFileCollector {

    /**
     * Collects active modules, registered providers, their package neighbors and earlier callers.
     * Only active modules contribute converter registrations and property rules.
     *
     * @param resolver resolver belonging to the current KSP round
     * @param apiFeatures processor-wide features used by all KSP validation
     * @param types shared resolver for mapping types and aliases
     * @param modules modules to generate in this round
     * @param callers earlier callers whose signatures are needed to check new overloads
     * @return current-round source groups for generation and nested lookup
     */
    fun collectMapperFiles(
        resolver: Resolver,
        apiFeatures: ApiFeatures,
        types: MappingTypeResolver,
        modules: List<KSClassDeclaration>,
        callers: List<KSClassDeclaration>,
    ): List<MapperFileDefinition>
}

/**
 * Discovers mapper file owners and reuses the existing definition and converter collectors.
 *
 * Registered providers and their package siblings participate in lookup even after generation.
 * Each round resolves them from current annotations and package declarations.
 *
 * @property logger logger shared with definition and converter collection
 */
internal class MapperFileCollectorImpl(private val logger: KSPLogger) : MapperFileCollector,
    ConverterCollector by ConverterCollectorImpl(logger = logger),
    MapperDefinitionCollector by MapperDefinitionCollectorImpl(logger = logger) {

    override fun collectMapperFiles(
        resolver: Resolver,
        apiFeatures: ApiFeatures,
        types: MappingTypeResolver,
        modules: List<KSClassDeclaration>,
        callers: List<KSClassDeclaration>,
    ): List<MapperFileDefinition> {
        val registrations = modules.associateWith { module ->
            registeredModules(module = module, types = types)
        }

        val sources = findSourceModules(
            modules = modules,
            callers = callers,
            resolver = resolver,
            apiFeatures = apiFeatures,
            registered = registrations.values.flatten(),
        )

        return sources.flatMap { module ->
            collectMapperFiles(
                types = types,
                module = module,
                isActive = module in registrations,
                registeredModules = registrations[module].orEmpty(),
            )
        }
    }

    /**
     * Resolves direct class references even when incremental processing skips the provider.
     * Registrations are local to the caller and never expose an entire external package.
     */
    private fun registeredModules(
        module: KSClassDeclaration,
        types: MappingTypeResolver,
    ): Set<KSClassDeclaration> {
        val annotation = module.findAnnotation<AutoMapperModule>() ?: return emptySet()
        val entries = annotation.getArgument(name = "mappers") as? List<*> ?: return emptySet()

        return entries
            .filterIsInstance<KSType>()
            .mapNotNullTo(destination = linkedSetOf()) { type ->
                val provider = types.classDeclaration(type = type)

                if (provider?.containingFile != null && provider.findAnnotation<AutoMapperModule>() != null) {
                    provider
                } else {
                    logger.error(
                        message = DiagnosticFormatter.format(
                            message = "Invalid mapper registration '$type' in ${module.simpleName.asString()}",
                            hint = "List an @AutoMapperModule from this compilation in mappers. " +
                                    "Use an @AutoConverter to call a compiled extension.",
                        ),
                        symbol = annotation,
                    )

                    null
                }
            }
    }

    /**
     * Includes unchanged source modules from affected packages when checking file ownership.
     *
     * Incremental annotation queries can omit unchanged modules. Package lookup sees those
     * declarations as well. Earlier callers are resolved individually, so their packages
     * need no additional scan. Compiled dependencies have no source file in this compilation.
     * All returned symbols belong to the current round.
     */
    @OptIn(KspExperimental::class)
    private fun findSourceModules(
        resolver: Resolver,
        apiFeatures: ApiFeatures,
        modules: List<KSClassDeclaration>,
        callers: List<KSClassDeclaration>,
        registered: List<KSClassDeclaration>,
    ): List<KSClassDeclaration> {
        val packages = (modules + registered).mapTo(destination = linkedSetOf()) { module ->
            module.packageName.asString()
        }

        val neighbors = packages.asSequence().flatMap { packageName ->
            resolver.getDeclarationsFromPackage(packageName = packageName)
                .filterIsInstance<KSClassDeclaration>()
                .flatMap { declaration -> declaration.sourceModules() }
        }

        return (modules.asSequence() + neighbors + registered + callers)
            .distinctBy { module -> module.qualifiedName?.asString() }
            .filter { module -> module.validate(apiFeatures = apiFeatures) }
            .toList()
    }

    /**
     * Finds annotated source modules, including modules nested in other declarations.
     */
    private fun KSClassDeclaration.sourceModules(): Sequence<KSClassDeclaration> = sequence {
        if (containingFile == null) return@sequence
        if (findAnnotation<AutoMapperModule>() != null) yield(value = this@sourceModules)

        declarations.filterIsInstance<KSClassDeclaration>().forEach { declaration ->
            yieldAll(sequence = declaration.sourceModules())
        }
    }

    /**
     * Collects mapping definitions and groups them by the declared source type.
     *
     * Reverse functions stay in their forward source's file. Concrete generic arguments
     * and type aliases do not create separate owners for one source declaration.
     *
     * @param isActive whether the module needs full definitions for generation in this round
     */
    private fun collectMapperFiles(
        isActive: Boolean,
        types: MappingTypeResolver,
        module: KSClassDeclaration,
        registeredModules: Set<KSClassDeclaration>,
    ): List<MapperFileDefinition> {
        val packageName = module.packageName.asString()
        val globalConverters = if (isActive) {
            collectConverters(
                types = types,
                packageName = packageName,
                annotation = module.findAnnotation<AutoMapperModule>() ?: return emptyList(),
            ) ?: return emptyList()
        } else {
            emptyList()
        }

        val mappings = module.declarations
            .filterIsInstance<KSFunctionDeclaration>()
            .mapNotNull { function ->
                function.findAnnotation<AutoMapper>()?.let { annotation -> function to annotation }
            }
            .toList()

        if (mappings.isEmpty()) {
            if (isActive) warnIfMappingsInherited(module = module)

            return emptyList()
        }

        return mappings
            .mapNotNull { (function, annotation) ->
                val declaration = collectMapperDefinition(
                    types = types,
                    function = function,
                    mapperAnnotation = annotation,
                ) ?: return@mapNotNull null

                if (!isActive) return@mapNotNull declaration

                val local = collectConverters(
                    types = types,
                    annotation = annotation,
                    packageName = packageName,
                ) ?: return@mapNotNull null

                declaration.copy(
                    converters = prioritizeConverters(
                        local = local,
                        function = function,
                        global = globalConverters,
                    ),
                    propertyMappings = annotation.propertyMappings(),
                )
            }
            .groupBy { definition -> definition.source.declaration }
            .map { (source, definitions) ->
                MapperFileDefinition(
                    module = module,
                    source = source,
                    isActive = isActive,
                    mappers = definitions,
                    registeredModules = registeredModules,
                )
            }
    }

    /**
     * Property renames affect the body only. Reading them is unnecessary for overload lookup.
     */
    private fun KSAnnotation.propertyMappings(): List<PropertyMapping> =
        getAnnotations(name = "propertyMappings")
            .map { annotation ->
                PropertyMapping(
                    from = annotation.stringArg(name = "from"),
                    to = annotation.stringArg(name = "to"),
                )
            }
            .toList()

    /**
     * Warns once when a module has no directly annotated mappings but a base method does.
     * KSP exposes an unannotated override in place of its annotated base declaration.
     */
    private fun warnIfMappingsInherited(module: KSClassDeclaration) {
        val hasInheritedMapping = module.getAllFunctions().any { function ->
            generateSequence(seed = function) { method ->
                method.findOverridee() as? KSFunctionDeclaration
            }.any { declaration -> declaration.findAnnotation<AutoMapper>() != null }
        }

        if (!hasInheritedMapping) return

        logger.warn(
            symbol = module,
            message = DiagnosticFormatter.format(
                message = "No mappings generated for '${DiagnosticFormatter.localName(declaration = module)}'",
                details = "Only inherited @AutoMapper methods were found.",
                hint = "Override each required method and annotate the override with @AutoMapper.",
            ),
        )
    }

    /**
     * Keeps the first registration per signature, visiting method registrations before module registrations.
     */
    private fun prioritizeConverters(
        function: KSFunctionDeclaration,
        local: List<ConverterDefinition>,
        global: List<ConverterDefinition>,
    ): List<ConverterDefinition> {
        if (local.isEmpty() && global.isEmpty()) return emptyList()

        val registrations = buildList {
            local.forEach { converter ->
                add(Registration(converter = converter, scope = "@AutoMapper"))
            }

            global.forEach { converter ->
                add(Registration(converter = converter, scope = "@AutoMapperModule"))
            }
        }

        return registrations
            .groupBy { registration ->
                val converter = registration.converter

                Triple(
                    first = converter.from,
                    second = converter.to,
                    third = converter.contextTypes.toSet()
                )
            }
            .values
            .map { group ->
                if (group.size > 1) {
                    logger.warn(
                        symbol = function,
                        message = ConverterRegistrationDiagnostic.format(
                            group = group,
                            mapper = function,
                        ),
                    )
                }

                group.first().converter
            }
    }
}
