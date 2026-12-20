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

/**
 * Used for nullable container map mapping
 */
data class NullableContainerMapSource(val items: Map<Int, Int>?)

/**
 * Used for nullable converted map mapping
 */
data class NullableConvertedMapTarget(val items: Map<Long, Long>?)

/**
 * Used for nullable mutable map mapping
 */
data class NullableMutableMapTarget(val items: MutableMap<Long, Long>?)

/**
 * Used for required converted map mapping
 */
data class RequiredConvertedMapTarget(val items: Map<Long, Long>)

/**
 * Used for runtime map mapping
 */
data class RuntimeMapTarget(val items: Map<Long, Long>)

/**
 * Used for inline map mapping
 */
data class InlineMapTarget(val items: Map<Long, Long>)

/**
 * Used for optional map mapping
 */
data class OptionalMapTarget(val items: Map<Long, Long>)

/**
 * Used for runtime mutable map mapping
 */
data class RuntimeMutableMapTarget(val items: MutableMap<Long, Long>)

/**
 * Used for nullable key map mapping
 */
data class NullableKeyMapSource(val items: Map<Int?, Int>)

/**
 * Used for nullable key map mapping
 */
data class NullableKeyMapTarget(val items: Map<Long?, Int>)

/**
 * Used for required key map mapping
 */
data class RequiredKeyMapTarget(val items: Map<Long, Int>)

/**
 * Used for nullable value map mapping
 */
data class NullableValueMapSource(val items: Map<Int, Int?>)

/**
 * Used for nullable value map mapping
 */
data class NullableValueMapTarget(val items: Map<Int, Long?>)

/**
 * Used for required value map mapping
 */
data class RequiredValueMapTarget(val items: Map<Int, Long>)

/**
 * Used for nullable entry map mapping
 */
data class NullableEntryMapSource(val items: Map<Int?, Int?>?)

/**
 * Used for nullable entry map mapping
 */
data class NullableEntryMapTarget(val items: Map<Long?, Long?>?)
