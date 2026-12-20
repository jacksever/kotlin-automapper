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

package io.github.jacksever.automapper.sample.cases.sealedclasses

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.PropertyMapping

@AutoMapperModule
internal interface SealedClassTestMapperModule {

    @AutoMapper
    fun attributeMapper(from: Attribute): AttributeEntity

    @AutoMapper
    fun simpleMapper(from: SimpleSealedSource): SimpleSealedTarget

    @AutoMapper
    fun nestedMapper(from: NestedSealedSource): NestedSealedTarget

    @AutoMapper
    fun measurementEntityMapper(from: MeasurementEntity): Measurement.Attributed

    @AutoMapper
    fun attributeStateMapper(status: DetailedAttribute.State): AttributeEntity.DetailedEntity.State

    @AutoMapper(
        reversible = true,
        propertyMappings = [
            PropertyMapping(from = "LeafSource", to = "LeafTarget"),
            PropertyMapping(from = "sourceName", to = "targetName"),
        ]
    )
    fun complexMapper(from: ComplexSealedSource): ComplexSealedTarget

    @AutoMapper(
        defaultValues = [
            DefaultValue(property = "description", value = "Default Description"),
        ]
    )
    fun sealedWithDefaultMapper(from: SealedWithDefaultSource): SealedWithDefaultTarget

    @AutoMapper(
        defaultValues = [
            DefaultValue(property = "state", value = "Default"),
        ]
    )
    fun sealedStateDefaultValueMapper(from: SourceWithMissingState): TargetWithDefaultState
}
