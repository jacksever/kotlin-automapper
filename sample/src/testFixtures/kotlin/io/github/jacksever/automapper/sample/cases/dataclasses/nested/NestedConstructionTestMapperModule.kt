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

package io.github.jacksever.automapper.sample.cases.dataclasses.nested

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.DefaultValueSource

@AutoMapperModule
internal interface NestedConstructionTestMapperModule {

    @AutoMapper(reversible = false)
    fun branches(from: FlatSource): Branches

    @AutoMapper(reversible = false)
    fun boxedSelection(from: Selection): Box<Selection>

    @AutoMapper(reversible = false)
    fun constructorDefault(from: FlatSource): DefaultNode

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "next", source = DefaultValueSource.PARAMETER)],
    )
    fun runtimeDefault(from: FlatSource): Node

    @AutoMapper(reversible = false)
    fun existingNode(from: NodeSource): Node

    @AutoMapper(reversible = false, converters = [NodeConverter::class])
    fun convertedNode(from: LinkSource): Node
}
