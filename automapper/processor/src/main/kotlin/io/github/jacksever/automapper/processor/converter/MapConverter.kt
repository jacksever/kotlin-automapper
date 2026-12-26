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

package io.github.jacksever.automapper.processor.converter

import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.buildCodeBlock
import io.github.jacksever.automapper.processor.extension.isAssignableConsideringNullability
import io.github.jacksever.automapper.processor.model.MappingPath

/**
 * Builds map transformations using the shared rules for individual keys and values
 *
 * Compatible map types retain their reference when no entry conversion is needed. A requested
 * mutable map is copied when the source's declared mutability or type arguments require it.
 * Transformations run in source iteration order; the last value wins if converted keys collide
 */
internal object MapConverter {

    /**
     * Generates a map conversion suffix, or an empty block when direct assignment is sufficient
     *
     * @param useSafeCalls whether the nullable map's entries need a safe call before association
     * @param getInnerConversion complete conversion for the supplied key or value expression;
     * an empty block means the entry component is already compatible
     */
    fun getConversion(
        path: MappingPath,
        sourceType: KSType,
        targetType: KSType,
        useSafeCalls: Boolean,
        getInnerConversion: (
            sourceType: KSType,
            targetType: KSType,
            sourceName: CodeBlock,
        ) -> CodeBlock,
    ): CodeBlock {
        val source = sourceType.declaration as? KSClassDeclaration ?: return EMPTY
        val target = targetType.declaration as? KSClassDeclaration ?: return EMPTY

        if (!source.isMap() || !target.isMap()) return EMPTY

        val sourceKey = sourceType.mapArgument(index = 0) ?: return EMPTY
        val targetKey = targetType.mapArgument(index = 0) ?: return EMPTY
        val sourceValue = sourceType.mapArgument(index = 1) ?: return EMPTY
        val targetValue = targetType.mapArgument(index = 1) ?: return EMPTY

        val key = CodeBlock.of(format = "key")
        val value = CodeBlock.of(format = "value")

        val keyConversion = path.at(segment = "[key]") {
            getInnerConversion(sourceKey, targetKey, key)
        }
        val valueConversion = path.at(segment = "[value]") {
            getInnerConversion(sourceValue, targetValue, value)
        }
        val mutableTarget = target.isMutableMap()
        val needsCopy = (mutableTarget && !source.isMutableMap()) ||
                !targetType.isAssignableConsideringNullability(from = sourceType)

        if (keyConversion.isEmpty() && valueConversion.isEmpty()) {
            return when {
                !needsCopy -> EMPTY
                mutableTarget -> CodeBlock.of(format = ".toMutableMap()")

                else -> CodeBlock.of(format = ".toMap()")
            }
        }

        return buildCodeBlock {
            val operation = when {
                keyConversion.isEmpty() -> EntryConversion.VALUES
                valueConversion.isEmpty() -> EntryConversion.KEYS

                else -> EntryConversion.BOTH
            }

            if (operation == EntryConversion.BOTH) {
                add(if (useSafeCalls) ".entries?" else ".entries")
            }

            add(".%L", operation.functionName)

            if (mutableTarget) {
                val factory =
                    MemberName(packageName = "kotlin.collections", simpleName = "mutableMapOf")

                add("To(%M())", factory)
            }

            when (operation) {
                EntryConversion.VALUES -> add(" { (_, value) -> %L }", valueConversion)
                EntryConversion.KEYS -> add(" { (key, _) -> %L }", keyConversion)

                EntryConversion.BOTH ->
                    add(" { (key, value) -> %L to %L }", keyConversion, valueConversion)
            }
        }
    }

    /**
     * Empty suffix used when this converter does not need to transform the value
     */
    private val EMPTY = CodeBlock.of(format = "")

    /**
     * Entry components that change and the corresponding standard-library operation
     *
     * @property functionName base operation name, with `To` appended for a mutable target
     */
    private enum class EntryConversion(val functionName: String) {

        /**
         * Converts each value while retaining its key
         */
        VALUES(functionName = "mapValues"),

        /**
         * Converts each key while retaining its value
         */
        KEYS(functionName = "mapKeys"),

        /**
         * Converts both components in one association pass
         */
        BOTH(functionName = "associate"),
        ;
    }

    /**
     * Reads map argument types; star projections use the built-in parameter's nullable upper bound
     */
    private fun KSType.mapArgument(index: Int): KSType? {
        val argument = arguments.getOrNull(index = index) ?: return null

        return argument.type?.resolve() ?: (declaration as? KSClassDeclaration)
            ?.typeParameters?.getOrNull(index = index)?.bounds?.firstOrNull()?.resolve()
    }

    /**
     * Recognizes the supported map declarations without treating arbitrary implementations as targets
     */
    private fun KSClassDeclaration.isMap(): Boolean = when (qualifiedName?.asString()) {
        "kotlin.collections.Map", "kotlin.collections.MutableMap", "java.util.Map" -> true

        else -> false
    }

    /**
     * Checks whether the declared target requires a mutable map
     */
    private fun KSClassDeclaration.isMutableMap(): Boolean =
        qualifiedName?.asString() == "kotlin.collections.MutableMap"
}
