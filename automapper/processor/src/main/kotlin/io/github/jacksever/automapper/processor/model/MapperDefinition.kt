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

import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeParameter
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.DefaultValueSource.INLINE
import io.github.jacksever.automapper.annotation.PropertyMapping

/**
 * Data model representing a single mapping operation to be generated.
 *
 * @property source full source type, including arguments
 * @property target full target type, including arguments
 * @property function original mapper declaration, retained in both mapping directions for source links
 * @property reversible if true, a reverse mapping function will also be generated
 * @property isReverse whether this direction was generated automatically
 * @property typeParameters type variables required by the mapping signature and their bounds
 * @property defaultValues list of default value mappings for target properties
 * @property converters list of custom converter functions available for this mapping
 * @property propertyMappings list of custom property mappings
 * @property contextParameters context dependencies retained in both generated directions
 */
internal data class MapperDefinition(
    val source: MappingType,
    val target: MappingType,
    val function: KSFunctionDeclaration,
    val reversible: Boolean,
    val isReverse: Boolean = false,
    val typeParameters: List<KSTypeParameter>,
    val defaultValues: List<DefaultValue>,
    val converters: List<ConverterDefinition>,
    val propertyMappings: List<PropertyMapping>,
    val contextParameters: List<ContextParameterDefinition>,
) {

    /**
     * Original method name used in diagnostics and generated JVM overload names.
     */
    val name: String
        get() = function.simpleName.asString()

    /**
     * Defaults that become function parameters, in generated argument order.
     */
    val runtimeDefaults: List<DefaultValue> by lazy {
        defaultValues.filter { default -> default.source != INLINE }
    }

    /**
     * Renders the same ordered constructor types for Kotlin validation and JVM erasure.
     * Missing properties retain their names until the default rule reports the error.
     */
    fun runtimeParameterTypes(render: (KSType) -> String): List<String> =
        runtimeDefaults.map { default ->
            target.parameterType(name = default.property)
                ?.let(block = render)
                ?: "<missing:${default.property}>"
        }

    /**
     * Builds the reverse mapping with the same generic scope, contexts, and reversed property names.
     *
     * Default values belong to the original target and are not applied to the reverse direction.
     */
    fun reversed(): MapperDefinition = copy(
        source = target,
        target = source,
        isReverse = true,
        reversible = false,
        defaultValues = emptyList(),
        propertyMappings = propertyMappings.map { mapping ->
            PropertyMapping(from = mapping.to, to = mapping.from)
        },
    )
}
