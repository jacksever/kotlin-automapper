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

package io.github.jacksever.automapper.sample.cases.maps

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule

@AutoMapperModule
internal interface NestedMapTestMapperModule {

    @AutoMapper(reversible = false)
    fun itemMapper(from: MapItemSource): MapItemTarget

    @AutoMapper(reversible = false)
    fun nestedListMapper(from: NestedListMapSource): NestedListMapTarget

    @AutoMapper(reversible = false)
    fun nestedMapMapper(from: NestedMapSource): NestedMapTarget

    @AutoMapper(reversible = false)
    fun listOfMapsMapper(from: ListOfMapsSource): ListOfMapsTarget

    @AutoMapper(reversible = false)
    fun nullableInnerMapper(from: NullableInnerMapSource): NullableInnerMapTarget

    @AutoMapper(reversible = false)
    fun objectValueMapper(from: ObjectValueMapSource): ObjectValueMapTarget

    @AutoMapper(reversible = false)
    fun objectKeyMapper(from: ObjectKeyMapSource): ObjectKeyMapTarget
}
