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
import io.github.jacksever.automapper.annotation.DefaultValueSource
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * Checks empty expressions and references while preserving literal text and caller-provided values.
 */
class EmptyDefaultDiagnosticTest {

    /**
     * Isolates the source, diagnostics and generated file for each mapping.
     */
    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test missing inline integer default`() {
        // Given
        val source = mappingSource(property = "count", type = "Int")
        val mapperLine = source.trimIndent().lines().indexOfFirst { line -> "fun map(" in line } + 1

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = mapperLine, actual = result.errorLocations.single()?.lineNumber)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Mapper: MapperModule.map")
        assertContains(charSequence = error, other = "Property: Target.count")
        assertContains(charSequence = error, other = "Empty default value for type 'Int'")
        assertContains(charSequence = error, other = "Hint: Provide a non-blank Kotlin expression")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test missing optional integer default`() {
        // Given
        val source = mappingSource(
            property = "count",
            type = "Int",
            mode = DefaultValueSource.PARAMETER_WITH_DEFAULT,
        )
        val mapperLine = source.trimIndent().lines().indexOfFirst { line -> "fun map(" in line } + 1

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertEquals(expected = mapperLine, actual = result.errorLocations.single()?.lineNumber)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Mapper: MapperModule.map")
        assertContains(charSequence = error, other = "Property: Target.count")
        assertContains(charSequence = error, other = "Empty default value for type 'Int'")
        assertContains(charSequence = error, other = "Hint: Provide a non-blank Kotlin expression")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test blank inline integer default`() {
        // Given
        val source = mappingSource(property = "count", type = "Int", value = "   ")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Property: Target.count")
        assertContains(charSequence = error, other = "Empty default value for type 'Int'")
        assertContains(charSequence = error, other = "Hint: Provide a non-blank Kotlin expression")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test blank optional integer default`() {
        // Given
        val source = mappingSource(
            property = "count",
            type = "Int",
            value = "   ",
            mode = DefaultValueSource.PARAMETER_WITH_DEFAULT,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Property: Target.count")
        assertContains(charSequence = error, other = "Empty default value for type 'Int'")
        assertContains(charSequence = error, other = "Hint: Provide a non-blank Kotlin expression")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test missing enum entry`() {
        // Given
        val source = mappingSource(property = "status", type = "Status")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Property: Target.status")
        assertContains(charSequence = error, other = "Missing enum entry name for default value of type 'Status'")
        assertContains(charSequence = error, other = "Hint:")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test blank optional sealed object reference`() {
        // Given
        val source = mappingSource(
            property = "state",
            type = "State",
            value = "  ",
            mode = DefaultValueSource.PARAMETER_WITH_DEFAULT,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Property: Target.state")
        assertContains(charSequence = error, other = "Missing sealed object name for default value of type 'State'")
        assertContains(charSequence = error, other = "Hint:")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test empty member after enum qualifier`() {
        // Given
        val source = mappingSource(property = "status", type = "Status", value = "Status.")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Property: Target.status")
        assertContains(charSequence = error, other = "Missing enum entry name for default value of type 'Status'")
        assertContains(charSequence = error, other = "Hint:")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test empty string remains a literal`() {
        // Given
        val source = mappingSource(property = "label", type = "String")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "label = \"\"")
    }

    @Test
    fun `test optional string preserves spaces`() {
        // Given
        val source = mappingSource(
            property = "label",
            type = "String",
            value = "   ",
            mode = DefaultValueSource.PARAMETER_WITH_DEFAULT,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "label: String = \"   \"")
    }

    @Test
    fun `test single space remains a character`() {
        // Given
        val source = mappingSource(property = "marker", type = "Char", value = " ")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "marker = ' '")
    }

    @Test
    fun `test required runtime parameter needs no expression`() {
        // Given
        val source = mappingSource(property = "count", type = "Int", mode = DefaultValueSource.PARAMETER)

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "asTarget(count: Int)")
    }

    @Test
    fun `test zero remains an integer literal`() {
        // Given
        val source = mappingSource(property = "count", type = "Int", value = "0")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "count = 0")
    }

    @Test
    fun `test unused inline default is ignored for a matching non-null source`() {
        // Given
        val source = mappingSource(
            property = "count",
            type = "Int",
            sourceFields = "val id: Int, val count: Int",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "count = count,")
    }

    @Test
    fun `test missing fallback for a nullable source reports the target property`() {
        // Given
        val source = mappingSource(
            property = "count",
            type = "Int",
            sourceFields = "val id: Int, val count: Int?",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Empty default value")
        assertContains(charSequence = error, other = "Property: Target.count")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test optional default still needs an expression for a matching non-null source`() {
        // Given
        val source = mappingSource(
            property = "count",
            type = "Int",
            mode = DefaultValueSource.PARAMETER_WITH_DEFAULT,
            sourceFields = "val id: Int, val count: Int",
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Empty default value")
        assertContains(charSequence = error, other = "Property: Target.count")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test empty optional string remains a literal`() {
        // Given
        val source = mappingSource(
            property = "label",
            type = "String",
            mode = DefaultValueSource.PARAMETER_WITH_DEFAULT,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "label: String = \"\"")
    }

    @Test
    fun `test qualified enum entry remains a member reference`() {
        // Given
        val source = mappingSource(property = "status", type = "Status", value = "Status.READY")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "status = Status.READY")
    }

    @Test
    fun `test simple sealed object remains a member reference`() {
        // Given
        val source = mappingSource(property = "state", type = "State", value = "Ready")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "state = State.Ready")
    }

    @Test
    fun `test blank member after sealed qualifier reports its property`() {
        // Given
        val source = mappingSource(property = "state", type = "State", value = "State.  ")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val error = result.errors.single()

        assertContains(charSequence = error, other = "Missing sealed object name")
        assertContains(charSequence = error, other = "Property: Target.state")
        assertFalse(actual = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").exists())
    }

    @Test
    fun `test non-blank collection expression is preserved`() {
        // Given
        val source = mappingSource(property = "items", type = "List<Int>", value = "emptyList()")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        val generated = workingDirectory.resolve("output/kotlin/example/SourceMapper.kt").readText()

        assertContains(charSequence = generated, other = "items = emptyList()")
    }

    /**
     * Omits optional annotation arguments when the test exercises their declared defaults.
     */
    private fun mappingSource(
        property: String,
        type: String,
        value: String? = null,
        mode: DefaultValueSource? = null,
        sourceFields: String = "val id: Int",
    ): String {
        val arguments = buildList {
            add("property = \"$property\"")
            if (value != null) add("value = \"$value\"")
            if (mode != null) add("source = DefaultValueSource.$mode")
        }

        return """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource

            enum class Status {
                READY,
                ;
            }

            sealed interface State {
                data object Ready : State
            }

            data class Source($sourceFields)
            data class Target(val id: Int, val $property: $type)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper(
                    reversible = false,
                    defaultValues = [DefaultValue(${arguments.joinToString()})],
                )
                fun map(source: Source): Target
            }
            """
    }
}
