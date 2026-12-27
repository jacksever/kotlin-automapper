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

import io.github.jacksever.automapper.processor.model.MappingPath
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

/**
 * Verifies diagnostics for invalid mapper declarations and unsupported property mappings.
 */
class MapperDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test same model names are qualified in the mapping direction`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            object Api {
                data class User(val id: Int)
            }

            object Domain {
                data class User(val id: Boolean)
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Api.User): Domain.User
            }
            """.trimIndent()
        val expected = """
            No conversion available from 'Int' to 'Boolean'.
            Mapper: MapperModule.map
            Mapping: example.Api.User -> example.Domain.User
            Property: User.id
            Hint: Register an @AutoConverter that accepts Int and returns Boolean.
            """.trimIndent()

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = expected, actual = result.errors.single())
    }

    @Test
    fun `test mapper without a return type explains how to declare a target`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source)
            }
            """.trimIndent()
        val expectedMessage = "Mapper 'map' returns Unit"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = expectedMessage,
        )
        assertContains(charSequence = result.errors.single(), other = "fun map(source: Source): Target")
    }

    @Test
    fun `test mapper without source parameter reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Target(val value: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(): Target
            }
            """.trimIndent()
        val expectedMessage = "Function 'map' annotated with @AutoMapper must have exactly one parameter"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = expectedMessage,
        )
    }

    @Test
    fun `test missing required target property reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Int, val required: String)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Cannot map property 'required'. No matching property in Source"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = expectedMessage,
        )
        assertContains(charSequence = result.errors.single(), other = "supply a DefaultValue")
    }

    @Test
    fun `test nullable root mapping reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source<T>(val payload: T)
            data class Target<T>(val payload: T)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source<String>?): Target<String>
            }
            """.trimIndent()
        val expectedMessage = "Mapper 'map' must use non-nullable source and target types"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = expectedMessage,
        )
    }

    @Test
    fun `test mapper with multiple source parameters reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(first: Source, second: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Function 'map' annotated with @AutoMapper must have exactly one parameter"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = expectedMessage,
        )
    }

    @Test
    fun `test nullable target root reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target?
            }
            """.trimIndent()
        val expectedMessage = "Mapper 'map' must use non-nullable source and target types"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = expectedMessage,
        )
    }

    @Test
    fun `test mismatched root kinds report a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            enum class Source { VALUE }
            data class Target(val value: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Unsupported mapping from enum to data class"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = expectedMessage,
        )
    }

    @Test
    fun `test data class to enum reports the unsupported direction`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            enum class Target { VALUE }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Unsupported mapping from data class to enum"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = expectedMessage,
        )
        assertContains(charSequence = result.errors.single(), other = "Mapping: Source -> Target")
        assertContains(charSequence = result.errors.single(), other = "Hint: Map two data classes")
    }

    @Test
    fun `test unmatched enum entry warns with a nested property mapping example`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            enum class Source { OLD }
            enum class Target { NEW }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val mapperLine = source.lines().indexOfFirst { line -> "fun map(" in line } + 1

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = mapperLine, actual = result.warningLocations.single()?.lineNumber)
        assertContains(charSequence = result.warnings.single(), other = "Mapping this constant will throw IllegalArgumentException")
        assertContains(charSequence = result.warnings.single(), other = "@AutoMapper(propertyMappings = [PropertyMapping(")
    }

    @Test
    fun `test missing sealed target leaf reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            sealed interface Source {
                data object Present : Source
                data object Missing : Source
            }
            sealed interface Target {
                data object Present : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Target hierarchy is missing implementations for: Missing"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = expectedMessage,
        )
        assertContains(charSequence = result.errors.single(), other = "Mapping: Source -> Target")
        assertContains(charSequence = result.errors.single(), other = "@AutoMapper(propertyMappings = [PropertyMapping(")
    }

    @Test
    fun `test missing sealed leaf in reverse identifies the generated direction`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            sealed interface Source {
                data object Present : Source
            }
            sealed interface Target {
                data object Present : Target
                data object Missing : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = true)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "Target hierarchy is missing implementations for: Missing"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = expectedMessage,
        )
        assertContains(charSequence = result.errors.single(), other = "Mapping: Target -> Source")
        assertContains(charSequence = result.errors.single(), other = "@AutoMapper(propertyMappings = [PropertyMapping(")
    }

    @Test
    fun `test runtime fallback for unknown target property reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val value: Int)
            data class Target(val value: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [DefaultValue(property = "missing", source = DefaultValueSource.PARAMETER)],
                )
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "DefaultValue specified for non-existent property 'missing' in Target"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = expectedMessage,
        )
    }

    @Test
    fun `test unsupported property conversion reports a diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val value: Int)
            data class Target(val value: Boolean)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }
            """.trimIndent()
        val expectedMessage = "No conversion available from 'Int' to 'Boolean'"

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = expectedMessage,
        )
    }

    @Test
    fun `test missing nested property reports its full path once`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class Address(val city: String)
            data class Target(val address: Address)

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
            expectedMessage = "Cannot map property 'city'",
        )
        assertContains(charSequence = result.errors.single(), other = "Target.address.city")
        assertContains(charSequence = result.errors.single(), other = "Mapping: Source -> Target")
    }

    @Test
    fun `test unsupported nested collection element reports its full path`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val items: List<List<Int>>)
            data class Target(val items: List<List<Boolean>>)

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
            expectedMessage = "No conversion available from 'Int' to 'Boolean'",
        )
        assertContains(charSequence = result.errors.single(), other = "Target.items[][]")
        assertContains(charSequence = result.errors.single(), other = "Mapping: Source -> Target")
    }

    @Test
    fun `test unsupported map value reports its full path`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val items: Map<String, List<Int>>)
            data class Target(val items: Map<String, List<Boolean>>)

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
            expectedMessage = "No conversion available from 'Int' to 'Boolean'",
        )
        assertContains(charSequence = result.errors.single(), other = "Target.items[value][]")
        assertContains(charSequence = result.errors.single(), other = "Mapping: Source -> Target")
    }

    @Test
    fun `test unsupported map key reports its full path`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val items: Map<Int, String>)
            data class Target(val items: Map<Boolean, String>)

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
            expectedMessage = "No conversion available from 'Int' to 'Boolean'",
        )
        assertContains(charSequence = result.errors.single(), other = "Target.items[key]")
        assertContains(charSequence = result.errors.single(), other = "Mapping: Source -> Target")
    }

    @Test
    fun `test reverse mapping failure identifies the generated direction`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int, val code: String)
            data class Target(val id: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = true)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot map property 'code'",
        )
        assertContains(charSequence = result.errors.single(), other = "Source.code")
        assertContains(charSequence = result.errors.single(), other = "Mapping: Target -> Source")
    }

    @Test
    fun `test runtime defaults on sealed roots stop file generation`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            sealed interface Source {
                data object Idle : Source
                data class Loaded(val id: Int) : Source
            }

            sealed interface Target {
                data object Idle : Target
                data class Loaded(val id: Int, val name: String) : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [DefaultValue(property = "name", source = DefaultValueSource.PARAMETER)],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Runtime default values are only supported for data classes",
        )
    }

    @Test
    fun `test property path preserves unexpected processor failures`() {
        // Given
        val failure = IllegalStateException("Unexpected processor failure")

        // When
        val thrown = assertFailsWith<IllegalStateException> {
            MappingPath().at(segment = ".address") {
                throw failure
            }
        }

        // Then
        assertSame(expected = failure, actual = thrown)
    }
}
