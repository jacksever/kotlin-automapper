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

package io.github.jacksever.automapper.sample.cases.converters

import io.github.jacksever.automapper.annotation.AutoConverter

internal object UnitTestConverter {

    @AutoConverter
    fun toText(value: Unit): String = value.toString()

    @AutoConverter
    fun toCustomUnit(value: Int): CustomUnitTarget.Unit = CustomUnitTarget.Unit(value = value)

    @AutoConverter
    fun toUnitList(value: Int): List<Unit> = List(size = value) { _ -> }
}
