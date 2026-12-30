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

package io.github.jacksever.automapper.processor.generator

import com.google.devtools.ksp.ApiFeatures
import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.squareup.kotlinpoet.FileSpec
import io.github.jacksever.automapper.processor.builder.MapperFileBuilder
import io.github.jacksever.automapper.processor.builder.MapperFileBuilderImpl
import io.github.jacksever.automapper.processor.collector.MapperFileCollector
import io.github.jacksever.automapper.processor.collector.MapperFileCollectorImpl
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.model.MapperDefinition
import io.github.jacksever.automapper.processor.model.MapperFileDefinition
import io.github.jacksever.automapper.processor.model.NestedCall
import io.github.jacksever.automapper.processor.model.ResolvedMapperFile
import io.github.jacksever.automapper.processor.resolver.MappingTypeResolver
import io.github.jacksever.automapper.processor.resolver.NestedMapperResolver
import io.github.jacksever.automapper.processor.validator.MapperFileValidator
import io.github.jacksever.automapper.processor.validator.MappingSignatureValidator

/**
 * Generates mapper files for the modules ready in the current KSP round.
 */
internal interface MapperFileGenerator {

    /**
     * Validates files and signatures, rechecks previous calls affected by new overloads
     * and writes each active source group once.
     *
     * @param resolver resolver belonging to the current KSP round
     * @param apiFeatures processor-wide features shared with all KSP validation
     * @param modules valid modules returned by the annotation query
     */
    fun generateMapperFiles(
        resolver: Resolver,
        apiFeatures: ApiFeatures,
        modules: List<KSClassDeclaration>,
    )
}

/**
 * Owns source group collection, output validation, file assembly, and dependency-aware writes.
 *
 * Only symbol-free identifiers and recorded nested calls survive across rounds.
 * Builders receive current-round symbols, while only active groups with unique paths and signatures are written.
 *
 * @property logger logger shared with collection, validation, and file assembly
 * @property codeGenerator KSP output writer for the current processor invocation
 */
