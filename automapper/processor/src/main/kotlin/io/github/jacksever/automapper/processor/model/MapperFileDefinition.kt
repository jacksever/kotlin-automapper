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

package io.github.jacksever.automapper.processor.model

import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.squareup.kotlinpoet.ksp.toClassName
import io.github.jacksever.automapper.processor.extension.toJoinedSimpleName

/**
 * Describes one source group and its unchanged generated file name for the current round.
 *
 * @property isActive whether this group needs a body and an output file in this round
 * @property module declaration owning the mapping group
 * @property source original source declaration shared by the mapper methods
 * @property mappers forward definitions whose reverse functions stay in the same file
 * @property registeredModules direct nested mapper dependencies of the owning module
 */
internal data class MapperFileDefinition(
    val isActive: Boolean,
    val module: KSClassDeclaration,
    val source: KSClassDeclaration,
    val mappers: List<MapperDefinition>,
    val registeredModules: Set<KSClassDeclaration>,
) {

    /**
     * Preserves the existing name derived from the source's final two simple names.
     */
    val fileName: String = "${source.toClassName().toJoinedSimpleName()}Mapper"

    /**
     * Places generated functions in the mapper module's source package.
     */
    val packageName: String = module.containingFile?.packageName?.asString().orEmpty()

    /**
     * Identifies the output independently of the platform-specific generated source directory.
     */
    val path: String = (packageName.replace(oldChar = '.', newChar = '/') + "/$fileName.kt")
        .removePrefix(prefix = "/")

    /**
     * Identifies ownership using strings that remain safe to retain across KSP rounds.
     */
    val owner = Owner(
        module = module.qualifiedName?.asString() ?: module.simpleName.asString(),
        source = source.qualifiedName?.asString() ?: source.simpleName.asString(),
    )

    /**
     * Identifies both declarations without retaining symbols from earlier rounds.
     */
    data class Owner(val module: String, val source: String)
}

/**
 * Pairs a source group with its validated directions for this round only.
 *
 * @property file source group and its output path
 * @property mappings file-local overloads including automatic reverse directions
 */
internal data class ResolvedMapperFile(
    val file: MapperFileDefinition,
    val mappings: List<MappingFunction>,
)
