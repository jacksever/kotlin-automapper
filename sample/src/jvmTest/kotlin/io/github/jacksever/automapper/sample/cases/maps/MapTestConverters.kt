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

import io.github.jacksever.automapper.annotation.AutoConverter

internal object MapEntryConverter {

    @AutoConverter
    fun encodeKey(value: MapKey): String = value.code

    @AutoConverter
    fun decodeKey(value: String): MapKey = MapKey(code = value)

    @AutoConverter
    fun encodeValue(value: MapPayload): Long = value.number.toLong()

    @AutoConverter
    fun decodeValue(value: Long): MapPayload = MapPayload(number = value.toInt())
}

internal object MapNormalizer {

    @AutoConverter
    fun normalize(value: String): String = value.uppercase()
}

internal object WholeMapConverter {

    @AutoConverter
    fun convert(value: Map<Int, Int>): Map<Long, Long> = mapOf(99L to value.size.toLong())

    @AutoConverter
    fun convertElement(value: Int): Long = value.toLong() + 100L
}

internal object NullableMapValueConverter {

    @AutoConverter
    fun encode(value: Int?): String = value?.toString() ?: "missing"
}

internal object NullableMapResultConverter {

    @AutoConverter
    fun encode(value: MapPayload): String? = value.number.takeIf { number -> number > 0 }?.toString()
}

internal object NullableMapKeyConverter {

    @AutoConverter
    fun encode(value: Int): String? = value.takeIf { number -> number > 0 }?.toString()
}

internal object NullableWholeMapConverter {

    @AutoConverter
    fun convert(value: Map<Int, Int>?): Map<Long, Long> =
        value?.entries?.associate { (key, entryValue) -> key.toLong() to entryValue.toLong() }
            ?: mapOf(7L to 8L)
}

internal object ThrowingMapConverter {

    @AutoConverter
    fun encode(value: MapPayload): String {
        require(value = value.number >= 0) { "Negative map value" }
        return value.number.toString()
    }
}

internal object ContextMapConverter {

    @AutoConverter
    context(settings: MapSettings)
    fun encodeKey(value: MapKey): String = "${settings.prefix}${value.code}"

    @AutoConverter
    context(settings: MapSettings)
    fun <T> encodeValue(value: MapBox<T>): String = "${settings.prefix}${value.payload}"
}

internal object MapBoxConverter {

    @AutoConverter
    fun <T> encode(value: MapBox<T>): String = value.payload.toString()
}

internal object ExperimentalMapConverter {

    @ExperimentalMapApi
    @AutoConverter
    fun encode(value: MapPayload): String = value.number.toString()
}
