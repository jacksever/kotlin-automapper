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

package io.github.jacksever.automapper.processor.formatter

import com.google.devtools.ksp.symbol.KSType
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.model.ContextInference
import io.github.jacksever.automapper.processor.model.MappingContext
import io.github.jacksever.automapper.processor.model.ResolvedConverter

/**
 * Explains why a compatible converter cannot obtain its implicit arguments.
 */
internal object ContextDiagnostic {

    /**
     * Distinguishes generic inference from missing or competing concrete values.
     */
    fun failure(context: MappingContext, converter: ResolvedConverter): MappingException {
        val name = DiagnosticFormatter.localName(declaration = converter.definition.function)
        val available =
            context.contextParameters.map { parameter -> "${parameter.name}: ${parameter.type}" }
        val values = (available + "receiver: ${context.receiverType}").joinToString()
        val details =
            "Required context: ${converter.definition.contextTypes.joinToString()}\nAvailable: $values"

        return when (converter.contextInference) {
            ContextInference.AMBIGUOUS -> MappingException(
                message = "Ambiguous context type arguments for converter '$name'",
                details = details,
                hint = "Keep a single concrete context type that determines the converter's type arguments.",
            )

            ContextInference.UNRESOLVED -> MappingException(
                message = "Cannot infer context type arguments for converter '$name'",
                details = details,
                hint = "Declare a concrete context type on the mapper that binds the converter's type parameters.",
            )

            ContextInference.RESOLVED -> missingOrAmbiguous(
                values = values,
                context = context,
                converter = converter,
            )
        }
    }

    /**
     * Uses the same matching rules as the generated converter call.
     */
    private fun missingOrAmbiguous(
        context: MappingContext,
        converter: ResolvedConverter,
        values: String,
    ): MappingException {
        val resolver = context.contextParameterResolver
        val required =
            converter.contextTypes.first { type -> resolver.matchingTypes(required = type).size != 1 }
        val missing = resolver.matchingTypes(required = required).isEmpty()
        val reason =
            if (missing) "no matching value is available" else "matching values are ambiguous"
        val name = DiagnosticFormatter.localName(declaration = converter.definition.function)
        val hint = if (missing) {
            missingContextHint(context = context, required = required)
        } else {
            "Keep exactly one value compatible with $required, including the receiver."
        }

        return MappingException(
            message = "Converter '$name' requires context '$required', but $reason",
            details = "Available: $values",
            hint = hint,
        )
    }

    /**
     * Suggests narrowing an existing nullable argument only when it is the sole candidate.
     */
    private fun missingContextHint(context: MappingContext, required: KSType): String {
        val candidate = context.contextParameters.singleOrNull { parameter ->
            parameter.type.isMarkedNullable && required.isAssignableFrom(that = parameter.type.makeNotNullable())
        } ?: return "Provide context(_: $required) on the @AutoMapper method."

        return "If callers always supply a value, change '${candidate.name}: ${candidate.type}' " +
                "to '${candidate.name}: ${candidate.type.makeNotNullable()}'."
    }
}
