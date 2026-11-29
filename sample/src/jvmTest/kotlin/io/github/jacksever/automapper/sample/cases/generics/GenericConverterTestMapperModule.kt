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

package io.github.jacksever.automapper.sample.cases.generics

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule

@AutoMapperModule
internal interface GenericConverterTestMapperModule {

    @AutoMapper(reversible = false, converters = [GenericTestConverter::class])
    fun converterMapper(from: GenericConvertedSource): GenericConvertedTarget

    @AutoMapper(reversible = false, converters = [GenericTestConverter::class])
    fun converterCollectionMapper(from: GenericConvertedCollectionSource): GenericConvertedCollectionTarget

    @AutoMapper(reversible = false, converters = [GenericSupertypeConverter::class])
    fun supertypeConverterMapper(from: SupertypeConverterSource): SupertypeConverterTarget

    @AutoMapper(reversible = false, converters = [BoundedGenericConverter::class])
    fun boundedConverterMapper(from: BoundedConverterSource): BoundedConverterTarget

    @AutoMapper(reversible = false, converters = [BoundedGenericConverter::class])
    fun rejectedBoundMapper(from: RejectedBoundConverterSource): RejectedBoundConverterTarget

    @AutoMapper(reversible = false, converters = [InheritedGenericConverter::class])
    fun inheritedConverterMapper(from: InheritedConverterSource): InheritedConverterTarget

    @AutoMapper(reversible = false, converters = [GenericTestConverter::class])
    fun nullableConverterMapper(from: NullableGenericConverterSource): NullableGenericConverterTarget

    @AutoMapper(
        reversible = false,
        converters = [AnyGenericConverter::class, BoundedGenericConverter::class, ExactGenericTestConverter::class]
    )
    fun rankedIntMapper(from: RankedGenericIntSource): RankedGenericTarget

    @AutoMapper(
        reversible = false,
        converters = [AnyGenericConverter::class, BoundedGenericConverter::class]
    )
    fun rankedLongMapper(from: RankedGenericLongSource): RankedGenericTarget

    @AutoMapper(
        reversible = false,
        converters = [RepeatedGenericConverter::class, MixedGenericConverter::class]
    )
    fun repeatedMapper(from: RepeatedGenericSource): RepeatedGenericTarget

    @AutoMapper(reversible = false, converters = [ReturnOnlyGenericConverter::class])
    fun returnOnlyMapper(from: ReturnOnlyGenericSource): ReturnOnlyGenericTarget

    @AutoMapper(reversible = false, converters = [BoundedGenericConverter::class])
    fun nullableBoundedMapper(from: NullableBoundedGenericSource): NullableBoundedGenericTarget

    @AutoMapper(reversible = false, converters = [GenericSupertypeConverter::class])
    fun <T : Iterable<String>> upperBoundConverterMapper(from: UpperBoundConverterSource<T>): UpperBoundConverterTarget

    @AutoMapper(reversible = false, converters = [ReifiedGenericConverter::class])
    fun <T> reifiedListMapper(from: ReifiedContainerSource<List<T>>): ReifiedGenericTarget

    @AutoMapper(reversible = false, converters = [ReifiedGenericConverter::class])
    fun reifiedArrayMapper(from: ReifiedContainerSource<Array<String>>): ReifiedGenericTarget
}

@AutoMapperModule
internal interface ReifiedGenericTestMapperModule {

    @AutoMapper(reversible = false, converters = [ReifiedGenericConverter::class])
    private inline fun <reified T> map(from: ReifiedGenericSource<T>): ReifiedGenericTarget =
        error(message = "This method only declares a mapping")
}
