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
import io.github.jacksever.automapper.processor.resolver.MappingTypeResolver
import io.github.jacksever.automapper.processor.validator.MapperFileValidator

/**
 * Generates mapper files for the modules ready in the current KSP round.
 */
internal interface MapperFileGenerator {

    /**
     * Checks file ownership before building and writing active source groups.
     *
     * @param resolver resolver belonging to the current KSP round
     * @param modules valid modules returned by the annotation query
     * @param apiFeatures processor-wide features shared with all KSP validation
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
 * Collection and ownership state contain only string identifiers between KSP rounds.
 * Builders receive current-round symbols, while only active groups with unique paths are written.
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

    private val fileValidator = MapperFileValidator(logger = logger)

    override fun generateMapperFiles(
        resolver: Resolver,
        apiFeatures: ApiFeatures,
        modules: List<KSClassDeclaration>,
    ) {
        val types = MappingTypeResolver(resolver = resolver)
        val files = collectMapperFiles(
            types = types,
            modules = modules,
            resolver = resolver,
            apiFeatures = apiFeatures,
        )
        val conflicts = fileValidator.findConflicts(files = files)

        files
            .filter { file -> file.module in modules && file.path !in conflicts }
            .forEach { file -> generateMapper(types = types, file = file) }
    }

    /**
     * Builds and writes one mapper file after its output path has passed ownership validation.
     *
     * Dependencies retain the originating module, models, and registered converters for KSP
     * incremental builds.
     */
    private fun generateMapper(types: MappingTypeResolver, file: MapperFileDefinition) {
        val (module, sourceClass, mappers) = file
        val fileName = file.fileName

        logger.info(message = "AutoMapperProcessor: Generating mapper file '$fileName' for source class '${sourceClass.qualifiedName?.asString()}'")

        runCatching {
            val fileSpec = buildMapperFile(
                types = types,
                module = module,
                mappers = mappers,
                fileName = fileName,
                packageName = file.packageName,
            )

            val allConverters = mappers.flatMap(transform = MapperDefinition::converters)
            val dependencies = buildList {
                add(element = module.containingFile)
                add(element = sourceClass.containingFile)
                addAll(elements = mappers.map { definition -> definition.target.declaration.containingFile })
                addAll(elements = allConverters.map { converter -> converter.function.containingFile })
                addAll(elements = allConverters.map { converter -> converter.owner.containingFile })
            }
                .filterNotNull()
                .distinct()
                .toTypedArray()

            writeMapperFile(
                fileSpec = fileSpec,
                dependencies = Dependencies(aggregating = false, *dependencies),
            )

            logger.info(message = "AutoMapperProcessor: Successfully generated '$fileName'")
        }.onFailure { throwable ->
            when (throwable) {
                is MappingException -> {
                    // Don't rethrow, just log and skip file generation
                    logger.info(message = "AutoMapperProcessor: Aborted generation of '$fileName' due to a mapping error. See previous errors for details")
                }

                else -> {
                    logger.error(message = "AutoMapperProcessor: Failed to generate mapper file '$fileName': ${throwable.message}")
                    throwable.printStackTrace()
                }
            }
        }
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
