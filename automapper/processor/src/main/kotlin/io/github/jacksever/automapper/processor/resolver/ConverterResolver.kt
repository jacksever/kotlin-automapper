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
import io.github.jacksever.automapper.processor.extension.isAssignableConsideringNullability
import io.github.jacksever.automapper.processor.model.ContextInference
import io.github.jacksever.automapper.processor.model.ConverterDefinition
import io.github.jacksever.automapper.processor.model.ResolvedConverter

/**
 * Resolves a converter's function parameters before applicability and specificity checks.
 *
 * Inference first uses the source argument, then the expected result for parameters not yet bound.
 * Nullable inputs are also considered through a non-nullable view, preserving the existing safe-call
 * behavior for converters whose bounds prohibit null.
 *
 * @property types shared type resolver for the current KSP round
 * @property contexts context scopes available to the generated mapper
 */
internal class ConverterResolver(
    private val types: MappingTypeResolver,
    private val contexts: ContextParameterResolver,
) {

    /**
     * Instantiates a converter for a particular source and target pair.
     *
     * @param converter declared converter, including its registered owner
     * @param from actual source type
     * @param to expected target type
     * @return resolved converter, or null when its signature or bounds are incompatible
     */
    fun resolve(converter: ConverterDefinition, from: KSType, to: KSType): ResolvedConverter? {
        val sourceType = types.expand(type = from)
        val targetType = types.expand(type = to)
        val fromPattern = types.expand(type = converter.from)
        val toPattern = types.expand(type = converter.to)
        val parameters = converter.function.typeParameters
        val contextsForConverter = converter.contextTypes.map { type -> types.expand(type = type) }

        if (parameters.isEmpty()) {
            return ResolvedConverter(
                to = toPattern,
                from = fromPattern,
                definition = converter,
                contextTypes = contextsForConverter,
            ).takeIf { resolved ->
                compatible(to = targetType, from = sourceType, converter = resolved)
            }
        }

        val parameterSet = parameters.toSet()
        val resolutions = listOf(sourceType, sourceType.makeNotNullable())
            .distinct()
            .flatMap { input ->
                val bindings = linkedMapOf<KSTypeParameter, KSTypeArgument>()

                types.infer(
                    actual = input,
                    bindings = bindings,
                    pattern = fromPattern,
                    parameters = parameterSet,
                )
                types.infer(
                    actual = targetType,
                    pattern = toPattern,
                    bindings = bindings,
                    parameters = parameterSet,
                )
                contexts.inferBindings(
                    bindings = bindings,
                    typeParameters = parameterSet,
                    requirements = contextsForConverter,
                ).mapNotNull { inferred ->
                    instantiate(converter = converter, bindings = inferred)
                        ?.takeIf { resolved ->
                            compatible(to = targetType, from = sourceType, converter = resolved)
                        }
                }
            }.distinct()

        val applicable = resolutions.filter { resolved ->
            resolved.contextInference == ContextInference.RESOLVED && contexts.satisfies(
                requirements = resolved.contextTypes
            )
        }
        val selected = (applicable.ifEmpty { resolutions }).firstOrNull() ?: return null

        return selected.copy(
            contextInference =
                if (applicable.map { resolved -> resolved.contextTypes }.distinct().size > 1) {
                    ContextInference.AMBIGUOUS
                } else {
                    selected.contextInference
                }
        )
    }

    /**
     * Keeps candidates that no other applicable converter outranks, in registration order.
     * Unrelated signatures can both be more specific than the same fallback.
     */
    fun mostSpecific(candidates: List<ResolvedConverter>): List<ResolvedConverter> {
        if (candidates.size < 2) return candidates

        return candidates.filter { candidate ->
            candidates.none { alternative ->
                alternative !== candidate && alternative.isMoreSpecificThan(other = candidate)
            }
        }
    }

    /**
     * Compares both input and output types. Equivalent types alone cannot break a tie.
     */
    private fun ResolvedConverter.isMoreSpecificThan(other: ResolvedConverter): Boolean {
        if (from == other.from && to == other.to) {
            return isMoreSpecific(first = definition, second = other.definition)
        }

        if (!other.from.isAssignableFrom(that = from) || !other.to.isAssignableFrom(that = to)) return false

        return !from.isAssignableFrom(that = other.from) || !to.isAssignableFrom(that = other.to)
    }

    /**
     * Compares generic declarations before substitution erases their differences.
     *
     * A pattern is more specific when the other converter accepts it, but the reverse match fails.
     * This gives concrete converters priority over unconstrained templates and respects upper bounds.
     */
    fun isMoreSpecific(first: ConverterDefinition, second: ConverterDefinition): Boolean =
        resolve(converter = second, from = first.from, to = first.to) != null &&
                resolve(converter = first, from = second.from, to = second.to) == null

    /**
     * Applies inferred variables after checking upper bounds and reified arguments.
     *
     * Unresolved context-only variables are retained for a useful dependency diagnostic. Variables
     * unrelated to context must have been inferred from the ordinary input or expected result.
     */
    private fun instantiate(
        converter: ConverterDefinition,
        bindings: Map<KSTypeParameter, KSTypeArgument>,
    ): ResolvedConverter? {
        val parameters = converter.function.typeParameters
        val unresolved = parameters.filter { parameter -> parameter !in bindings }

        if (unresolved.any { parameter ->
                converter.contextTypes.none { type -> type.references(parameter = parameter) }
            }
        ) return null

        val resolved = parameters.filter { parameter -> parameter in bindings }

        if (!types.boundsSatisfied(parameters = resolved, bindings = bindings)) return null

        val hasInvalidReifiedArgument = resolved.any { parameter ->
            parameter.isReified && bindings[parameter]?.type?.resolve()
                ?.let(block = ::isReifiable) != true
        }

        if (hasInvalidReifiedArgument) return null

        return ResolvedConverter(
            definition = converter,
            from = types.expand(
                type = types.substitute(type = converter.from, bindings = bindings)
            ),
            to = types.expand(type = types.substitute(type = converter.to, bindings = bindings)),
            typeArguments = parameters.mapNotNull { parameter -> bindings[parameter]?.type?.resolve() },
            contextTypes = converter.contextTypes.map { type ->
                types.expand(type = types.substitute(type = type, bindings = bindings))
            },
            contextInference = ContextInference.RESOLVED.takeIf { unresolved.isEmpty() }
                ?: ContextInference.UNRESOLVED,
        )
    }

    /**
     * Finds variables whose inference depends on context rather than source or result.
     */
    private fun KSType.references(parameter: KSTypeParameter): Boolean =
        declaration == parameter || arguments.any { argument ->
            argument.type?.resolve()?.references(parameter = parameter) == true
        }

    /**
     * Checks whether Kotlin can provide the runtime type required by a reified call.
     *
     * A type parameter used directly must be reified. Ordinary class arguments are erased, so
     * `List<T>` is valid even when `T` is not reified. Arrays retain their runtime element type
     * and therefore require the same check for that element. `Nothing` cannot be reified.
     */
    private fun isReifiable(type: KSType): Boolean {
        val parameter = type.declaration as? KSTypeParameter
        if (parameter != null) return parameter.isReified

        return when (type.declaration.qualifiedName?.asString()) {
            "kotlin.Nothing" -> false
            "kotlin.Array" -> type.arguments.all { argument ->
                argument.type?.resolve()?.let { elementType -> isReifiable(type = elementType) }
                    ?: true
            }

            else -> true
        }
    }

    /**
     * Checks assignability using the same nullability policy as ordinary property converters.
     */
    private fun compatible(converter: ResolvedConverter, from: KSType, to: KSType): Boolean =
        converter.from.isAssignableConsideringNullability(from = from) &&
                to.isAssignableConsideringNullability(from = converter.to)
}
