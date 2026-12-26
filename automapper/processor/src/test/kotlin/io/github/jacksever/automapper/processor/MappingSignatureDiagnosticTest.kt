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
import kotlin.test.assertTrue

/**
 * Checks extension signatures across generated files, packages and KSP rounds.
 */
class MappingSignatureDiagnosticTest {

    /**
     * Isolates each mapper compilation and its generated files.
     */
    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test automatic reverse conflicts with an explicit mapping in another file of the same module`() {
        // Given
        val source = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class A(val id: Int)
            data class B(val id: Int)

            @AutoMapperModule
            internal interface MapperModule {

                @AutoMapper
                fun forward(source: A): B

                @AutoMapper(reversible = false)
                fun backward(source: B): A
            }
            """

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertReverseConflict(forwardModule = "MapperModule", backwardModule = "MapperModule")
    }

    @Test
    fun `test automatic reverse conflicts with an explicit mapping in another module`() {
        // Given
        val source = forwardSource()

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalSources = mapOf("BackwardModule.kt" to backwardSource()),
        )

        // Then
        result.assertReverseConflict(forwardModule = "ForwardModule", backwardModule = "BackwardModule")
    }

    @Test
    fun `test automatic reverse conflicts with an explicit mapping from a later round`() {
        // Given
        val source = forwardSource()
        val provider = AdditionalModuleProvider(source = backwardSource())

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            processorProviders = listOf(AutoMapperProcessorProvider(), provider),
        )

        // Then
        result.assertReverseConflict(forwardModule = "ForwardModule", backwardModule = "BackwardModule")
        assertTrue(actual = output(name = "AMapper").exists())
        assertFalse(actual = output(name = "BMapper").exists())
    }

    @Test
    fun `test unchanged module still owns its automatic reverse signature`() {
        // Given
        val source = forwardSource()
        val provider = ActiveModuleProvider(moduleName = "example.BackwardModule")

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalSources = mapOf("BackwardModule.kt" to backwardSource()),
            processorProviders = listOf(provider),
        )

        // Then
        result.assertReverseConflict(forwardModule = "ForwardModule", backwardModule = "BackwardModule")
        assertFalse(actual = output(name = "AMapper").exists())
        assertFalse(actual = output(name = "BMapper").exists())
    }

    @Test
    fun `test collision skips both files but preserves an unrelated mapping`() {
        // Given
        val source = backwardSource()
        val independent = """
            package example

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            data class C(val id: Int)

            @AutoMapperModule
            internal interface IndependentModule {

                @AutoMapper(reversible = false)
                fun fromC(source: C): A
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalSources = mapOf("Forward.kt" to forwardSource(), "Independent.kt" to independent),
        )

        // Then
        result.assertReverseConflict(forwardModule = "ForwardModule", backwardModule = "BackwardModule")
        assertFalse(actual = output(name = "AMapper").exists())
        assertFalse(actual = output(name = "BMapper").exists())
        assertContains(charSequence = output(name = "CMapper").readText(), other = "C.asA()")
    }

    @Test
    fun `test identical extensions can live in different mapper packages`() {
        // Given
        val source = forwardSource()
        val separate = """
            package other

            import example.A
            import example.B
            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule

            @AutoMapperModule
            internal interface OtherModule {

                @AutoMapper(reversible = false)
                fun backward(source: B): A
            }
            """

        // When
        val result = processSource(
            source = source,
            workingDirectory = workingDirectory,
            additionalSources = mapOf("Other.kt" to separate),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertContains(charSequence = output(name = "AMapper").readText(), other = "B.asA()")
        assertContains(charSequence = output(name = "BMapper", packageName = "other").readText(), other = "B.asA()")
    }

    @Test
    fun `test renaming a type variable cannot hide a reverse signature`() {
        // Given
        val source = moduleSource(
            models = """
                data class A<T>(val id: T)
                data class B<T>(val id: T)
            """,
            methods = """
                @AutoMapper
                fun <T> forward(source: A<T>): B<T>

                @AutoMapper(reversible = false)
                fun <R> backward(source: B<R>): A<R>
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "B<T0>.asA()")
    }

    @Test
    fun `test different receiver arguments remain valid across files`() {
        // Given
        val source = moduleSource(
            models = """
                data class A<T>(val id: T)
                data class B<T>(val id: T)
            """,
            methods = """
                @AutoMapper
                fun forward(source: A<String>): B<String>

                @AutoMapper(reversible = false)
                fun backward(source: B<Int>): A<Int>
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertContains(charSequence = output(name = "AMapper").readText(), other = "B<String>.asA()")
        assertContains(charSequence = output(name = "BMapper").readText(), other = "B<Int>.asA()")
    }

    @Test
    fun `test context parameter names cannot hide a reverse signature`() {
        // Given
        val source = contextualSource(backwardType = "First")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        result.assertReverseConflict(forwardModule = "MapperModule", backwardModule = "MapperModule")
        assertContains(charSequence = result.errors.single(), other = "context(")
    }

    @Test
    fun `test different context types remain valid across files`() {
        // Given
        val source = contextualSource(backwardType = "Second")

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertContains(charSequence = output(name = "AMapper").readText(), other = "context(first: First)")
        assertContains(charSequence = output(name = "BMapper").readText(), other = "context(second: Second)")
    }

    @Test
    fun `test runtime parameter distinguishes the explicit overload from the reverse`() {
        // Given
        val source = moduleSource(
            models = """
                data class A(val id: Int, val label: String = "default")
                data class B(val id: Int)
            """,
            methods = """
                @AutoMapper
                fun forward(source: A): B

                @AutoMapper(
                    reversible = false,
                    defaultValues = [DefaultValue(property = "label", source = DefaultValueSource.PARAMETER)],
                )
                fun backward(source: B): A
            """,
        )

        // When
        val result = processSource(workingDirectory = workingDirectory, source = source)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertContains(charSequence = output(name = "AMapper").readText(), other = "B.asA()")
        assertContains(charSequence = output(name = "BMapper").readText(), other = "B.asA(label: String)")
    }

    /**
     * Locates a generated Kotlin file within the isolated test directory.
     */
    private fun output(name: String, packageName: String = "example"): Path =
        workingDirectory.resolve("output/kotlin/$packageName/$name.kt")

    /**
     * Varies the context type while keeping the receiver and ordinary arguments identical.
     */
    private fun contextualSource(backwardType: String): String = moduleSource(
        models = """
            class First
            class Second
            data class A(val id: Int)
            data class B(val id: Int)
        """,
        methods = """
            @AutoMapper
            context(first: First)
            fun forward(source: A): B

            @AutoMapper(reversible = false)
            context(second: $backwardType)
            fun backward(source: B): A
        """,
    )

    /**
     * Declares both source groups in the same mapper module.
     */
    private fun moduleSource(models: String, methods: String): String = """
        package example

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule
        import io.github.jacksever.automapper.annotation.DefaultValue
        import io.github.jacksever.automapper.annotation.DefaultValueSource

        $models

        @AutoMapperModule
        internal interface MapperModule {

            $methods
        }
        """

    /**
     * Declares the mapping that contributes an implicit reverse extension to AMapper.kt.
     */
    private fun forwardSource(): String = """
        package example

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule

        data class A(val id: Int)
        data class B(val id: Int)

        @AutoMapperModule
        internal interface ForwardModule {

            @AutoMapper
            fun forward(source: A): B
        }
        """.trimIndent()

    /**
     * Declares the same extension explicitly in BMapper.kt.
     */
    private fun backwardSource(): String = """
        package example

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule

        @AutoMapperModule
        internal interface BackwardModule {

            @AutoMapper(reversible = false)
            fun backward(source: B): A
        }
        """.trimIndent()

    /**
     * Checks that one diagnostic identifies both declarations and explains how to keep the explicit reverse.
     */
    private fun ProcessingResult.assertReverseConflict(forwardModule: String, backwardModule: String) {
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = exitCode)
        assertEquals(expected = 1, actual = errors.size)

        val message = errors.single()

        assertContains(charSequence = message, other = "Conflicting generated mapping signature")
        assertContains(charSequence = message, other = "B.asA()")
        assertContains(charSequence = message, other = "$forwardModule.forward")
        assertContains(charSequence = message, other = "$backwardModule.backward")
        assertContains(charSequence = message, other = "automatic reverse")
        assertContains(charSequence = message, other = "explicit")
        assertContains(charSequence = message, other = "AMapper.kt")
        assertContains(charSequence = message, other = "BMapper.kt")
        assertContains(charSequence = message, other = "reversible = false")
    }
}
