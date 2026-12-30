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

import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeArgument
import com.google.devtools.ksp.symbol.KSTypeParameter
import com.google.devtools.ksp.symbol.Modifier
import com.squareup.kotlinpoet.MemberName
import io.github.jacksever.automapper.annotation.DefaultValueSource.PARAMETER
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.exception.withMappingContext
import io.github.jacksever.automapper.processor.extension.isReifiable
import io.github.jacksever.automapper.processor.model.CallType
import io.github.jacksever.automapper.processor.model.MapperDefinition
import io.github.jacksever.automapper.processor.model.MapperFileDefinition
import io.github.jacksever.automapper.processor.model.MappingContext
import io.github.jacksever.automapper.processor.model.MappingFunction
import io.github.jacksever.automapper.processor.model.NestedCall
import io.github.jacksever.automapper.processor.model.ResolvedMapperFile

/**
 * Indexes validated forward and reverse extensions once per processing round.
 * Symbols and inferred bindings never cross round boundaries.
 *
 * @param files source groups that passed file and signature validation
 * @property types type expansion and inference for the current round
 */
internal class NestedMapperResolver(
    files: List<ResolvedMapperFile>,
    private val types: MappingTypeResolver,
) {

    /**
     * Restricts cross-package candidates to the caller's own registrations.
     */
    private val registrations = files.associate { resolved ->
        resolved.file.module to resolved.file.registeredModules
    }

    /**
     * Forward and automatic reverse directions shared by all lookup indexes in this round.
     */
    private val mappings = files.flatMap { file -> file.mappings }

    /**
     * Groups candidates by expanded root declarations before checking type arguments.
     */
    private val byRoots = mappings.groupBy { mapping ->
        mapping.definition.source.declaration to mapping.definition.target.declaration
    }

    /**
     * A Kotlin import exposes every overload, including unregistered reverse directions.
     */
    private val overloads = mappings.groupBy { mapping -> mapping.memberName() }

    /**
     * Resolves the caller and selected overload in a recorded [NestedCall] to fresh
     * declarations for this round. An import alone cannot distinguish overloads.
     */
    private val bySignature = mappings.associateBy(keySelector = MappingFunction::signature)

    /**
     * Records calls under the original mapper method while building its forward and
     * reverse extensions. The declaration keys are valid only in this round.
     */
    private val callsByCaller = mutableMapOf<KSFunctionDeclaration, MutableList<NestedCall>>()

    /**
     * Returns the calls that determine the output file's incremental dependencies.
     */
    fun calls(file: MapperFileDefinition): List<NestedCall> =
        file.mappers.flatMap { mapping -> callsByCaller[mapping.function].orEmpty() }

    /**
     * Rechecks calls emitted in earlier rounds against the overloads visible now.
     * Properties handled by explicit converters have no recorded nested call.
     *
     * @param calls calls from the current file whose provider package gained a module
     * @param resolver current KSP resolver used to restore call-site types
     * @throws MappingException if a type cannot be restored or a competing overload can intercept the call
     */
    fun recheck(calls: List<NestedCall>, resolver: Resolver) {
        calls.forEach { call ->
            // File and signature validation already reported rejected providers.
            val selected = bySignature[call.selected] ?: return@forEach
            val caller = bySignature.getValue(key = call.caller).definition
            val candidates = overloads.getValue(key = selected.memberName())

            if (candidates.size == 1) return@forEach

            caller.withMappingContext {
                checkOverloads(
                    path = call.path,
                    selected = selected,
                    source = call.source.resolve(resolver = resolver, caller = caller),
                    target = call.target.resolve(resolver = resolver, caller = caller),
                    contexts = ContextParameterResolver(
                        types = types,
                        receiverType = caller.source.type,
                        parameters = caller.contextParameters,
                    ),
                )
            }
        }
    }

    /**
     * Checks explicit registrations first. Kotlin resolves local calls in the caller's package.
     * Returning null keeps handwritten extensions available when no generated mapping applies.
     * A successful lookup records the call for dependency tracking and later overload checks.
     */
    fun resolve(source: KSType, target: KSType, context: MappingContext): MemberName? {
        val registered = registrations[context.function.parentDeclaration].orEmpty()
        if (registered.isEmpty()) return null

        val receiver = types.expand(type = source).makeNotNullable()
        val result = types.expand(type = target).makeNotNullable()
        val candidates = byRoots[receiver.declaration to result.declaration] ?: return null

        val matches = candidates.filter { candidate ->
            val owner = candidate.definition.function.parentDeclaration ?: return@filter false

            if (owner !in registered) return@filter false
            if (context.isPublicInline && Modifier.INTERNAL in owner.modifiers) return@filter false

            candidate.definition.accepts(
                source = receiver,
                target = result,
                contexts = context.contextParameterResolver,
            )
        }

        if (matches.size > 1) {
            reportAmbiguity(source = receiver, target = result, matches = matches)
        }

        val selected = matches.singleOrNull() ?: return null
        val path = context.path.toString()

        checkOverloads(
            path = path,
            target = result,
            source = receiver,
            selected = selected,
            contexts = context.contextParameterResolver,
        )

        val call = NestedCall(
            path = path,
            selected = selected.signature,
            caller = context.mapping.signature,
            target = CallType.capture(type = result, caller = context.mapping.definition),
            source = CallType.capture(type = receiver, caller = context.mapping.definition),
            module = checkNotNull(context.function.parentDeclaration?.qualifiedName).asString(),
        )

        callsByCaller.getOrPut(key = context.function) { mutableListOf() }.add(element = call)

        return selected.memberName()
    }

    /**
     * Applies the same overload checks to a new call and to one restored in a later round.
     */
    private fun checkOverloads(
        path: String,
        source: KSType,
        target: KSType,
        selected: MappingFunction,
        contexts: ContextParameterResolver,
    ) {
        val conflicts = overloads.getValue(key = selected.memberName()).filter { candidate ->
            candidate !== selected &&
                    !selected.takesPrecedenceOver(other = candidate) &&
                    candidate.definition.accepts(
                        source = source,
                        target = target,
                        contexts = contexts,
                        checkResult = false,
                    )
        }

        if (conflicts.isNotEmpty()) {
            reportOverloads(path = path, selected = selected, conflicts = conflicts)
        }
    }

    /**
     * With identical receivers, bounds and contexts, Kotlin prefers fewer omitted defaults.
     * Do not use the default count alone to rank unrelated receiver or context types.
     */
    private fun MappingFunction.takesPrecedenceOver(other: MappingFunction): Boolean =
        signature.receiver == other.signature.receiver &&
                signature.contextTypes == other.signature.contextTypes &&
                signature.typeParameterBounds == other.signature.typeParameterBounds &&
                signature.parameterTypes.size < other.signature.parameterTypes.size

    /**
     * Reports the registered direction separately from the overloads exposed by its import.
     * Sorting the descriptions keeps diagnostics stable across KSP discovery orders.
     */
    private fun reportOverloads(
        path: String,
        selected: MappingFunction,
        conflicts: List<MappingFunction>,
    ): Nothing {
        val competitors = conflicts
            .map { mapping -> mapping.describe() }
            .sorted()
            .joinToString(separator = "\n")

        throw MappingException(
            path = path,
            message = "Conflicting nested mapper overload for '${selected.name}()'",
            details = "Selected mapper: ${selected.describe()}\n" +
                    "Competing overloads:\n$competitors",
            hint = "Remove the competing overload or register an @AutoConverter " +
                    "that calls the intended extension with explicit arguments.",
        )
    }

    /**
     * Identifies the original method even when the conflicting direction was generated automatically.
     */
    private fun MappingFunction.describe(): String {
        val direction = if (definition.isReverse) " (automatic reverse)" else ""

        return "${definition.function.qualifiedName?.asString()}$direction: ${signature.describe()}"
    }

    /**
     * Groups overloads by the package and extension name that KotlinPoet imports together.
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
     * Checks whether a call can omit all ordinary arguments and satisfy its context requirements.
     *
     * @param checkResult require a compatible return type for registered candidates. Kotlin may
     * select a competing overload before checking the result, so competitors skip this check.
     */
    private fun MapperDefinition.accepts(
        source: KSType,
        target: KSType,
        contexts: ContextParameterResolver,
        checkResult: Boolean = true,
    ): Boolean {
        if (runtimeDefaults.any { default -> default.source == PARAMETER }) return false

        val requirements = contextParameters.map { parameter -> parameter.type }

        if (typeParameters.isEmpty()) {
            return this.source.type.isAssignableFrom(that = source) &&
                    (!checkResult || target.isAssignableFrom(that = this.target.type)) &&
                    contexts.satisfies(requirements = requirements)
        }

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

        return contexts.inferBindings(
            bindings = bindings,
            requirements = requirements,
            typeParameters = parameters,
        ).any { inferred ->
            acceptsBindings(
                source = source,
                target = target,
                contexts = contexts,
                bindings = inferred,
                checkResult = checkResult,
            )
        }
    }

    /**
     * Checks substituted types, upper bounds and implicit arguments for one inference result.
     */
    private fun MapperDefinition.acceptsBindings(
        source: KSType,
        target: KSType,
        checkResult: Boolean,
        contexts: ContextParameterResolver,
        bindings: Map<KSTypeParameter, KSTypeArgument>,
    ): Boolean {
        if (!types.boundsSatisfied(parameters = typeParameters, bindings = bindings)) return false

        val invalidReifiedArgument = typeParameters.any { parameter ->
            parameter.isReified && bindings[parameter]?.type?.resolve()?.isReifiable() != true
        }

        if (invalidReifiedArgument) return false

        val receiver = types.substitute(type = this.source.type, bindings = bindings)
        val result = types.substitute(type = this.target.type, bindings = bindings)

        if (!receiver.isAssignableFrom(that = source)) return false
        if (checkResult && !target.isAssignableFrom(that = result)) return false

        val required = contextParameters.map { parameter ->
            types.substitute(type = parameter.type, bindings = bindings)
        }

        return contexts.satisfies(requirements = required)
    }
}
