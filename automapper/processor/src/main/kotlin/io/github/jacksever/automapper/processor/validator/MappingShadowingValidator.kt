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
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.Modifier
import com.google.devtools.ksp.symbol.Origin
import io.github.jacksever.automapper.annotation.DefaultValueSource.INLINE
import io.github.jacksever.automapper.annotation.DefaultValueSource.PARAMETER_WITH_DEFAULT
import io.github.jacksever.automapper.processor.extension.enumArg
import io.github.jacksever.automapper.processor.extension.findAnnotation
import io.github.jacksever.automapper.processor.formatter.DiagnosticFormatter
import io.github.jacksever.automapper.processor.model.MapperDefinition
import io.github.jacksever.automapper.processor.model.MappingFunction
import io.github.jacksever.automapper.processor.resolver.MappingTypeResolver
import io.github.jacksever.automapper.processor.resolver.MemberCallMatcher
import io.github.jacksever.automapper.processor.resolver.MemberCallMatcher.Argument

/**
 * Warns when model members may take precedence over a generated mapping extension.
 *
 * The check describes potential call-site conflicts; it never renames or removes generated
 * functions. Return types, suspend modifiers, and context requirements cannot be used to
 * guarantee that callers will select the extension instead of a same-named member.
 *
 * @property logger logger used to attach warnings to the originating mapper declaration
 */
internal class MappingShadowingValidator(private val logger: KSPLogger) {

    /**
     * Reports accessible members accepting at least one supported extension call shape.
     *
     * @param mapping generated name and expanded mapping direction
     * @param types shared resolver for aliases, member substitutions, and generic bounds
     */
    fun warn(mapping: MappingFunction, types: MappingTypeResolver) {
        val members = findShadowingMembers(mapping = mapping, types = types)

        if (members.isEmpty()) return

        logger.warn(
            message = buildWarning(mapping = mapping, members = members),
            symbol = mapping.definition.function,
        )
    }

    /**
     * Finds visible members accepting a possible call to the generated extension.
     */
    private fun findShadowingMembers(
        mapping: MappingFunction,
        types: MappingTypeResolver
    ): List<String> {
        val source = mapping.definition.source
        val arguments = mapping.definition.runtimeArguments()
        val matcher = MemberCallMatcher(types = types)

        return source.declaration.getAllFunctions()
            .filter { member -> member.simpleName.asString() == mapping.name && member.isVisible() }
            .filter { member ->
                matcher.matches(member = member, receiver = source.type, arguments = arguments)
            }
            .map { member -> member.describe() }
            .distinct()
            .toList()
    }

    /**
     * Resolves runtime fallback types from the validated target constructor properties.
     */
    private fun MapperDefinition.runtimeArguments(): List<Argument> {
        val parameters = target.declaration.primaryConstructor?.parameters.orEmpty()
            .associateBy { parameter -> parameter.name?.asString() }

        return defaultValues
            .filter { default -> default.source != INLINE }
            .map { default ->
                val parameter = parameters.getValue(key = default.property)

                Argument(
                    name = default.property,
                    type = target.parameterType(parameter = parameter),
                    optional = default.source == PARAMETER_WITH_DEFAULT,
                )
            }
    }

    /**
     * Explains member priority and identifies the mapper and explicit selection alternatives.
     */
    private fun buildWarning(mapping: MappingFunction, members: List<String>): String {
        val definition = mapping.definition
        val packageName = definition.function.packageName.asString()
        val extension = listOf(packageName, mapping.name)
            .filter(predicate = String::isNotEmpty)
            .joinToString(separator = ".")

        return DiagnosticFormatter.mapping(
            definition = definition,
            message = "Generated mapping extension '${definition.source.type}.${mapping.name}' may be shadowed",
            details = "Kotlin prefers applicable model methods: ${members.joinToString()}",
            hint = "Rename the method or use an import alias: import $extension as ${mapping.name}Mapped",
        )
    }

    /**
     * Excludes methods unavailable to an ordinary external Kotlin caller.
     */
    private fun KSFunctionDeclaration.isVisible(): Boolean = when {
        extensionReceiver != null -> false
        Modifier.PRIVATE in modifiers || Modifier.PROTECTED in modifiers -> false
        Modifier.JAVA_STATIC in modifiers -> false
        origin == Origin.KOTLIN_LIB && Modifier.INTERNAL in modifiers -> false

        findAnnotation<Deprecated>()?.enumArg<DeprecationLevel>(
            name = "level",
            default = DeprecationLevel.WARNING
        ) == DeprecationLevel.HIDDEN -> false

        else -> true
    }

    /**
     * Identifies the declaring owner and ordinary parameter types, including inherited methods.
     */
    private fun KSFunctionDeclaration.describe(): String = buildString {
        append(
            parameters.joinToString(
                prefix = "${qualifiedName?.asString()}(",
                postfix = ")"
            ) { parameter ->
                val prefix = if (parameter.isVararg) "vararg " else ""
                "$prefix${parameter.name?.asString()}: ${parameter.type.resolve()}"
            }
        )

        val base = findOverridee() as? KSFunctionDeclaration

        if (base != null) append(" [base declaration: ${base.qualifiedName?.asString()}]")
    }
}
