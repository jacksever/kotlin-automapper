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

package io.github.jacksever.automapper.sample.cases.shadowing

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.DefaultValueSource

@AutoMapperModule
internal interface ShadowingTestMapperModule {

    @AutoMapper(reversible = false)
    fun memberMapper(source: ShadowedSource): ShadowedTarget

    @AutoMapper(reversible = false)
    fun wrapperMapper(source: ShadowedWrapperSource): ShadowedWrapperTarget

    @AutoMapper(reversible = false, converters = [ShadowedItemConverter::class])
    fun convertedWrapperMapper(source: ShadowedWrapperSource): ConvertedWrapperTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "value", source = DefaultValueSource.PARAMETER)],
    )
    fun runtimeMapper(source: RuntimeOverloadSource): RuntimeOverloadTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [
            DefaultValue(property = "value", value = "7", source = DefaultValueSource.PARAMETER_WITH_DEFAULT),
        ],
    )
    fun optionalMapper(source: OptionalSource): OptionalTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [
            DefaultValue(property = "first", source = DefaultValueSource.PARAMETER),
            DefaultValue(property = "second", source = DefaultValueSource.PARAMETER),
        ],
    )
    fun genericMapper(source: GenericCommonSource): GenericCommonTarget
}
