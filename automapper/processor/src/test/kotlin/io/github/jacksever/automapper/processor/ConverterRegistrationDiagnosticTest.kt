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
import io.github.jacksever.automapper.annotation.AutoConverter
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.jar.JarEntry
import java.util.jar.JarOutputStream
import kotlin.io.path.outputStream
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

/**
 * Verifies discovery and diagnostics for registered converter owners.
 */
class ConverterRegistrationDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test missing marker is reported even when another registered owner has a converter`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val amount: Int)
            data class Target(val amount: Long)

            object MissingMarker {

                fun scale(amount: Int): Long = amount * 100L
            }

            object MarkedConverter {

                @AutoConverter
                fun convertAmount(amount: Int): Long = amount * 1000L
            }

            @AutoMapperModule(converters = [MissingMarker::class, MarkedConverter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = 1, actual = result.warnings.size)
        assertContains(charSequence = result.warnings.single(), other = "'example.MissingMarker'")

        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "amount = MarkedConverter.convertAmount(amount)")
    }

    @Test
    fun `test compiled converter is registered without a wrapper`() {
        // Given
        val dependency = createConverterJar(converterType = BinaryAmountConverter::class.java)
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.processor.BinaryAmountConverter

            data class Source(val amount: Int)
            data class Target(val amount: Long)

            @AutoMapperModule(converters = [BinaryAmountConverter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalLibraries = listOf(dependency.toFile()),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)

        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "amount = BinaryAmountConverter.toCents(amount)")
    }

    @Test
    fun `test compiled owner without a marker warns and a source wrapper can delegate to it`() {
        // Given
        val dependency = createConverterJar(converterType = UnmarkedAmountConverter::class.java)
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.processor.UnmarkedAmountConverter

            data class Source(val amount: Int)
            data class DirectTarget(val amount: Long)
            data class WrappedTarget(val amount: Long)

            object Wrapper {

                @AutoConverter
                fun convertAmount(amount: Int): Long = UnmarkedAmountConverter.toCents(amount = amount)
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, converters = [UnmarkedAmountConverter::class])
                fun direct(source: Source): DirectTarget

                @AutoMapper(reversible = false, converters = [Wrapper::class])
                fun wrapped(source: Source): WrappedTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalLibraries = listOf(dependency.toFile()),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = 1, actual = result.warnings.size)

        val warning = result.warnings.single()

        assertContains(charSequence = warning, other = UnmarkedAmountConverter::class.java.name)
        assertContains(charSequence = warning, other = "SOURCE retention")
        assertContains(charSequence = warning, other = "wrapper")

        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "amount = amount.toLong()")
        assertContains(charSequence = generated, other = "amount = Wrapper.convertAmount(amount)")
    }

    @Test
    fun `test compiled converter keeps the annotated overload`() {
        // Given
        val dependency =
            createConverterJar(converterType = BinaryOverloadedAmountConverter::class.java)
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.processor.BinaryOverloadedAmountConverter

            data class Source(val amount: Int)
            data class Target(val amount: Long)

            @AutoMapperModule(converters = [BinaryOverloadedAmountConverter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalLibraries = listOf(dependency.toFile()),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)

        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "amount = BinaryOverloadedAmountConverter.toCents(amount as Number)")
    }

    /**
     * Packages the already compiled fixture so KSP only reads its binary declaration
     */
    private fun createConverterJar(converterType: Class<*>): Path {
        val entryName = converterType.name.replace('.', '/') + ".class"
        val dependency = workingDirectory.resolve("shared-converter.jar")

        JarOutputStream(dependency.outputStream()).use { jar ->
            jar.putNextEntry(JarEntry(entryName))

            checkNotNull(converterType.getResourceAsStream("/$entryName")).use { input ->
                input.copyTo(jar)
            }

            jar.closeEntry()
        }

        return dependency
    }
}

/**
 * Represents a converter owner shipped by a separate JVM compilation.
 */
object BinaryAmountConverter {

    @AutoConverter
    fun toCents(amount: Int): Long = amount * 100L
}

/**
 * Represents a binary converter owner without a retained marker.
 */
object UnmarkedAmountConverter {

    fun toCents(amount: Int): Long = amount * 100L
}

/**
 * Exposes an annotated binary converter beside a narrower unannotated overload.
 */
object BinaryOverloadedAmountConverter {

    @AutoConverter
    fun toCents(amount: Number): Long = amount.toLong() * 100L

    fun toCents(amount: Int): Long = amount * 7L
}
