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
import io.github.jacksever.automapper.processor.formatter.DiagnosticFormatter
import io.github.jacksever.automapper.processor.model.MapperFileDefinition
import io.github.jacksever.automapper.processor.model.MapperFileDefinition.Owner

/**
 * Rejects output paths claimed by different mapper modules or source declarations.
 *
 * Only string paths and owner descriptions survive processing rounds. The caller supplies
 * current source groups, including unchanged modules in the same output packages.
 *
 * @property logger logger used to report ownership conflicts on mapper declarations
 */
internal class MapperFileValidator(private val logger: KSPLogger) {

    private val ownersByPath = mutableMapOf<String, MutableSet<Owner>>()

    /**
     * Reports each conflicting path once and returns the paths that must not be written.
     *
     * Repeated observations of one owner are allowed. Every owner is reported before any
     * of the current round's conflicting files is created.
     *
     * @param files source groups discovered for the current round
     * @return paths claimed by more than one owner
     */
    fun findConflicts(files: List<MapperFileDefinition>): Set<String> = buildSet {
        files.groupBy { file -> file.path }.forEach { (path, group) ->
            val owners = ownersByPath.getOrPut(key = path) { mutableSetOf() }

            owners.addAll(elements = group.map { file -> file.owner })

            if (owners.size > 1) {
                logger.error(
                    message = describeConflict(path = path, owners = owners),
                    symbol = group.first().module,
                )

                add(element = path)
            }
        }
    }

    /**
     * Distinguishes repeated source registrations from different types sharing a file name.
     */
    private fun describeConflict(path: String, owners: Set<Owner>): String {
        val sameSource = owners.all { owner -> owner.source == owners.first().source }
        val hint = if (sameSource) {
            "Group mappings for the same source in one mapper module or place modules in different packages."
        } else {
            "Place mapper modules in different packages or rename the source types that produce the same source file name."
        }

        val details = owners
            .sortedWith(comparator = compareBy(Owner::module, Owner::source))
            .joinToString(separator = "\n") { owner -> "  - module '${owner.module}', source '${owner.source}'" }

        return DiagnosticFormatter.format(
            message = "Conflicting generated mapper file '$path'",
            details = details,
            hint = hint,
        )
    }
}
