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

package io.github.jacksever.automapper.sample.cases.optin

/**
 * Opt-in marker used for testing generated annotation propagation
 */
@RequiresOptIn
annotation class ExperimentalMappingApi

/**
 * Opt-in marker used for testing generated annotation propagation
 */
@RequiresOptIn
annotation class ExperimentalFirstMappingApi

/**
 * Opt-in marker used for testing generated annotation propagation
 */
@RequiresOptIn
annotation class ExperimentalSecondMappingApi

/**
 * Opt-in marker used for testing generated annotation propagation
 */
@RequiresOptIn
annotation class ExperimentalFunctionMappingApi

/**
 * Opt-in marker used for testing generated annotation propagation
 */
@RequiresOptIn
annotation class ExperimentalOwnerMappingApi

/**
 * Used for testing opt-in annotation propagation
 */
@ExperimentalMappingApi
data class ExperimentalMappingValue(val text: String)

/**
 * Used for testing opt-in annotation propagation
 */
@ExperimentalFirstMappingApi
data class ExperimentalFirstMappingValue(val text: String)

/**
 * Used for testing opt-in annotation propagation
 */
@ExperimentalSecondMappingApi
data class ExperimentalSecondMappingValue(val text: String)

/**
 * Used for testing opt-in annotation propagation
 */
@Suppress("unused")
@OptIn(ExperimentalMappingApi::class)
data class AnnotationOrderSource(val content: ExperimentalMappingValue)

/**
 * Used for testing opt-in annotation propagation
 */
@Suppress("unused")
@OptIn(ExperimentalMappingApi::class)
data class AnnotationOrderTarget(val content: ExperimentalMappingValue)

/**
 * Used for testing opt-in annotation propagation
 */
@OptIn(ExperimentalMappingApi::class)
@Suppress("unused")
data class OptInFirstSource(val content: ExperimentalMappingValue)

/**
 * Used for testing opt-in annotation propagation
 */
@OptIn(ExperimentalMappingApi::class)
@Suppress("unused")
data class OptInFirstTarget(val content: ExperimentalMappingValue)

/**
 * Used for testing opt-in annotation propagation
 */
data class PropertyOptInSource(val id: Int) {

    @Suppress("unused")
    @OptIn(ExperimentalMappingApi::class)
    val content: ExperimentalMappingValue
        get() = ExperimentalMappingValue(text = "property:$id")
}

/**
 * Used for testing opt-in annotation propagation
 */
data class PropertyOptInTarget(val content: String)

/**
 * Used for testing opt-in annotation propagation
 */
sealed interface AnnotationOrderSealedSource {

    /**
     * Used for testing the [AnnotationOrderSealedSource] hierarchy
     */
    @Suppress("unused")
    @OptIn(ExperimentalMappingApi::class)
    data class Value(val content: ExperimentalMappingValue) : AnnotationOrderSealedSource
}

/**
 * Used for testing opt-in annotation propagation
 */
sealed interface AnnotationOrderSealedTarget {

    /**
     * Used for testing the [AnnotationOrderSealedTarget] hierarchy
     */
    @Suppress("unused")
    @OptIn(ExperimentalMappingApi::class)
    data class Value(val content: ExperimentalMappingValue) : AnnotationOrderSealedTarget
}

/**
 * Used for testing opt-in annotation propagation
 */
@Suppress("unused")
@OptIn(ExperimentalFirstMappingApi::class, ExperimentalSecondMappingApi::class)
data class MultipleOptInSource(
    val first: ExperimentalFirstMappingValue,
    val second: ExperimentalSecondMappingValue,
)

/**
 * Used for testing opt-in annotation propagation
 */
@Suppress("unused")
@OptIn(ExperimentalFirstMappingApi::class, ExperimentalSecondMappingApi::class)
data class MultipleOptInTarget(
    val first: ExperimentalFirstMappingValue,
    val second: ExperimentalSecondMappingValue,
)

/**
 * Used for testing opt-in annotation propagation
 */
sealed interface ConverterOptInSource {
    /**
     * Used for testing the [ConverterOptInSource] hierarchy
     */
    data class Value(val id: Int, val flag: Boolean) : ConverterOptInSource
}

/**
 * Used for testing opt-in annotation propagation
 */
sealed interface ConverterOptInTarget {
    /**
     * Used for testing the [ConverterOptInTarget] hierarchy
     */
    data class Value(val id: String, val flag: String) : ConverterOptInTarget
}

/**
 * Provides an identifier without requiring callers to opt in.
 */
data class ConstructorOptInSource(val id: Int)

/**
 * Requires opt-in only when the generated mapper constructs the target.
 */
data class ConstructorOptInTarget @ExperimentalMappingApi constructor(val id: Int)
