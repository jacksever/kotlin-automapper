---
title: Kotlin Map and MutableMap mapping
description: Generate Kotlin Map and MutableMap property conversions with independent key and value mapping, custom converters, nullable entries, generics, and collision rules.
---

# Map and MutableMap mapping

Map properties can convert **keys, values, or both**. AutoMapper uses the same primitive conversions, registered converters, and nested mapping extensions as other properties. Read-only and mutable target interfaces are supported, including maps nested inside lists or other maps.

## Choose an example

Each declaration and usage pair is independent. Put the declarations in one package, build with KSP, and call the generated extensions from a function or test in that package. Import the extensions when calling them from another package.

| Your task                            | Example                                                                                                                |
|--------------------------------------|------------------------------------------------------------------------------------------------------------------------|
| Convert keys and values together     | [Basic conversion](#convert-keys-and-values)                                                                           |
| Change just one component            | [Keys only](#convert-only-keys) or [values only](#convert-only-values)                                                 |
| Make the result mutable              | [Mutable copy](#copy-a-read-only-map-to-a-mutable-target)                                                              |
| Convert domain-specific keys         | [Registered key converter](#register-a-key-converter)                                                                  |
| Use caller-owned settings            | [Contextual converters](#context-aware-key-and-value-converters)                                                       |
| Filter entries or apply batch logic  | [Whole-map converter](#convert-a-whole-map)                                                                            |
| Replace a null map                   | [Runtime fallback](#provide-a-runtime-map-fallback)                                                                    |
| Preserve or replace null entries     | [Nullable entries](#preserve-nullable-keys-and-values) and [nullable-input converter](#convert-null-values-explicitly) |
| Reuse a converter for generic values | [Generic values](#convert-generic-map-values)                                                                          |
| Convert models stored in a map       | [Nested objects](#map-nested-object-values)                                                                            |
| Convert nested containers            | [Map of lists](#convert-nested-containers)                                                                             |

## Convert keys and values

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Inventory(val quantities: Map<String, Int>)
    data class InventoryDto(val quantities: MutableMap<Int, Long>)

    @AutoMapperModule
    internal interface InventoryMapperModule {

        @AutoMapper(reversible = false)
        fun inventoryMapper(source: Inventory): InventoryDto
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun Inventory.asInventoryDto(): InventoryDto = InventoryDto(
        quantities = quantities.entries.associateTo(mutableMapOf()) { (key, value) ->
            key.toInt() to value.toLong()
        },
    )
    ```

=== "Usage"

    ```kotlin
    val source = Inventory(quantities = linkedMapOf("01" to 10, "1" to 20, "2" to 30))
    val target = source.asInventoryDto()

    check(value = target.quantities == mapOf(1 to 20L, 2 to 30L))
    target.quantities[3] = 40L
    check(value = source.quantities.size == 3)
    ```

The keys use `String.toInt()` and the values use `Int.toLong()`. Key parsing can throw, just as it would in hand-written Kotlin. Reverse generation is disabled because distinct string keys can become the same integer key.

## Convert only keys or only values

The two components are resolved independently. An already compatible component stays unchanged unless a registered converter applies to it.

### Convert only keys

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class KeySource(val items: Map<Int, String>)
    data class KeyTarget(val items: Map<Long, String>)

    @AutoMapperModule
    internal interface KeyMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: KeySource): KeyTarget
    }
    ```

=== "Usage"

    ```kotlin
    val source = KeySource(items = mapOf(1 to "one"))
    val target = source.asKeyTarget()

    check(value = target.items == mapOf(1L to "one"))
    ```

The generated assignment uses `items.mapKeys { (key, _) -> key.toLong() }`; the string values are retained.

### Convert only values

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class PriceSource(val prices: Map<String, Int>)
    data class PriceTarget(val prices: Map<String, Long>)

    @AutoMapperModule
    internal interface PriceMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: PriceSource): PriceTarget
    }
    ```

=== "Usage"

    ```kotlin
    val source = PriceSource(prices = mapOf("book" to 1200))
    val target = source.asPriceTarget()

    check(value = target.prices == mapOf("book" to 1200L))
    ```

The generated assignment uses `prices.mapValues { (_, value) -> value.toLong() }`; the string keys are retained.

## Collisions and iteration order

!!! warning "The last source entry wins when converted keys collide"

    `"01"` and `"1"` both convert to `1`. The later entry in source iteration order supplies the resulting value. This also applies when a custom converter normalizes different keys to the same value or returns a nullable key whose value is null.

The result follows source iteration order; no sorting is introduced. This behavior follows Kotlin's [association operations](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/associate-to.html). Reverse mapping cannot reconstruct entries that were overwritten. If collisions must be rejected or values grouped, register a whole-map converter with that policy.

## Assignment, copying, and mutability

The table assumes no registered whole-map converter overrides the property:

| Source declaration                               | Target declaration              | Behavior                                                                    |
|--------------------------------------------------|---------------------------------|-----------------------------------------------------------------------------|
| `Map<K, V>`                                      | Compatible `Map<K, V>`          | Preserves the reference if no entry converter is needed                     |
| `Map<K, V>`                                      | `MutableMap<K, V>`              | Creates a mutable copy, even if the source happens to be mutable at runtime |
| `MutableMap<K, V>`                               | Compatible `Map<K, V>`          | Can expose the same instance through a read-only reference                  |
| `MutableMap<K, V>`                               | Compatible `MutableMap<K, V>`   | Preserves the reference if no entry converter is needed                     |
| Map with converted keys or values                | `Map` or `MutableMap`           | Creates a result with converted entries                                     |
| Map whose type arguments require a new container | Compatible target map interface | Creates a copy; compatible entry objects can still share references         |

Copies are shallow unless an entry conversion creates a new object. Read-only `Map` does not mean immutable. Converting to a mutable target does not deep-copy its values.

### Copy a read-only map to a mutable target

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class LabelsSource(val labels: Map<Int, String>)
    data class LabelsTarget(val labels: MutableMap<Int, String>)

    @AutoMapperModule
    internal interface LabelsMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: LabelsSource): LabelsTarget
    }
    ```

=== "Usage"

    ```kotlin
    val source = LabelsSource(labels = mapOf(1 to "one"))
    val target = source.asLabelsTarget()

    target.labels[2] = "two"

    check(value = target.labels == mapOf(1 to "one", 2 to "two"))
    check(value = source.labels == mapOf(1 to "one"))
    check(value = target.labels !== source.labels)
    ```

No entry conversion is needed here, so the generated assignment uses `labels.toMutableMap()`. The map container is independent; its values are not deep-copied.

### Generated operations and allocation

- Value-only conversion uses `mapValues` or `mapValuesTo`.
- Key-only conversion uses `mapKeys` or `mapKeysTo`.
- Conversion of both components uses `entries.associate` or `entries.associateTo`.
- Copying without entry conversion uses `toMap()` or `toMutableMap()` when a new container is required.

Key/value transformation fills one result map without constructing an intermediate mapped list or a second transformed map. Association of both components can create temporary `Pair` objects for entries. This is not a zero-allocation guarantee; inspect generated code and measure with your workload when allocation matters.

## Custom converters and context dependencies

Converters are selected independently for each key and each value. Register a converter for the corresponding type pair, just as for an ordinary property. Generic converters and [context dependencies](../advanced/context-parameters.md) work for both components. Required opt-ins from used converters are propagated to the generated mapper.

### Register a key converter

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.AutoConverter

    data class ProductCode(val raw: String)
    data class ProductStock(val items: Map<ProductCode, Int>)
    data class ProductStockDto(val items: Map<String, Long>)

    object ProductCodeConverter {

        @AutoConverter
        fun encode(value: ProductCode): String = value.raw
    }

    @AutoMapperModule(converters = [ProductCodeConverter::class])
    internal interface ProductStockMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: ProductStock): ProductStockDto
    }
    ```

=== "Usage"

    ```kotlin
    val source = ProductStock(items = mapOf(ProductCode(raw = "A-1") to 2))
    val target = source.asProductStockDto()

    check(value = target.items == mapOf("A-1" to 2L))
    ```

Registering the owner makes `ProductCode -> String` available for keys. The values still use the built-in `Int -> Long` conversion.

A matching whole-map converter takes priority over key/value mapping. Use one for filtering, aggregation, collision validation, or other batch logic. Its implementation controls copying and mutability; it can also accept a nullable map directly. See [converter selection](../advanced/custom-type-conversion.md#how-converters-are-selected).

!!! note "Converter selection is based on types"

    A registered `String -> String` normalizer can apply to both keys and values of `Map<String, String>`, even though the container type is unchanged. Register only the rules intended for that mapping, or use distinct domain types or a whole-map converter when keys and values need different policies.

### Context-aware key and value converters

Declare the dependency on the mapper method as well as on the converter functions. The caller supplies one settings instance for both entry components:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.AutoConverter

    data class ExternalCode(val raw: String)
    data class StockCount(val amount: Int)
    data class MappingSettings(val prefix: String, val multiplier: Long)
    data class StockSource(val items: Map<ExternalCode, StockCount>)
    data class StockTarget(val items: Map<String, Long>)

    object StockConverter {

        @AutoConverter
        context(settings: MappingSettings)
        fun encodeKey(value: ExternalCode): String = "${settings.prefix}${value.raw}"

        @AutoConverter
        context(settings: MappingSettings)
        fun encodeValue(value: StockCount): Long = value.amount.toLong() * settings.multiplier
    }

    @AutoMapperModule(converters = [StockConverter::class])
    internal interface StockMapperModule {

        @AutoMapper(reversible = false)
        context(settings: MappingSettings)
        fun map(source: StockSource): StockTarget
    }
    ```

=== "Usage"

    ```kotlin
    val settings = MappingSettings(prefix = "sku:", multiplier = 2L)
    val source = StockSource(items = mapOf(ExternalCode(raw = "A") to StockCount(amount = 3)))

    val target = with(receiver = settings) { source.asStockTarget() }

    check(value = target.items == mapOf("sku:A" to 6L))
    ```

The generated extension retains `context(settings: MappingSettings)`. It passes the available context to the two converters; it does not construct settings or infer new mapper dependencies.

### Convert a whole map

Use a whole-property converter when the operation filters entries instead of converting them independently. This example fills one result map and discards non-positive quantities:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.AutoConverter

    data class SelectedItemsSource(val items: Map<String, Int>)
    data class SelectedItemsTarget(val items: Map<String, Long>)

    object PositiveItemsConverter {

        @AutoConverter
        fun convert(value: Map<String, Int>): Map<String, Long> = buildMap {
            value.forEach { (key, quantity) ->
                if (quantity > 0) {
                    put(key = key, value = quantity.toLong())
                }
            }
        }
    }

    @AutoMapperModule(converters = [PositiveItemsConverter::class])
    internal interface SelectedItemsMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: SelectedItemsSource): SelectedItemsTarget
    }
    ```

=== "Usage"

    ```kotlin
    val source = SelectedItemsSource(items = mapOf("available" to 2, "empty" to 0))
    val target = source.asSelectedItemsTarget()

    check(value = target.items == mapOf("available" to 2L))
    ```

The generated mapper calls `PositiveItemsConverter.convert(items)` for the property. Built-in entry conversion is bypassed, so the converter controls the filtering policy.

## Nullable maps, keys, and values

These are separate contracts:

| Declaration    | What can be null               |
|----------------|--------------------------------|
| `Map<K, V>?`   | The entire property            |
| `Map<K?, V>`   | Individual keys                |
| `Map<K, V?>`   | Individual values              |
| `Map<K?, V?>?` | The property, keys, and values |

Nullable entries use the same safe-call and converter rules as other values. A nullable-input converter can receive null directly. A nullable value mapped to a required key or value without a suitable converter can throw through a generated `!!`.

[Default values](../advanced/default-values.md) apply to the **whole target property**. For example, a null source map can use a runtime fallback of type `Map<Long, Long>`. An empty map remains empty and does not trigger a fallback. A fallback does not replace individual null entries or catch conversion exceptions. Use entry converters for per-entry null policies.

The rules also apply to `MutableMap`. A runtime mutable-map fallback is used by reference; it is not copied automatically.

### Provide a runtime map fallback

The fallback parameter is added to the generated extension. The declaration still has one ordinary source parameter:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue
    import io.github.jacksever.automapper.annotation.DefaultValueSource

    data class OptionalInventory(val items: Map<Int, Int>?)
    data class RequiredInventory(val items: Map<Long, Long>)

    @AutoMapperModule
    internal interface RequiredInventoryMapperModule {

        @AutoMapper(
            reversible = false,
            defaultValues = [DefaultValue(property = "items", source = DefaultValueSource.PARAMETER)],
        )
        fun map(source: OptionalInventory): RequiredInventory
    }
    ```

=== "Usage"

    ```kotlin
    val fallback = mapOf(7L to 8L)
    val missing = OptionalInventory(items = null).asRequiredInventory(items = fallback)
    val empty = OptionalInventory(items = emptyMap()).asRequiredInventory(items = fallback)

    check(value = missing.items === fallback)
    check(value = empty.items.isEmpty())
    ```

To use an inline empty-map fallback instead, declare `DefaultValue(property = "items", value = "emptyMap()")`. The [default value guide](../advanced/default-values.md) covers optional runtime parameters too.

### Preserve nullable keys and values

Both components can stay nullable while their present values are converted:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class OptionalEntriesSource(val items: Map<Int?, Int?>)
    data class OptionalEntriesTarget(val items: Map<Long?, Long?>)

    @AutoMapperModule
    internal interface OptionalEntriesMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: OptionalEntriesSource): OptionalEntriesTarget
    }
    ```

=== "Usage"

    ```kotlin
    val source = OptionalEntriesSource(items = mapOf(null to null, 1 to 2))
    val target = source.asOptionalEntriesTarget()

    check(value = target.items == mapOf(null to null, 1L to 2L))
    ```

The map is still non-nullable in this declaration. Add `?` to the property types if the entire map may also be null.

### Convert null values explicitly

A nullable-input converter can turn individual null values into a non-null representation. This policy belongs to the entry converter rather than a default for the whole map:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.AutoConverter

    data class OptionalQuantitySource(val quantities: Map<String, Int?>)
    data class QuantityTextTarget(val quantities: Map<String, String>)

    object QuantityTextConverter {

        @AutoConverter
        fun encode(value: Int?): String = value?.toString() ?: "unknown"
    }

    @AutoMapperModule(converters = [QuantityTextConverter::class])
    internal interface QuantityTextMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: OptionalQuantitySource): QuantityTextTarget
    }
    ```

=== "Usage"

    ```kotlin
    val source = OptionalQuantitySource(quantities = mapOf("book" to null, "pen" to 2))
    val target = source.asQuantityTextTarget()

    check(value = target.quantities == mapOf("book" to "unknown", "pen" to "2"))
    ```

`QuantityTextConverter.encode` receives null directly; the generated code does not skip it with a safe call.

## Generic, projected, and nested maps

Open signatures preserve key and value arguments, for example `Source<K, V> -> Target<K, V>` with `Map<K, V>` properties. Type aliases and inherited generic property types are resolved before entry conversion. Compatible target projections are supported when the generated result is assignable to the requested map type.

Star-projected source arguments can be read through the built-in map parameter's nullable upper bound: a key of `Map<*, Int>` is treated as `Any?`. This permits value conversion while preserving keys; it does not invent a conversion from `Any?` to an unrelated concrete type.

Nested combinations use the same conversion rules recursively, including:

- `Map<Int, List<Int?>> -> Map<Long, MutableList<Long?>>`.
- `List<Map<Int, Int>?> -> List<MutableMap<Long, Long>?>`.
- `Map<Int, Map<Int, Int>?> -> Map<Long, Map<Long, Long>?>`.

Custom object keys and values need an accessible corresponding mapping extension or a registered converter. Their use as keys does not bypass equality or hashing: collisions are determined by the converted key objects.

### Convert generic map values

The converter handles each `Envelope<T>`, while keys use the built-in numeric conversion:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.AutoConverter

    data class Envelope<T>(val payload: T)
    data class GenericSource<T>(val items: Map<Int, Envelope<T>>)
    data class GenericTarget(val items: Map<Long, String>)

    object EnvelopeConverter {

        @AutoConverter
        fun <T> encode(value: Envelope<T>): String = value.payload.toString()
    }

    @AutoMapperModule(converters = [EnvelopeConverter::class])
    internal interface GenericMapperModule {

        @AutoMapper(reversible = false)
        fun <T> map(source: GenericSource<T>): GenericTarget
    }
    ```

=== "Usage"

    ```kotlin
    val source = GenericSource(items = mapOf(1 to Envelope(payload = "hello")))
    val target = source.asGenericTarget()
    val nullable = GenericSource<String?>(items = mapOf(2 to Envelope(payload = null))).asGenericTarget()

    check(value = target.items == mapOf(1L to "hello"))
    check(value = nullable.items == mapOf(2L to "null"))
    ```

The generated extension retains `<T>` from `GenericSource<T>`. This converter deliberately formats a null payload as the string `"null"`; the surrounding map value itself is non-null.

### Map nested object values

Declare the nested mapping explicitly. Both the containing map and its values can then map in either direction:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Product(val id: Int)
    data class ProductDto(val id: Long)
    data class Catalog(val products: Map<String, Product>)
    data class CatalogDto(val products: Map<String, ProductDto>)

    @AutoMapperModule
    internal interface CatalogMapperModule {

        @AutoMapper
        fun productMapper(source: Product): ProductDto

        @AutoMapper
        fun catalogMapper(source: Catalog): CatalogDto
    }
    ```

=== "Usage"

    ```kotlin
    val source = Catalog(products = mapOf("book" to Product(id = 7)))
    val target = source.asCatalogDto()
    val restored = target.asCatalog()

    check(value = target.products == mapOf("book" to ProductDto(id = 7L)))
    check(value = restored == source)
    ```

The generated map assignment calls `value.asProductDto()` for each value. The reverse direction calls `value.asProduct()`; no converter registration is needed for these structural model mappings.

### Convert nested containers

Each level applies its own container and element rules. Here the outer keys change type and each inner list becomes mutable:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class NestedSource(val items: Map<Int, List<Int?>>)
    data class NestedTarget(val items: Map<Long, MutableList<Long?>>)

    @AutoMapperModule
    internal interface NestedMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: NestedSource): NestedTarget
    }
    ```

=== "Usage"

    ```kotlin
    val source = NestedSource(items = mapOf(1 to listOf(2, null)))
    val target = source.asNestedTarget()

    target.items.getValue(key = 1L).add(element = 3L)

    check(value = target.items[1L] == listOf(2L, null, 3L))
    check(value = source.items[1] == listOf(2, null))
    ```

The converted lists are independent of the source lists. This does not imply deep copying when inner values are already compatible and no conversion is needed.

## Supported boundaries

Automatic transformations handle properties declared using the supported `Map` and `MutableMap` interfaces. A concrete implementation can still be assigned when its type is compatible, but arbitrary implementations, sorted maps, and comparator preservation do not have a general construction strategy. Use a converter when the concrete map type or ordering policy is part of the contract.

Map-to-list and list-to-map transformations require a converter. `@AutoMapper` root declarations still use data-class, enum, or sealed pairs; wrap maps in model properties or use an ordinary function for a standalone container transformation.
