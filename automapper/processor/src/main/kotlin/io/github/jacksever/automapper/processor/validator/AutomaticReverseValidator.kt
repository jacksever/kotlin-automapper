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

package io.github.jacksever.automapper.processor.validator

import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.Modifier
import io.github.jacksever.automapper.annotation.PropertyMapping
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.formatter.DiagnosticFormatter
import io.github.jacksever.automapper.processor.model.MapperDefinition
import io.github.jacksever.automapper.processor.model.MappingType
import io.github.jacksever.automapper.processor.resolver.MappingTypeResolver

/**
 * Rejects automatic inverses that must choose between explicit and implicit name assignments.
 *
 * Reads are resolved using the forward generation rules. Explicit swaps and unrelated same-named
 * members therefore do not create false conflicts. This check does not require lossless conversions.
 */
internal class AutomaticReverseValidator {

    /**
     * Checks an original reversible declaration after both directions pass explicit rule validation.
     *
     * One-way declarations retain explicit-rule precedence. Purely explicit duplicate assignments
     * and repeated sealed leaf names remain covered by their existing validators.
     *
     * @param definition original mapper declaration before reverse expansion
     * @param types type resolver shared by the current KSP round
     * @throws MappingException when an implicit assignment conflicts with the automatic inverse
     */
    fun validate(definition: MapperDefinition, types: MappingTypeResolver) {
        if (!definition.reversible || definition.propertyMappings.isEmpty()) return

        val source = definition.source.declaration
        val target = definition.target.declaration

        when {
            source.classKind == ClassKind.ENUM_CLASS && target.classKind == ClassKind.ENUM_CLASS -> {
                validateEnum(definition = definition)
            }

            Modifier.SEALED in source.modifiers && Modifier.SEALED in target.modifiers -> {
                validateSealed(definition = definition, types = types)
            }

            Modifier.DATA in source.modifiers && Modifier.DATA in target.modifiers -> {
                validateProperties(
                    definition = definition,
                    source = definition.source,
                    target = definition.target,
                    rules = definition.propertyMappings,
                )
            }
        }
    }

    /**
     * Resolves renamed and same-named entries before checking whether one target merges both.
     */
    private fun validateEnum(definition: MapperDefinition) {
        val rules = definition.propertyMappings.associateBy { rule -> rule.from }
        val targetNames = definition.target.enumEntryNames()
        val assignments = definition.source.enumEntryNames().mapNotNull { sourceName ->
            val rule = rules[sourceName]
            val targetName = rule?.to ?: sourceName

            if (targetName !in targetNames) return@mapNotNull null

            Assignment(
                source = "${definition.source.qualifiedName()}.$sourceName",
                target = "${definition.target.qualifiedName()}.$targetName",
                explicit = rule != null,
            )
        }

        validateAssignments(
            definition = definition,
            assignments = assignments,
            key = { assignment -> assignment.target },
        )
    }

    /**
     * Checks variant merges and constructor assignments in each unambiguous compatible leaf pair.
     */
    private fun validateSealed(definition: MapperDefinition, types: MappingTypeResolver) {
        val sources = types.leaves(root = definition.source).distinctBy { leaf -> leaf.declaration }
        val targetsByName = types.leaves(root = definition.target)
            .distinctBy { leaf -> leaf.declaration }
            .groupBy { leaf -> leaf.declaration.simpleName.asString() }
        val sourceNames = sources.map { leaf -> leaf.declaration.simpleName.asString() }.toSet()
        val (variants, properties) = definition.propertyMappings.partition { rule -> rule.from in sourceNames }
        val renames = variants.associateBy { rule -> rule.from }
        val pairs = sources.mapNotNull { source ->
            val sourceName = source.declaration.simpleName.asString()
            val rule = renames[sourceName]
            val targetName = rule?.to ?: sourceName
            val target = targetsByName[targetName]?.singleOrNull() ?: return@mapNotNull null

            LeafPair(source = source, target = target, explicitVariant = rule != null)
        }

        validateAssignments(
            definition = definition,
            assignments = pairs.map { pair ->
                Assignment(
                    source = pair.source.qualifiedName(),
                    target = pair.target.qualifiedName(),
                    explicit = pair.explicitVariant,
                )
            },
            key = { assignment -> assignment.target },
        )

        pairs.forEach { pair ->
            validateProperties(
                rules = properties,
                source = pair.source,
                target = pair.target,
                definition = definition,
            )
        }
    }

