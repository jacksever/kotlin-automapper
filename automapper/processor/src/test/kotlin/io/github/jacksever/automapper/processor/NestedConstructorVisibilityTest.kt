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
import kotlinx.demo.PublicAddress
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * Verifies constructor access when building nested models from flat source properties.
 */
class NestedConstructorVisibilityTest {

    /**
     * Isolates KSP sources and generated files for each test.
     */
    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test private constructor in a dependency reports the nested property`() {
        // Given
        val source = mapperSource(model = "PrivateAddress")

        // When
        val result = processWithDependency(source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "primary constructor is private",
        )
        assertContains(charSequence = result.errors.single(), other = "Property: Target.address")
        assertContains(charSequence = result.errors.single(), other = "Hint: Make the primary constructor accessible")
    }

    @Test
    fun `test internal constructor in a dependency reports the nested property`() {
        // Given
        val source = mapperSource(model = "InternalAddress")

        // When
        val result = processWithDependency(source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "primary constructor is internal",
        )
        assertContains(charSequence = result.errors.single(), other = "Property: Target.address")
        assertContains(charSequence = result.errors.single(), other = "Hint: Make the primary constructor accessible")
    }

    @Test
    fun `test public constructor in a dependency supports nested construction`() {
        // Given
        val source = mapperSource(model = "PublicAddress")

        // When
        val result = processWithDependency(source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "address = PublicAddress(")
        assertContains(charSequence = generated, other = "city = city")
    }

    @Test
    fun `test internal constructor in the same module supports nested construction`() {
        // Given
        val source = mapperSource(model = "InternalAddress")
        val model = """
            package kotlinx.demo

            class InternalAddress internal constructor(val city: String)
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalSources = mapOf("InternalAddress.kt" to model),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "address = InternalAddress(")
        assertContains(charSequence = generated, other = "city = city")
    }

    @Test
    fun `test protected constructor reports the full path of a nested target`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class Address protected constructor(val city: String)
            data class Shipping(val address: Address)
            data class Source(val city: String)
            data class Target(val shipping: Shipping)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot construct 'example.Address': the primary constructor is protected",
        )
        assertContains(charSequence = result.errors.single(), other = "Property: Target.shipping.address")
    }

    @Test
    fun `test reverse construction reports the original mapper and reverse path`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class Address private constructor(val city: String)
            data class Source(val city: String, val address: Address)
            data class Target(val city: String)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot construct 'example.Address': the primary constructor is private",
        )
        assertContains(charSequence = result.errors.single(), other = "Mapping: Target -> Source")
        assertContains(charSequence = result.errors.single(), other = "Property: Source.address")
    }

    @Test
    fun `test public inline mapping rejects an internal nested constructor`() {
        // Given
        val source = inlineSource(constructor = "internal constructor")

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "public inline mapping cannot access the primary constructor")
        assertContains(charSequence = error, other = "Property: Target.address")
        assertContains(charSequence = error, other = "@PublishedApi")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test public inline mapping accepts a published internal nested constructor`() {
        // Given
        val source = inlineSource(constructor = "@PublishedApi internal constructor")

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "address = Address<T>(")
    }

    @Test
    fun `test existing values and defaults bypass inaccessible constructors`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class Address private constructor(val city: String) {
                companion object {
                    fun empty(): Address = Address(city = "")
                }
            }

            data class Source(val address: Address)
            data class Target(
                val address: Address,
                val optional: Address?,
                val fallback: Address = Address.empty(),
            )

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "address = address")
        assertContains(charSequence = generated, other = "optional = null")
        assertFalse(actual = "fallback =" in generated)
    }

    @Test
    fun `test a converter can supply a value with a private constructor`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            class Address private constructor(val city: String) {
                companion object {
                    @AutoConverter
                    fun parse(value: String): Address = Address(city = value)
                }
            }

            data class Source(val address: String)
            data class Target(val address: Address)

            @AutoMapperModule(converters = [Address.Companion::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "parse(address)")
    }

    /**
     * Varies constructor visibility in a generic model used by a public inline extension.
     */
    private fun inlineSource(constructor: String): String = """
        package example

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule

        class Address<T> $constructor(val city: T)
        data class Source<T>(val city: T)
        data class Target<T>(val address: Address<T>)

        @AutoMapperModule
        interface MapperModule {

            @AutoMapper(reversible = false)
            private inline fun <reified T> map(source: Source<T>): Target<T> =
                error(message = "This method only declares a mapping")
        }
        """

    /**
     * Loads the compiled models as a separate library in the isolated KSP compilation.
     */
    private fun processWithDependency(source: String): ProcessingResult {
        val library = PublicAddress::class.java.protectionDomain.codeSource.location.toURI()

        return processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalLibraries = listOf(Path.of(library).toFile()),
        )
    }

    /**
     * Requires the mapper to build the specified address from the source city.
     */
    private fun mapperSource(model: String): String = """
        package example

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule
        import kotlinx.demo.$model

        data class Source(val city: String)
        data class Target(val address: $model)

        @AutoMapperModule
        internal interface MapperModule {

            @AutoMapper(reversible = false)
            fun map(source: Source): Target
        }
        """
}
