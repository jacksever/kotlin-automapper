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
 * Verifies nested extension selection independently of model packages and source order.
 */
class NestedMapperImportTest {

    @TempDir
    lateinit var workingDirectory: Path

    @Test
    fun `test competing packages report both methods and the nested property`() {
        // Given
        val modules = mapOf(
            "Second.kt" to childModule(packageName = "second"),
            "First.kt" to childModule(packageName = "first"),
        )

        // When
        val result = processSource(
            source = parentModule(mappers = "first.Child::class, second.Child::class"),
            additionalSources = modules,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val message = result.errors.single()
        assertContains(charSequence = message, other = "Ambiguous nested mapping")
        assertContains(charSequence = message, other = "Property: Order.item")
        assertContains(charSequence = message, other = "Candidates: first.Child.map, second.Child.map")
        assertContains(charSequence = message, other = "@AutoConverter")
        assertFalse(actual = output.exists())
    }

    @Test
    fun `test explicit registration takes priority over an automatic local mapping`() {
        // Given
        val modules = mapOf(
            "Catalog.kt" to childModule(packageName = "catalog"),
            "Local.kt" to childModule(packageName = "orders"),
        )

        // When
        val code = generate(
            modules = modules,
            source = parentModule(mappers = "catalog.Child::class"),
        )

        // Then
        assertContains(charSequence = code, other = "item.asItem()")
        assertContains(charSequence = code, other = "import catalog.asItem")
    }

    @Test
    fun `test handwritten extension remains callable without a generated candidate`() {
        // Given
        val extension = """
            package orders

            fun ItemDto<String>.asItem(): Item<String> = Item(id = id)
            """

        // When
        val code = generate(modules = mapOf("Extension.kt" to extension))

        // Then
        assertContains(charSequence = code, other = "item.asItem()")
        assertFalse(actual = "import orders.asItem" in code)
    }

    @Test
    fun `test explicit converter bypasses ambiguous nested mappings`() {
        // Given
        val source = parentModule(
            mappers = "first.Child::class, second.Child::class",
            annotation = "@AutoMapper(reversible = false, converters = [Adapter::class])",
        )
        val adapter = """
            package orders

            import io.github.jacksever.automapper.annotation.AutoConverter

            object Adapter {

                @AutoConverter
                fun convert(value: ItemDto<String>): Item<String> = Item(id = value.id)
            }
            """
        val modules = mapOf(
            "Adapter.kt" to adapter,
            "First.kt" to childModule(packageName = "first"),
            "Second.kt" to childModule(packageName = "second"),
        )

        // When
        val code = generate(source = source, modules = modules)

        // Then
        assertContains(charSequence = code, other = "Adapter.convert(")
        assertFalse(actual = ".asItem()" in code)
    }

    @Test
    fun `test generic mapper respects type arguments and upper bounds`() {
        // Given
        val modules = mapOf(
            "Number.kt" to childModule(packageName = "numbers", signature = "<T : Number> map(dto: ItemDto<T>): Item<T>"),
            "Int.kt" to childModule(packageName = "ints", signature = "map(dto: ItemDto<Int>): Item<Int>"),
            "Text.kt" to childModule(packageName = "text", signature = "<T : CharSequence> map(dto: ItemDto<T>): Item<T>"),
        )

        // When
        val code = generate(
            modules = modules,
            source = parentModule(mappers = "numbers.Child::class, ints.Child::class, text.Child::class"),
        )

        // Then
        assertContains(charSequence = code, other = "import text.asItem")
        assertFalse(actual = "import numbers.asItem" in code)
        assertFalse(actual = "import ints.asItem" in code)
    }

    @Test
    fun `test only the mapper with an available context is imported`() {
        // Given
        val source = parentModule(
            mappers = "count.Child::class, text.Child::class",
            context = "context(prefix: String)",
        )
        val modules = mapOf(
            "Count.kt" to childModule(packageName = "count", context = "context(count: Int)"),
            "Text.kt" to childModule(packageName = "text", context = "context(label: String)"),
        )

        // When
        val code = generate(source = source, modules = modules)

        // Then
        assertContains(charSequence = code, other = "import text.asItem")
        assertFalse(actual = "import count.asItem" in code)
    }

    @Test
    fun `test required runtime argument excludes a candidate but optional argument allows a call`() {
        // Given
        val source = parentModule(
            mappers = "required.Child::class, optional.Child::class",
            extraProperty = ", val code: Int",
        )
        val modules = mapOf(
            "Required.kt" to childModule(packageName = "required", mode = "PARAMETER"),
            "Optional.kt" to childModule(packageName = "optional", mode = "PARAMETER_WITH_DEFAULT"),
        )

        // When
        val code = generate(source = source, modules = modules)

        // Then
        assertContains(charSequence = code, other = "import optional.asItem")
        assertFalse(actual = "import required.asItem" in code)
    }

    @Test
    fun `test generic context is checked after substituting the inferred item type`() {
        // Given
        val source = parentModule(
            mappers = "lists.Child::class, sets.Child::class",
            context = "context(values: List<String>)",
        )
        val signature = "<T> map(dto: ItemDto<T>): Item<T>"
        val modules = mapOf(
            "Lists.kt" to childModule(
                packageName = "lists",
                signature = signature,
                context = "context(values: List<T>)",
            ),
            "Sets.kt" to childModule(
                packageName = "sets",
                signature = signature,
                context = "context(values: Set<T>)",
            ),
        )

        // When
        val code = generate(source = source, modules = modules)

        // Then
        assertContains(charSequence = code, other = "import lists.asItem")
        assertFalse(actual = "import sets.asItem" in code)
    }

    @Test
    fun `test same package needs no registration`() {
        // Given
        val modules = mapOf("Child.kt" to childModule(packageName = "orders"))

        // When
        val code = generate(modules = modules)

        // Then
        assertContains(charSequence = code, other = "item.asItem()")
        assertFalse(actual = "import orders.asItem" in code)
    }

    @Test
    fun `test unregistered modules cannot change a local handwritten call`() {
        // Given
        val modules = mapOf(
            "Foreign.kt" to childModule(packageName = "foreign"),
            "Local.kt" to """
                package orders

                fun ItemDto<String>.asItem(): Item<String> = Item(id = id)
                """,
        )

        // When
        val code = generate(modules = modules)

        // Then
        assertContains(charSequence = code, other = "item.asItem()")
        assertFalse(actual = "import foreign.asItem" in code)
    }

    @Test
    fun `test aliases and repeated registrations select only the named module`() {
        // Given
        val source = parentModule(mappers = "Alias::class, first.Child::class")
        val modules = mapOf(
            "Alias.kt" to "package orders\ntypealias Alias = first.Child",
            "First.kt" to childModule(packageName = "first"),
            "Second.kt" to childModule(packageName = "second"),
        )

        // When
        val code = generate(source = source, modules = modules)

        // Then
        assertContains(charSequence = code, other = "import first.asItem")
        assertFalse(actual = "import second.asItem" in code)
    }

    @Test
    fun `test registration does not expose a sibling module or a transitive mapping`() {
        // Given
        val source = parentModule(mappers = "catalog.Bridge::class")
        val modules = mapOf(
            "Sibling.kt" to childModule(packageName = "catalog"),
            "Indirect.kt" to childModule(packageName = "indirect"),
            "Bridge.kt" to """
                package catalog

                import io.github.jacksever.automapper.annotation.AutoMapperModule

                @AutoMapperModule(mappers = [indirect.Child::class])
                interface Bridge
                """,
        )

        // When
        val code = generate(source = source, modules = modules)

        // Then
        assertFalse(actual = "import catalog.asItem" in code)
        assertFalse(actual = "import indirect.asItem" in code)
    }

    @Test
    fun `test model class in mappers reports the module and expected annotation`() {
        // Given
        val source = parentModule(mappers = "Item::class")

        // When
        val result = processSource(source = source, workingDirectory = workingDirectory)

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val message = result.errors.single()
        assertContains(charSequence = message, other = "Invalid mapper registration")
        assertContains(charSequence = message, other = "Parent")
        assertContains(charSequence = message, other = "@AutoMapperModule")
    }

    private val output: Path
        get() = workingDirectory.resolve("output/kotlin/orders/OrderDtoMapper.kt")

    private fun generate(modules: Map<String, String>, source: String = parentModule()): String {
        val result = processSource(
            source = source,
            additionalSources = modules,
            workingDirectory = workingDirectory,
        )
        assertEquals(
            expected = KotlinSymbolProcessing.ExitCode.OK,
            actual = result.exitCode,
            message = result.errors.joinToString(),
        )
        return output.readText()
    }

    private fun parentModule(
        context: String = "",
        mappers: String? = null,
        extraProperty: String = "",
        annotation: String = "@AutoMapper(reversible = false)",
    ): String = """
        package orders

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule

        data class ItemDto<T>(val id: T)
        data class Item<T>(val id: T$extraProperty)
        data class OrderDto(val item: ItemDto<String>)
        data class Order(val item: Item<String>)

        @AutoMapperModule${mappers?.let { classes -> "(mappers = [$classes])" }.orEmpty()}
        interface Parent {

            $annotation
            $context
            fun map(dto: OrderDto): Order
        }
        """

    private fun childModule(
        packageName: String,
        context: String = "",
        mode: String? = null,
        signature: String = "map(dto: ItemDto<String>): Item<String>",
    ): String {
        val defaults = mode?.let { source ->
            """, defaultValues = [DefaultValue(property = "code", value = "1", source = DefaultValueSource.$source)]"""
        }.orEmpty()
        return """
            package $packageName

            import io.github.jacksever.automapper.annotation.AutoMapper
            import io.github.jacksever.automapper.annotation.AutoMapperModule
            import io.github.jacksever.automapper.annotation.DefaultValue
            import io.github.jacksever.automapper.annotation.DefaultValueSource
            import orders.Item
            import orders.ItemDto

            @AutoMapperModule
            interface Child {

                @AutoMapper(reversible = false$defaults)
                $context
                fun $signature
            }
            """
    }
}
