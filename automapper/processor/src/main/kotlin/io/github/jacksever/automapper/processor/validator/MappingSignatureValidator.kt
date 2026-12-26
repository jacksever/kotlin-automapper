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
import com.google.devtools.ksp.symbol.FileLocation
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import io.github.jacksever.automapper.processor.formatter.DiagnosticFormatter
import io.github.jacksever.automapper.processor.model.KotlinSignature
import io.github.jacksever.automapper.processor.model.ResolvedMapperFile

/**
 * Checks package-level extension signatures after file-local validation.
 * Only normalized signatures and owner descriptions survive across KSP rounds.
 *
 * @property logger reports conflicts on a declaration from the current round
 */
internal class MappingSignatureValidator(private val logger: KSPLogger) {

    /**
     * Records every previously seen owner, including unchanged modules in affected packages.
     */
    private val ownersBySignature = mutableMapOf<KotlinSignature, MutableSet<Owner>>()

    /**
     * Registers all directions before reporting duplicates so that file order cannot select a winner.
     * Files from previous rounds remain on disk, but conflicting new files are skipped.
     */
    fun findConflicts(files: List<ResolvedMapperFile>): Set<String> = buildSet {
        val conflicts = linkedMapOf<KotlinSignature, KSFunctionDeclaration>()

        files.forEach { (file, mappings) ->
            mappings.forEach { mapping ->
                val definition = mapping.definition
                val owners = ownersBySignature.getOrPut(key = mapping.signature) { linkedSetOf() }
                val location = definition.function.location as? FileLocation

                owners += Owner(
                    path = file.path,
                    line = location?.lineNumber,
                    reverse = definition.isReverse,
                    method = "${file.owner.module}.${definition.name}",
                )

                if (owners.size > 1) conflicts[mapping.signature] = definition.function
            }
        }

        conflicts.forEach { (signature, symbol) ->
            val owners = ownersBySignature.getValue(key = signature)

            logger.error(
                message = describeConflict(signature = signature, owners = owners),
                symbol = symbol
            )

            owners.mapTo(destination = this) { owner -> owner.path }
        }
    }

    /**
     * Names the original methods even when a reverse extension came from another file.
     */
    private fun describeConflict(signature: KotlinSignature, owners: Set<Owner>): String {
        val methods =
            owners.sortedBy { owner -> owner.path }.joinToString(separator = "\n") { owner ->
                val direction = if (owner.reverse) "automatic reverse" else "explicit"
                val line = owner.line?.let { number -> " (line $number)" }.orEmpty()

                "  - ${owner.method}$line: $direction in ${owner.path}"
            }

        val hint = if (owners.any { owner -> owner.reverse }) {
            "Set reversible = false on the mapping that generates the automatic reverse " +
                    "or remove the redundant direction."
        } else {
            "Keep one mapping per signature or move the modules to different packages."
        }

        return DiagnosticFormatter.format(
            message = "Conflicting generated mapping signature '${signature.describe()}'",
            details = "Mapper methods:\n$methods",
            hint = hint,
        )
    }

    /**
     * Identifies an extension without retaining a symbol from its originating round.
     */
    private data class Owner(
        val line: Int?,
        val path: String,
        val method: String,
        val reverse: Boolean,
    )
}
