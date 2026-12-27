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
import com.google.devtools.ksp.symbol.Variance
import io.github.jacksever.automapper.processor.model.KotlinSignature
import io.github.jacksever.automapper.processor.model.MapperDefinition
import io.github.jacksever.automapper.processor.model.MappingFunction

/**
 * Assigns JVM names within one file after Kotlin overload validation.
 *
 * @property types type mappings for the current processing round
 */
internal class JvmNameResolver(private val types: MappingTypeResolver) {

    /**
     * Preserves declaration order and the existing index suffix for repeated mapper names.
     */
    fun resolve(functions: List<MappingFunction>): List<MappingFunction> {
        val overloads = functions.groupBy { function ->
            function.definition.source.declaration to function.name
        }

        val renamed = overloads.values
            .filter { group -> group.size > 1 }
            .flatMap { group -> namesToDisambiguate(group = group) }
            .toSet()

        if (renamed.isEmpty()) return functions

        val methodCounts = functions.groupingBy { function ->
            function.name to function.definition.name
        }.eachCount()

        return functions.mapIndexed { index, function ->
            if (function.signature !in renamed) return@mapIndexed function

            val method = function.definition.name
            val suffix =
                if (methodCounts.getValue(key = function.name to method) > 1) "_$index" else ""

            function.copy(jvmName = "${function.name}_$method$suffix")
        }
    }

    /**
     * Generic and contextual overloads already have dedicated names. Only the remaining
     * overloads can collide under the original extension name.
     */
    private fun namesToDisambiguate(group: List<MappingFunction>): List<KotlinSignature> {
        val (named, ordinary) = group.partition { function -> function.definition.requiresJvmName() }
        val runtime = ordinary.filter { function -> function.signature.parameterTypes.isNotEmpty() }

        if (runtime.size < 2) return named.map(transform = MappingFunction::signature)

        val collisions = runtime.groupBy { function ->
            val definition = function.definition
            val parameters = definition.runtimeParameterTypes { type -> erasedType(type = type) }

            definition.target.declaration to parameters
        }

        return named.map(transform = MappingFunction::signature) + collisions.values
            .filter { overloads -> overloads.size > 1 }
            .flatMap { overloads -> overloads.map(transform = MappingFunction::signature) }
    }

    /**
     * Retains the naming policy for generic receivers, targets, methods and context parameters.
     */
    private fun MapperDefinition.requiresJvmName(): Boolean =
        source.type.arguments.isNotEmpty() || target.type.arguments.isNotEmpty() ||
                typeParameters.isNotEmpty() || contextParameters.isNotEmpty()

    /**
     * Erases generic arguments but preserves array components and primitive boxing.
     */
    private fun erasedType(type: KSType, boxed: Boolean = false): String {
        val name = type.declaration.qualifiedName?.asString()

        if (name == "kotlin.Array") {
            val component = type.arguments.single()
            val element = component.type?.resolve()

            if (component.variance == Variance.CONTRAVARIANT || element == null) return "java.lang.Object[]"

            return erasedType(type = types.expand(type = element), boxed = true) + "[]"
        }

        if (!boxed && !type.isMarkedNullable && name != null && name in primitives) return name

        return types.jvmClassName(type = type)
    }

    private companion object {

        /**
         * Non-null scalar parameters use primitive descriptors instead of wrapper classes.
         */
        private val primitives = setOf(
            "kotlin.Int", "kotlin.Long", "kotlin.Short", "kotlin.Byte",
            "kotlin.Float", "kotlin.Double", "kotlin.Boolean", "kotlin.Char",
        )
    }
}
