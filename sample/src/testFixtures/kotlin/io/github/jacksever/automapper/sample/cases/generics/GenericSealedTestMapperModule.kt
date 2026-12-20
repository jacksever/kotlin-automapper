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

package io.github.jacksever.automapper.sample.cases.generics

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule

@AutoMapperModule
internal interface GenericSealedTestMapperModule {

    @AutoMapper
    fun <T> sealedMapper(from: GenericSealedSource<T>): GenericSealedTarget<T>

    @AutoMapper
    fun reorderedMapper(from: ReorderedGenericSource<Int, String>): ReorderedGenericTarget<Int, String>

    @AutoMapper
    fun sealedNumberMapper(from: GenericSealedSource<Int>): GenericSealedTarget<Long>

    @AutoMapper
    fun indirectMapper(from: IndirectGenericSource<List<String>>): IndirectGenericTarget<List<String>>

    @AutoMapper
    fun specializedMapper(from: SpecializedGenericSource<Int>): SpecializedGenericTarget<Long>
}
