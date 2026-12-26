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
import kotlin.test.assertTrue

/**
 * Verifies member-shadowing warnings and compatible generated extension declarations.
 */
class MappingShadowingDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test a declared member shadows a no argument extension`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) {
                fun asTarget(): Target = Target(id = id + 100)
            }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test an inherited member is reported with its declaring owner`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            open class Base { fun asTarget(): Target = Target(id = 100) }
            data class Source(val id: Int) : Base()

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Base.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test a member default argument can intercept the empty call`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun asTarget(offset: Int = 100): Target = Target(id = id + offset) }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test an overriding member retains inherited default arguments`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            open class Base { open fun asTarget(offset: Int = 100): Target = Target(id = offset) }
            data class Source(val id: Int) : Base() { override fun asTarget(offset: Int): Target = Target(id = id + offset) }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test a member accepts a wider runtime argument type`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun asTarget(value: Number): Target = Target(id = id + value.toInt()) }

            data class Target(val id: Int, val value: Int = 0)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test an optional runtime fallback allows a shadowed empty call`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) {
                fun asTarget(): Target = Target(id = id + 100)
            }

            data class Target(val id: Int, val value: Int = 0)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", value = "7", source = DefaultValueSource.PARAMETER_WITH_DEFAULT)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test named arguments allow an optional runtime parameter to be omitted`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun asTarget(x: String, c: Long): Target = Target(id = id) }

            data class Target(val id: Int, val a: String = "", val b: Int = 0, val c: Long = 0L)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "a", value = "", source = DefaultValueSource.PARAMETER), DefaultValue(property = "b", value = "7", source = DefaultValueSource.PARAMETER_WITH_DEFAULT), DefaultValue(property = "c", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test an empty vararg member can intercept the empty call`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun asTarget(vararg values: Int): Target = Target(id = id + values.size) }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test a vararg member accepts positional runtime arguments`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun asTarget(vararg values: Int): Target = Target(id = id + values.size) }

            data class Target(val id: Int, val value: Int = 0)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test a required named parameter after vararg can intercept a call`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun asTarget(vararg numbers: Int, value: String): Target = Target(id = id) }

            data class Target(val id: Int, val value: String = "")

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test a generic member accepts an inferred numeric runtime argument`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun <T : Number> asTarget(value: T): Target = Target(id = id + value.toInt()) }

            data class Target(val id: Int, val value: Int = 0)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test class type arguments are substituted in inherited members`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            open class Base<T> { fun asTarget(value: T): Target = Target(id = 100) }
            data class Source(val id: Int) : Base<Int>()

            data class Target(val id: Int, val value: Int = 0)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Base.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test reverse extensions are checked against target members`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int)

            data class Target(val id: Int) { fun asSource(): Source = Source(id = id + 100) }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = true)
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Target.asSource")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test member return types do not prevent shadowing`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun asTarget(): String = "member" }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test contextual members are reported as potential call site conflicts`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { context(value: String) fun asTarget(): Target = Target(id = id) }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test suspend members are reported as potential call site conflicts`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { suspend fun asTarget(): Target = Target(id = id) }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test several applicable overloads produce one warning`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun asTarget(): Target = Target(id = id); fun asTarget(offset: Int = 100): Target = Target(id = id + offset) }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test private members do not shadow generated extensions`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { private fun asTarget(): Target = Target(id = id) }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test protected inherited members do not shadow external calls`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            open class Base { protected fun asTarget(): Target = Target(id = 100) }
            data class Source(val id: Int) : Base()

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test different member names do not warn`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun toTarget(): Target = Target(id = id) }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test a required member argument does not intercept an empty call`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun asTarget(offset: Int): Target = Target(id = id + offset) }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test an incompatible runtime parameter does not warn`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun asTarget(value: String): Target = Target(id = id) }

            data class Target(val id: Int, val value: Int = 0)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test an incompatible substituted inherited parameter does not warn`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            open class Base<T> { fun asTarget(value: T): Target = Target(id = 100) }
            data class Source(val id: Int) : Base<String>()

            data class Target(val id: Int, val value: Int = 0)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test an incompatible optional fallback still cannot call a required member`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun asTarget(value: String): Target = Target(id = id) }

            data class Target(val id: Int, val value: Int = 0)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", value = "7", source = DefaultValueSource.PARAMETER_WITH_DEFAULT)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test an unsatisfied generic member bound does not warn`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun <T : CharSequence> asTarget(value: T): Target = Target(id = id) }

            data class Target(val id: Int, val value: Int = 0)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test hidden deprecated members do not warn`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { @Deprecated(message = "hidden", level = DeprecationLevel.HIDDEN) fun asTarget(): Target = Target(id = id) }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test member extensions require their own extension receiver`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun String.asTarget(): Target = Target(id = id) }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test companion methods do not shadow instance extensions`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { companion object { fun asTarget(): Target = Target(id = 100) } }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test a named primitive array can satisfy a generic vararg`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun <T : Number> asTarget(vararg value: T): Target = Target(id = id) }

            data class Target(val id: Int, val value: IntArray = intArrayOf())

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test a named reference array can satisfy a generic vararg`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun <T : CharSequence> asTarget(vararg value: T): Target = Target(id = id) }

            data class Target(val id: Int, val value: Array<String> = emptyArray())

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test a named array with an incompatible element bound does not warn`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun <T : CharSequence> asTarget(vararg value: T): Target = Target(id = id) }

            data class Target(val id: Int, val value: IntArray = intArrayOf())

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test different named array arguments do not become positional vararg elements`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun asTarget(vararg numbers: Int): Target = Target(id = id) }

            data class Target(val id: Int, val value: IntArray = intArrayOf())

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "value", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test generic members can infer a common numeric bound`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun <T : Number> asTarget(first: T, second: T): Target = Target(id = id) }

            data class Target(val id: Int, val first: Int = 0, val second: Double = 0.0)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "first", value = "", source = DefaultValueSource.PARAMETER), DefaultValue(property = "second", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test invariant generic parameters cannot use an incompatible common bound`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Box<T>(val value: T)
            data class Source(val id: Int) { fun <T> asTarget(first: Box<T>, second: Box<T>): Target = error(message = "unused") }

            data class Target(val id: Int, val first: Box<Int>, val second: Box<Double>)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false, defaultValues = [DefaultValue(property = "first", value = "", source = DefaultValueSource.PARAMETER), DefaultValue(property = "second", value = "", source = DefaultValueSource.PARAMETER)])
                fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test return only type variables can be inferred by a caller`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            data class Source(val id: Int) { fun <T> asTarget(): T = error(message = "unused") }

            data class Target(val id: Int)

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
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size, message = result.warnings.joinToString(separator = "\n"))
        assertContains(charSequence = result.warnings.single(), other = "Generated mapping extension")
        assertContains(charSequence = result.warnings.single(), other = "may be shadowed")
        assertContains(charSequence = result.warnings.single(), other = "example.Source.asTarget")
        assertContains(charSequence = result.warnings.single(), other = "Mapper: MapperModule.map")
        assertContains(charSequence = result.warnings.single(), other = "import alias")
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }
}
