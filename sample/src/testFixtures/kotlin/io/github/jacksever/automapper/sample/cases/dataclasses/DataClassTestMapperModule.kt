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

package io.github.jacksever.automapper.sample.cases.dataclasses

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.PropertyMapping

@AutoMapperModule
internal interface DataClassTestMapperModule {

    @AutoMapper
    fun simpleMapper(from: SimpleSource): SimpleTarget

    @AutoMapper(
        propertyMappings = [
            PropertyMapping(from = "sourceId", to = "targetId"),
            PropertyMapping(from = "sourceName", to = "targetName"),
        ]
    )
    fun renameMapper(from: RenameSource): RenameTarget

    @AutoMapper(
        defaultValues = [
            DefaultValue(property = "content", value = "Empty"),
        ],
        propertyMappings = [
            PropertyMapping(from = "legacyId", to = "id"),
            PropertyMapping(from = "statusNum", to = "statusText"),
        ]
    )
    fun complexMapper(from: ComplexSource): ComplexTarget

    @AutoMapper(
        reversible = true,
        propertyMappings = [
            PropertyMapping(from = "originalId", to = "mappedId"),
        ]
    )
    fun reversibleMapper(from: ReversibleSource): ReversibleTarget

    @AutoMapper(reversible = false)
    fun missingConstructorValueMapper(from: MissingConstructorValueSource): ConstructorDefaultsTarget

    @AutoMapper(reversible = false)
    fun presentConstructorValueMapper(from: PresentConstructorValueSource): ConstructorDefaultsTarget

    @AutoMapper(reversible = false)
    fun nullableConstructorValueMapper(from: NullableConstructorValueSource): ConstructorDefaultsTarget

    @AutoMapper(reversible = false)
    fun bodyPropertyMapper(from: ExtraPropertySource): BodyPropertyTarget

    @AutoMapper(reversible = false)
    fun accountMapper(from: Account): AccountSummary
}
