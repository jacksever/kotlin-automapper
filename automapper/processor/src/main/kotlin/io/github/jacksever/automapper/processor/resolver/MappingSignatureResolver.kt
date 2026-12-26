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

import com.google.devtools.ksp.symbol.FileLocation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.squareup.kotlinpoet.TypeVariableName
import com.squareup.kotlinpoet.ksp.TypeParameterResolver
import com.squareup.kotlinpoet.ksp.toClassName
import com.squareup.kotlinpoet.ksp.toTypeName
import io.github.jacksever.automapper.annotation.DefaultValueSource.INLINE
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.exception.withMappingContext
import io.github.jacksever.automapper.processor.extension.toJoinedSimpleName
import io.github.jacksever.automapper.processor.formatter.DiagnosticFormatter
import io.github.jacksever.automapper.processor.model.MapperDefinition
import io.github.jacksever.automapper.processor.model.MappingFunction

/**
 * Validates generated Kotlin overloads and assigns JVM names for one mapper file
 *
 * Kotlin conflicts are checked before type erasure. Generic overloads that remain distinguishable
 * in Kotlin, including context overloads, receive separate JVM names while keeping their public
 * Kotlin extension names
 */
internal class MappingSignatureResolver {

    /**
     * Resolves names for mappings whose forward and reverse directions have already been expanded
     *
     * @param module module to which signature diagnostics are attached
     * @param definitions mappings in their intended output order
     * @return validated function descriptions in the same order
     * @throws MappingException when two mappings produce the same Kotlin signature
     */
    fun resolve(
        module: KSClassDeclaration,
        definitions: List<MapperDefinition>
    ): List<MappingFunction> {
        val functions = definitions.map { definition ->
            MappingFunction(
                definition = definition,
                name = "as${definition.target.declaration.toClassName().toJoinedSimpleName()}",
            )
        }

        validateSignatures(module = module, functions = functions)

        val overloadCounts = functions.groupingBy { function ->
            function.definition.source.declaration to function.name
        }.eachCount()

        val methodCounts =
            functions.groupingBy { function -> function.name to function.definition.name }
                .eachCount()

        return functions.mapIndexed { index, function ->
            val definition = function.definition
            val overloadCount =
                overloadCounts.getValue(key = definition.source.declaration to function.name)
            val hasGenericTypes = definition.source.type.arguments.isNotEmpty() ||
                    definition.target.type.arguments.isNotEmpty() || definition.typeParameters.isNotEmpty()

            if (overloadCount > 1 && (hasGenericTypes || definition.contextParameters.isNotEmpty())) {
                val suffix =
                    if (methodCounts.getValue(key = function.name to definition.name) > 1) "_$index" else ""

                function.copy(jvmName = "${function.name}_${definition.name}$suffix")
            } else {
                function
            }
        }
    }

    /**
     * Rejects declarations that differ only by return type or type-variable names
     */
    private fun validateSignatures(module: KSClassDeclaration, functions: List<MappingFunction>) {
        val conflicting = functions
            .groupBy { function ->
                function.definition.withMappingContext { kotlinSignature(function = function) }
            }
            .entries
            .firstOrNull { entry -> entry.value.size > 1 }
            ?: return

        val signature = conflicting.key.describe(packageName = module.packageName.asString())
        val methods = conflicting.value.joinToString(separator = "\n") { function ->
            val definition = function.definition
            val location = definition.function.location as? FileLocation
            val line = location?.let { position -> " (line ${position.lineNumber})" }.orEmpty()

            "  - ${definition.name}: ${definition.source.type} -> ${definition.target.type}$line"
        }
        val message = DiagnosticFormatter.format(
            message = "Conflicting generated mapping signature in ${module.simpleName.asString()}",
            details = "Signature: $signature\nMapper methods:\n$methods",
            hint = "Keep one mapping per signature. Return types and context parameter names cannot distinguish overloads.",
        )

        throw MappingException(message = message, symbol = module)
    }

    /**
     * Describes a Kotlin overload using canonical type-variable names and no return type
     *
     * Context types, runtime parameter types, and upper bounds participate in overload resolution.
     * Their textual forms are compared separately instead of encoding the signature in one string.
     * Context names and declaration order do not distinguish overloads
     */
    private fun kotlinSignature(function: MappingFunction): KotlinSignature {
        val definition = function.definition
        val scope = canonicalTypeParameters(definition = definition)
        val bounds = definition.typeParameters.map { parameter ->
            parameter.bounds
                .map { bound -> bound.toTypeName(typeParamResolver = scope).toString() }
                .sorted()
                .toList()
        }

        return KotlinSignature(
            name = function.name,
            typeParameterBounds = bounds,
            parameterTypes = runtimeParameterTypes(definition = definition, scope = scope),
            receiver = definition.source.type.toTypeName(typeParamResolver = scope).toString(),
            contextTypes = definition.contextParameters.map { parameter ->
                parameter.type.toTypeName(typeParamResolver = scope).toString()
            }.sorted(),
        )
    }

    /**
     * Normalizes parameter names so `<T>` and `<R>` do not distinguish otherwise identical functions
     */
    private fun canonicalTypeParameters(definition: MapperDefinition): TypeParameterResolver {
        val variables = definition.typeParameters.mapIndexed { index, parameter ->
            parameter.name.asString() to TypeVariableName(name = "T$index")
        }.toMap()

        return object : TypeParameterResolver {

            override val parametersMap: Map<String, TypeVariableName> = variables

            override fun get(index: String): TypeVariableName = variables.getValue(key = index)
        }
    }

    /**
     * Resolves runtime defaults using the same target constructor types as parameter generation
     */
    private fun runtimeParameterTypes(
        definition: MapperDefinition,
        scope: TypeParameterResolver,
    ): List<String> {
        val constructorParameters =
            definition.target.declaration.primaryConstructor?.parameters.orEmpty()
                .associateBy { parameter -> parameter.name?.asString() }

        return definition.defaultValues
            .filter { default -> default.source != INLINE }
            .map { default ->
                constructorParameters[default.property]?.let { parameter ->
                    definition.target.parameterType(parameter = parameter)
                        .toTypeName(typeParamResolver = scope)
                        .toString()
                } ?: "<missing:${default.property}>"
            }
    }

    /**
     * Components that distinguish Kotlin overloads after normalizing type-variable names
     */
    private data class KotlinSignature(
        val name: String,
        val receiver: String,
        val contextTypes: List<String>,
        val parameterTypes: List<String>,
        val typeParameterBounds: List<List<String>>,
    ) {
        /**
         * Keeps normalized type variables consistent across the receiver and parameters.
         * Package shortening applies only to the rendered diagnostic.
         */
        fun describe(packageName: String): String = buildString {
            if (contextTypes.isNotEmpty()) append("context(${contextTypes.joinToString()}) ")

            val shortReceiver = receiver.removePrefix(prefix = "$packageName.")

            append("$shortReceiver.$name(${parameterTypes.joinToString()})")
        }.replace(regex = builtinPrefix, replacement = "")

        private companion object {

            val builtinPrefix = Regex(pattern = """(?<![\w.])kotlin\.(?:collections\.)?(?=[A-Z])""")
        }
    }
}
