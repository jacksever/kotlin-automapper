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

/**
 * Verifies diagnostics for unknown names and duplicate explicit mapping rules.
 */
class MappingRuleDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test equally close source names do not produce a guess`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            data class Source(val name: String, val game: String)
            data class Target(val displayName: String = "Guest")

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "same", to = "displayName")],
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
        assertContains(charSequence = result.errors.single(), other = "Unknown source name 'same' in PropertyMapping")
        assertContains(charSequence = result.errors.single(), other = "Mapping: Source -> Target")
        assertFalse(actual = "Did you mean" in result.errors.single())
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test misspelled source property is rejected despite constructor default`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            data class Source(val name: String, val alias: String)
            data class Target(val displayName: String = "Guest")

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "nmae", to = "displayName")],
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
        assertContains(charSequence = result.errors.single(), other = "Unknown source name 'nmae' in PropertyMapping")
        assertContains(charSequence = result.errors.single(), other = "Mapping: Source -> Target")
        assertContains(charSequence = result.errors.single(), other = "Hint: Did you mean 'name'?")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test misspelled target property is rejected despite constructor default`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            data class Source(val name: String, val alias: String)
            data class Target(val displayName: String = "Guest")

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "name", to = "displayNmae")],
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
        assertContains(charSequence = result.errors.single(), other = "Unknown target name 'displayNmae' in PropertyMapping")
        assertContains(charSequence = result.errors.single(), other = "Mapping: Source -> Target")
        assertContains(charSequence = result.errors.single(), other = "Hint: Did you mean 'displayName'?")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test misspelled inline default property is rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue

            data class Source(val name: String, val alias: String)
            data class Target(val displayName: String = "Guest")

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [DefaultValue(property = "displayNmae", value = "Unknown")],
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
        assertContains(charSequence = result.errors.single(), other = "DefaultValue specified for non-existent property 'displayNmae' in Target")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test different sources cannot assign one target property twice`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            data class Source(val name: String, val alias: String)
            data class Target(val displayName: String = "Guest")

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [
                        PropertyMapping(from = "name", to = "displayName"),
                        PropertyMapping(from = "alias", to = "displayName"),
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
        assertContains(charSequence = result.errors.single(), other = "Duplicate PropertyMapping rules for target property 'displayName'")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test identical property rules are rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            data class Source(val name: String, val alias: String)
            data class Target(val displayName: String = "Guest")

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [
                        PropertyMapping(from = "name", to = "displayName"),
                        PropertyMapping(from = "name", to = "displayName"),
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
        assertContains(charSequence = result.errors.single(), other = "Duplicate PropertyMapping rules for target property 'displayName'")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test conflicting inline defaults are rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue

            data class Source(val name: String, val alias: String)
            data class Target(val displayName: String = "Guest")

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "displayName", value = "Guest"),
                        DefaultValue(property = "displayName", value = "Unknown"),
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
        assertContains(charSequence = result.errors.single(), other = "Duplicate DefaultValue rules for property 'displayName'")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test identical inline defaults are rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue

            data class Source(val name: String, val alias: String)
            data class Target(val displayName: String = "Guest")

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "displayName", value = "Guest"),
                        DefaultValue(property = "displayName", value = "Guest"),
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
        assertContains(charSequence = result.errors.single(), other = "Duplicate DefaultValue rules for property 'displayName'")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test inline and runtime defaults cannot target the same property`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val name: String, val alias: String)
            data class Target(val displayName: String = "Guest")

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [
                        DefaultValue(property = "displayName", value = "Guest"),
                        DefaultValue(property = "displayName", source = DefaultValueSource.PARAMETER),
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
        assertContains(charSequence = result.errors.single(), other = "Duplicate DefaultValue rules for property 'displayName'")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test optional runtime default rejects unknown target property`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val name: String, val alias: String)
            data class Target(val displayName: String = "Guest")

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [DefaultValue(property = "displayNmae", value = "Unknown", source = DefaultValueSource.PARAMETER_WITH_DEFAULT)],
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
        assertContains(charSequence = result.errors.single(), other = "DefaultValue specified for non-existent property 'displayNmae' in Target")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test default for target body property is rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue

            data class Source(val id: Int)
            data class Target(val id: Int) { val displayName: String = "Guest" }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [DefaultValue(property = "displayName", value = "Unknown")],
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
        assertContains(charSequence = result.errors.single(), other = "DefaultValue specified for non-existent property 'displayName' in Target")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test misspelled enum source entry is rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            enum class Source { ACTIVE }
            enum class Target { ENABLED, DISABLED }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "ACTVE", to = "ENABLED")],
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
        assertContains(charSequence = result.errors.single(), other = "Unknown source name 'ACTVE' in PropertyMapping")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test misspelled enum target entry is rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            enum class Source { ACTIVE }
            enum class Target { ENABLED, DISABLED }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "ACTIVE", to = "ENABELD")],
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
        assertContains(charSequence = result.errors.single(), other = "Unknown target name 'ENABELD' in PropertyMapping")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test enum source entry cannot be renamed twice`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            enum class Source { ACTIVE }
            enum class Target { ENABLED, DISABLED }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [
                        PropertyMapping(from = "ACTIVE", to = "ENABLED"),
                        PropertyMapping(from = "ACTIVE", to = "DISABLED"),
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
        assertContains(charSequence = result.errors.single(), other = "Duplicate PropertyMapping rules for source variant 'ACTIVE'")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test sealed source leaf cannot be renamed twice`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source { data object Value : Source }
            sealed interface Target { data object First : Target; data object Second : Target }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [
                        PropertyMapping(from = "Value", to = "First"),
                        PropertyMapping(from = "Value", to = "Second"),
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
        assertContains(charSequence = result.errors.single(), other = "Duplicate PropertyMapping rules for source variant 'Value'")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test misspelled sealed property is rejected despite leaf default`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source {
                data class Value(val name: String) : Source
            }
            sealed interface Target {
                data class Value(val displayName: String = "Guest") : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "nmae", to = "displayName")],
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
        assertContains(charSequence = result.errors.single(), other = "Unknown source name 'nmae' in PropertyMapping")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test misspelled sealed default property is rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue

            sealed interface Source {
                data class Value(val name: String) : Source
            }
            sealed interface Target {
                data class Value(val displayName: String = "Guest") : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [DefaultValue(property = "displayNmae", value = "Unknown")],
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
        assertContains(charSequence = result.errors.single(), other = "DefaultValue specified for non-existent property 'displayNmae' in Target")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test sealed property rule must match one actual leaf pair`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source {
                data class First(val name: String) : Source
                data object Second : Source
            }
            sealed interface Target {
                data object First : Target
                data class Second(val displayName: String = "Guest") : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "name", to = "displayName")],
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
        assertContains(charSequence = result.errors.single(), other = "does not apply to any mapped leaf pair")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test sealed rename cannot hide a matching property behind a constructor default`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source {
                data class First(val old: String) : Source
                data class Second(val name: String) : Source
            }

            sealed interface Target {
                data class First(val name: String) : Target
                data class Second(val name: String? = null) : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "old", to = "name")],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)

        val error = result.errors.single()
        assertContains(charSequence = error, other = "PropertyMapping(from = 'old', to = 'name')")
        assertContains(charSequence = error, other = "would ignore source property 'name'")
        assertContains(charSequence = error, other = "example.Source.Second -> example.Target.Second")
        assertContains(charSequence = error, other = "Mapper: MapperModule.map")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test sealed rename cannot hide a matching property behind implicit null`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source {
                data class First(val old: String) : Source
                data class Second(val name: String) : Source
            }

            sealed interface Target {
                data class First(val name: String) : Target
                data class Current(val name: String?) : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [
                        PropertyMapping(from = "Second", to = "Current"),
                        PropertyMapping(from = "old", to = "name"),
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

        val error = result.errors.single()
        assertContains(charSequence = error, other = "PropertyMapping(from = 'old', to = 'name')")
        assertContains(charSequence = error, other = "would ignore source property 'name'")
        assertContains(charSequence = error, other = "example.Source.Second -> example.Target.Current")
        assertContains(charSequence = error, other = "Mapper: MapperModule.map")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test reverse sealed rename cannot hide a matching property`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source {
                data class First(val old: String) : Source
                data class Second(val old: String? = null) : Source
            }

            sealed interface Target {
                data class First(val name: String) : Target
                data class Second(val old: String) : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = true,
                    propertyMappings = [PropertyMapping(from = "old", to = "name")],
                )
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)

        val error = result.errors.single()
        assertContains(charSequence = error, other = "PropertyMapping(from = 'name', to = 'old')")
        assertContains(charSequence = error, other = "would ignore source property 'old'")
        assertContains(charSequence = error, other = "example.Target.Second -> example.Source.Second")
        assertContains(charSequence = error, other = "Mapper: MapperModule.map")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test automatic reverse mapping rejects conflicting property assignments`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            data class Source(val name: String)
            data class Target(val displayName: String, val login: String)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = true,
                    propertyMappings = [
                        PropertyMapping(from = "name", to = "displayName"),
                        PropertyMapping(from = "name", to = "login"),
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
        assertContains(charSequence = result.errors.single(), other = "Duplicate PropertyMapping rules for target property 'name'")
        assertContains(charSequence = result.errors.single(), other = "Mapping: Target -> Source")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test similar sealed property and variant names suppress a guess`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source {
                data object Value : Source
                data class Item(val vale: String) : Source
            }
            sealed interface Target {
                data object Ready : Target
                data class Item(val vale: String) : Target
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "Vale", to = "Ready")],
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
        assertContains(charSequence = result.errors.single(), other = "Unknown source name 'Vale' in PropertyMapping")
        assertFalse(actual = "Did you mean" in result.errors.single())
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test misspelled sealed source variant is rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source { data object Value : Source }
            sealed interface Target { data object Ready : Target }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "Vlaue", to = "Ready")],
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
        assertContains(charSequence = result.errors.single(), other = "Unknown source name 'Vlaue' in PropertyMapping")
        assertContains(charSequence = result.errors.single(), other = "Hint: Did you mean 'Value'?")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test misspelled sealed target variant is rejected`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source { data object Value : Source }
            sealed interface Target { data object Value : Target }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "Value", to = "Vlaue")],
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
        assertContains(charSequence = result.errors.single(), other = "Unknown target name 'Vlaue' in PropertyMapping")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test shared sealed property cannot have two source assignments`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.PropertyMapping

            sealed interface Source { data class Value(val name: String, val alias: String) : Source }
            sealed interface Target { data class Value(val displayName: String = "Guest") : Target }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    propertyMappings = [
                        PropertyMapping(from = "name", to = "displayName"),
                        PropertyMapping(from = "alias", to = "displayName"),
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
        assertContains(charSequence = result.errors.single(), other = "Duplicate PropertyMapping rules for target property 'displayName'")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }
}
