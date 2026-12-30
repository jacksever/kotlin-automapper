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

package io.github.jacksever.automapper.sample.cases.generation.overloads

import io.github.jacksever.automapper.annotation.AutoConverter
import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.sample.cases.generation.overloads.provider.Item
import io.github.jacksever.automapper.sample.cases.generation.overloads.provider.ItemDto
import io.github.jacksever.automapper.sample.cases.generation.overloads.provider.PreferredItemMapperModule
import io.github.jacksever.automapper.sample.cases.generation.overloads.provider.asItem

/**
 * Uses an explicit converter to select the tagged overload for nested items.
 */
@AutoMapperModule(mappers = [PreferredItemMapperModule::class])
internal interface NestedOverloadTestMapperModule {

    @AutoMapper(reversible = false, converters = [ItemAdapter::class])
    fun orderMapper(source: OrderDto): Order
}

/**
 * Disambiguates the two `ItemDto.asItem` overloads in the provider package.
 */
internal object ItemAdapter {

    /**
     * Passes the tag explicitly so Kotlin selects the overload that accepts a tag.
     */
    @AutoConverter
    fun convert(source: ItemDto): Item = source.asItem(tag = "chosen")
}
