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

package io.github.jacksever.automapper.processor.exception

import com.google.devtools.ksp.symbol.KSNode
import io.github.jacksever.automapper.processor.formatter.DiagnosticFormatter
import io.github.jacksever.automapper.processor.model.MapperDefinition

/**
 * Signals an expected mapping failure. The file generator reports it once before skipping the file.
 *
 * @property details competing declarations or other evidence for the failure
 * @property hint suggested corrective action
 * @property path target property path relative to the mapping root
 * @property symbol declaration responsible for the failure
 */
internal class MappingException(
    override val message: String,
    val symbol: KSNode? = null,
    val path: String = "",
    val details: String? = null,
    val hint: String? = null,
) : RuntimeException(message, null, false, false)

/**
 * Attaches the original method and the direction being validated or generated.
 */
internal inline fun <T> MapperDefinition.withMappingContext(build: () -> T): T = try {
    build()
} catch (failure: MappingException) {
    if (failure.symbol != null) throw failure

    val message = DiagnosticFormatter.mapping(
        definition = this,
        path = failure.path,
        hint = failure.hint,
        message = failure.message,
        details = failure.details,
    )

    throw MappingException(message = message, symbol = function)
}
