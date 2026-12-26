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

import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration

/**
 * Simulates an annotation query that exposes only a dirty module while package lookup
 * can still resolve the unchanged source declarations, as in incremental processing.
 */
internal class ActiveModuleProvider(private val moduleName: String) : SymbolProcessorProvider {

    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor {
        val processor = AutoMapperProcessor(
            logger = environment.logger,
            codeGenerator = environment.codeGenerator,
        )

        return object : SymbolProcessor by processor {

            override fun process(resolver: Resolver): List<KSAnnotated> =
                processor.process(resolver = object : Resolver by resolver {

                    override fun getSymbolsWithAnnotation(
                        annotationName: String,
                        inDepth: Boolean,
                    ): Sequence<KSAnnotated> =
                        resolver.getSymbolsWithAnnotation(
                            annotationName = annotationName,
                            inDepth = inDepth
                        ).filter { symbol ->
                            symbol is KSClassDeclaration && symbol.qualifiedName?.asString() == moduleName
                        }
                })
        }
    }
}

/**
 * Introduces a mapper module after the first processing round.
 */
internal class AdditionalModuleProvider(private val source: String) : SymbolProcessorProvider {

    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor =
        object : SymbolProcessor {

            /**
             * Ensures the extra module is emitted only in the first round.
             */
            private var generated = false

            override fun process(resolver: Resolver): List<KSAnnotated> {
                if (!generated) {
                    val files = resolver.getAllFiles().toList().toTypedArray()

                    environment.codeGenerator.createNewFile(
                        dependencies = Dependencies(aggregating = false, *files),
                        packageName = "example",
                        fileName = "AdditionalModule",
                    ).bufferedWriter().use { writer ->
                        writer.write(source)
                    }

                    generated = true
                }

                return emptyList()
            }
        }
}
