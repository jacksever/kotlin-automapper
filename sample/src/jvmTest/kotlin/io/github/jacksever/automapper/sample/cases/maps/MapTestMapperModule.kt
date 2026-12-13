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
internal interface MapTestMapperModule {

    @AutoMapper(reversible = false)
    fun exactMapper(from: PrimitiveMapSource): ExactMapTarget

    @AutoMapper(reversible = false)
    fun keyMapper(from: PrimitiveMapSource): KeyMapTarget

    @AutoMapper(reversible = false)
    fun valueMapper(from: PrimitiveMapSource): ValueMapTarget

    @AutoMapper
    fun bothMapper(from: PrimitiveMapSource): ConvertedMapTarget

    @AutoMapper(reversible = false)
    fun mutableMapper(from: PrimitiveMapSource): MutableMapTarget

    @AutoMapper(reversible = false)
    fun mutableKeyMapper(from: PrimitiveMapSource): MutableKeyMapTarget

    @AutoMapper(reversible = false)
    fun mutableValueMapper(from: PrimitiveMapSource): MutableValueMapTarget

    @AutoMapper(reversible = false)
    fun mutableBothMapper(from: PrimitiveMapSource): ConvertedMutableMapTarget

    @AutoMapper(reversible = false)
    fun exactMutableMapper(from: MutablePrimitiveMapSource): MutableMapTarget

    @AutoMapper(reversible = false)
    fun readonlyMapper(from: MutablePrimitiveMapSource): ExactMapTarget

    @AutoMapper(reversible = false)
    fun convertedMutableMapper(from: MutablePrimitiveMapSource): ConvertedMutableMapTarget

    @AutoMapper(reversible = false)
    fun convertedMutableKeyMapper(from: MutablePrimitiveMapSource): MutableKeyMapTarget

    @AutoMapper(reversible = false)
    fun convertedMutableValueMapper(from: MutablePrimitiveMapSource): MutableValueMapTarget

    @AutoMapper(reversible = false)
    fun parsedKeyMapper(from: StringKeyMapSource): ParsedKeyMapTarget

    @AutoMapper(reversible = false)
    fun animalValueMapper(from: DogValueMapSource): AnimalValueMapTarget

    @AutoMapper(reversible = false)
    fun mutableAnimalValueMapper(from: MutableDogValueMapSource): MutableAnimalValueMapTarget

    @AutoMapper(reversible = false)
    fun animalKeyMapper(from: DogKeyMapSource): AnimalKeyMapTarget

    @AutoMapper(reversible = false)
    fun mutableAnimalKeyMapper(from: DogKeyMapSource): MutableAnimalKeyMapTarget
}
