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
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

/**
 * Checks how model package names affect nested calls and constructor generation.
 */
class ModelPackageMappingTest {

    /**
     * Isolates KSP sources and generated files for each test.
     */
    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test nested mapper call for models in a regular package`() {
        // Given
        val packageName = "example.model"

        // When
        val result = processNestedMapping(packageName = packageName)

        // Then
        val generated = result.generatedMapper()

        assertContains(charSequence = generated, other = "address = address.asAddress()")
    }

    @Test
    fun `test nested mapper call for models in a package starting with kotlindemo`() {
        // Given
        val packageName = "kotlindemo.model"

        // When
        val result = processNestedMapping(packageName = packageName)

        // Then
        val generated = result.generatedMapper()

        assertContains(charSequence = generated, other = "address = address.asAddress()")
    }

    @Test
    fun `test nested mapper call for models in a kotlinx subpackage`() {
        // Given
        val packageName = "kotlinx.demo"

        // When
        val result = processNestedMapping(packageName = packageName)

        // Then
        val generated = result.generatedMapper()

        assertContains(charSequence = generated, other = "address = address.asAddress()")
    }

    @Test
    fun `test nullable address from a different model package uses a safe call`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import kotlindemo.api.AddressDto
            import shop.domain.Address

            data class Source(val address: AddressDto?)
            data class Target(val address: Address?)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun mapAddress(source: AddressDto): Address

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalSources = mapOf(
                "AddressDto.kt" to """
                    package kotlindemo.api

                    data class AddressDto(val city: String)
                    """,
                "Address.kt" to """
                    package shop.domain

                    data class Address(val city: String)
                    """,
            ),
        )

        // Then
        val generated = result.generatedMapper()

        assertContains(charSequence = generated, other = "address = address?.asAddress()")
    }

    @Test
    fun `test registered converter takes priority over a nested call for kotlinx models`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoConverter
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import kotlinx.demo.Address
            import kotlinx.demo.AddressDto

            data class Source(val address: AddressDto)
            data class Target(val address: Address)

            object AddressConverter {

                @AutoConverter
                fun normalize(value: AddressDto): Address = Address(city = value.city.trim())
            }

            @AutoMapperModule(converters = [AddressConverter::class])
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalSources = addressModels(packageName = "kotlinx.demo"),
        )

        // Then
        val generated = result.generatedMapper()

        assertContains(charSequence = generated, other = "address = AddressConverter.normalize(address)")
    }

    @Test
    fun `test a Kotlin standard library source prevents a nested extension call`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import kotlinshop.domain.Address

            data class Source(val address: IntRange)
            data class Target(val address: Address)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalSources = addressModels(packageName = "kotlinshop.domain"),
        )

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "No conversion available from 'IntRange' to 'Address'",
        )
    }

    @Test
    fun `test a Kotlin standard library target prevents a nested extension call`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import kotlinshop.domain.Address

            data class Source(val address: Address)
            data class Target(val address: Pair<Int, Int>)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalSources = addressModels(packageName = "kotlinshop.domain"),
        )

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "No conversion available from 'Address' to 'Pair<Int, Int>'",
        )
    }

    @Test
    fun `test nested construction in a package starting with kotlinshop`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import kotlinshop.domain.Address

            data class Source(val city: String)
            data class Target(val address: Address)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalSources = addressModels(packageName = "kotlinshop.domain"),
        )

        // Then
        val generated = result.generatedMapper()

        assertContains(charSequence = generated, other = "address = Address(")
        assertContains(charSequence = generated, other = "city = city")
    }

    @Test
    fun `test missing property in kotlin does not trigger nested construction`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val first: Int, val second: Int)
            data class Target(val range: Pair<Int, Int>)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot map property 'range'",
        )
    }

    @Test
    fun `test missing property in a kotlin subpackage does not trigger nested construction`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val start: Int, val endInclusive: Int)
            data class Target(val range: IntRange)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot map property 'range'",
        )
    }

    /**
     * Keeps both generated extensions in the same package so the nested call needs no import.
     */
    private fun processNestedMapping(packageName: String): ProcessingResult {
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import $packageName.Address
            import $packageName.AddressDto

            data class Source(val address: AddressDto)
            data class Target(val address: Address)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun mapAddress(source: AddressDto): Address

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """

        return processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalSources = addressModels(packageName = packageName),
        )
    }

    /**
     * Provides the same model declarations under different package names.
     */
    private fun addressModels(packageName: String): Map<String, String> = mapOf(
        "Address.kt" to """
            package $packageName

            data class AddressDto(val city: String)
            data class Address(val city: String)
            """
    )

    /**
     * Reads the outer mapping only after successful symbol processing.
     */
    private fun ProcessingResult.generatedMapper(): String {
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.OK,
            actual = exitCode,
            message = errors.joinToString(separator = "\n"),
        )

        return workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()
    }
}
