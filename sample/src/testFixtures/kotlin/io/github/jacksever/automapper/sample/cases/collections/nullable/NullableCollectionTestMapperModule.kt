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

package io.github.jacksever.automapper.sample.cases.collections.nullable

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.DefaultValueSource

@AutoMapperModule
internal interface NullableCollectionTestMapperModule {

    @AutoMapper
    fun nullableCollectionMapper(from: NullableCollectionSource): NullableCollectionTarget

    @AutoMapper(reversible = false)
    fun requiredCollectionMapper(from: NullableCollectionSource): RequiredCollectionTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "items", value = "emptySet()")],
    )
    fun inlineDefaultMapper(from: NullableCollectionSource): CollectionInlineDefaultTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [
            DefaultValue(property = "items", source = DefaultValueSource.PARAMETER),
        ],
    )
    fun runtimeDefaultMapper(from: NullableCollectionSource): CollectionRuntimeDefaultTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [
            DefaultValue(
                property = "items",
                value = "emptySet()",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT,
            ),
        ],
    )
    fun optionalDefaultMapper(from: NullableCollectionSource): CollectionOptionalDefaultTarget

    @AutoMapper
    fun nestedCollectionMapper(from: NullableNestedCollectionSource): NullableNestedCollectionTarget

    @AutoMapper
    fun unconvertedCollectionMapper(from: NullableUnconvertedCollectionSource): NullableUnconvertedCollectionTarget

    @AutoMapper
    fun listConversionMapper(from: NullableListConversionSource): NullableListConversionTarget

    @AutoMapper
    fun setConversionMapper(from: NullableSetConversionSource): NullableSetConversionTarget

    @AutoMapper
    fun mutableListConversionMapper(from: NullableMutableListConversionSource): NullableMutableListConversionTarget

    @AutoMapper
    fun mutableSetConversionMapper(from: NullableMutableSetConversionSource): NullableMutableSetConversionTarget
}
