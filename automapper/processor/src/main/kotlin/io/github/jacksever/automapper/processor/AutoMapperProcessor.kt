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

package io.github.jacksever.automapper.processor

import com.google.devtools.ksp.ApiFeatures
import com.google.devtools.ksp.buildApiFeatures
import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.validate
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.processor.generator.MapperFileGenerator
import io.github.jacksever.automapper.processor.generator.MapperFileGeneratorImpl

/**
 * Processes mapper modules and defers declarations that are not ready in the current KSP round.
 *
 * Valid modules are passed to [MapperFileGenerator]. File ownership, mapping collection,
 * assembly, and output writing belong to that generation pipeline.
 *
 * @property logger logger used to report processing rounds and unexpected failures
 * @property codeGenerator KSP output writer passed to the file generator
 */
internal class AutoMapperProcessor(
    private val logger: KSPLogger,
    private val codeGenerator: CodeGenerator,
) : SymbolProcessor,
    MapperFileGenerator by MapperFileGeneratorImpl(logger = logger, codeGenerator = codeGenerator) {

    override val apiFeatures: ApiFeatures = buildApiFeatures {
        enableBackingFields = true
        enableContextParameters = true
    }

    override fun process(resolver: Resolver): List<KSAnnotated> = runCatching {
        logger.info(message = "AutoMapperProcessor: Starting processing round...")

        val symbols =
            resolver.getSymbolsWithAnnotation(checkNotNull(AutoMapperModule::class.qualifiedName))
        val (validSymbols, invalidSymbols) = symbols.partition { symbol ->
            symbol.validate(apiFeatures = apiFeatures)
        }

        logger.info(message = "AutoMapperProcessor: Found ${symbols.toList().size} annotated symbols. Valid: ${validSymbols.size}, Invalid (deferred): ${invalidSymbols.size}")

        generateMapperFiles(
            resolver = resolver,
            apiFeatures = apiFeatures,
            modules = validSymbols.filterIsInstance<KSClassDeclaration>(),
        )

        logger.info(message = "AutoMapperProcessor: Round processing finished successfully")

        invalidSymbols
    }.getOrElse { throwable ->
        logger.error(message = "AutoMapperProcessor: Critical error during processing: ${throwable.message}")
        throwable.printStackTrace()

        emptyList()
    }
}
