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

package io.github.jacksever.convention

import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinBaseExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmCompilerOptions

/**
 * Applies the library's toolchain and JVM compatibility settings once both plugins are present.
 * Projects using only the platform convention keep their own compiler settings.
 *
 * @param defaultTarget JVM target used unless the module overrides it
 * @param compilerOptions Kotlin compiler options for the JVM target
 */
internal fun Project.configureJvmCompatibility(
    defaultTarget: JvmTarget,
    compilerOptions: KotlinJvmCompilerOptions,
) {
    pluginManager.withPlugin("kotlin.automapper") {
        val automapper = extensions.getByType<AutomapperExtension>()
        val target = automapper.jvmTarget.convention(defaultTarget)

        extensions.getByType<KotlinBaseExtension>().jvmToolchain {
            languageVersion.set(
                automapper.buildJdk.map { version -> JavaLanguageVersion.of(version) }
            )
        }

        // Restrict JDK API usage as well as the emitted bytecode
        with(compilerOptions) {
            jvmTarget.set(target)
            freeCompilerArgs.add(target.map { version -> "-Xjdk-release=${version.target}" })
        }

        // javac expects a major release number, including 8 for Kotlin's 1.8 target
        tasks.withType<JavaCompile>().configureEach {
            options.release.set(
                target.map { version ->
                    JavaVersion.toVersion(version.target).majorVersion.toInt()
                }
            )
        }
    }
}
