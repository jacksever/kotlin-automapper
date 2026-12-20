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

import io.github.jacksever.automapper.annotation.AutoConverter

internal object GenericTestConverter {

    @AutoConverter
    @ExperimentalGenericMappingApi
    @OptIn(ExperimentalGenericMappingApi::class)
    fun <T> convert(value: GenericConverterValue<T>): GenericTarget<T> =
        GenericTarget(payload = value.payload)
}

internal object GenericSupertypeConverter {

    @AutoConverter
    fun <T> convert(values: Iterable<T>): String = values.first().toString()
}

internal object BoundedGenericConverter {

    @AutoConverter
    fun <T : Number> convert(value: T): String = "number:$value"
}

internal open class GenericConverterBase<T> {

    @AutoConverter
    fun convert(value: T): String = "inherited:$value"
}

internal object InheritedGenericConverter : GenericConverterBase<Int>()

internal object AnyGenericConverter {

    @AutoConverter
    fun <T> convert(value: T): String = "any:$value"
}

internal object ExactGenericTestConverter {

    @AutoConverter
    fun convert(value: Int): String = "exact:$value"
}

internal object RepeatedGenericConverter {

    @AutoConverter
    fun <T> convert(value: Pair<T, T>): String = "same:$value"
}

internal object MixedGenericConverter {

    @AutoConverter
    fun convert(value: Pair<Int, String>): String = "mixed:${value.first}:${value.second}"
}

internal object ReturnOnlyGenericConverter {

    @AutoConverter
    fun <T> convert(value: Int): List<T> = emptyList()
}

internal object ReifiedGenericConverter {

    @AutoConverter
    inline fun <reified T> convert(value: T): String = T::class.simpleName.orEmpty()
}
