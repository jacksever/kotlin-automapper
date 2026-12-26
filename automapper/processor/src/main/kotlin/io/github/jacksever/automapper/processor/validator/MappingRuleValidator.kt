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

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.Modifier
import io.github.jacksever.automapper.annotation.PropertyMapping
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.model.MapperDefinition
import io.github.jacksever.automapper.processor.model.MappingType
import io.github.jacksever.automapper.processor.resolver.MappingTypeResolver

/**
 * Validates explicit rule names and assignments before a mapping function is generated.
 *
 * Each generated direction is checked independently. Sealed property rules are shared across
 * compatible leaf pairs and need to apply to at least one pair, rather than every leaf.
 *
 * @property logger logger used to attach diagnostics to the mapper declaration
 */
internal class MappingRuleValidator(private val logger: KSPLogger) {

    /**
     * Rejects unknown names and duplicate assignments for the selected root strategy.
     *
     * Constructor defaults do not hide invalid explicit rules. A known fallback may remain unused
     * for a particular input; this validation checks its target name, not runtime applicability.
     *
     * @param definition one forward or reverse mapping direction
     * @param types type resolver shared by the current KSP round
     * @throws MappingException when an explicit rule is invalid
     */
    fun validate(definition: MapperDefinition, types: MappingTypeResolver) {
        if (definition.propertyMappings.isEmpty() && definition.defaultValues.isEmpty()) return

        val source = definition.source.declaration
        val target = definition.target.declaration

        when {
            source.classKind == ClassKind.ENUM_CLASS && target.classKind == ClassKind.ENUM_CLASS -> {
                validateVariants(
                    definition = definition,
                    rules = definition.propertyMappings,
                    sourceNames = definition.source.enumEntryNames(),
                    targetNames = definition.target.enumEntryNames(),
                )
                validateDefaults(definition = definition, targetNames = emptySet())
            }

            Modifier.SEALED in source.modifiers && Modifier.SEALED in target.modifiers -> {
                validateSealed(definition = definition, types = types)
            }

            Modifier.DATA in source.modifiers && Modifier.DATA in target.modifiers -> {
                validateProperties(
                    definition = definition,
                    rules = definition.propertyMappings,
                    scopes = listOf(
                        PropertyScope(source = definition.source, target = definition.target)
                    ),
                )
            }
        }
    }

    /**
     * Uses the same leaf-name classification and generic filtering as sealed code generation.
     *
     * Repeated paths to one declaration do not create additional scopes. Ambiguous target leaves
     * remain the sealed builder's responsibility; all potential pairs are retained for rule checks.
     */
    private fun validateSealed(definition: MapperDefinition, types: MappingTypeResolver) {
        val sources = types.leaves(root = definition.source).distinctBy { leaf -> leaf.declaration }
        val targets = types.leaves(root = definition.target).distinctBy { leaf -> leaf.declaration }
        val sourceNames = sources.map { leaf -> leaf.declaration.simpleName.asString() }.toSet()
        val (variants, properties) = definition.propertyMappings.partition { rule -> rule.from in sourceNames }

        validateVariants(
            rules = variants,
            definition = definition,
            sourceNames = sourceNames,
            targetNames = targets.map { leaf -> leaf.declaration.simpleName.asString() }.toSet(),
        )

        val renames = variants.associate { rule -> rule.from to rule.to }
        val targetsByName = targets.groupBy { leaf -> leaf.declaration.simpleName.asString() }
        val scopes = sources.flatMap { source ->
            val sourceName = source.declaration.simpleName.asString()
            val targetName = renames[sourceName] ?: sourceName

            targetsByName[targetName].orEmpty()
                .map { target -> PropertyScope(source = source, target = target) }
        }

        validateProperties(definition = definition, rules = properties, scopes = scopes)

        if (properties.isEmpty()) return

        scopes.forEach { scope ->
            val targetName = scope.target.declaration.simpleName.asString()

            if (targetsByName.getValue(key = targetName).size == 1) {
                validateSharedRenames(definition = definition, scope = scope, rules = properties)
            }
        }
    }

    /**
     * Rejects silent loss of a matching source property before any fallback can replace it.
     */
    private fun validateSharedRenames(
        scope: PropertyScope,
        definition: MapperDefinition,
        rules: List<PropertyMapping>,
    ) {
        val rule = rules.firstOrNull(predicate = scope::hidesProperty) ?: return
        val source = scope.source.declaration.qualifiedName?.asString()
        val target = scope.target.declaration.qualifiedName?.asString()

        reportInvalidRule(
            definition = definition,
            problem = "PropertyMapping(from = '${rule.from}', to = '${rule.to}') would ignore source property " +
                    "'${rule.to}' in $source -> $target because '${rule.from}' is missing. " +
                    "Use consistent source property names or map the variants separately.",
        )
    }

