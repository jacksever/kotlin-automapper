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

package io.github.jacksever.automapper.processor

import com.google.devtools.ksp.impl.KotlinSymbolProcessing
import com.google.devtools.ksp.processing.KSPJvmConfig
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.KSNode
import io.github.jacksever.automapper.annotation.AutoMapper
import java.io.File
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText

/**
 * Result of processing one isolated Kotlin source file
 */
internal data class ProcessingResult(
    val errors: List<String>,
    val warnings: List<String>,
    val exitCode: KotlinSymbolProcessing.ExitCode,
)

internal fun processSource(
    source: String,
    workingDirectory: Path,
    additionalLibraries: List<File> = emptyList(),
): ProcessingResult {
    val inputDirectory = workingDirectory.resolve("sources").createDirectories()
    inputDirectory.resolve("Input.kt").writeText(source.trimIndent())
    val outputDirectory = workingDirectory.resolve("output").toFile()

    val kotlinVersion = KotlinVersion.CURRENT.toString()
    val config = KSPJvmConfig.Builder().apply {
        jvmTarget = "21"
        apiVersion = kotlinVersion
        outputBaseDir = outputDirectory
        moduleName = "processor-diagnostic-test"
        projectBaseDir = workingDirectory.toFile()
        sourceRoots = listOf(inputDirectory.toFile())
        languageVersion = kotlinVersion
        jdkHome = File(System.getProperty("java.home"))
        javaOutputDir = outputDirectory.resolve("java")
        classOutputDir = outputDirectory.resolve("classes")
        kotlinOutputDir = outputDirectory.resolve("kotlin")
        cachesDir = workingDirectory.resolve("caches").toFile()
        resourceOutputDir = outputDirectory.resolve("resources")
        libraries = listOf(AutoMapper::class.java, Unit::class.java).map { type ->
            File(type.protectionDomain.codeSource.location.toURI())
        } + additionalLibraries
    }.build()

    val logger = DiagnosticLogger()
    val exitCode = KotlinSymbolProcessing(
        logger = logger,
        kspConfig = config,
        symbolProcessorProviders = listOf(AutoMapperProcessorProvider()),
    ).execute()

    return ProcessingResult(
        exitCode = exitCode,
        errors = logger.errors.toList(),
        warnings = logger.warnings.toList(),
    )
}

private class DiagnosticLogger : KSPLogger {
    val errors = mutableListOf<String>()
    val warnings = mutableListOf<String>()

    override fun error(message: String, symbol: KSNode?) {
        errors += message
    }

    override fun exception(e: Throwable) {
        throw AssertionError("Unexpected exception during symbol processing", e)
    }

    override fun logging(message: String, symbol: KSNode?) = Unit
    override fun info(message: String, symbol: KSNode?) = Unit
    override fun warn(message: String, symbol: KSNode?) {
        warnings += message
    }
}
