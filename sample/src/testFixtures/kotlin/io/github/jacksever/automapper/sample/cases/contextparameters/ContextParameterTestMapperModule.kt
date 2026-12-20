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

@file:OptIn(ExperimentalContextApi::class)

package io.github.jacksever.automapper.sample.cases.contextparameters

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.DefaultValueSource

@AutoMapperModule(converters = [ContextTestConverter::class])
internal interface ContextParameterTestMapperModule {

    @AutoMapper
    context(settings: FormatSettings)
    fun valueMapper(from: ContextSource): ContextTarget

    @AutoMapper
    context(settings: FormatSettings)
    fun collectionMapper(from: ContextCollectionSource): ContextCollectionTarget

    @AutoMapper(reversible = false)
    context(settings: FormatSettings)
    fun nestedMapper(from: ContextNestedSource): ContextNestedTarget

    @AutoMapper
    context(settings: FormatSettings)
    fun containerMapper(from: ContextContainerSource): ContextContainerTarget

    @AutoMapper
    context(settings: FormatSettings)
    fun sealedMapper(from: ContextSealedSource): ContextSealedTarget

    @AutoMapper
    context(settings: FormatSettings)
    fun enumMapper(from: ContextEnumSource): ContextEnumTarget

    @AutoMapper
    context(settings: FormatSettings)
    fun shadowMapper(from: ContextShadowSource): ContextShadowTarget

    @AutoMapper(reversible = false)
    context(value: FormatSettings)
    fun lambdaShadowMapper(from: ContextValueSource): ContextValueTarget

    @AutoMapper(reversible = false)
    context(_: FormatSettings)
    fun anonymousMapper(from: AnonymousContextSource): AnonymousContextTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "name", source = DefaultValueSource.PARAMETER)],
    )
    context(settings: FormatSettings)
    fun fallbackMapper(from: ContextDefaultSource): ContextDefaultTarget
}

@AutoMapperModule
internal interface GenericContextTestMapperModule {

    @AutoMapper(reversible = false)
    context(settings: GenericSettings<T>)
    fun <T> contextOnlyMapper(from: ContextOnlyGenericSource): ContextOnlyGenericTarget

    @AutoMapper(reversible = false, converters = [GenericContextConverter::class])
    context(settings: GenericSettings<T>)
    fun <T> genericMapper(from: GenericContextSource<T>): GenericContextTarget
}

@AutoMapperModule(converters = [LeftContextConverter::class, RightContextConverter::class])
internal interface OverloadedContextTestMapperModule {

    @AutoMapper(reversible = false)
    context(settings: LeftSettings)
    fun map(from: OverloadedContextSource): OverloadedContextTarget

    @AutoMapper(reversible = false)
    context(settings: RightSettings)
    fun map(from: OverloadedContextSource): OverloadedContextTarget
}

@AutoMapperModule
internal interface AdvancedContextTestMapperModule {

    @AutoMapper(reversible = false, converters = [MultipleContextConverter::class])
    context(settings: FormatSettings, scale: ScaleSettings)
    fun multipleMapper(from: MultipleContextSource): MultipleContextTarget

    @AutoMapper(reversible = false, converters = [NullableContextConverter::class])
    context(settings: FormatSettings?)
    fun nullableMapper(from: NullableContextSource): NullableContextTarget

    @AutoMapper(reversible = false, converters = [SubtypeContextConverter::class])
    context(formatter: DecimalFormatter)
    fun subtypeMapper(from: SubtypeContextSource): SubtypeContextTarget

    @AutoMapper(reversible = false, converters = [SubtypeContextConverter::class])
    fun receiverMapper(from: ReceiverContextSource): ReceiverContextTarget

    @AutoMapper(reversible = false, converters = [InheritedContextConverter::class])
    context(settings: GenericSettings<String>)
    fun inheritedMapper(from: InheritedContextSource): InheritedContextTarget

    @AutoMapper(reversible = false, converters = [ContextTestConverter::class])
    context(settings: SettingsAlias)
    fun aliasMapper(from: AliasedContextSource): AliasedContextTarget

    @AutoMapper(reversible = false, converters = [InferredContextConverter::class])
    context(settings: GenericSettings<String>)
    fun inferredMapper(from: InferredContextSource): InferredContextTarget

    @AutoMapper(reversible = false, converters = [BoundedContextConverter::class])
    context(text: GenericSettings<String>, number: GenericSettings<Int>)
    fun boundedMapper(from: BoundedContextSource): BoundedContextTarget

    @AutoMapper(reversible = false, converters = [InferredContextConverter::class])
    context(settings: GenericSettings<String>)
    fun textMapper(from: ErasedContextSource): ErasedContextTarget

    @AutoMapper(reversible = false, converters = [InferredContextConverter::class])
    context(settings: GenericSettings<Int>)
    fun numberMapper(from: ErasedContextSource): ErasedContextTarget

    @AutoMapper(reversible = false)
    context(settings: GenericSettings<ExperimentalSettings>)
    fun experimentalArgumentMapper(from: ExperimentalArgumentSource): ExperimentalArgumentTarget

    @AutoMapper(reversible = false, converters = [ContextTestConverter::class, AvailableContextConverter::class])
    fun availableMapper(from: AvailableConverterSource): AvailableConverterTarget

    @OptIn(ExperimentalContextApi::class)
    @AutoMapper(reversible = false)
    context(settings: ExperimentalSettings)
    fun experimentalMapper(from: ExperimentalContextSource): ExperimentalContextTarget
}

@AutoMapperModule
internal interface ModuleContextTestMapperModule<T> {

    @AutoMapper(reversible = false)
    context(settings: GenericSettings<T>)
    fun map(from: ModuleContextSource): ModuleContextTarget
}

@AutoMapperModule(converters = [MultipleContextConverter::class])
internal interface ContextPriorityTestMapperModule {

    @AutoMapper(reversible = false, converters = [LocalMultipleContextConverter::class])
    context(settings: FormatSettings, scale: ScaleSettings)
    fun map(from: ContextPrioritySource): ContextPriorityTarget
}
