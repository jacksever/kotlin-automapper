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

package io.github.jacksever.automapper.processor.model

import com.google.devtools.ksp.symbol.KSType

/**
 * Describes the explicit types needed to preserve a selected converter overload.
 *
 * Empty arguments and a null input type keep ordinary converter calls unchanged.
 * An input type widens the expression before Kotlin performs overload resolution;
 * function arguments retain the generic instantiation selected by the processor.
 *
 * @property inputType static argument type required by an overloaded call
 * @property typeArguments explicit function arguments in declaration order
 */
internal data class ConverterCall(
    val inputType: KSType? = null,
    val typeArguments: List<KSType> = emptyList(),
)
