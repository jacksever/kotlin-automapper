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
internal interface MapConverterTestMapperModule {

    @AutoMapper(converters = [MapEntryConverter::class])
    fun entriesMapper(from: ConvertedEntryMapSource): ConvertedEntryMapTarget

    @AutoMapper(reversible = false, converters = [MapNormalizer::class])
    fun normalizeMapper(from: NormalizedMapSource): NormalizedMapTarget

    @AutoMapper(reversible = false, converters = [WholeMapConverter::class])
    fun wholeMapper(from: WholeConvertedMapSource): WholeConvertedMapTarget

    @AutoMapper(reversible = false, converters = [NullableMapValueConverter::class])
    fun nullableValueMapper(from: NullableConvertedValueMapSource): NullableConvertedValueMapTarget

    @AutoMapper(reversible = false, converters = [NullableMapResultConverter::class])
    fun nullableResultMapper(from: NullableResultMapSource): NullableResultMapTarget

    @AutoMapper(reversible = false, converters = [NullableMapKeyConverter::class])
    fun nullableKeyMapper(from: NullableResultKeyMapSource): NullableResultKeyMapTarget

    @AutoMapper(
        reversible = false,
        converters = [NullableWholeMapConverter::class],
        defaultValues = [DefaultValue(property = "items", source = DefaultValueSource.PARAMETER)],
    )
    fun wholeNullableMapper(from: NullableWholeMapSource): NullableWholeMapTarget

    @AutoMapper(reversible = false, converters = [ThrowingMapConverter::class])
    fun throwingMapper(from: ThrowingMapSource): ThrowingMapTarget

    @AutoMapper(reversible = false, converters = [ContextMapConverter::class])
    context(settings: MapSettings)
    fun <T> contextMapper(from: ContextMapSource<T>): ContextMapTarget

    @AutoMapper(reversible = false, converters = [ExperimentalMapConverter::class])
    fun experimentalMapper(from: ExperimentalMapSource): ExperimentalMapTarget
}