internal class MapperFileGeneratorImpl(
    private val logger: KSPLogger,
    private val codeGenerator: CodeGenerator,
) : MapperFileGenerator,
    MapperFileBuilder by MapperFileBuilderImpl(logger = logger),
    MapperFileCollector by MapperFileCollectorImpl(logger = logger) {

    /**
     * Tracks output paths across rounds of this compilation.
     */
    private val fileValidator = MapperFileValidator(logger = logger)

    /**
     * Tracks extensions that share a package even when their output paths differ.
     */
    private val signatureValidator = MappingSignatureValidator(logger = logger)

    /**
     * Lookup alone never marks a module as processed. Each active module generates all
     * its source groups together, including modules discovered earlier through package lookup.
     */
    private val processedModules = mutableSetOf<String>()

    /**
     * A later processor can add an overload to a package imported by an earlier file.
     * Index actual calls so only those in affected packages need to be checked again.
     */
    private val callsByPackage = mutableMapOf<String, MutableList<NestedCall>>()

    override fun generateMapperFiles(
        resolver: Resolver,
        apiFeatures: ApiFeatures,
        modules: List<KSClassDeclaration>,
    ) {
        val active = modules.filter { module ->
            processedModules.add(element = checkNotNull(module.qualifiedName).asString())
        }

        if (active.isEmpty()) return

        val previousCalls = active
            .map { module -> module.packageName.asString() }
            .distinct()
            .flatMap { packageName -> callsByPackage[packageName].orEmpty() }

        val callers = previousCalls
            .map(transform = NestedCall::module)
            .distinct()
            .mapNotNull { name ->
                resolver.getClassDeclarationByName(name = resolver.getKSNameFromString(name))
            }

        val types = MappingTypeResolver(resolver = resolver)
        val files = collectMapperFiles(
            types = types,
            modules = active,
            callers = callers,
            resolver = resolver,
            apiFeatures = apiFeatures,
        )

        val pathConflicts = fileValidator.findConflicts(files = files)
        val resolved = files
            .filterNot { file -> file.path in pathConflicts }
            .mapNotNull { file ->
                file.reportFailures {
                    val mappings = resolveMappings(file = file, types = types)

                    ResolvedMapperFile(file = file, mappings = mappings)
                }
            }

        val signatureConflicts = signatureValidator.findConflicts(files = resolved)
        val valid = resolved.filterNot { candidate -> candidate.file.path in signatureConflicts }
        val nestedMappers = NestedMapperResolver(files = valid, types = types)
        val callsByCaller = previousCalls.groupBy(keySelector = NestedCall::caller)

        valid.forEach { (file, mappings) ->
            if (!file.isActive) {
                val calls =
                    mappings.flatMap { mapping -> callsByCaller[mapping.signature].orEmpty() }

                file.reportFailures { nestedMappers.recheck(calls = calls, resolver = resolver) }

                return@forEach
            }

            file.reportFailures {
                val spec = buildMapperFile(
                    file = file,
                    types = types,
                    mappings = mappings,
                    nestedMappers = nestedMappers,
                )
                val calls = nestedMappers.calls(file = file)

                writeMapperFile(
                    fileSpec = spec,
                    dependencies = file.dependencies(aggregating = calls.isNotEmpty()),
                )

                calls.forEach { call ->
                    callsByPackage.getOrPut(key = call.selected.packageName) { mutableListOf() }
                        .add(element = call)
                }

                logger.info(message = "AutoMapperProcessor: Successfully generated '${file.fileName}'")
            }
        }
    }

    /**
     * Associates each output with its own inputs and directly registered mapper modules.
     * Imports depend on an open set of overloads. A new source file can introduce one,
     * so only files calling registered extensions require aggregating dependencies.
     */
    private fun MapperFileDefinition.dependencies(aggregating: Boolean): Dependencies {
        val allConverters = mappers.flatMap(transform = MapperDefinition::converters)
        val dependencies = buildList {
            add(element = module.containingFile)
            addAll(elements = registeredModules.map { provider -> provider.containingFile })
            add(element = source.containingFile)
            addAll(elements = mappers.map { definition -> definition.target.declaration.containingFile })
            addAll(elements = allConverters.map { converter -> converter.function.containingFile })
            addAll(elements = allConverters.map { converter -> converter.owner.containingFile })
        }
            .filterNotNull()
            .distinct()
            .toTypedArray()

        return Dependencies(aggregating = aggregating, *dependencies)
    }

    /**
     * Reports failures at either stage without suppressing unrelated source groups.
     */
    private inline fun <T> MapperFileDefinition.reportFailures(action: () -> T): T? =
        try {
            action()
        } catch (failure: MappingException) {
            logger.error(message = failure.message, symbol = failure.symbol ?: module)

            null
        } catch (failure: Throwable) {
            logger.error(message = "AutoMapperProcessor: Failed to generate mapper file '$fileName': ${failure.message}")
            failure.printStackTrace()

            null
        }

    /**
     * Writes the file header separately to leave an empty line before the Kotlin source.
     *
     * KotlinPoet emits file comments immediately before the package declaration. Rendering the
     * header separately preserves a plain empty separator without adding another comment line.
     */
    private fun writeMapperFile(fileSpec: FileSpec, dependencies: Dependencies) {
        val output = codeGenerator.createNewFile(
            fileName = fileSpec.name,
            dependencies = dependencies,
            packageName = fileSpec.packageName,
        )

        output.bufferedWriter().use { writer ->
            if (fileSpec.comment.isNotEmpty()) {
                fileSpec.comment.toString().lineSequence().forEach { line ->
                    writer.appendLine("// $line")
                }
                writer.appendLine()
            }

            fileSpec.toBuilder().clearComment().build().writeTo(out = writer)
        }
    }
}
