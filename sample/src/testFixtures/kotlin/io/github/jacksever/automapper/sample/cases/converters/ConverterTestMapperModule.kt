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

package io.github.jacksever.automapper.sample.cases.converters

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.sample.fixtures.InstantConverter
import io.github.jacksever.automapper.sample.fixtures.UuidConverter

@AutoMapperModule(converters = [GlobalPriorityConverter::class, UuidConverter::class])
internal interface ConverterTestMapperModule {

    @AutoMapper(converters = [LocalPriorityConverter::class])
    fun priorityMapper(from: PrioritySource): PriorityTarget

    @AutoMapper(converters = [InstantConverter::class])
    fun customTypeConverterMapper(from: InstantConverterSource): InstantConverterTarget

    @AutoMapper
    fun reversibleWithConverterMapper(source: ReversibleWithConverterSource): ReversibleWithConverterTarget

    @AutoMapper
    fun nonNullToNonNullConverterMapper(from: NonNullToNonNullConverterSource): NonNullToNonNullConverterTarget

    @AutoMapper
    fun nonNullToNullableConverterMapper(from: NonNullToNullableConverterSource): NonNullToNullableConverterTarget

    @AutoMapper
    fun nullableToNullableConverterMapper(from: NullableToNullableConverterSource): NullableToNullableConverterTarget

    @AutoMapper(
        defaultValues = [
            DefaultValue(property = "uuid", value = "default-uuid")
        ]
    )
    fun nullableToNonNullConverterMapper(from: NullableToNonNullConverterSource): NullableToNonNullConverterTarget

    @AutoMapper
    fun globalPriorityMapper(from: GlobalPrioritySource): GlobalPriorityTarget

    @AutoMapper(reversible = false, converters = [UnitTestConverter::class])
    fun unitInputMapper(from: UnitInputSource): UnitInputTarget

    @AutoMapper(reversible = false, converters = [UnitTestConverter::class])
    fun customUnitMapper(from: UnitConverterSource): CustomUnitTarget

    @AutoMapper(reversible = false, converters = [UnitTestConverter::class])
    fun unitCollectionMapper(from: UnitConverterSource): UnitCollectionTarget

    @AutoMapper(
        reversible = false,
        converters = [AnyPriorityConverter::class, NumberPriorityConverter::class, ComparablePriorityConverter::class],
    )
    fun numberPriorityMapper(from: ConverterPrioritySource): NumberPriorityTarget

    @AutoMapper(
        reversible = false,
        converters = [AnyPriorityConverter::class, ComparablePriorityConverter::class, NumberPriorityConverter::class],
    )
    fun comparablePriorityMapper(from: ConverterPrioritySource): ComparablePriorityTarget
}
