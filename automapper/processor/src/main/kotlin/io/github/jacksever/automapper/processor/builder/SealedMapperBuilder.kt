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
import com.google.devtools.ksp.symbol.ClassKind
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.buildCodeBlock
import com.squareup.kotlinpoet.ksp.toTypeName
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.PropertyMapping
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.helper.ParameterHelper.buildConstructorParameters
import io.github.jacksever.automapper.processor.model.ConverterDefinition
import io.github.jacksever.automapper.processor.model.MappingContext
import io.github.jacksever.automapper.processor.model.MappingType

/**
 * Generates mapping code for sealed classes and interfaces.
 *
 * This builder ensures that both the source and target sealed hierarchies have a matching structure.
 * It recursively finds all "leaf" subclasses and verifies that each source leaf has a
 * corresponding target leaf, using custom [PropertyMapping] rules if provided.
 *
 * If the hierarchies do not match, the build is failed with a clear error, preventing the generation
 * of a non-exhaustive `when` expression and ensuring compile-time safety.
 * Multiple target leaves matching the same name are rejected after generic filtering.
 * Object leaves must map to objects and class leaves to classes.
 */
internal class SealedMapperBuilder(
    private val logger: KSPLogger,
    private val context: MappingContext,
    private val defaultValues: List<DefaultValue>,
    private val converters: List<ConverterDefinition>,
    private val propertyMappings: List<PropertyMapping>,
) : MapperBuilder {

    /**
     * Validates the sealed hierarchies and generates an exhaustive `when` expression if they match.
     *
     * A fallback branch covers nominal subclasses excluded by the receiver's generic arguments,
     * because Kotlin can still require those unreachable cases for exhaustiveness.
     *
     * Example output:
     * ```
     * return when(this) {
     *     Source.Sub1 -> Target.Sub1
     *     is Source.Sub2 -> Target.LegacySub2(
     *         prop = prop
     *     )
     * }
     * ```
     */
    override fun buildConversion(from: MappingType, to: MappingType): CodeBlock =
        buildCodeBlock {
            val targetLeavesByName = context.types.leaves(root = to)
                .distinctBy { leaf -> leaf.declaration }
                .groupBy { leaf -> leaf.declaration.simpleName.asString() }
            val sourceLeaves = context.types.leaves(root = from)
                .distinctBy { leaf -> leaf.declaration }

            val sourceLeafNames = sourceLeaves
                .map { leaf -> leaf.declaration.simpleName.asString() }.toSet()
            val (classMappings, fieldMappings) = propertyMappings
                .partition { property -> property.from in sourceLeafNames }
            val customClassMappings = classMappings
                .associate { property -> property.from to property.to }

            val missingInTarget = sourceLeaves.mapNotNull { sourceLeaf ->
                val sourceName = sourceLeaf.declaration.simpleName.asString()
                val targetName = customClassMappings[sourceName] ?: sourceName

                if (targetName !in targetLeavesByName) sourceName else null
            }

            if (missingInTarget.isNotEmpty()) {
                logger.error(
                    message = buildString {
                        append("Cannot generate sealed mapper from ${from.declaration.simpleName.asString()} to ${to.declaration.simpleName.asString()}. ")
                        append("Target hierarchy is missing implementations for: ${missingInTarget.joinToString()}. ")
                        append("Please ensure all leaf subclasses have a matching counterpart by name, or provide a @PropertyMapping for them")
                    },
                    symbol = to.declaration
                )
                error(message = "Sealed mapping failed due to mismatched hierarchies")
            }

            val leafMappings = sourceLeaves.map { source ->
                val sourceName = source.declaration.simpleName.asString()
                val targetName = customClassMappings[sourceName] ?: sourceName
                val candidates = targetLeavesByName.getValue(key = targetName)
                val target = candidates.singleOrNull()
                    ?: reportAmbiguousTarget(
                        source = source,
                        target = to,
                        targetName = targetName,
                        candidates = candidates,
                    )

                validateLeafKinds(source = source, target = target)

                source to target
            }

            beginControlFlow(controlFlow = "return when (this)")
            leafMappings.forEach { (source, targetSub) ->
                if (source.declaration.classKind == ClassKind.OBJECT) {
                    addStatement(
                        "%T -> %T",
                        source.type.toTypeName(typeParamResolver = context.typeParameters),
                        targetSub.constructorType.toTypeName(typeParamResolver = context.typeParameters),
                    )
                } else {
                    val params = buildConstructorParameters(
                        source = source,
                        logger = logger,
                        context = context,
                        target = targetSub,
                        converters = converters,
                        defaultValues = defaultValues,
                        propertyMappings = fieldMappings,
                    )

                    add(
                        "is %T -> %T(\n",
                        source.type.toTypeName(typeParamResolver = context.typeParameters),
                        targetSub.constructorType.toTypeName(typeParamResolver = context.typeParameters),
                    )
                    indent()
                    params
                        .filter { parameter -> parameter.isNotEmpty() }
                        .forEach { param ->
                            add(param)
                            add(",\n")
                        }
                    unindent()
                    add(")\n")
                }
            }

            if (sourceLeaves.size < context.types.leafDeclarations(declaration = from.declaration).distinct().size) {
                addStatement(
                    "else -> throw %T(%S)",
                    ClassName("kotlin", "IllegalStateException"),
                    "Unexpected sealed subtype for ${from.type}"
                )
            }
            endControlFlow()
        }

    /**
     * Checks the resolved pair before emitting a singleton reference or a constructor call.
     */
    private fun validateLeafKinds(source: MappingType, target: MappingType) {
        val sourceKind = source.declaration.classKind
        val targetKind = target.declaration.classKind
        val sourceIsObject = sourceKind == ClassKind.OBJECT
        val targetIsObject = targetKind == ClassKind.OBJECT

        if (sourceIsObject == targetIsObject) return

        val sourceType = source.type.toTypeName(typeParamResolver = context.typeParameters)
        val targetType = target.type.toTypeName(typeParamResolver = context.typeParameters)

        val message = buildString {
            append("Incompatible sealed leaf mapping from ${sourceKind.name.lowercase()} '$sourceType' ")
            append("to ${targetKind.name.lowercase()} '$targetType'. ")
            append("Map objects to objects and classes to classes, or write an explicit mapping function.")
        }

        logger.error(message = message, symbol = context.function)

        throw MappingException(message = message)
    }

    /**
     * Reports distinct compatible leaves that compete for the same target name.
     *
     * The diagnostic belongs to the mapper declaration, including when its reverse direction fails.
     * Candidate names are sorted so their order does not depend on hierarchy traversal.
     */
    private fun reportAmbiguousTarget(
        source: MappingType,
        target: MappingType,
        targetName: String,
        candidates: List<MappingType>,
    ): Nothing {
        val names = candidates.map { candidate ->
            candidate.declaration.qualifiedName?.asString()
                ?: candidate.declaration.simpleName.asString()
        }.sorted().joinToString()

        val sourceType = source.type.toTypeName(typeParamResolver = context.typeParameters)
        val targetType = target.type.toTypeName(typeParamResolver = context.typeParameters)

        val message = buildString {
            append("Ambiguous sealed leaf mapping from '$sourceType' to '$targetType': ")
            append("multiple target leaves matching '$targetName': $names. ")
            append("Use unique target leaf names or write an explicit mapping function")
        }

        logger.error(message = message, symbol = context.function)

        throw MappingException(message = message)
    }
}
