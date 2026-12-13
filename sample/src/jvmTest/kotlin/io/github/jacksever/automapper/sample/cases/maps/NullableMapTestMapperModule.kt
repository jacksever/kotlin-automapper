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

package io.github.jacksever.automapper.sample.cases.maps

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.DefaultValueSource

@AutoMapperModule
internal interface NullableMapTestMapperModule {

    @AutoMapper(reversible = false)
    fun nullableMapper(from: NullableContainerMapSource): NullableConvertedMapTarget

    @AutoMapper(reversible = false)
    fun nullableMutableMapper(from: NullableContainerMapSource): NullableMutableMapTarget

    @AutoMapper(reversible = false)
    fun requiredMapper(from: NullableContainerMapSource): RequiredConvertedMapTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "items", source = DefaultValueSource.PARAMETER)],
    )
    fun runtimeMapper(from: NullableContainerMapSource): RuntimeMapTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "items", source = DefaultValueSource.INLINE, value = "emptyMap()")],
    )
    fun inlineMapper(from: NullableContainerMapSource): InlineMapTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "items", source = DefaultValueSource.PARAMETER_WITH_DEFAULT, value = "emptyMap()")],
    )
    fun optionalMapper(from: NullableContainerMapSource): OptionalMapTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "items", source = DefaultValueSource.PARAMETER)],
    )
    fun mutableRuntimeMapper(from: NullableContainerMapSource): RuntimeMutableMapTarget

    @AutoMapper(reversible = false)
    fun nullableKeyMapper(from: NullableKeyMapSource): NullableKeyMapTarget

    @AutoMapper(reversible = false)
    fun requiredKeyMapper(from: NullableKeyMapSource): RequiredKeyMapTarget

    @AutoMapper(reversible = false)
    fun nullableValueMapper(from: NullableValueMapSource): NullableValueMapTarget

    @AutoMapper(reversible = false)
    fun requiredValueMapper(from: NullableValueMapSource): RequiredValueMapTarget

    @AutoMapper(reversible = false)
    fun nullableEntriesMapper(from: NullableEntryMapSource): NullableEntryMapTarget
}
