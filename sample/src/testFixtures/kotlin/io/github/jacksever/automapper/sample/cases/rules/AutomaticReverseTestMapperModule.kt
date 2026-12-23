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

package io.github.jacksever.automapper.sample.cases.rules

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.PropertyMapping

@AutoMapperModule
internal interface AutomaticReverseTestMapperModule {

    @AutoMapper(
        propertyMappings = [
            PropertyMapping(from = "first", to = "last"),
            PropertyMapping(from = "last", to = "first"),
        ],
    )
    fun swapMapper(from: ReverseSwapSource): ReverseSwapTarget

    @AutoMapper(
        propertyMappings = [
            PropertyMapping(from = "OLD", to = "NEW"),
            PropertyMapping(from = "NEW", to = "OLD"),
        ],
    )
    fun swapStateMapper(from: ReverseSwapStateSource): ReverseSwapStateTarget

    @AutoMapper(
        reversible = false,
        propertyMappings = [PropertyMapping(from = "name", to = "displayName")],
    )
    fun oneWayMapper(from: OneWayReverseSource): OneWayReverseTarget

    @AutoMapper(
        reversible = false,
        propertyMappings = [PropertyMapping(from = "displayName", to = "name")],
    )
    fun explicitReverseMapper(from: OneWayReverseTarget): OneWayReverseSource

    @AutoMapper(
        reversible = false,
        propertyMappings = [PropertyMapping(from = "OLD", to = "NEW")],
    )
    fun oneWayStateMapper(from: OneWayReverseStateSource): OneWayReverseStateTarget

    @AutoMapper(
        reversible = false,
        propertyMappings = [PropertyMapping(from = "NEW", to = "OLD")],
    )
    fun explicitReverseStateMapper(from: OneWayReverseStateTarget): OneWayReverseStateSource

    @AutoMapper(propertyMappings = [PropertyMapping(from = "name", to = "displayName")])
    fun computedMapper(from: ComputedReverseSource): ComputedReverseTarget

    @AutoMapper(propertyMappings = [PropertyMapping(from = "name", to = "label")])
    fun numericMapper(from: NumericReverseSource): NumericReverseTarget

    @AutoMapper(propertyMappings = [PropertyMapping(from = "Legacy", to = "Current")])
    fun filteredMapper(from: FilteredReverseSource<Int>): FilteredReverseTarget<Int>

    @AutoMapper(propertyMappings = [PropertyMapping(from = "name", to = "displayName")])
    fun scopedMapper(from: ScopedReverseSource): ScopedReverseTarget

    @AutoMapper(propertyMappings = [PropertyMapping(from = "name", to = "name")])
    fun identityMapper(from: IdentityReverseSource): IdentityReverseTarget
}
