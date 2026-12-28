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

package io.github.jacksever.automapper.processor.resolver

import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeArgument
import com.google.devtools.ksp.symbol.KSTypeParameter
import com.google.devtools.ksp.symbol.Modifier
import com.squareup.kotlinpoet.MemberName
import io.github.jacksever.automapper.annotation.DefaultValueSource.PARAMETER
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.extension.isReifiable
import io.github.jacksever.automapper.processor.model.MapperDefinition
import io.github.jacksever.automapper.processor.model.MappingContext
import io.github.jacksever.automapper.processor.model.MappingFunction
import io.github.jacksever.automapper.processor.model.ResolvedMapperFile

/**
 * Indexes validated forward and reverse extensions once per processing round.
 * Symbols and inferred bindings never cross round boundaries.
 */
internal class NestedMapperResolver(files: List<ResolvedMapperFile>) {

    /**
     * Restricts cross-package candidates to the caller's own registrations.
     */
    private val registrations = files.associate { resolved ->
        resolved.file.module to resolved.file.registeredModules
    }

    /**
     * Groups overloads by their expanded root declarations before checking type arguments.
     */
    private val byRoots = files
        .flatMap { file -> file.mappings }
        .groupBy { mapping -> mapping.definition.source.declaration to mapping.definition.target.declaration }

    /**
     * Checks explicit registrations first. Kotlin resolves local calls in the caller's package.
     * Returning null keeps handwritten extensions available when no generated mapping applies.
     */
    fun resolve(source: KSType, target: KSType, context: MappingContext): MemberName? {
        val registered = registrations[context.function.parentDeclaration].orEmpty()
        if (registered.isEmpty()) return null

        val receiver = context.types.expand(type = source).makeNotNullable()
        val result = context.types.expand(type = target).makeNotNullable()
        val candidates = byRoots[receiver.declaration to result.declaration] ?: return null

        val matches = candidates.filter { candidate ->
            candidate.definition.function.parentDeclaration in registered &&
                candidate.definition.accepts(source = receiver, target = result, context = context)
        }

        val members = matches.map { mapping -> mapping.memberName() }.distinct()

        if (members.size > 1) {
            reportAmbiguity(source = receiver, target = result, matches = matches)
        }

        return members.singleOrNull()
    }

    /**
     * Uses the Kotlin signature so KotlinPoet can alias conflicting imports across the file.
     */
    private fun MappingFunction.memberName(): MemberName = MemberName(
        simpleName = name,
        isExtension = true,
        packageName = signature.packageName,
    )

    /**
     * Identifies every competing mapper in stable order, independent of discovery order.
     */
    private fun reportAmbiguity(
        source: KSType,
        target: KSType,
        matches: List<MappingFunction>,
    ): Nothing {
        val names = matches
            .mapNotNull { mapping -> mapping.definition.function.qualifiedName?.asString() }
            .sorted()

        throw MappingException(
            message = "Ambiguous nested mapping from '$source' to '$target'",
            details = "Candidates: ${names.joinToString()}",
            hint = "Keep one matching module in mappers or register an @AutoConverter " +
                    "that calls the intended extension.",
        )
    }

    /**
     * Checks the call after null handling, without forwarding ordinary runtime arguments.
     */
    private fun MapperDefinition.accepts(
        source: KSType,
        target: KSType,
        context: MappingContext,
    ): Boolean {
        if (runtimeDefaults.any { default -> default.source == PARAMETER }) return false

        val moduleModifiers = function.parentDeclaration?.modifiers.orEmpty()

        if (context.isPublicInline && Modifier.INTERNAL in moduleModifiers) return false

        val requirements = contextParameters.map { parameter -> parameter.type }

        if (typeParameters.isEmpty()) {
            return this.source.type.isAssignableFrom(that = source) &&
                    target.isAssignableFrom(that = this.target.type) &&
                    context.contextParameterResolver.satisfies(requirements = requirements)
        }

        val types = context.types
        val parameters = typeParameters.toSet()
        val bindings = linkedMapOf<KSTypeParameter, KSTypeArgument>()

        types.infer(
            actual = source,
            bindings = bindings,
            parameters = parameters,
            pattern = this.source.type,
        )

        types.infer(
            actual = target,
            bindings = bindings,
            parameters = parameters,
            pattern = this.target.type,
        )

        return context.contextParameterResolver.inferBindings(
            bindings = bindings,
            requirements = requirements,
            typeParameters = parameters,
        ).any { inferred ->
            acceptsBindings(
                source = source,
                target = target,
                context = context,
                bindings = inferred,
            )
        }
    }

    /**
     * Checks substituted types, upper bounds and implicit arguments for one inference result.
     */
    private fun MapperDefinition.acceptsBindings(
        source: KSType,
        target: KSType,
        context: MappingContext,
        bindings: Map<KSTypeParameter, KSTypeArgument>,
    ): Boolean {
        val types = context.types

        if (!types.boundsSatisfied(parameters = typeParameters, bindings = bindings)) return false

        val invalidReifiedArgument = typeParameters.any { parameter ->
            parameter.isReified && bindings[parameter]?.type?.resolve()?.isReifiable() != true
        }

        if (invalidReifiedArgument) return false

        val receiver = types.substitute(type = this.source.type, bindings = bindings)
        val result = types.substitute(type = this.target.type, bindings = bindings)

        if (!receiver.isAssignableFrom(that = source) || !target.isAssignableFrom(that = result)) return false

        val required = contextParameters.map { parameter ->
            types.substitute(type = parameter.type, bindings = bindings)
        }

        return context.contextParameterResolver.satisfies(requirements = required)
    }
}
