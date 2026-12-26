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
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.Modifier
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.PropertyMapping
import io.github.jacksever.automapper.processor.exception.MappingException
import io.github.jacksever.automapper.processor.extension.kind
import io.github.jacksever.automapper.processor.model.ConverterDefinition
import io.github.jacksever.automapper.processor.model.MappingContext
import io.github.jacksever.automapper.processor.model.MappingType

/**
 * Factory for creating [MapperBuilder] instances based on the source and target types
 *
 * This factory inspects the KSP symbols of the source and target classes to decide which
 * generation strategy is appropriate (Enum, Sealed, or Data class)
 */
internal object MapperBuilderFactory {

    /**
     * Returns an appropriate [MapperBuilder] for the given source and target classes
     *
     * - Returns [EnumMapperBuilder] if both source and target are Enums
     * - Returns [SealedMapperBuilder] if both source and target are Sealed classes/interfaces
     * - Returns [DataMapperBuilder] if both source and target are Data classes
     *
     * @param logger logger for reporting information or warnings during builder creation
     * @param source source class declaration
     * @param target target class declaration
     * @param context resolution scope shared by builders and collectors for one function
     * @param defaultValues list of default value mappings
     * @param converters list of custom converter functions available for this mapping
     * @param propertyMappings list of custom property mappings
     * @return Concrete implementation of [MapperBuilder]
     * @throws MappingException if the class types are not supported for mapping
     */
    fun getMapperBuilder(
        logger: KSPLogger,
        source: MappingType,
        target: MappingType,
        context: MappingContext,
        defaultValues: List<DefaultValue>,
        converters: List<ConverterDefinition>,
        propertyMappings: List<PropertyMapping>,
    ): MapperBuilder {
        val sourceClass = source.declaration
        val targetClass = target.declaration

        return when {
            sourceClass.classKind == ClassKind.ENUM_CLASS && targetClass.classKind == ClassKind.ENUM_CLASS -> EnumMapperBuilder(
                logger = logger,
                context = context,
                propertyMappings = propertyMappings,
            )

            Modifier.SEALED in sourceClass.modifiers && Modifier.SEALED in targetClass.modifiers -> SealedMapperBuilder(
                logger = logger,
                context = context,
                converters = converters,
                defaultValues = defaultValues,
                propertyMappings = propertyMappings,
            )

            Modifier.DATA in sourceClass.modifiers && Modifier.DATA in targetClass.modifiers -> DataMapperBuilder(
                logger = logger,
                context = context,
                converters = converters,
                defaultValues = defaultValues,
                propertyMappings = propertyMappings,
            )

            else -> throw MappingException(
                message = "Unsupported mapping from ${sourceClass.kind()} to ${targetClass.kind()}",
                hint = "Map two data classes, two enums or two sealed hierarchies.",
            )
        }
    }
}
