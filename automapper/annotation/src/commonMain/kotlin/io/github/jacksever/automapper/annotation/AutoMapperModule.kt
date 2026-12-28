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
 * Groups mapping declarations and their shared dependencies.
 *
 * Generated extensions inherit the visibility of the module. Declare each mapping
 * directly on the interface with [AutoMapper]. To use an inherited method,
 * override it and annotate the override with [AutoMapper]. The processor warns
 * once if it finds mapping annotations only on base methods. These annotations
 * have source retention and are unavailable in compiled dependencies.
 *
 * Mappers in the same package are available automatically. List modules from
 * other packages in [mappers] to use their generated extensions for nested
 * properties, collection elements and map entries.
 *
 * Only direct registrations in the same compilation are considered. Each module
 * keeps its own converters and nested mapper registrations. An explicit match
 * takes precedence over automatic lookup in the caller's package.
 *
 * @property converters owners of [AutoConverter] functions shared by this module
 * @property mappers other [AutoMapperModule] declarations used for nested calls
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
annotation class AutoMapperModule(
    val converters: Array<KClass<*>> = [],
    val mappers: Array<KClass<*>> = [],
)
