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

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.sample.cases.generation.overloads.provider.LegacyItemMapperModule
import io.github.jacksever.automapper.sample.cases.generation.overloads.provider.ReverseItemMapperModule

/**
 * Registers two receivers that share the same extension name for map keys and values.
 */
@AutoMapperModule(mappers = [ReverseItemMapperModule::class, LegacyItemMapperModule::class])
internal interface SubstitutionTestMapperModule {

    @AutoMapper(reversible = false)
    fun substitutionsMapper(source: SubstitutionsDto): Substitutions
}
