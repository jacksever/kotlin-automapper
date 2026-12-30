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

package io.github.jacksever.automapper.annotation

import kotlin.reflect.KClass

/**
 * Marks a mapper interface. Annotate each method with [AutoMapper] to generate
 * Kotlin extension functions. An `internal` interface generates `internal` extensions.
 * Otherwise, the extensions are public.
 *
 * For inherited methods, add [AutoMapper] to each override you want to use.
 * If only base methods have [AutoMapper], the processor warns once per module.
 * It cannot see those annotations in compiled dependencies.
 *
 * Nested mappings in the same package work automatically. For other packages,
 * list the modules you need in [mappers]. A matching registration takes priority
 * over a local mapping. Each module uses only its own registrations.
 *
 * Kotlin imports all overloads of an extension together. If another generated
 * overload can intercept a registered call, use an [AutoConverter] that passes
 * explicit arguments to the intended extension.
 *
 * @property converters classes or objects that provide [AutoConverter] functions for this module
 * @property mappers modules in the same compilation that provide nested mappings
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
annotation class AutoMapperModule(
    val converters: Array<KClass<*>> = [],
    val mappers: Array<KClass<*>> = [],
)
