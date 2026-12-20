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

package io.github.jacksever.automapper.sample.cases.contextparameters

/**
 * Formatting dependency explicitly supplied by mapper callers
 */
data class FormatSettings(val prefix: String)

/**
 * Used for context-aware forward and reverse conversion
 */
data class ContextSource(val value: Int)

/**
 * Used for context-aware forward and reverse conversion
 */
data class ContextTarget(val value: String)

/**
 * Used for context-aware nullable collection element conversion
 */
data class ContextCollectionSource(val values: List<Int?>?)

/**
 * Used for context-aware nullable collection element conversion
 */
data class ContextCollectionTarget(val values: Set<String?>?)

/**
 * Used for recursive construction with a contextual converter
 */
data class ContextNestedSource(val value: Int)

/**
 * Used for recursive construction with a contextual converter
 */
data class ContextNestedTarget(val nested: ContextTarget)

/**
 * Used for context-aware sealed branch conversion
 */
sealed interface ContextSealedSource {
    /**
     * A branch without converted properties
     */
    data object Empty : ContextSealedSource

    /**
     * A branch converted using the declared context
     */
    data class Value(val value: Int) : ContextSealedSource
}

/**
 * Used for context-aware sealed branch conversion
 */
sealed interface ContextSealedTarget {
    /**
     * A branch without converted properties
     */
    data object Empty : ContextSealedTarget

    /**
     * A branch converted using the declared context
     */
    data class Value(val value: String) : ContextSealedTarget
}

/**
 * Used for preserving context on enum mappings
 */
enum class ContextEnumSource { FIRST, SECOND }

/**
 * Used for preserving context on enum mappings
 */
enum class ContextEnumTarget { FIRST, SECOND }

/**
 * Used for avoiding context names shadowing source properties
 */
data class ContextShadowSource(val settings: Int)

/**
 * Used for avoiding context names shadowing source properties
 */
data class ContextShadowTarget(val settings: Int)

/**
 * Used for context names matching collection lambda variables
 */
data class ContextValueSource(val value: List<Int>)

/**
 * Used for context names matching collection lambda variables
 */
data class ContextValueTarget(val value: List<String>)

/**
 * Used for anonymous context declarations
 */
data class AnonymousContextSource(val value: Int)

/**
 * Used for anonymous context declarations
 */
data class AnonymousContextTarget(val value: String)

/**
 * Used for context requirements coexisting with runtime fallbacks
 */
data class ContextDefaultSource(val value: Int, val name: String?)

/**
 * Used for context requirements coexisting with runtime fallbacks
 */
data class ContextDefaultTarget(val value: String, val name: String)

/**
 * A generic dependency whose argument must survive generated signatures
 */
data class GenericSettings<T>(val marker: String)

/**
 * Used for variables referenced only by mapper context
 */
data class ContextOnlyGenericSource(val value: Int)

/**
 * Used for variables referenced only by mapper context
 */
data class ContextOnlyGenericTarget(val value: String)

/**
 * Used for generic converter context matching
 */
data class GenericContextSource<T>(val value: T)

/**
 * Used for generic converter context matching
 */
data class GenericContextTarget(val value: String)

/**
 * First dependency used to distinguish context overloads
 */
data class LeftSettings(val prefix: String)

/**
 * Second dependency used to distinguish context overloads
 */
data class RightSettings(val prefix: String)

/**
 * Used for context-aware converter selection and overloads
 */
data class OverloadedContextSource(val value: Int)

/**
 * Used for context-aware converter selection and overloads
 */
data class OverloadedContextTarget(val value: String)

/**
 * Additional dependency used alongside formatting settings
 */
data class ScaleSettings(val multiplier: Int)

/**
 * Used for multiple context dependencies
 */
data class MultipleContextSource(val value: Int)

/**
 * Used for multiple context dependencies
 */
data class MultipleContextTarget(val value: String)

