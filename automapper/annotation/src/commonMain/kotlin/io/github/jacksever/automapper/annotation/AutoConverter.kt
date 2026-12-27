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

/**
 * Marks a function as a type converter.
 *
 * Register an accessible object, companion object, or Java owner with a static method.
 * The generated call cannot supply a class instance, an extension receiver or a coroutine.
 * Public inline mappings require a public converter API, including its enclosing owners.
 * Internal declarations used by such mappings must be marked with [PublishedApi].
 *
 * The function must have exactly one ordinary parameter and a return type other than `Unit` or `Unit?`.
 * It may also declare context parameters, resolved from the generated mapping's explicit contexts
 * and extension receiver. Generic context requirements participate in converter type inference.
 * These converters are collected by the AutoMapper processor and used to
 * automatically convert between types when generating mappers. The marker is retained in
 * compiled libraries so a consumer can register the converter owner in another compilation.
 *
 * Example:
 * ```
 * object InstantConverter {
 *
 *     @AutoConverter
 *     fun fromInstant(value: Instant): Long = Instant.toEpochMilliseconds(value)
 *
 *     @AutoConverter
 *     fun toInstant(value: Long): Instant = Instant.fromEpochMilliseconds(value)
 * }
 * ```
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
annotation class AutoConverter
