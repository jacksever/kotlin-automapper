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
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Verifies generated file ownership, naming compatibility, and collisions across KSP rounds.
 */
class MapperFileDiagnosticTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test two modules cannot own the same source file`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            @AutoMapperModule
            internal interface FirstModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): FirstTarget
            }

            @AutoMapperModule
            internal interface SecondModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR,
            actual = result.exitCode
        )
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(
            expected = 1,
            actual = result.errors.size,
            message = result.errors.joinToString(separator = "\n")
        )
        assertContains(
            charSequence = result.errors.single(),
            other = "Conflicting generated mapper file"
        )
        assertContains(charSequence = result.errors.single(), other = "example/SourceMapper.kt")
        assertContains(charSequence = result.errors.single(), other = "same source")
        assertContains(charSequence = result.errors.single(), other = "different packages")
        assertContains(charSequence = result.errors.single(), other = "example.FirstModule")
        assertContains(charSequence = result.errors.single(), other = "example.SecondModule")
        assertContains(charSequence = result.errors.single(), other = "example.Source")
        assertFalse(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
    }

    @Test
    fun `test file collision does not depend on module order`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            @AutoMapperModule
            internal interface SecondModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): SecondTarget
            }

            @AutoMapperModule
            internal interface FirstModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): FirstTarget
            }

            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR,
            actual = result.exitCode
        )
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(
            expected = 1,
            actual = result.errors.size,
            message = result.errors.joinToString(separator = "\n")
        )
        assertContains(
            charSequence = result.errors.single(),
            other = "Conflicting generated mapper file"
        )
        assertContains(charSequence = result.errors.single(), other = "example/SourceMapper.kt")
        assertContains(charSequence = result.errors.single(), other = "same source")
        assertContains(charSequence = result.errors.single(), other = "different packages")
        assertContains(charSequence = result.errors.single(), other = "example.FirstModule")
        assertContains(charSequence = result.errors.single(), other = "example.SecondModule")
        assertFalse(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
    }

    @Test
    fun `test same source names from different packages report both types`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            @AutoMapperModule
            internal interface MapperModule {
                @AutoMapper(reversible = false)
                fun first(source: api.User): FirstTarget

                @AutoMapper(reversible = false)
                fun second(source: db.User): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalSources = mapOf(
                "api/User.kt" to """
                    package api

                    data class User(val id: Int)
                    """,
                "db/User.kt" to """
                    package db

                    data class User(val id: Int)
                    """,
            ),
        )

        // Then
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR,
            actual = result.exitCode
        )
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(
            expected = 1,
            actual = result.errors.size,
            message = result.errors.joinToString(separator = "\n")
        )
        assertContains(
            charSequence = result.errors.single(),
            other = "Conflicting generated mapper file"
        )
        assertContains(charSequence = result.errors.single(), other = "example/UserMapper.kt")
        assertContains(charSequence = result.errors.single(), other = "same source")
        assertContains(charSequence = result.errors.single(), other = "different packages")
        assertContains(charSequence = result.errors.single(), other = "example.MapperModule")
        assertContains(charSequence = result.errors.single(), other = "api.User")
        assertContains(charSequence = result.errors.single(), other = "db.User")
        assertFalse(
            actual = workingDirectory.resolve("output/kotlin/example/UserMapper.kt").exists()
        )
    }

    @Test
    fun `test deeply nested sources with the same final names collide`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            object First {
                object Middle {
                    data class Item(val id: Int)
                }
            }

            object Second {
                object Middle {
                    data class Item(val id: Int)
                }
            }

            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            @AutoMapperModule
            internal interface MapperModule {
                @AutoMapper(reversible = false)
                fun first(source: First.Middle.Item): FirstTarget

                @AutoMapper(reversible = false)
                fun second(source: Second.Middle.Item): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR,
            actual = result.exitCode
        )
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(
            expected = 1,
            actual = result.errors.size,
            message = result.errors.joinToString(separator = "\n")
        )
        assertContains(
            charSequence = result.errors.single(),
            other = "Conflicting generated mapper file"
        )
        assertContains(charSequence = result.errors.single(), other = "example/MiddleItemMapper.kt")
        assertContains(charSequence = result.errors.single(), other = "same source")
        assertContains(charSequence = result.errors.single(), other = "different packages")
        assertContains(charSequence = result.errors.single(), other = "example.First.Middle.Item")
        assertContains(charSequence = result.errors.single(), other = "example.Second.Middle.Item")
        assertFalse(
            actual = workingDirectory.resolve("output/kotlin/example/MiddleItemMapper.kt").exists()
        )
    }

    @Test
    fun `test flat and nested source names cannot own the same file`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class OuterInner(val id: Int)
            object Outer {
                data class Inner(val id: Int)
            }
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            @AutoMapperModule
            internal interface MapperModule {
                @AutoMapper(reversible = false)
                fun first(source: OuterInner): FirstTarget

                @AutoMapper(reversible = false)
                fun second(source: Outer.Inner): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR,
            actual = result.exitCode
        )
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(
            expected = 1,
            actual = result.errors.size,
            message = result.errors.joinToString(separator = "\n")
        )
        assertContains(
            charSequence = result.errors.single(),
            other = "Conflicting generated mapper file"
        )
        assertContains(charSequence = result.errors.single(), other = "example/OuterInnerMapper.kt")
        assertContains(charSequence = result.errors.single(), other = "same source")
        assertContains(charSequence = result.errors.single(), other = "different packages")
        assertContains(charSequence = result.errors.single(), other = "example.OuterInner")
        assertContains(charSequence = result.errors.single(), other = "example.Outer.Inner")
        assertFalse(
            actual = workingDirectory.resolve("output/kotlin/example/OuterInnerMapper.kt").exists()
        )
    }

    @Test
    fun `test default package file collisions have a readable path`() {
        // Given
        val source = """
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            @AutoMapperModule
            internal interface FirstModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): FirstTarget
            }

            @AutoMapperModule
            internal interface SecondModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR,
            actual = result.exitCode
        )
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(
            expected = 1,
            actual = result.errors.size,
            message = result.errors.joinToString(separator = "\n")
        )
        assertContains(
            charSequence = result.errors.single(),
            other = "Conflicting generated mapper file"
        )
        assertContains(charSequence = result.errors.single(), other = "SourceMapper.kt")
        assertContains(charSequence = result.errors.single(), other = "same source")
        assertContains(charSequence = result.errors.single(), other = "different packages")
        assertContains(charSequence = result.errors.single(), other = "FirstModule")
        assertContains(charSequence = result.errors.single(), other = "SecondModule")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/SourceMapper.kt").exists())
    }

    @Test
    fun `test type aliases do not hide conflicting file ownership`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)
            typealias AliasedSource = Source

            @AutoMapperModule
            internal interface FirstModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): FirstTarget
            }

            @AutoMapperModule
            internal interface SecondModule {
                @AutoMapper(reversible = false)
                fun map(source: AliasedSource): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR,
            actual = result.exitCode
        )
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(
            expected = 1,
            actual = result.errors.size,
            message = result.errors.joinToString(separator = "\n")
        )
        assertContains(
            charSequence = result.errors.single(),
            other = "Conflicting generated mapper file"
        )
        assertContains(charSequence = result.errors.single(), other = "example/SourceMapper.kt")
        assertContains(charSequence = result.errors.single(), other = "same source")
        assertContains(charSequence = result.errors.single(), other = "different packages")
        assertContains(charSequence = result.errors.single(), other = "example.FirstModule")
        assertContains(charSequence = result.errors.single(), other = "example.SecondModule")
        assertContains(charSequence = result.errors.single(), other = "example.Source")
        assertFalse(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
    }

    @Test
    fun `test same file names in different mapper packages are allowed`() {
        // Given
        val source = """
            package model

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class Target(val id: Long)
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalSources = mapOf(
                "left/Module.kt" to """
                    package left

                    import io.github.jacksever.automapper.annotation.AutoMapper
                    import io.github.jacksever.automapper.annotation.AutoMapperModule

                    @AutoMapperModule
                    internal interface MapperModule {
                        @AutoMapper(reversible = false)
                        fun map(source: model.Source): model.Target
                    }
                    """,
                "right/Module.kt" to """
                    package right

                    import io.github.jacksever.automapper.annotation.AutoMapper
                    import io.github.jacksever.automapper.annotation.AutoMapperModule

                    @AutoMapperModule
                    internal interface MapperModule {
                        @AutoMapper(reversible = false)
                        fun map(source: model.Source): model.Target
                    }
                    """,
            ),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(actual = workingDirectory.resolve("output/kotlin/left/SourceMapper.kt").exists())
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/right/SourceMapper.kt").exists()
        )
    }

    @Test
    fun `test one source group keeps multiple targets in its original file`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)
            typealias AliasedSource = Source

            @AutoMapperModule
            internal interface MapperModule {
                @AutoMapper
                fun first(source: Source): FirstTarget

                @AutoMapper(reversible = false)
                fun second(source: AliasedSource): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()
        assertContains(charSequence = generated, other = "fun Source.asFirstTarget()")
        assertContains(charSequence = generated, other = "fun FirstTarget.asSource()")
        assertContains(charSequence = generated, other = "fun Source.asSecondTarget()")
    }

    @Test
    fun `test concrete generic mappings share their source declaration file`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source<T>(val id: T)
            data class Target<T>(val id: T)

            @AutoMapperModule
            internal interface MapperModule {
                @AutoMapper(reversible = false)
                fun strings(source: Source<String>): Target<String>

                @AutoMapper(reversible = false)
                fun numbers(source: Source<Int>): Target<Int>
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()
        assertContains(charSequence = generated, other = "Source<String>.asTarget()")
        assertContains(charSequence = generated, other = "Source<Int>.asTarget()")
    }

    @Test
    fun `test opposite one way declarations keep separate source files`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class Target(val id: Long)

            @AutoMapperModule
            internal interface ForwardModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): Target
            }

            @AutoMapperModule
            internal interface ReverseModule {
                @AutoMapper(reversible = false)
                fun map(source: Target): Source
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/TargetMapper.kt").exists()
        )
    }

    @Test
    fun `test ordinary and deeply nested source file names remain unchanged`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class Target(val id: Long)
            object Outer {
                object Middle {
                    data class Item(val id: Int)
                }
            }

            @AutoMapperModule
            internal interface MapperModule {
                @AutoMapper(reversible = false)
                fun simple(source: Source): Target

                @AutoMapper(reversible = false)
                fun nested(source: Outer.Middle.Item): Target
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/MiddleItemMapper.kt").exists()
        )
    }

    @Test
    fun `test unannotated modules do not reserve generated files`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            @AutoMapperModule
            internal interface FirstModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): FirstTarget
            }

            internal interface SecondModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
    }

    @Test
    fun `test a later round cannot replace an existing file owner`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            @AutoMapperModule
            internal interface FirstModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): FirstTarget
            }
            """
        val generatedSource = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            @AutoMapperModule
            internal interface SecondModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            processorProviders = listOf(
                AutoMapperProcessorProvider(),
                AdditionalModuleProvider(source = generatedSource),
            ),
        )

        // Then
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR,
            actual = result.exitCode
        )
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(
            expected = 1,
            actual = result.errors.size,
            message = result.errors.joinToString(separator = "\n")
        )
        assertContains(
            charSequence = result.errors.single(),
            other = "Conflicting generated mapper file"
        )
        assertContains(charSequence = result.errors.single(), other = "example/SourceMapper.kt")
        assertContains(charSequence = result.errors.single(), other = "same source")
        assertContains(charSequence = result.errors.single(), other = "different packages")
        assertContains(charSequence = result.errors.single(), other = "example.FirstModule")
        assertContains(charSequence = result.errors.single(), other = "example.SecondModule")
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()
        assertContains(charSequence = generated, other = "Source: example.FirstModule")
        assertFalse(actual = "asSecondTarget" in generated)
    }

    @Test
    fun `test a later round can generate a different source file`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            @AutoMapperModule
            internal interface FirstModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): FirstTarget
            }
            """
        val generatedSource = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            @AutoMapperModule
            internal interface SecondModule {
                @AutoMapper(reversible = false)
                fun map(source: FirstTarget): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            processorProviders = listOf(
                AutoMapperProcessorProvider(),
                AdditionalModuleProvider(source = generatedSource),
            ),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/FirstTargetMapper.kt").exists()
        )
    }


    @Test
    fun `test all nested module owners are listed in one collision diagnostic`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            @AutoMapperModule
            internal interface FirstModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): FirstTarget
            }

            object Container {
                @AutoMapperModule
                internal interface SecondModule {
                    @AutoMapper(reversible = false)
                    fun map(source: Source): SecondTarget
                }

                @AutoMapperModule
                internal interface ThirdModule {
                    @AutoMapper(reversible = false)
                    fun map(source: Source): SecondTarget
                }
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR,
            actual = result.exitCode
        )
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(
            expected = 1,
            actual = result.errors.size,
            message = result.errors.joinToString(separator = "\n")
        )
        assertContains(
            charSequence = result.errors.single(),
            other = "Conflicting generated mapper file"
        )
        assertContains(charSequence = result.errors.single(), other = "example/SourceMapper.kt")
        assertContains(charSequence = result.errors.single(), other = "same source")
        assertContains(charSequence = result.errors.single(), other = "different packages")
        assertContains(charSequence = result.errors.single(), other = "example.FirstModule")
        assertContains(
            charSequence = result.errors.single(),
            other = "example.Container.SecondModule"
        )
        assertContains(
            charSequence = result.errors.single(),
            other = "example.Container.ThirdModule"
        )
        assertContains(charSequence = result.errors.single(), other = "example.Source")
        assertFalse(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
    }

    @Test
    fun `test an empty annotated module does not claim another module file`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            @AutoMapperModule
            internal interface FirstModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): FirstTarget
            }

            @AutoMapperModule
            internal interface EmptyModule {
                fun ordinary(source: Source): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
    }

    @Test
    fun `test a deferred module is generated after its target becomes available`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)

            @AutoMapperModule
            internal interface MapperModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): GeneratedTarget
            }
            """
        val generatedSource = """
            package example

            data class GeneratedTarget(val id: Long)
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            processorProviders = listOf(
                AutoMapperProcessorProvider(),
                AdditionalModuleProvider(source = generatedSource),
            ),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
    }

    @Test
    fun `test package discovery does not repeat converter warnings in later rounds`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            object EmptyConverters

            @AutoMapperModule(converters = [EmptyConverters::class])
            internal interface FirstModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): FirstTarget
            }
            """
        val generatedSource = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            @AutoMapperModule
            internal interface SecondModule {
                @AutoMapper(reversible = false)
                fun map(source: FirstTarget): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            processorProviders = listOf(
                AutoMapperProcessorProvider(),
                AdditionalModuleProvider(source = generatedSource),
            ),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(
            expected = 1,
            actual = result.warnings.size,
            message = result.warnings.joinToString(separator = "\n")
        )
        assertContains(
            charSequence = result.warnings.single(),
            other = "No @AutoConverter functions found"
        )
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/FirstTargetMapper.kt").exists()
        )
    }

    @Test
    fun `test a conflicting path does not prevent generation of an unrelated group`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            @AutoMapperModule
            internal interface FirstModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): FirstTarget
            }

            @AutoMapperModule
            internal interface SecondModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): SecondTarget

                @AutoMapper(reversible = false)
                fun unrelated(source: FirstTarget): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR,
            actual = result.exitCode
        )
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(
            expected = 1,
            actual = result.errors.size,
            message = result.errors.joinToString(separator = "\n")
        )
        assertContains(
            charSequence = result.errors.single(),
            other = "Conflicting generated mapper file"
        )
        assertContains(charSequence = result.errors.single(), other = "example/SourceMapper.kt")
        assertContains(charSequence = result.errors.single(), other = "same source")
        assertContains(charSequence = result.errors.single(), other = "different packages")
        assertContains(charSequence = result.errors.single(), other = "example.FirstModule")
        assertContains(charSequence = result.errors.single(), other = "example.SecondModule")
        assertFalse(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/FirstTargetMapper.kt").exists()
        )
    }


    @Test
    fun `test an unchanged module omitted from annotation queries still owns its path`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            @AutoMapperModule
            internal interface FirstModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): FirstTarget
            }

            @AutoMapperModule
            internal interface SecondModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            processorProviders = listOf(ActiveModuleProvider(moduleName = "example.SecondModule")),
        )

        // Then
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR,
            actual = result.exitCode
        )
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertEquals(
            expected = 1,
            actual = result.errors.size,
            message = result.errors.joinToString(separator = "\n")
        )
        assertContains(
            charSequence = result.errors.single(),
            other = "Conflicting generated mapper file"
        )
        assertContains(charSequence = result.errors.single(), other = "example/SourceMapper.kt")
        assertContains(charSequence = result.errors.single(), other = "same source")
        assertContains(charSequence = result.errors.single(), other = "different packages")
        assertContains(charSequence = result.errors.single(), other = "example.FirstModule")
        assertContains(charSequence = result.errors.single(), other = "example.SecondModule")
        assertContains(charSequence = result.errors.single(), other = "example.Source")
        assertFalse(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
    }

    @Test
    fun `test an unchanged module is checked without generating its file again`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)
            data class FirstTarget(val id: Long)
            data class SecondTarget(val id: String)

            @AutoMapperModule
            internal interface FirstModule {
                @AutoMapper(reversible = false)
                fun map(source: Source): FirstTarget
            }

            @AutoMapperModule
            internal interface SecondModule {
                @AutoMapper(reversible = false)
                fun map(source: FirstTarget): SecondTarget
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            processorProviders = listOf(ActiveModuleProvider(moduleName = "example.SecondModule")),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertEquals(expected = emptyList(), actual = result.errors)
        assertEquals(expected = emptyList(), actual = result.warnings)
        assertTrue(
            actual = workingDirectory.resolve("output/kotlin/example/FirstTargetMapper.kt").exists()
        )
        assertFalse(
            actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists()
        )
    }

    /**
     * Simulates an annotation query that exposes only a dirty module while package lookup
     * can still resolve the unchanged source declarations, as in incremental processing.
     */
    private class ActiveModuleProvider(private val moduleName: String) : SymbolProcessorProvider {

        override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor {
            val processor = AutoMapperProcessor(
                logger = environment.logger,
                codeGenerator = environment.codeGenerator,
            )

            return object : SymbolProcessor by processor {

                override fun process(resolver: Resolver): List<KSAnnotated> =
                    processor.process(resolver = object : Resolver by resolver {

                        override fun getSymbolsWithAnnotation(
                            annotationName: String,
                            inDepth: Boolean,
                        ): Sequence<KSAnnotated> =
                            resolver.getSymbolsWithAnnotation(
                                annotationName = annotationName,
                                inDepth = inDepth
                            )
                                .filter { symbol ->
                                    symbol is KSClassDeclaration && symbol.qualifiedName?.asString() == moduleName
                                }
                    })
            }
        }
    }

    /**
     * Introduces a mapper module after the first processing round.
     */
    private class AdditionalModuleProvider(private val source: String) : SymbolProcessorProvider {

        override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor =
            object : SymbolProcessor {
                private var generated = false

                override fun process(resolver: Resolver): List<KSAnnotated> {
                    if (!generated) {
                        val files = resolver.getAllFiles().toList().toTypedArray()

                        environment.codeGenerator.createNewFile(
                            dependencies = Dependencies(aggregating = false, *files),
                            packageName = "example",
                            fileName = "AdditionalModule",
                        ).bufferedWriter().use { writer ->
                            writer.write(source)
                        }

                        generated = true
                    }

                    return emptyList()
                }
            }
    }
}
