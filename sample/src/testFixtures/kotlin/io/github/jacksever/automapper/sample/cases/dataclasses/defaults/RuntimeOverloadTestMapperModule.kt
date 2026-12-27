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

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.DefaultValueSource

@AutoMapperModule
internal interface RuntimeOverloadTestMapperModule {

    @AutoMapper(
        reversible = false,
        defaultValues = [
            DefaultValue(
                property = "ids",
                value = "emptyList()",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT,
            ),
        ],
    )
    fun withIds(source: RuntimeOverloadSource): RuntimeOverloadTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "words", source = DefaultValueSource.PARAMETER)],
    )
    fun withWords(source: RuntimeOverloadSource): RuntimeOverloadTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "codes", source = DefaultValueSource.PARAMETER)],
    )
    fun withCodes(source: RuntimeOverloadSource): RuntimeOverloadTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "names", source = DefaultValueSource.PARAMETER)],
    )
    fun withNames(source: RuntimeOverloadSource): RuntimeOverloadTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "indexes", source = DefaultValueSource.PARAMETER)],
    )
    fun withIndexes(source: RuntimeOverloadSource): RuntimeOverloadTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "idRows", source = DefaultValueSource.PARAMETER)],
    )
    fun withIdRows(source: RuntimeOverloadSource): RuntimeOverloadTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "wordRows", source = DefaultValueSource.PARAMETER)],
    )
    fun withWordRows(source: RuntimeOverloadSource): RuntimeOverloadTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "number", source = DefaultValueSource.PARAMETER)],
    )
    fun withNumber(source: RuntimeOverloadSource): RuntimeOverloadTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "label", source = DefaultValueSource.PARAMETER)],
    )
    fun withLabel(source: RuntimeOverloadSource): RuntimeOverloadTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "tags", source = DefaultValueSource.PARAMETER)],
    )
    fun withTags(source: RuntimeOverloadSource): RuntimeOverloadTarget
}