    /**
     * Checks enum-entry or sealed-variant rules, keyed by their source name.
     */
    private fun validateVariants(
        sourceNames: Set<String>,
        targetNames: Set<String>,
        definition: MapperDefinition,
        rules: List<PropertyMapping>,
    ) {
        validateUniqueMappings(
            rules = rules,
            definition = definition,
            key = { rule -> rule.from },
            assignment = "source variant",
        )

        validateNames(
            rules = rules,
            definition = definition,
            sourceNames = sourceNames,
            targetNames = targetNames,
        )
    }

    /**
     * Checks constructor assignments without forbidding one source property in several targets.
     */
    private fun validateProperties(
        scopes: List<PropertyScope>,
        definition: MapperDefinition,
        rules: List<PropertyMapping>,
    ) {
        validateUniqueMappings(
            rules = rules,
            definition = definition,
            key = { rule -> rule.to },
            assignment = "target property",
        )

        val targetNames = scopes.flatMap { scope -> scope.targetNames }.toSet()

        validateNames(
            rules = rules,
            definition = definition,
            targetNames = targetNames,
            sourceNames = scopes.flatMap { scope -> scope.sourceNames }.toSet(),
        )

        rules.forEach { rule ->
            if (scopes.none { scope -> rule.from in scope.sourceNames && rule.to in scope.targetNames }) {
                reportInvalidRule(
                    definition = definition,
                    problem = "PropertyMapping(from = '${rule.from}', to = '${rule.to}') does not apply to any mapped leaf pair",
                )
            }
        }

        validateDefaults(definition = definition, targetNames = targetNames)
    }

    /**
     * Rejects repeated keys, including identical copies of the same rule.
     */
    private fun validateUniqueMappings(
        assignment: String,
        definition: MapperDefinition,
        rules: List<PropertyMapping>,
        key: (PropertyMapping) -> String,
    ) {
        val duplicate = rules.groupBy(keySelector = key).entries
            .firstOrNull { entry -> entry.value.size > 1 }
            ?: return

        reportInvalidRule(
            definition = definition,
            problem = "Duplicate PropertyMapping rules for $assignment '${duplicate.key}'",
        )
    }

    /**
     * Requires explicit names to exist even when Kotlin defaults would allow generation to succeed.
     */
    private fun validateNames(
        sourceNames: Set<String>,
        targetNames: Set<String>,
        definition: MapperDefinition,
        rules: List<PropertyMapping>,
    ) {
        rules.forEach { rule ->
            if (rule.from !in sourceNames) {
                reportInvalidRule(
                    definition = definition,
                    problem = "Unknown source name '${rule.from}' in PropertyMapping",
                )
            }

            if (rule.to !in targetNames) {
                reportInvalidRule(
                    definition = definition,
                    problem = "Unknown target name '${rule.to}' in PropertyMapping",
                )
            }
        }
    }

    /**
     * Validates constructor property names and uniqueness across all fallback modes.
     */
    private fun validateDefaults(definition: MapperDefinition, targetNames: Set<String>) {
        val duplicate = definition.defaultValues.groupBy { default -> default.property }.entries
            .firstOrNull { entry -> entry.value.size > 1 }

        if (duplicate != null) {
            reportInvalidRule(
                definition = definition,
                problem = "Duplicate DefaultValue rules for property '${duplicate.key}'",
            )
        }

        definition.defaultValues.forEach { default ->
            if (default.property !in targetNames) {
                reportInvalidRule(
                    definition = definition,
                    problem = "DefaultValue specified for non-existent property '${default.property}' in ${definition.target.declaration.simpleName.asString()}",
                )
            }
        }
    }

    /**
     * Reads enum entries without including body properties or companion declarations.
     */
    private fun MappingType.enumEntryNames(): Set<String> = declaration.declarations
        .filterIsInstance<KSClassDeclaration>()
        .filter { entry -> entry.classKind == ClassKind.ENUM_ENTRY }
        .map { entry -> entry.simpleName.asString() }
        .toSet()

    /**
     * Reports the declaration and generated direction before aborting file generation.
     */
    private fun reportInvalidRule(definition: MapperDefinition, problem: String): Nothing {
        val source = definition.source.declaration.qualifiedName?.asString()
        val target = definition.target.declaration.qualifiedName?.asString()
        val mapper = definition.function.qualifiedName?.asString()
        val message = "$problem (mapper '$mapper', $source -> $target)"

        logger.error(message = message, symbol = definition.function)

        throw MappingException(message = message)
    }

    /**
     * Describes names visible to constructor mapping for one actual source/target pair.
     */
    private class PropertyScope(val source: MappingType, val target: MappingType) {
        val sourceNames = source.declaration.getAllProperties()
            .map { property -> property.simpleName.asString() }
            .toSet()

        val targetNames = target.declaration.primaryConstructor?.parameters.orEmpty()
            .mapNotNull { parameter -> parameter.name?.asString() }
            .toSet()

        /**
         * Detects a shared rename that would suppress a direct property match on this leaf.
         */
        fun hidesProperty(rule: PropertyMapping): Boolean =
            rule.to in targetNames && rule.to in sourceNames && rule.from !in sourceNames
    }
}
