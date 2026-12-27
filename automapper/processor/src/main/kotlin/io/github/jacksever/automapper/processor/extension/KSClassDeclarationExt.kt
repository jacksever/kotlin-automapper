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

import com.google.devtools.ksp.getDeclaredFunctions
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.Modifier
import com.google.devtools.ksp.symbol.Origin

/**
 * Names the model category used to select a builder.
 */
internal fun KSClassDeclaration.kind(): String = when {
    classKind == ClassKind.ENUM_CLASS -> "enum"
    Modifier.SEALED in modifiers -> "sealed hierarchy"
    Modifier.DATA in modifiers -> "data class"

    else -> classKind.name.lowercase()
}

/**
 * Checks whether the first package segment is exactly `kotlin`.
 * Packages such as `kotlinx` and `kotlindemo` follow ordinary model mapping rules.
 */
internal fun KSClassDeclaration.isInKotlinPackage(): Boolean {
    val name = packageName.asString()

    return name == "kotlin" || name.startsWith(prefix = "kotlin.")
}

/**
 * Includes Java static declarations omitted by KSP's inherited member lookup.
 */
internal fun KSClassDeclaration.converterFunctions(): Sequence<KSFunctionDeclaration> {
    val members = getAllFunctions()

    if (origin != Origin.JAVA && origin != Origin.JAVA_LIB) return members

    val staticMethods = getDeclaredFunctions()
        .filter { function -> Modifier.JAVA_STATIC in function.modifiers }

    return (members + staticMethods).distinct()
}
