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
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * Checks constructor and property access in each direction of a data class mapping.
 */
class RootMappingAccessTest {

    /**
     * Isolates KSP inputs and generated files for each mapping.
     */
    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test private target constructor fails at the mapper declaration`() {
        // Given
        val source = mapperSource(targetModel = "data class Target private constructor(val id: Int)")

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot construct 'example.Target': the primary constructor is private",
        )
        assertContains(charSequence = result.errors.single(), other = "Mapping: Source -> Target")
    }

    @Test
    fun `test private source constructor fails only in the reverse direction`() {
        // Given
        val source = mapperSource(
            sourceModel = "data class Source private constructor(val id: Int)",
            annotation = "@AutoMapper",
        )

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot construct 'example.Source': the primary constructor is private",
        )
        assertContains(charSequence = result.errors.single(), other = "Mapping: Target -> Source")
    }

    @Test
    fun `test reading a private property reports the target path`() {
        // Given
        val source = mapperSource(sourceModel = "data class Source(private val id: Int)")

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot read 'example.Source.id'",
        )
        assertContains(charSequence = result.errors.single(), other = "private")
        assertContains(charSequence = result.errors.single(), other = "Hint: Expose a readable property")
        assertContains(charSequence = result.errors.single(), other = "Property: Target.id")
    }

    @Test
    fun `test renamed private property reports the source name and the target path`() {
        // Given
        val source = mapperSource(
            sourceModel = "data class Source(private val code: Int)",
            annotation = """
                @AutoMapper(
                    reversible = false,
                    propertyMappings = [PropertyMapping(from = "code", to = "id")],
                )
            """.trimIndent(),
        )

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot read 'example.Source.code'",
        )
        assertContains(charSequence = result.errors.single(), other = "Property: Target.id")
    }

    @Test
    fun `test private target property fails when the reverse mapping reads it`() {
        // Given
        val source = mapperSource(
            targetModel = "data class Target(private val id: Int)",
            annotation = "@AutoMapper",
        )

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot read 'example.Target.id'",
        )
        assertContains(charSequence = result.errors.single(), other = "Mapping: Target -> Source")
        assertContains(charSequence = result.errors.single(), other = "Property: Source.id")
    }

    @Test
    fun `test one way mapping reads a public property despite the private source constructor`() {
        // Given
        val source = mapperSource(sourceModel = "data class Source private constructor(val id: Int)")

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertIdMapping()
    }

    @Test
    fun `test unused private property does not prevent mapping`() {
        // Given
        val source = mapperSource(sourceModel = "data class Source(val id: Int, private val secret: String)")

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertIdMapping()
    }

    @Test
    fun `test public constructor accepts an argument for a private target property`() {
        // Given
        val source = mapperSource(targetModel = "data class Target(private val id: Int)")

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertIdMapping()
    }

    @Test
    fun `test private enclosing type hides a public target`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class Source(val id: Int)

            private object Models {
                data class Target(val id: Int)
            }

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                private fun map(source: Source): Models.Target = Models.Target(id = source.id)
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot construct 'example.Models.Target': type 'Models' is private",
        )
    }

    @Test
    fun `test inaccessible receiver cannot be named by a top level extension`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            private data class Source(val id: Int)
            data class Target(val id: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                private fun map(source: Source): Target = Target(id = source.id)
            }
            """

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot use source type 'example.Source': type 'Source' is private",
        )
    }

    @Test
    fun `test protected property reports the full nested target path`() {
        // Given
        val source = mapperSource(
            sourceModel = "data class Source(protected val id: Int)",
            targetModel = """
                data class Details(val id: Int)
                data class Target(val details: Details)
            """.trimIndent(),
        )

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertMappingError(
            source = source,
            workingDirectory = workingDirectory,
            expectedMessage = "Cannot read 'example.Source.id': the property is protected",
        )
        assertContains(charSequence = result.errors.single(), other = "Property: Target.details.id")
    }

    @Test
    fun `test private setter allows reading a public property`() {
        // Given
        val source = mapperSource(
            sourceModel = """
                data class Source(val code: Int) {
                    var id: Int = code
                        private set
                }
            """.trimIndent(),
        )

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertIdMapping()
    }

    @Test
    fun `test internal constructor and property are accessible within the same module`() {
        // Given
        val source = mapperSource(
            sourceModel = "data class Source(internal val id: Int)",
            targetModel = "data class Target internal constructor(val id: Int)",
        )

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertIdMapping()
    }

    @Test
    fun `test internal property from a compiled dependency is inaccessible`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.processor.RootMappingAccessTest.BinarySource

            data class Target(val id: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(reversible = false)
                fun map(source: BinarySource): Target
            }
            """
        val library = BinarySource::class.java.protectionDomain.codeSource.location.toURI()
        val output = workingDirectory.resolve("output/kotlin/example/RootMappingAccessTestBinarySourceMapper.kt")

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalLibraries = listOf(Path.of(library).toFile()),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "BinarySource.id': the property is internal")
        assertContains(charSequence = result.errors.single(), other = "Property: Target.id")
        assertFalse(actual = output.exists())
    }

    @Test
    fun `test public inline mapping rejects an internal property`() {
        // Given
        val source = inlineSource(property = "internal val id: T")

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertInlineError(reason = "a public inline mapping cannot access the property")
        assertContains(charSequence = result.errors.single(), other = "Property: Target.id")
    }

    @Test
    fun `test public inline mapping rejects an internal root constructor`() {
        // Given
        val source = inlineSource(constructor = "internal constructor")

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        result.assertInlineError(reason = "a public inline mapping cannot access the primary constructor")
    }

    @Test
    fun `test public inline mapping can use published internal declarations`() {
        // Given
        val source = inlineSource(
            property = "@PublishedApi internal val id: T",
            constructor = "@PublishedApi internal constructor",
        )

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "inline fun <reified T>")
        assertContains(charSequence = generated, other = "id = id")
    }

    /**
     * Verifies that an invalid inline body is diagnosed before the file is written.
     */
    private fun ProcessingResult.assertInlineError(reason: String) {
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = exitCode)
        assertContains(charSequence = errors.single(), other = reason)
        assertContains(charSequence = errors.single(), other = "@PublishedApi")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    /**
     * Generates a public inline extension by declaring a reified type parameter.
     */
    private fun inlineSource(
        property: String = "val id: T",
        constructor: String = "",
    ): String = """
        package example

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule

        data class Source<T>($property)
        data class Target<T> $constructor(val id: T)

        @AutoMapperModule
        interface MapperModule {

            @AutoMapper(reversible = false)
            private inline fun <reified T> map(source: Source<T>): Target<T> =
                error(message = "This method only declares a mapping")
        }
        """

    /**
     * Verifies that the generated constructor receives the public source value.
     */
    private fun ProcessingResult.assertIdMapping() {
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "Source.asTarget(): Target = Target(")
        assertContains(charSequence = generated, other = "id = id")
    }

    /**
     * Varies model visibility and mapping direction while keeping the same mapper declaration.
     */
    private fun mapperSource(
        sourceModel: String = "data class Source(val id: Int)",
        targetModel: String = "data class Target(val id: Int)",
        annotation: String = "@AutoMapper(reversible = false)",
    ): String = """
        package example

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule
        import io.github.jacksever.automapper.annotation.PropertyMapping

        $sourceModel
        $targetModel

        @AutoMapperModule
        internal interface MapperModule {

            $annotation
            fun map(source: Source): Target
        }
        """

    /**
     * Exposes a public type whose property belongs to another Kotlin module.
     */
    data class BinarySource(internal val id: Int)
}
