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
    fun `test unregistered reverse overload conflicts at the nested property`() {
        assertUnsafeCall(
            sourceType = "ItemDto<String>",
            targetType = "Item<String>",
            path = "Order.item",
        )
    }

    @Test
    fun `test nullable property checks overloads after null handling`() {
        assertUnsafeCall(
            sourceType = "ItemDto<String>?",
            targetType = "Item<String>?",
            path = "Order.item",
        )
    }

    @Test
    fun `test list element reports the conflicting overload`() {
        assertUnsafeCall(
            sourceType = "List<ItemDto<String>>",
            targetType = "List<Item<String>>",
            path = "Order.item[]",
        )
    }

    @Test
    fun `test map value reports the conflicting overload`() {
        assertUnsafeCall(
            sourceType = "Map<String, ItemDto<String>>",
            targetType = "Map<String, Item<String>>",
            path = "Order.item[value]",
        )
    }

    @Test
    fun `test map key reports the conflicting overload`() {
        assertUnsafeCall(
            sourceType = "Map<ItemDto<String>, String>",
            targetType = "Map<Item<String>, String>",
            path = "Order.item[key]",
        )
    }

    @Test
    fun `test reverse overload with incompatible type arguments does not compete`() {
        assertOptionalCall(reverse = reverseModule(type = "Int"))
    }

    @Test
    fun `test reverse overload missing a context argument does not compete`() {
        assertOptionalCall(reverse = reverseModule(context = "context(count: Int)"))
    }

    @Test
    fun `test required parameter cannot intercept the reverse call`() {
        // Given
        val source = parentModule(mappers = "catalog.Reverse::class", extraProperty = ", val code: Int = 0")
        val modules = mapOf(
            "Child.kt" to childModule(packageName = "catalog", mode = "PARAMETER"),
            "Reverse.kt" to reverseModule(),
        )

        // When
        val code = generate(source = source, modules = modules)

        // Then
        assertContains(charSequence = code, other = "import catalog.asItem")
        assertContains(charSequence = code, other = "item.asItem()")
    }

    @Test
    fun `test later consumer imports the earlier provider once`() {
        // Given
        val parent = parentModule(mappers = "catalog.Child::class", models = "")
        val provider = childModule(
            packageName = "catalog",
            moduleAnnotation = "@AutoMapperModule(converters = [EmptyConverters::class])",
        )

        // When
        val result = processSource(
            source = "package orders\n" + orderModels(),
            additionalSources = mapOf(
                "Child.kt" to provider,
                "EmptyConverters.kt" to "package catalog\nobject EmptyConverters",
            ),
            workingDirectory = workingDirectory,
            processorProviders = listOf(
                AutoMapperProcessorProvider(),
                AdditionalModuleProvider(source = parent),
            ),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertContains(charSequence = result.warnings.single(), other = "No @AutoConverter functions found")
        assertEquals(
            expected = 1,
            actual = result.messages.count { message -> message == "Found 1 converter classes in annotation" },
        )
        assertEquals(
            expected = 1,
            actual = output.readText().lineSequence().count { line -> line == "import catalog.asItem" },
        )
    }

    @Test
    fun `test processing only the consumer still detects an unchanged provider sibling`() {
        // Given
        val source = parentModule(mappers = "catalog.Child::class", extraProperty = ", val code: Int = 0")
        val modules = mapOf(
            "Child.kt" to childModule(packageName = "catalog", mode = "PARAMETER_WITH_DEFAULT"),
            "Reverse.kt" to reverseModule(),
        )

        // When
        val result = processSource(
            source = source,
            additionalSources = modules,
            workingDirectory = workingDirectory,
            processorProviders = listOf(ActiveModuleProvider(moduleName = "orders.Parent")),
        )

        // Then
        assertOverloadConflict(result = result)
        assertFalse(actual = workingDirectory.resolve("output/kotlin/catalog/ItemDtoMapper.kt").exists())
    }

    @Test
    fun `test unrelated later overload does not rebuild the caller or hide a new warning`() {
        // Given
        val source = parentModule(mappers = "catalog.Child::class", extraProperty = ", val code: Int = 0")
        val child = childModule(packageName = "catalog", mode = "PARAMETER_WITH_DEFAULT")
        val later = reverseModule(type = "Int", moduleAnnotation = "@AutoMapperModule(converters = [Empty::class])")

        // When
        val result = processSource(
            source = source,
            additionalSources = mapOf("Child.kt" to child, "Empty.kt" to "package catalog\nobject Empty"),
            workingDirectory = workingDirectory,
            processorProviders = listOf(AutoMapperProcessorProvider(), AdditionalModuleProvider(source = later)),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertContains(charSequence = result.warnings.single(), other = "No @AutoConverter functions found")
        assertEquals(
            expected = 1,
            actual = result.messages.count { message ->
                message == "AutoMapperProcessor: Building 'orders/OrderDtoMapper.kt'"
            },
        )
    }

    @Test
    fun `test late duplicate reports only the signature conflict for the earlier provider`() {
        // Given
        val source = parentModule(mappers = "catalog.Child::class")
        val child = childModule(packageName = "catalog")

        // When
        val result = processSource(
            source = source,
            additionalSources = mapOf("Child.kt" to child),
            workingDirectory = workingDirectory,
            processorProviders = listOf(
                AutoMapperProcessorProvider(),
                AdditionalModuleProvider(source = reverseModule()),
            ),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        assertContains(charSequence = result.errors.single(), other = "Conflicting generated mapping signature")
    }

    @Test
    fun `test later reverse overload cannot replace an earlier nested call`() {
        // Given
        val source = parentModule(mappers = "catalog.Child::class", extraProperty = ", val code: Int = 0")
        val child = childModule(packageName = "catalog", mode = "PARAMETER_WITH_DEFAULT")

        // When
        val result = processSource(
            source = source,
            additionalSources = mapOf("Child.kt" to child),
            workingDirectory = workingDirectory,
            processorProviders = listOf(
                AutoMapperProcessorProvider(),
                AdditionalModuleProvider(source = reverseModule()),
            ),
        )

        // Then
        assertOverloadConflict(result = result)
    }

    @Test
    fun `test late generic overload uses the caller type parameter and collection path`() {
        // Given
        val source = parentModule(
            mappers = "catalog.Child::class",
            context = "context(values: List<T>)",
            signature = "<T : CharSequence> map(dto: OrderDto<T>): Order<T>",
            models = """
                data class ItemDto<T>(val id: T)
                data class Item<T>(val id: T, val code: Int = 0)
                data class OrderDto<T>(val item: List<ItemDto<T>>)
                data class Order<T>(val item: List<Item<T>>)
            """,
        )
        val child = childModule(
            packageName = "catalog",
            mode = "PARAMETER_WITH_DEFAULT",
            signature = "<U : CharSequence> map(dto: ItemDto<U>): Item<U>",
        )
        val later = reverseModule(
            context = "context(values: List<R>)",
            signature = "<R : CharSequence> map(item: Item<R>): ItemDto<R>",
        )

        // When
        val result = processSource(
            source = source,
            additionalSources = mapOf("Child.kt" to child),
            workingDirectory = workingDirectory,
            processorProviders = listOf(AutoMapperProcessorProvider(), AdditionalModuleProvider(source = later)),
        )

        // Then
        assertOverloadConflict(result = result, path = "Order.item[]")
    }

    @Test
    fun `test late overload requiring a missing context cannot intercept a nested call`() {
        // Given
        val source = parentModule(mappers = "catalog.Child::class", extraProperty = ", val code: Int = 0")
        val child = childModule(packageName = "catalog", mode = "PARAMETER_WITH_DEFAULT")
        val later = reverseModule(context = "context(count: Int)")

        // When
        val result = processSource(
            source = source,
            additionalSources = mapOf("Child.kt" to child),
            workingDirectory = workingDirectory,
            processorProviders = listOf(AutoMapperProcessorProvider(), AdditionalModuleProvider(source = later)),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertContains(charSequence = output.readText(), other = "item.asItem()")
    }

    @Test
    fun `test late overload leaves an explicit converter call alone`() {
        // Given
        val source = parentModule(
            mappers = "catalog.Child::class",
            extraProperty = ", val code: Int = 0",
            annotation = "@AutoMapper(reversible = false, converters = [Adapter::class])",
        )
        val adapter = """
            package orders

            import io.github.jacksever.automapper.annotation.AutoConverter

            object Adapter {

                @AutoConverter
                fun convert(value: ItemDto<String>): Item<String> = Item(id = value.id, code = 2)
            }
            """
        val child = childModule(packageName = "catalog", mode = "PARAMETER_WITH_DEFAULT")

        // When
        val result = processSource(
            source = source,
            additionalSources = mapOf("Adapter.kt" to adapter, "Child.kt" to child),
            workingDirectory = workingDirectory,
            processorProviders = listOf(
                AutoMapperProcessorProvider(),
                AdditionalModuleProvider(source = reverseModule()),
            ),
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.OK, actual = result.exitCode)
        assertContains(charSequence = output.readText(), other = "Adapter.convert(")
        assertFalse(actual = ".asItem()" in output.readText())
    }

    @Test
    fun `test explicit reverse registration keeps its ordinary zero argument call`() {
        // Given
        val source = parentModule(mappers = "catalog.Reverse::class", extraProperty = ", val code: Int = 0")
        val modules = mapOf(
            "Child.kt" to childModule(packageName = "catalog", mode = "PARAMETER_WITH_DEFAULT"),
            "Reverse.kt" to reverseModule(),
        )

        // When
        val code = generate(source = source, modules = modules)

        // Then
        assertContains(charSequence = code, other = "import catalog.asItem")
        assertContains(charSequence = code, other = "item.asItem()")
    }

    @Test
    fun `test registering both the optional and reverse overload reports both providers`() {
        // Given
        val source = parentModule(
            mappers = "catalog.Child::class, catalog.Reverse::class",
            extraProperty = ", val code: Int = 0",
        )
        val modules = mapOf(
            "Child.kt" to childModule(packageName = "catalog", mode = "PARAMETER_WITH_DEFAULT"),
            "Reverse.kt" to reverseModule(),
        )

        // When
        val result = processSource(
            source = source,
            additionalSources = modules,
            workingDirectory = workingDirectory,
        )

        // Then
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val message = result.errors.single()
        assertContains(charSequence = message, other = "Ambiguous nested mapping")
        assertContains(charSequence = message, other = "Property: Order.item")
        assertContains(charSequence = message, other = "Candidates: catalog.Child.map, catalog.Reverse.map")
        assertFalse(actual = output.exists())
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

    /**
     * Checks that an unregistered reverse overload stops generation at the expected property path.
     */
    private fun assertUnsafeCall(sourceType: String, targetType: String, path: String) {
        val source = parentModule(
            mappers = "catalog.Child::class",
            models = orderModels(
                extraProperty = ", val code: Int = 0",
                sourceType = sourceType,
                targetType = targetType,
            ),
        )
        val modules = mapOf(
            "Reverse.kt" to reverseModule(),
            "Child.kt" to childModule(packageName = "catalog", mode = "PARAMETER_WITH_DEFAULT"),
        )

        val result = processSource(
            source = source,
            additionalSources = modules,
            workingDirectory = workingDirectory,
        )

        assertOverloadConflict(result = result, path = path)
        assertFalse(actual = output.exists())
    }

    /**
     * Checks that the registered default remains callable when the reverse overload is inapplicable.
     */
    private fun assertOptionalCall(reverse: String) {
        val source = parentModule(mappers = "catalog.Child::class", extraProperty = ", val code: Int = 0")
        val modules = mapOf(
            "Reverse.kt" to reverse,
            "Child.kt" to childModule(packageName = "catalog", mode = "PARAMETER_WITH_DEFAULT"),
        )

        val code = generate(source = source, modules = modules)

        assertContains(charSequence = code, other = "import catalog.asItem")
        assertContains(charSequence = code, other = "item.asItem()")
    }

    /**
     * Checks the same diagnostic for conflicts discovered in the first round or a later round.
     */
    private fun assertOverloadConflict(result: ProcessingResult, path: String = "Order.item") {
        assertEquals(expected = KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, actual = result.exitCode)
        val message = result.errors.single()
        assertContains(charSequence = message, other = "Conflicting nested mapper overload")
        assertContains(charSequence = message, other = "Property: $path")
        assertContains(charSequence = message, other = "catalog.Child.map")
        assertContains(charSequence = message, other = "catalog.Reverse.map")
        assertContains(charSequence = message, other = "automatic reverse")
        assertContains(charSequence = message, other = ".asItem(Int)")
        assertContains(charSequence = message, other = ".asItem()")
        assertContains(charSequence = message, other = "@AutoConverter")
    }

    /**
     * Adds a zero-argument overload through the automatic reverse direction.
     */
    private fun reverseModule(
        type: String = "String",
        context: String = "",
        moduleAnnotation: String = "@AutoMapperModule",
        signature: String = "map(item: Item<$type>): ItemDto<$type>",
    ): String = """
        package catalog

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule
        import orders.Item
        import orders.ItemDto

        $moduleAnnotation
        interface Reverse {

            @AutoMapper
            $context
            fun $signature
        }
        """

    /**
     * Generated consumer file shared by the import and failed-generation assertions.
     */
    private val output: Path
        get() = workingDirectory.resolve("output/kotlin/orders/OrderDtoMapper.kt")

    /**
     * Runs the processor and reads the consumer only after successful generation.
     */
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

    /**
     * Varies the nested property type while keeping the same item and order declarations.
     */
    private fun orderModels(
        extraProperty: String = "",
        sourceType: String = "ItemDto<String>",
        targetType: String = "Item<String>",
    ): String = """
        data class ItemDto<T>(val id: T)
        data class Item<T>(val id: T$extraProperty)
        data class OrderDto(val item: $sourceType)
        data class Order(val item: $targetType)
        """

    /**
     * Builds the consumer source. A later-round consumer can reuse models declared in the first round.
     */
    private fun parentModule(
        context: String = "",
        mappers: String? = null,
        extraProperty: String = "",
        signature: String = "map(dto: OrderDto): Order",
        annotation: String = "@AutoMapper(reversible = false)",
        models: String = orderModels(extraProperty = extraProperty),
    ): String = """
        package orders

        import io.github.jacksever.automapper.annotation.AutoMapper
        import io.github.jacksever.automapper.annotation.AutoMapperModule

        $models

        @AutoMapperModule${mappers?.let { classes -> "(mappers = [$classes])" }.orEmpty()}
        interface Parent {

            $annotation
            $context
            fun $signature
        }
        """

    /**
     * Builds a one-way provider with configurable context and runtime parameter requirements.
     */
    private fun childModule(
        packageName: String,
        context: String = "",
        mode: String? = null,
        moduleAnnotation: String = "@AutoMapperModule",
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

            $moduleAnnotation
            interface Child {

                @AutoMapper(reversible = false$defaults)
                $context
                fun $signature
            }
            """
    }
}
