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

package io.github.jacksever.automapper.processor.extension

import com.squareup.kotlinpoet.ClassName

/**
 * Returns a concatenated string of simple names for a class, suitable for generating function or file names
 *
 * For a nested class like `Outer.Inner`, this will return "OuterInner"
 */
internal fun ClassName.toJoinedSimpleName(): String =
    simpleNames.takeLast(n = 2).joinToString(separator = "")

/**
 * Names generated extensions and conventional calls to handwritten nested mappers.
 */
internal fun ClassName.mappingFunctionName(): String = "as${toJoinedSimpleName()}"
