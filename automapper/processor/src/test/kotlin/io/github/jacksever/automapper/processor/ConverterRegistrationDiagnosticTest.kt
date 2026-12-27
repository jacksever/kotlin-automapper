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
import kotlin.test.assertFalse

/**
 * Verifies discovery and diagnostics for registered converter owners.
 */
class ConverterRegistrationDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test ambiguous element converters report the generated call and mapper location`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val items: Map<String, List<Int>>)
            data class Target(val items: Map<String, List<Long>>)

            object Fallback {

                @AutoConverter
                fun convert(value: Any): Long = 1L
            }

            object Rates {

                @AutoConverter
                fun first(value: Number): Long = value.toLong()

                @AutoConverter
                fun second(value: Comparable<Int>): Long = value.compareTo(0).toLong()
            }

            @AutoMapperModule(converters = [Fallback::class, Rates::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val mapperLine = source.lines().indexOfFirst { line -> "fun map(" in line } + 1

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = mapperLine, actual = result.warningLocations.single()?.lineNumber)

        val warning = result.warnings.single()
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = warning, other = "Property: Target.items[value][]")
        assertContains(charSequence = warning, other = "Selected: example.Rates.first(Number)")
        assertContains(charSequence = warning, other = "Other candidates: example.Rates.second(Comparable<Int>)")
        assertFalse(actual = "Fallback" in warning)
        assertContains(charSequence = generated, other = "Rates.first(")
    }

    @Test
    fun `test exact input resolves competing converters without a warning`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class Target(val id: Long)

            object Rates {

                @AutoConverter
                fun numeric(value: Number): Long = 1L

                @AutoConverter
                fun comparable(value: Comparable<Int>): Long = 2L

                @AutoConverter
                fun exact(value: Int): Long = 3L
            }

            @AutoMapperModule(converters = [Rates::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)

        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "id = Rates.exact(id)")
        assertFalse(actual = "import example.Rates as " in generated)
    }

    @Test
    fun `test module duplicates report the selected module converter`() {
        // Given
        val source = converterSource(
            module = "@AutoMapperModule(converters = [First::class, Second::class])",
            mapper = "@AutoMapper(reversible = false)",
        )
        val mapperLine = source.lines().indexOfFirst { line -> "fun map(" in line } + 1

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = mapperLine, actual = result.warningLocations.single()?.lineNumber)
        assertContains(charSequence = result.warnings.single(), other = "Selected: First.convert (@AutoMapperModule)")
        assertContains(charSequence = result.warnings.single(), other = "Ignored: Second.convert (@AutoMapperModule)")
        assertFalse(actual = "Method registrations take priority" in result.warnings.single())
        assertContains(charSequence = result.warnings.single(), other = "The first registration wins within @AutoMapperModule.")
        assertContains(
            charSequence = result.warnings.single(),
            other = "Keep only one converter for this signature in @AutoMapperModule.",
        )

        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "id = First.convert(id)")
    }

    @Test
    fun `test local duplicates report the selected local converter`() {
        // Given
        val source = converterSource(
            module = "@AutoMapperModule",
            mapper = "@AutoMapper(reversible = false, converters = [First::class, Second::class])",
        )
        val mapperLine = source.lines().indexOfFirst { line -> "fun map(" in line } + 1

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = mapperLine, actual = result.warningLocations.single()?.lineNumber)
        assertContains(charSequence = result.warnings.single(), other = "Selected: First.convert (@AutoMapper)")
        assertContains(charSequence = result.warnings.single(), other = "Ignored: Second.convert (@AutoMapper)")
        assertFalse(actual = "Method registrations take priority" in result.warnings.single())
        assertContains(charSequence = result.warnings.single(), other = "The first registration wins within @AutoMapper.")
        assertContains(
            charSequence = result.warnings.single(),
            other = "Keep only one converter for this signature in @AutoMapper.",
        )

        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "id = First.convert(id)")
    }

    @Test
    fun `test local override identifies both converter scopes`() {
        // Given
        val source = converterSource(
            module = "@AutoMapperModule(converters = [Second::class])",
            mapper = "@AutoMapper(reversible = false, converters = [First::class])",
        )
        val mapperLine = source.lines().indexOfFirst { line -> "fun map(" in line } + 1

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = mapperLine, actual = result.warningLocations.single()?.lineNumber)
        assertContains(charSequence = result.warnings.single(), other = "Selected: First.convert (@AutoMapper)")
        assertContains(charSequence = result.warnings.single(), other = "Ignored: Second.convert (@AutoMapperModule)")
        assertContains(
            charSequence = result.warnings.single(),
            other = "Hint: Method registrations take priority.",
        )

        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "id = First.convert(id)")
    }

    @Test
    fun `test repeated module registration keeps the same converter without claiming a local override`() {
        // Given
        val source = converterSource(
            module = "@AutoMapperModule(converters = [First::class, First::class])",
            mapper = "@AutoMapper(reversible = false)",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val warning = result.warnings.single()
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = warning, other = "Selected: First.convert (@AutoMapperModule)")
        assertContains(charSequence = warning, other = "Repeated converter registration for Int -> Long.")
        assertContains(charSequence = warning, other = "Repeated: First.convert (@AutoMapperModule)")
        assertFalse(actual = "Ignored:" in warning)
        assertFalse(actual = "Method registrations take priority" in warning)
        assertContains(charSequence = generated, other = "id = First.convert(id)")
    }

    @Test
    fun `test local duplicates and a module override explain both selection rules`() {
        // Given
        val source = converterSource(
            module = "@AutoMapperModule(converters = [Third::class])",
            mapper = "@AutoMapper(reversible = false, converters = [Second::class, First::class])",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val warning = result.warnings.single()
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "id = Second.convert(id)")
        assertContains(charSequence = warning, other = "Selected: Second.convert (@AutoMapper)")
        assertContains(
            charSequence = warning,
            other = "Ignored: First.convert (@AutoMapper), Third.convert (@AutoMapperModule)",
        )
        assertContains(charSequence = warning, other = "The first registration wins within @AutoMapper.")
        assertContains(charSequence = warning, other = "Method registrations take priority.")
        assertContains(charSequence = warning, other = "Keep only one converter for this signature in @AutoMapper.")
    }

    @Test
    fun `test the same converter registered in both scopes is reported once`() {
        // Given
        val source = converterSource(
            module = "@AutoMapperModule(converters = [First::class])",
            mapper = "@AutoMapper(reversible = false, converters = [First::class])",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val warning = result.warnings.single()
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = warning, other = "Selected: First.convert (@AutoMapper)")
        assertContains(charSequence = warning, other = "Repeated converter registration for Int -> Long.")
        assertContains(charSequence = warning, other = "Repeated: First.convert (@AutoMapperModule)")
        assertFalse(actual = "Ignored:" in warning)
        assertContains(charSequence = generated, other = "id = First.convert(id)")
    }

    @Test
    fun `test module duplicates remain visible when a method overrides them`() {
        // Given
        val source = converterSource(
            module = "@AutoMapperModule(converters = [First::class, Second::class, Second::class])",
            mapper = "@AutoMapper(reversible = false, converters = [Third::class])",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val warning = result.warnings.single()
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = warning, other = "Selected: Third.convert (@AutoMapper)")
        assertContains(
            charSequence = warning,
            other = "Ignored: First.convert (@AutoMapperModule), Second.convert (@AutoMapperModule)\nRepeated:",
        )
        assertContains(charSequence = warning, other = "Repeated: Second.convert (@AutoMapperModule)")
        assertContains(charSequence = warning, other = "Method registrations take priority.")
        assertContains(charSequence = warning, other = "Keep only one converter for this signature in @AutoMapperModule.")
        assertFalse(actual = "first registration wins" in warning)
        assertContains(charSequence = generated, other = "id = Third.convert(id)")
    }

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
        assertContains(charSequence = result.warnings.single(), other = "Annotate a callable function")
        assertFalse(actual = "SOURCE retention" in result.warnings.single())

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
        val source = compiledOverloadSource(owner = "BinaryOverloadedAmountConverter")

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

    @Test
    fun `test compiled override with inherited default preserves the annotated converter`() {
        // Given
        val dependency = createConverterJar(
            converterType = BinaryInheritedDefaultConverter::class.java,
            baseType = BinaryBaseRates::class.java,
        )
        val source = compiledOverloadSource(owner = "BinaryInheritedDefaultConverter")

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

        assertContains(charSequence = generated, other = "amount = BinaryInheritedDefaultConverter.scale(amount as Number)")
    }

    @Test
    fun `test compiled Java static converter is callable without an instance`() {
        // Given
        val dependency = createConverterJar(converterType = BinaryStaticConverter::class.java)
        val source = compiledOverloadSource(owner = "BinaryStaticConverter")

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalLibraries = listOf(dependency.toFile()),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertEquals(expected = emptyList(), actual = result.warnings)
        assertContains(charSequence = generated, other = "BinaryStaticConverter.toCents(amount)")
    }

    @Test
    fun `test internal method from another module is inaccessible`() {
        // Given
        val dependency = createConverterJar(converterType = BinaryInternalConverter::class.java)
        val source = compiledOverloadSource(owner = "BinaryInternalConverter")

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalLibraries = listOf(dependency.toFile()),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "internal")
    }

    /**
     * Maps an integer through a converter loaded from the test JAR.
     */
    private fun compiledOverloadSource(owner: String): String = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.processor.$owner

            data class Source(val amount: Int)
            data class Target(val amount: Long)

            @AutoMapperModule(converters = [$owner::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

    /**
     * Varies only the registration scope while keeping the converter signatures identical.
     */
    private fun converterSource(module: String, mapper: String): String = """
        package example

        import io.github.jacksever.automapper.annotation.AutoConverter
        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule

        data class Source(val id: Int)
        data class Target(val id: Long)

        object First {

            @AutoConverter
            fun convert(id: Int): Long = id.toLong()
        }

        object Second {

            @AutoConverter
            fun convert(id: Int): Long = -id.toLong()
        }

        object Third {

            @AutoConverter
            fun convert(id: Int): Long = id.toLong() * 2
        }

        $module
        internal interface MapperModule {

            $mapper
            fun map(source: Source): Target
        }
        """.trimIndent()

    /**
     * Packages the converter and its optional base class as binary declarations for KSP.
     */
    private fun createConverterJar(converterType: Class<*>, baseType: Class<*>? = null): Path {
        val dependency = workingDirectory.resolve("shared-converter.jar")

        JarOutputStream(dependency.outputStream()).use { jar ->
            listOfNotNull(converterType, baseType).forEach { type ->
                val entryName = type.name.replace('.', '/') + ".class"
                jar.putNextEntry(JarEntry(entryName))

                checkNotNull(type.getResourceAsStream("/$entryName")).use { input ->
                    input.copyTo(jar)
                }

                jar.closeEntry()
            }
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

/**
 * Declares the default argument in a compiled dependency.
 */
open class BinaryBaseRates {

    open fun scale(amount: Int, multiplier: Int = 7): Long = amount.toLong() * multiplier
}

/**
 * Inherits the default while exposing a wider annotated converter.
 */
object BinaryInheritedDefaultConverter : BinaryBaseRates() {

    override fun scale(amount: Int, multiplier: Int): Long = amount.toLong() * multiplier

    @AutoConverter
    fun scale(amount: Number): Long = amount.toLong() * 100L
}

/**
 * Exposes a public owner with a method restricted to its own module.
 */
object BinaryInternalConverter {

    @AutoConverter
    internal fun toCents(amount: Int): Long = amount * 100L
}
