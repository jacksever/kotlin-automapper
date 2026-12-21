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

package io.github.jacksever.automapper.sample.cases.annotations

import io.github.jacksever.automapper.annotation.AutoConverter as Converter
import io.github.jacksever.automapper.annotation.AutoMapper as Mapper
import io.github.jacksever.automapper.annotation.AutoMapperModule as MapperModule

private typealias ConverterAlias = Converter
private typealias MapperAlias = Mapper
private typealias MapperModuleAlias = MapperModule

@MapperModule(converters = [AnnotationTestConverters::class])
internal interface ImportedAnnotationTestMapperModule {

    @Mapper(reversible = false)
    fun map(source: ImportedAnnotationSource): ImportedAnnotationTarget
}

@MapperModuleAlias(converters = [TypeAliasTestConverters::class])
internal interface TypeAliasAnnotationTestMapperModule {

    @MapperAlias(reversible = false)
    fun map(source: TypeAliasAnnotationSource): TypeAliasAnnotationTarget
}

internal object AnnotationTestConverters {

    @Converter
    fun scale(amount: Int): Long = amount * 100L
}

internal object TypeAliasTestConverters {

    @ConverterAlias
    fun length(label: String): Int = label.length

    @ForeignAnnotations.AutoConverter
    fun scale(amount: Int): Long = amount * 100L
}

private object ForeignAnnotations {

    annotation class AutoConverter
}
