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

package io.github.jacksever.automapper.sample.cases.generation

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.sample.cases.generation.first.GeneratedFileTestMapperModule as FirstModule
import io.github.jacksever.automapper.sample.cases.generation.second.GeneratedFileTestMapperModule as SecondModule

@AutoMapperModule(mappers = [FirstModule::class, SecondModule::class])
internal interface NestedImportTestMapperModule {

    @AutoMapper
    fun envelopeMapper(source: EnvelopeDto): Envelope

    @AutoMapper(reversible = false)
    fun batchMapper(source: BatchDto): Batch
}
