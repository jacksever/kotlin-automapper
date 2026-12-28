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
 * Verifies that only mappings declared directly in the module generate extensions.
 */
class MapperInheritanceDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test a module with only inherited mappings warns once`() {
        // Given
        val source = """
            $models

            @AutoMapperModule
            interface MapperModule : BaseMapper
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = 1, actual = result.warnings.size)
        val warning = result.warnings.single()
        assertContains(charSequence = warning, other = "No mappings generated for 'MapperModule'.")
        assertContains(charSequence = warning, other = "inherited")
        assertContains(charSequence = warning, other = "Hint: Override each required method")
        assertContains(charSequence = warning, other = "annotate the override with @AutoMapper")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/TargetMapper.kt").exists())
    }

    @Test
    fun `test an annotated override generates only the redeclared mapping`() {
        // Given
        val source = """
            $models

            @AutoMapperModule
            interface MapperModule : BaseMapper {

                @AutoMapper(reversible = false)
                override fun map(source: Source): Target
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/TargetMapper.kt").exists())
    }

    @Test
    fun `test inherited functions without mapper annotations do not warn`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapperModule

            interface Base {
                fun name(): String
            }

            @AutoMapperModule
            interface MapperModule : Base
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
    }

    @Test
    fun `test overrides without annotations do not generate mappings and warn once`() {
        // Given
        val source = """
            $models

            @AutoMapperModule
            interface MapperModule : BaseMapper {

                override fun map(source: Source): Target

                override fun reverse(target: Target): Source
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = 1, actual = result.warnings.size)
        assertContains(charSequence = result.warnings.single(), other = "@AutoMapper")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/TargetMapper.kt").exists())
    }

    @Test
    fun `test mappings inherited through an intermediate interface warn once`() {
        // Given
        val source = """
            $models

            interface IntermediateMapper : BaseMapper

            @AutoMapperModule
            interface MapperModule : IntermediateMapper
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = 1, actual = result.warnings.size)
        assertContains(charSequence = result.warnings.single(), other = "MapperModule")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/TargetMapper.kt").exists())
    }

    @Test
    fun `test an empty module does not warn`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapperModule

            @AutoMapperModule
            interface MapperModule
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.warnings)
    }

    /**
     * Provides two independent mappings to check that the warning is emitted once per module.
     */
    private val models = """
        package example

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule

        data class Source(val id: Int)
        data class Target(val id: Int)

        interface BaseMapper {

            @AutoMapper(reversible = false)
            fun map(source: Source): Target

            @AutoMapper(reversible = false)
            fun reverse(target: Target): Source
        }
        """
}