    /**
     * Checks only source reads actually used to populate target constructor parameters.
     *
     * A body property on the target is not a forward assignment. Missing source properties use
     * defaults or nested construction and do not introduce a competing direct inverse candidate.
     */
    private fun validateProperties(
        source: MappingType,
        target: MappingType,
        definition: MapperDefinition,
        rules: List<PropertyMapping>,
    ) {
        val sourceNames = source.declaration.getAllProperties()
            .map { property -> property.simpleName.asString() }.toSet()
        val rulesByTarget = rules.associateBy { rule -> rule.to }

        val assignments =
            target.declaration.primaryConstructor?.parameters.orEmpty().mapNotNull { parameter ->
                val targetName = parameter.name?.asString() ?: return@mapNotNull null
                val rule = rulesByTarget[targetName]
                val sourceName = rule?.from ?: targetName

                if (sourceName !in sourceNames) return@mapNotNull null

                Assignment(
                    source = "${source.qualifiedName()}.$sourceName",
                    target = "${target.qualifiedName()}.$targetName",
                    explicit = rule != null,
                )
            }

        validateAssignments(
            definition = definition,
            assignments = assignments,
            key = { assignment -> assignment.source })
    }

    /**
     * Finds a name collision that combines an explicit rule with an effective name match.
     */
    private fun validateAssignments(
        definition: MapperDefinition,
        assignments: List<Assignment>,
        key: (Assignment) -> String,
    ) {
        val conflict = assignments.groupBy(keySelector = key).values.firstOrNull { candidates ->
            candidates.any { candidate -> candidate.explicit } && candidates.any { candidate -> !candidate.explicit }
        } ?: return
        val prefix = "${definition.function.packageName.asString()}."
        val choices = conflict
            .sortedWith(comparator = compareBy(Assignment::source, Assignment::target))
            .joinToString(separator = "\n") { assignment ->
                val origin = if (assignment.explicit) "explicit rule" else "name match"

                val source = assignment.source.removePrefix(prefix = prefix)
                val target = assignment.target.removePrefix(prefix = prefix)

                "  - $source -> $target ($origin)"
            }

        val message = DiagnosticFormatter.format(
            mapper = definition.function,
            source = definition.target.type,
            target = definition.source.type,
            message = "Ambiguous automatic reverse mapping",
            details = "Conflicting forward assignments:\n$choices",
            hint = "Set reversible = false or declare separate one-way mappings with explicit reverse rules.",
        )

        throw MappingException(message = message, symbol = definition.function)
    }

    /**
     * Reads enum entries without including companion objects or body properties.
     */
    private fun MappingType.enumEntryNames(): Set<String> = declaration.declarations
        .filterIsInstance<KSClassDeclaration>()
        .filter { entry -> entry.classKind == ClassKind.ENUM_ENTRY }
        .map { entry -> entry.simpleName.asString() }
        .toSet()

    /**
     * Identifies a model or leaf independently of its import spelling.
     */
    private fun MappingType.qualifiedName(): String =
        declaration.qualifiedName?.asString() ?: declaration.simpleName.asString()

    /**
     * Records the original direction and origin of one actual name assignment.
     */
    private data class Assignment(
        val source: String,
        val target: String,
        val explicit: Boolean,
    )

    /**
     * Holds one compatible leaf pair without merging properties from other receiver types.
     */
    private data class LeafPair(
        val source: MappingType,
        val target: MappingType,
        val explicitVariant: Boolean,
    )
}
