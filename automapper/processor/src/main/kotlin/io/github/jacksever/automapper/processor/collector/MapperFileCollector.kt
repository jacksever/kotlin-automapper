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
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.validate
import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.processor.extension.findAnnotation
import io.github.jacksever.automapper.processor.formatter.DiagnosticFormatter
import io.github.jacksever.automapper.processor.model.ConverterDefinition
import io.github.jacksever.automapper.processor.model.MapperFileDefinition
import io.github.jacksever.automapper.processor.resolver.MappingTypeResolver

/**
 * Collects source groups needed to check output ownership and generate the active modules.
 */
internal interface MapperFileCollector {

    /**
     * Collects active modules and unchanged source modules in the same output packages.
     *
     * @param resolver resolver belonging to the current KSP round
     * @param types shared resolver for mapping types and aliases
     * @param modules valid modules returned by the current annotation query
     * @param apiFeatures processor-wide features used by all KSP validation
     * @return source groups not yet collected during this processor invocation
     */
    fun collectMapperFiles(
        resolver: Resolver,
        apiFeatures: ApiFeatures,
        types: MappingTypeResolver,
        modules: List<KSClassDeclaration>,
    ): List<MapperFileDefinition>
}

/**
 * Discovers mapper file owners and reuses the existing definition and converter collectors.
 *
 * Only module names are retained across rounds. Previously collected modules are not parsed
 * again, so package discovery cannot repeat converter diagnostics or regenerate their files.
 *
 * @property logger logger shared with definition and converter collection
 */
internal class MapperFileCollectorImpl(private val logger: KSPLogger) : MapperFileCollector,
    ConverterCollector by ConverterCollectorImpl(logger = logger),
    MapperDefinitionCollector by MapperDefinitionCollectorImpl(logger = logger) {

    private val collectedModules = mutableSetOf<String>()

    override fun collectMapperFiles(
        resolver: Resolver,
        apiFeatures: ApiFeatures,
        types: MappingTypeResolver,
        modules: List<KSClassDeclaration>,
    ): List<MapperFileDefinition> =
        findSourceModules(resolver = resolver, apiFeatures = apiFeatures, modules = modules)
            .filter { module -> collectedModules.add(element = checkNotNull(module.qualifiedName).asString()) }
            .flatMap { module -> collectMapperFiles(module = module, types = types) }

    /**
     * Includes unchanged source modules from affected packages when checking file ownership.
     *
     * Incremental annotation queries can omit unchanged modules. Package lookup sees those
     * declarations as well; dependency modules are excluded because their files are not generated here.
     * All returned symbols belong to the current round.
     */
    @OptIn(KspExperimental::class)
    private fun findSourceModules(
        resolver: Resolver,
        apiFeatures: ApiFeatures,
        modules: List<KSClassDeclaration>,
    ): List<KSClassDeclaration> {
        val packages = modules.map { module -> module.packageName.asString() }.distinct()
        val neighbors = packages.asSequence().flatMap { packageName ->
            resolver.getDeclarationsFromPackage(packageName = packageName)
                .filterIsInstance<KSClassDeclaration>()
                .flatMap { declaration -> declaration.sourceModules() }
        }

        return (modules.asSequence() + neighbors)
            .distinctBy { module -> module.qualifiedName?.asString() }
            .filter { module -> module.qualifiedName?.asString() !in collectedModules }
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
     */
    private fun collectMapperFiles(
        types: MappingTypeResolver,
        module: KSClassDeclaration,
    ): List<MapperFileDefinition> {
        val moduleAnnotation = module.findAnnotation<AutoMapperModule>() ?: return emptyList()
        val packageName = module.packageName.asString()

        val globalConverters = collectConverters(
            types = types,
            packageName = packageName,
            annotation = moduleAnnotation,
        ) ?: return emptyList()

        return module.declarations
            .filterIsInstance<KSFunctionDeclaration>()
            .mapNotNull { function ->
                val annotation = function.findAnnotation<AutoMapper>() ?: return@mapNotNull null
                val localConverters = collectConverters(
                    types = types,
                    annotation = annotation,
                    packageName = packageName,
                ) ?: return@mapNotNull null

                val converters = prioritizeConverters(
                    function = function,
                    local = localConverters,
                    global = globalConverters,
                )

                collectMapperDefinition(
                    types = types,
                    function = function,
                    converters = converters,
                    mapperAnnotation = annotation,
                )
            }
            .groupBy { definition -> definition.source.declaration }
            .map { (source, definitions) ->
                MapperFileDefinition(module = module, source = source, mappers = definitions)
            }
    }

    /**
     * Preserves local-before-module converter priority and the existing duplicate warnings.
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
                if (group.size > 1) warnDuplicate(function = function, group = group)

                group.first().converter
            }
    }

    /**
     * Describes the retained registration even when all candidates share one scope.
     */
    private fun warnDuplicate(function: KSFunctionDeclaration, group: List<Registration>) {
        val selected = group.first()
        val converter = selected.converter
        val hint = if (group.last().scope != selected.scope) {
            "Method registrations take priority. Remove redundant registrations if this override is unintended."
        } else {
            "Keep only one converter for this signature in ${selected.scope}."
        }

        logger.warn(
            symbol = function,
            message = DiagnosticFormatter.format(
                mapper = function,
                message = "Found multiple converters for ${converter.from} -> ${converter.to}",
                details = "Selected: $selected\nIgnored: ${group.drop(n = 1).joinToString()}",
                hint = hint,
            ),
        )
    }

    /**
     * Retains registration provenance only during duplicate resolution.
     */
    private data class Registration(val converter: ConverterDefinition, val scope: String) {

        override fun toString(): String =
            "${converter.owner.simpleName.asString()}.${converter.function.simpleName.asString()} ($scope)"
    }
}
