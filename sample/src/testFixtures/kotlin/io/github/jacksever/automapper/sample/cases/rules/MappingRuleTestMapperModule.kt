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
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.PropertyMapping

@AutoMapperModule
internal interface MappingRuleTestMapperModule {

    @AutoMapper(
        reversible = false,
        propertyMappings = [
            PropertyMapping(from = "name", to = "login"),
            PropertyMapping(from = "name", to = "displayName"),
        ],
    )
    fun sharedMapper(from: SharedRuleSource): SharedRuleTarget

    @AutoMapper(
        reversible = false,
        propertyMappings = [PropertyMapping(from = "name", to = "displayName")],
        defaultValues = [DefaultValue(property = "displayName", value = "Guest")],
    )
    fun fallbackMapper(from: FallbackRuleSource): FallbackRuleTarget

    @AutoMapper(
        reversible = false,
        propertyMappings = [PropertyMapping(from = "name", to = "displayName")],
    )
    fun inheritedMapper(from: InheritedRuleSource): InheritedRuleTarget

    @AutoMapper(propertyMappings = [PropertyMapping(from = "payload", to = "value")])
    fun <T> genericMapper(from: GenericRuleSource<T>): GenericRuleTarget<T>

    @AutoMapper(
        reversible = false,
        propertyMappings = [PropertyMapping(from = "payload", to = "value")],
    )
    fun aliasMapper(from: AliasRuleSource): StringRuleTarget

    @AutoMapper(
        reversible = false,
        propertyMappings = [
            PropertyMapping(from = "NEW", to = "PENDING"),
            PropertyMapping(from = "QUEUED", to = "PENDING"),
        ],
    )
    fun enumMapper(from: SourceRuleState): TargetRuleState

    @AutoMapper(
        propertyMappings = [
            PropertyMapping(from = "Loaded", to = "Ready"),
            PropertyMapping(from = "label", to = "name"),
        ],
        defaultValues = [
            DefaultValue(property = "name", value = "Guest"),
            DefaultValue(property = "note", value = "Note"),
        ],
    )
    fun sealedMapper(from: RuleSealedSource): RuleSealedTarget

    @AutoMapper(
        reversible = false,
        propertyMappings = [PropertyMapping(from = "sourceId", to = "key")],
    )
    fun nestedMapper(from: NestedRuleSource): NestedRuleTarget

    @AutoMapper(
        propertyMappings = [PropertyMapping(from = "label", to = "name")],
        defaultValues = [DefaultValue(property = "note", value = "Generic")],
    )
    fun <T> genericSealedMapper(from: GenericRuleSealedSource<T>): GenericRuleSealedTarget<T>
}
