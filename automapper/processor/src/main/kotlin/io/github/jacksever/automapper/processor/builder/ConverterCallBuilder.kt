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
import com.google.devtools.ksp.symbol.KSType
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.joinToCode
import com.squareup.kotlinpoet.ksp.toClassName
import com.squareup.kotlinpoet.ksp.toTypeName
import io.github.jacksever.automapper.processor.model.MappingContext
import io.github.jacksever.automapper.processor.model.ResolvedConverter

/**
 * Renders an invocation of the selected converter with any required explicit call types.
 *
 * Null adaptation and fallback handling belong to the caller. This builder only renders
 * the member, generic arguments, and input expression resolved for that invocation.
 */
internal object ConverterCallBuilder {

    /**
     * Builds a converter invocation without changing its null or fallback behavior.
     *
     * @param logger logger for the current constructor or nested mapping attempt
     * @param sourceType original property or container element type
     * @param argument expression to pass, possibly a non-null value inside a safe call
     * @param context mapping type scope and location used for overload diagnostics
     * @param converter selected function and its inferred types
     */
    fun build(
        logger: KSPLogger,
        sourceType: KSType,
        argument: CodeBlock,
        context: MappingContext,
        converter: ResolvedConverter,
    ): CodeBlock {
        val call = context.converterCallResolver.resolve(
            logger = logger,
            converter = converter,
            sourceType = sourceType,
        )
        val member = MemberName(
            enclosingClassName = converter.definition.owner.toClassName(),
            simpleName = converter.definition.function.simpleName.asString(),
        )
        val arguments = call.typeArguments.map { type ->
            CodeBlock.of("%T", type.toTypeName(typeParamResolver = context.typeParameters))
        }
        val typeArguments = if (arguments.isEmpty()) {
            CodeBlock.of("")
        } else {
            arguments.joinToCode(separator = ", ", prefix = "<", suffix = ">")
        }
        val input = call.inputType?.let { type ->
            CodeBlock.of(
                "%L as %T",
                argument,
                type.toTypeName(typeParamResolver = context.typeParameters),
            )
        } ?: argument

        return CodeBlock.of("%M%L(%L)", member, typeArguments, input)
    }
}
