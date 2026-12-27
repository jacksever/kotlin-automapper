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

import com.google.devtools.ksp.getVisibility
import com.google.devtools.ksp.symbol.KSDeclaration
import com.google.devtools.ksp.symbol.Origin
import com.google.devtools.ksp.symbol.Visibility

/**
 * Checks access to one declaration from a generated top-level function.
 * Callers check enclosing declarations separately to identify the inaccessible owner.
 */
internal fun KSDeclaration.isAccessibleFrom(packageName: String): Boolean = when (getVisibility()) {
    Visibility.PUBLIC -> true
    Visibility.INTERNAL -> origin != Origin.KOTLIN_LIB
    Visibility.JAVA_PACKAGE -> this.packageName.asString() == packageName
    Visibility.PROTECTED -> (origin == Origin.JAVA || origin == Origin.JAVA_LIB) &&
            this.packageName.asString() == packageName

    else -> false
}

/**
 * Checks the additional visibility requirement for calls in a public inline body.
 */
internal fun KSDeclaration.isPublicApi(): Boolean =
    getVisibility() == Visibility.PUBLIC || findAnnotation<PublishedApi>() != null
