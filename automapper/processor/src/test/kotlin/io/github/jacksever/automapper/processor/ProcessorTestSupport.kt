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
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.FileLocation
import com.google.devtools.ksp.symbol.KSNode
import io.github.jacksever.automapper.annotation.AutoMapper
import java.io.File
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.writeText
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * Result of processing isolated Kotlin sources.
 *
 * @property errors processing errors in reporting order
 * @property messages informational events used to verify work performed across rounds
 * @property warnings processing warnings in reporting order
 * @property errorLocations source location for each error, when available
 * @property warningLocations source location for each warning, when available
 * @property exitCode final KSP status
 */
internal data class ProcessingResult(
    val errors: List<String>,
    val messages: List<String>,
    val warnings: List<String>,
    val errorLocations: List<FileLocation?>,
    val warningLocations: List<FileLocation?>,
    val exitCode: KotlinSymbolProcessing.ExitCode,
)

/**
 * Processes isolated sources with the mapper processor and any additional test processors.
 *
 * @param source main Kotlin source written to Input.kt
 * @param workingDirectory isolated source, cache, and output directory
 * @param additionalLibraries compiled dependencies added to the processing classpath
 * @param additionalSources other Kotlin files keyed by their paths below the source directory
 * @param processorProviders processors invoked in the isolated processing run
 */
internal fun processSource(
    source: String,
    workingDirectory: Path,
    additionalLibraries: List<File> = emptyList(),
    additionalSources: Map<String, String> = emptyMap(),
    processorProviders: List<SymbolProcessorProvider> = listOf(AutoMapperProcessorProvider()),
): ProcessingResult {
    val inputDirectory = workingDirectory.resolve("sources").createDirectories()
    inputDirectory.resolve("Input.kt").writeText(source.trimIndent())

    additionalSources.forEach { (name, content) ->
        val file = inputDirectory.resolve(name)

        file.parent.createDirectories()
        file.writeText(content.trimIndent())
    }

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
        symbolProcessorProviders = processorProviders,
    ).execute()

    return ProcessingResult(
        exitCode = exitCode,
        errors = logger.errors.toList(),
        messages = logger.messages.toList(),
        warnings = logger.warnings.toList(),
        errorLocations = logger.errorLocations.toList(),
        warningLocations = logger.warningLocations.toList(),
    )
}

/**
 * Collects diagnostics across rounds. Repeated events remain visible to the tests.
 */
private class DiagnosticLogger : KSPLogger {

    /**
     * Records converter collection and file assembly so tests can detect repeated work.
     */
    val messages = mutableListOf<String>()

    /**
     * Processing errors in the same order as [errorLocations].
     */
    val errors = mutableListOf<String>()

    /**
     * Processing warnings in the same order as [warningLocations].
     */
    val warnings = mutableListOf<String>()

    /**
     * Keeps the error index aligned even when KSP supplies no source location.
     */
    val errorLocations = mutableListOf<FileLocation?>()

    /**
     * Keeps the warning index aligned even when KSP supplies no source location.
     */
    val warningLocations = mutableListOf<FileLocation?>()

    override fun error(message: String, symbol: KSNode?) {
        errors += message
        errorLocations += symbol?.location as? FileLocation
    }

    override fun exception(e: Throwable) {
        throw AssertionError("Unexpected exception during symbol processing", e)
    }

    override fun logging(message: String, symbol: KSNode?) = Unit

    override fun info(message: String, symbol: KSNode?) {
        messages += message
    }

    override fun warn(message: String, symbol: KSNode?) {
        warnings += message
        warningLocations += symbol?.location as? FileLocation
    }
}

/**
 * Checks the diagnostic count, mapper location and output of a failed mapping.
 *
 * @param source isolated source containing a single mapper method
 * @param workingDirectory directory supplied to the processor
 * @param expectedMessage identifying part of the diagnostic
 */
internal fun ProcessingResult.assertMappingError(
    source: String,
    workingDirectory: Path,
    expectedMessage: String,
) {
    val mapperLine = source.trimIndent().lines().indexOfFirst { line -> "fun map(" in line } + 1

    assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = exitCode)
    assertEquals(
        expected = 1,
        actual = errors.size,
        message = errors.joinToString(separator = "\n")
    )
    assertContains(charSequence = errors.single(), other = expectedMessage)
    assertContains(charSequence = errors.single(), other = "Mapper: MapperModule.map")
    assertEquals(expected = mapperLine, actual = errorLocations.single()?.lineNumber)
    assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
}