/**
 * Used for nullable context dependencies
 */
data class NullableContextSource(val value: Int)

/**
 * Used for nullable context dependencies
 */
data class NullableContextTarget(val value: String)

/**
 * Common service required by contextual converters
 */
interface FormatContext {
    fun format(value: Int): String
}

/**
 * Concrete context value assignable to the converter's service interface
 */
data class DecimalFormatter(val prefix: String) : FormatContext {
    override fun format(value: Int): String = "$prefix$value"
}

/**
 * Used for subtype matching of a declared context dependency
 */
data class SubtypeContextSource(val value: Int)

/**
 * Used for subtype matching of a declared context dependency
 */
data class SubtypeContextTarget(val value: String)

/**
 * Extension receiver which can also provide the converter's implicit context
 */
data class ReceiverContextSource(val value: Int, val prefix: String) : FormatContext {
    override fun format(value: Int): String = "$prefix$value"
}

/**
 * Used for context resolution through the generated extension receiver
 */
data class ReceiverContextTarget(val value: String)

/**
 * Used for retaining generic arguments from a converter's registered owner
 */
data class InheritedContextSource(val value: Int)

/**
 * Used for retaining generic arguments from a converter's registered owner
 */
data class InheritedContextTarget(val value: String)

/**
 * Alias used for normalized context dependency matching
 */
typealias SettingsAlias = FormatSettings

/**
 * Used for context type aliases
 */
data class AliasedContextSource(val value: Int)

/**
 * Used for context type aliases
 */
data class AliasedContextTarget(val value: String)

/**
 * Used for variables declared on a module and referenced only by context
 */
data class ModuleContextSource(val value: Int)

/**
 * Used for variables declared on a module and referenced only by context
 */
data class ModuleContextTarget(val value: String)

/**
 * Used for converter variables inferred exclusively from context
 */
data class InferredContextSource(val value: Int)

/**
 * Used for converter variables inferred exclusively from context
 */
data class InferredContextTarget(val value: String)

/**
 * Used for bounded converter variables inferred from context alternatives
 */
data class BoundedContextSource(val value: Int)

/**
 * Used for bounded converter variables inferred from context alternatives
 */
data class BoundedContextTarget(val value: String)

/**
 * Used for generic context overloads requiring distinct JVM names
 */
data class ErasedContextSource(val value: Int)

/**
 * Used for generic context overloads requiring distinct JVM names
 */
data class ErasedContextTarget(val value: String)

/**
 * Opt-in marker used by a context dependency
 */
@RequiresOptIn
annotation class ExperimentalContextApi

/**
 * Experimental dependency whose opt-in must be propagated to generated functions
 */
@ExperimentalContextApi
data class ExperimentalSettings(val marker: String)

/**
 * Used for propagating mapper opt-in annotations with context declarations
 */
data class ExperimentalContextSource(val value: Int)

/**
 * Used for propagating mapper opt-in annotations with context declarations
 */
data class ExperimentalContextTarget(val value: String)

/**
 * Used for converting an existing nested source object with context
 */
data class ContextContainerSource(val nested: ContextSource)

/**
 * Used for converting an existing nested source object with context
 */
data class ContextContainerTarget(val nested: ContextTarget)

/**
 * Used for opt-ins on generic context arguments
 */
data class ExperimentalArgumentSource(val value: Int)

/**
 * Used for opt-ins on generic context arguments
 */
data class ExperimentalArgumentTarget(val value: String)

/**
 * Used for selecting an available converter over one with a missing context
 */
data class AvailableConverterSource(val value: Int)

/**
 * Used for selecting an available converter over one with a missing context
 */
data class AvailableConverterTarget(val value: String)

/**
 * Used for method-level priority with reordered converter context requirements
 */
data class ContextPrioritySource(val value: Int)

/**
 * Used for method-level priority with reordered converter context requirements
 */
data class ContextPriorityTarget(val value: String)
