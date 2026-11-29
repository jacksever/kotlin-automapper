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
internal interface GenericTypeTestMapperModule {

    @AutoMapper
    fun textMapper(from: GenericSource<String>): GenericTarget<String>

    @AutoMapper
    fun numberMapper(from: GenericSource<Int>): GenericTarget<Long>

    @AutoMapper
    fun <T> genericMapper(from: GenericSource<T>): GenericTarget<T>

    @AutoMapper
    fun collectionMapper(from: GenericCollectionSource<Int>): GenericCollectionTarget<Long>

    @AutoMapper(reversible = false)
    fun inheritedMapper(from: GenericInheritedSource): GenericInheritedTarget

    @AutoMapper
    fun <T> boundedMapper(from: BoundedGenericSource<T>): BoundedGenericTarget<T> where T : Number, T : Comparable<T>

    @AutoMapper
    fun aliasMapper(from: StringAliasSource): StringAliasTarget
}

@AutoMapperModule
internal interface GenericModuleTestMapperModule<T : CharSequence> {

    @AutoMapper
    fun map(from: ModuleGenericSource<T>): ModuleGenericTarget<T>
}

@AutoMapperModule
internal interface IndependentGenericModule<T : Number> {

    @AutoMapper
    fun <R> map(from: IndependentGenericSource<R>): IndependentGenericTarget<R>
}
