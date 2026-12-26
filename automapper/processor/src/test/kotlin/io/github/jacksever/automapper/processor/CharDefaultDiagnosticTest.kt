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
import kotlin.io.path.exists
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Verifies accepted apostrophe values and diagnostics for malformed Char defaults.
 */
class CharDefaultDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test bare apostrophe is accepted as an inline Char default`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int)
            data class Target(val id: Int, val marker: Char)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "marker", value = "'", source = DefaultValueSource.INLINE),
                    ],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test quoted apostrophe is accepted as an optional Char default`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int)
            data class Target(val id: Int, val marker: Char)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "marker", value = "'''", source = DefaultValueSource.PARAMETER_WITH_DEFAULT),
                    ],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test empty inline Char default reports its property`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int)
            data class Target(val id: Int, val marker: Char)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "marker", value = "", source = DefaultValueSource.INLINE),
                    ],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Invalid Char default value for property 'marker'")
        assertContains(charSequence = result.errors.single(), other = "one UTF-16 code unit")
        assertContains(charSequence = result.errors.single(), other = "Property: Target.marker")
        assertContains(charSequence = result.errors.single(), other = "Mapper: MapperModule.map")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test quoted empty optional Char default reports its property`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int)
            data class Target(val id: Int, val marker: Char)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "marker", value = "''", source = DefaultValueSource.PARAMETER_WITH_DEFAULT),
                    ],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Invalid Char default value for property 'marker'")
        assertContains(charSequence = result.errors.single(), other = "one UTF-16 code unit")
        assertContains(charSequence = result.errors.single(), other = "Property: Target.marker")
        assertContains(charSequence = result.errors.single(), other = "Mapper: MapperModule.map")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test multiple inline characters are rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int)
            data class Target(val id: Int, val marker: Char)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "marker", value = "AB", source = DefaultValueSource.INLINE),
                    ],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Invalid Char default value for property 'marker'")
        assertContains(charSequence = result.errors.single(), other = "one UTF-16 code unit")
        assertContains(charSequence = result.errors.single(), other = "Property: Target.marker")
        assertContains(charSequence = result.errors.single(), other = "Mapper: MapperModule.map")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test multiple optional characters are rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int)
            data class Target(val id: Int, val marker: Char)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "marker", value = "AB", source = DefaultValueSource.PARAMETER_WITH_DEFAULT),
                    ],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Invalid Char default value for property 'marker'")
        assertContains(charSequence = result.errors.single(), other = "one UTF-16 code unit")
        assertContains(charSequence = result.errors.single(), other = "Property: Target.marker")
        assertContains(charSequence = result.errors.single(), other = "Mapper: MapperModule.map")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test unmatched trailing quote is rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int)
            data class Target(val id: Int, val marker: Char)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "marker", value = "A'", source = DefaultValueSource.INLINE),
                    ],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Invalid Char default value for property 'marker'")
        assertContains(charSequence = result.errors.single(), other = "one UTF-16 code unit")
        assertContains(charSequence = result.errors.single(), other = "Property: Target.marker")
        assertContains(charSequence = result.errors.single(), other = "Mapper: MapperModule.map")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test unmatched leading quote is rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int)
            data class Target(val id: Int, val marker: Char)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "marker", value = "'A", source = DefaultValueSource.PARAMETER_WITH_DEFAULT),
                    ],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Invalid Char default value for property 'marker'")
        assertContains(charSequence = result.errors.single(), other = "one UTF-16 code unit")
        assertContains(charSequence = result.errors.single(), other = "Property: Target.marker")
        assertContains(charSequence = result.errors.single(), other = "Mapper: MapperModule.map")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test repeated surrounding quotes are rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int)
            data class Target(val id: Int, val marker: Char)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "marker", value = "''A''", source = DefaultValueSource.INLINE),
                    ],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Invalid Char default value for property 'marker'")
        assertContains(charSequence = result.errors.single(), other = "one UTF-16 code unit")
        assertContains(charSequence = result.errors.single(), other = "Property: Target.marker")
        assertContains(charSequence = result.errors.single(), other = "Mapper: MapperModule.map")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test textual escape is not decoded as one character`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int)
            data class Target(val id: Int, val marker: Char)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "marker", value = "\\n", source = DefaultValueSource.PARAMETER_WITH_DEFAULT),
                    ],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Invalid Char default value for property 'marker'")
        assertContains(charSequence = result.errors.single(), other = "one UTF-16 code unit")
        assertContains(charSequence = result.errors.single(), other = "Property: Target.marker")
        assertContains(charSequence = result.errors.single(), other = "Mapper: MapperModule.map")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test supplementary Unicode code point is not one inline Char`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int)
            data class Target(val id: Int, val marker: Char)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "marker", value = "\ud83d\ude00", source = DefaultValueSource.INLINE),
                    ],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Invalid Char default value for property 'marker'")
        assertContains(charSequence = result.errors.single(), other = "one UTF-16 code unit")
        assertContains(charSequence = result.errors.single(), other = "Property: Target.marker")
        assertContains(charSequence = result.errors.single(), other = "Mapper: MapperModule.map")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
        assertContains(charSequence = result.errors.single(), other = "emoji that need two UTF-16 units")
    }

    @Test
    fun `test supplementary Unicode code point is not one optional Char`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int)
            data class Target(val id: Int, val marker: Char)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "marker", value = "\ud83d\ude00", source = DefaultValueSource.PARAMETER_WITH_DEFAULT),
                    ],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(expected = 1, actual = result.errors.size, message = result.errors.joinToString(separator = "\n"))
        assertContains(charSequence = result.errors.single(), other = "Invalid Char default value for property 'marker'")
        assertContains(charSequence = result.errors.single(), other = "one UTF-16 code unit")
        assertContains(charSequence = result.errors.single(), other = "Property: Target.marker")
        assertContains(charSequence = result.errors.single(), other = "Mapper: MapperModule.map")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }
}
