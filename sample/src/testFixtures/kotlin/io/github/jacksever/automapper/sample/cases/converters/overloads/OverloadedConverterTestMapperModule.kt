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

package io.github.jacksever.automapper.sample.cases.converters.overloads

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.DefaultValueSource

@AutoMapperModule
internal interface OverloadedConverterTestMapperModule {

    @AutoMapper(reversible = false, converters = [OverloadedAmountConverter::class])
    fun scalarAndContainerMapper(source: OverloadedSource): OverloadedTarget

    @AutoMapper(
        reversible = false,
        converters = [OverloadedAmountConverter::class],
        defaultValues = [DefaultValue(property = "amount", source = DefaultValueSource.PARAMETER)],
    )
    fun fallbackMapper(source: OverloadedFallbackSource): OverloadedFallbackTarget

    @AutoMapper(reversible = false, converters = [InheritedOverloadedConverter::class])
    fun inheritedMapper(source: InheritedOverloadSource): InheritedOverloadTarget

    @AutoMapper(reversible = false, converters = [GenericOverloadedConverter::class])
    fun genericMapper(source: GenericOverloadSource): GenericOverloadTarget

    @AutoMapper(reversible = false, converters = [ContextOverloadedConverter::class])
    context(scale: OverloadScale)
    fun contextualMapper(source: ContextOverloadSource): ContextOverloadTarget

    @AutoMapper(reversible = false, converters = [WiderOverloadedConverter::class])
    fun widerMapper(source: WiderOverloadSource): WiderOverloadTarget

    @AutoMapper(reversible = false, converters = [NullableOverloadedConverter::class])
    fun nullableMapper(source: NullableOverloadSource): NullableOverloadTarget

    @AutoMapper(reversible = false, converters = [GenericOverloadedConverter::class])
    fun <T : Number> openMapper(source: OpenOverloadSource<T>): OpenOverloadTarget

    @AutoMapper(reversible = false, converters = [BoundedOverloadedConverter::class])
    fun boundedMapper(source: GenericOverloadSource): BoundedOverloadTarget

    @AutoMapper(reversible = false, converters = [DefaultArgumentOverloadedConverter::class])
    fun optionalArgumentsMapper(source: DefaultArgumentOverloadSource): DefaultArgumentOverloadTarget

    @AutoMapper(reversible = false, converters = [UnavailableContextOverloadedConverter::class])
    fun unavailableContextMapper(source: WiderOverloadSource): UnavailableContextOverloadTarget

    @AutoMapper(reversible = false, converters = [WiderContextOverloadedConverter::class])
    context(scale: OverloadScale)
    fun widerContextMapper(source: ContextOverloadSource): WiderContextOverloadTarget

    @AutoMapper(reversible = false, converters = [CentsConverter::class])
    fun priceMapper(source: PriceSource): PriceTarget

    @AutoMapper(reversible = false, converters = [CentsConverter::class])
    fun shadowedPriceMapper(source: ShadowedPriceSource): PriceTarget

    @AutoMapper(reversible = false, converters = [CentsConverter::class, MappingCentsConverter::class])
    fun inheritedPriceMapper(source: InheritedPriceSource): LabeledPriceTarget

    @AutoMapper(
        reversible = false,
        converters = [CentsConverter::class],
        defaultValues = [DefaultValue(property = "CentsConverter", source = DefaultValueSource.PARAMETER)],
    )
    fun runtimePriceMapper(source: RuntimePriceSource): RuntimePriceTarget

    @AutoMapper(reversible = false, converters = [CentsConverter::class])
    context(CentsConverter: WeeklyRates)
    fun contextPriceMapper(source: ContextPriceSource): PriceTarget

    @AutoMapper(reversible = false, converters = [PriceRules.Cents::class])
    fun nestedPriceMapper(source: NestedPriceSource): NestedPriceTarget

    @AutoMapper(reversible = false, converters = [InheritedDefaultConverter::class])
    fun inheritedDefaultMapper(source: InheritedDefaultSource): DefaultArgumentOverloadTarget
}
