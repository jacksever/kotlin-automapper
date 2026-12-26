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
import io.github.jacksever.automapper.annotation.PropertyMapping

@AutoMapperModule
internal interface SealedLeafTestMapperModule {

    @AutoMapper(reversible = false)
    fun mergedMapper(from: MergedLeafSource): MergedLeafTarget

    @AutoMapper(reversible = false)
    fun unusedMapper(from: UnusedLeafSource): UnusedLeafTarget

    @AutoMapper
    fun diamondMapper(from: DiamondLeafSource): DiamondLeafTarget

    @AutoMapper
    fun numberMapper(from: FilteredLeafSource<Int>): FilteredLeafTarget<Long>

    @AutoMapper
    fun textMapper(from: FilteredLeafSource<String>): FilteredLeafTarget<String>

    @AutoMapper(
        propertyMappings = [
            PropertyMapping(from = "Loading", to = "Pending"),
            PropertyMapping(from = "Loaded", to = "Ready"),
        ],
    )
    fun requestMapper(from: RequestState): ResponseState
}
