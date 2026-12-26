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

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.ksp.toClassName
import io.github.jacksever.automapper.processor.model.MappingContext

/**
 * Protects converter references from names in the generated extension functions.
 * Imports apply to the entire file, so aliases are allocated after both directions are built.
 */
internal class ConverterImportResolver {
    private val owners = linkedSetOf<ClassName>()
    private val reserved = mutableSetOf("key", "value")

    /**
     * Records only selected owners and the names visible at their call sites.
     */
    fun register(context: MappingContext) {
        if (context.usedConverters.isEmpty()) return

        reserved += context.parameterNames
        reserved += context.receiverPropertyNames

        context.function.typeParameters.mapTo(destination = reserved) { parameter -> parameter.name.asString() }
        context.usedConverters.mapTo(destination = owners) { converter -> converter.owner.toClassName() }
    }

    /**
     * Keeps ordinary references intact and disambiguates owners with the same short name.
     */
    fun applyTo(file: FileSpec.Builder) {
        val qualifiers = owners.groupBy { owner -> owner.simpleNames.first() }
        val conflicts = qualifiers.filter { (name, converters) ->
            name in reserved || converters.distinctBy { owner -> owner.packageName }.size > 1
        }

        reserved += qualifiers.keys

        conflicts.values.flatten().forEach { owner ->
            file.addAliasedImport(className = owner, `as` = nextAlias(name = owner.simpleName))
        }
    }

    /**
     * Skips names already used by the model, another converter or a previous alias.
     */
    private fun nextAlias(name: String): String {
        val base = "Mapping$name"
        var alias = base
        var suffix = 2

        while (!reserved.add(alias)) {
            alias = "$base${suffix++}"
        }

        return alias
    }
}
