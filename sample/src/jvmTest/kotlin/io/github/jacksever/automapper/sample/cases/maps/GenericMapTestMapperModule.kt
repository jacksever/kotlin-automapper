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
internal interface GenericMapTestMapperModule {

    @AutoMapper(reversible = false)
    fun <K, V> openMapper(from: OpenMapSource<K, V>): OpenMapTarget<K, V>

    @AutoMapper(reversible = false, converters = [MapBoxConverter::class])
    fun <T> genericValueMapper(from: GenericValueMapSource<T>): GenericValueMapTarget

    @AutoMapper(reversible = false)
    fun aliasMapper(from: AliasedMapSource): AliasedMapTarget

    @AutoMapper(reversible = false)
    fun starKeyMapper(from: StarKeyMapSource): StarKeyMapTarget

    @AutoMapper(reversible = false)
    fun starValueMapper(from: StarValueMapSource): StarValueMapTarget

    @AutoMapper(reversible = false)
    fun projectedMapper(from: ProjectionMapSource): ProjectedMapTarget

    @AutoMapper(reversible = false)
    fun mutableProjectedMapper(from: ProjectionMapSource): MutableProjectedMapTarget

    @AutoMapper(reversible = false)
    fun starTargetMapper(from: ProjectionMapSource): StarTargetMapTarget

    @AutoMapper(reversible = false)
    fun mutableStarTargetMapper(from: ProjectionMapSource): MutableStarTargetMapTarget

    @AutoMapper(reversible = false)
    fun inheritedMapper(from: InheritedMapSource): InheritedMapTarget
}
