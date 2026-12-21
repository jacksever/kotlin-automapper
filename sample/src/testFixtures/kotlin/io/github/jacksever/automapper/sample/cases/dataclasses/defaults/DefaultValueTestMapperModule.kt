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

package io.github.jacksever.automapper.sample.cases.dataclasses.defaults

import io.github.jacksever.automapper.annotation.AutoConverter
import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.DefaultValueSource
import io.github.jacksever.automapper.annotation.PropertyMapping

@AutoMapperModule
internal interface DefaultValueTestMapperModule {

    @AutoMapper(
        defaultValues = [
            DefaultValue(property = "description", value = "Default"),
        ]
    )
    fun inlineDefaultValueMapper(from: InlineDefaultValueSource): InlineDefaultValueTarget

    @AutoMapper(
        defaultValues = [
            DefaultValue(
                property = "description",
                source = DefaultValueSource.PARAMETER
            )
        ]
    )
    fun runtimeRequiredDefaultValueMapper(from: RuntimeRequiredDefaultValueSource): RuntimeRequiredDefaultValueTarget

    @AutoMapper(
        defaultValues = [
            DefaultValue(
                property = "description",
                value = "OptionalDefault",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            )
        ]
    )
    fun runtimeOptionalDefaultValueMapper(from: RuntimeOptionalDefaultValueSource): RuntimeOptionalDefaultValueTarget

    @AutoMapper(
        reversible = false,
        converters = [RuntimeFallbackNameConverter::class],
        propertyMappings = [
            PropertyMapping(from = "nick", to = "name"),
            PropertyMapping(from = "name", to = "first"),
        ],
        defaultValues = [
            DefaultValue(property = "name", source = DefaultValueSource.PARAMETER),
        ],
    )
    fun requiredRuntimeFallbackMapper(from: RuntimeFallbackSource): RequiredRuntimeFallbackTarget

    @AutoMapper(
        reversible = false,
        propertyMappings = [
            PropertyMapping(from = "nick", to = "name"),
            PropertyMapping(from = "name", to = "first"),
        ],
        defaultValues = [
            DefaultValue(
                property = "name",
                value = "DefaultName",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT,
            ),
        ],
    )
    fun optionalRuntimeFallbackMapper(from: RuntimeFallbackSource): OptionalRuntimeFallbackTarget
}

internal object RuntimeFallbackNameConverter {

    @AutoConverter
    fun toFallbackName(value: String): RuntimeFallbackName = RuntimeFallbackName(value = value)
}
