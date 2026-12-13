---
title: Kotlin Map and MutableMap mapping
description: Generate Kotlin Map and MutableMap property conversions with independent key and value mapping, custom converters, nullable entries, generics, and collision rules.
---

# Map and MutableMap mapping

Map properties can convert **keys, values, or both**. AutoMapper uses the same primitive conversions, registered converters, and nested mapping extensions as other properties. Read-only and mutable target interfaces are supported, including maps nested inside lists or other maps.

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

### Generated operations and allocation

- Value-only conversion uses `mapValues` or `mapValuesTo`.
- Key-only conversion uses `mapKeys` or `mapKeysTo`.
- Conversion of both components uses `entries.associate` or `entries.associateTo`.
- Copying without entry conversion uses `toMap()` or `toMutableMap()` when a new container is required.

Key/value transformation fills one result map without constructing an intermediate mapped list or a second transformed map. Association of both components can create temporary `Pair` objects for entries. This is not a zero-allocation guarantee; inspect generated code and measure with your workload when allocation matters.

## Custom converters and context dependencies

Converters are selected independently for each key and each value. Register a converter for the corresponding type pair, just as for an ordinary property. Generic converters and [context dependencies](../advanced/context-parameters.md) work for both components. Required opt-ins from used converters are propagated to the generated mapper.

```kotlin
data class ProductCode(val raw: String)

object ProductCodeConverter {

    @AutoConverter
    fun encode(value: ProductCode): String = value.raw
}
```

With this owner registered, keys of `Map<ProductCode, Int>` can map to keys of `Map<String, Long>`. The values still use the built-in numeric conversion. The example uses `AutoConverter` from `io.github.jacksever.automapper.annotation`.

A matching whole-map converter takes priority over key/value mapping. Use one for filtering, aggregation, collision validation, or other batch logic. Its implementation controls copying and mutability; it can also accept a nullable map directly. See [converter selection](../advanced/custom-type-conversion.md#how-converters-are-selected).

!!! note "Converter selection is based on types"

    A registered `String -> String` normalizer can apply to both keys and values of `Map<String, String>`, even though the container type is unchanged. Register only the rules intended for that mapping, or use distinct domain types or a whole-map converter when keys and values need different policies.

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

## Generic, projected, and nested maps

Open signatures preserve key and value arguments, for example `Source<K, V> -> Target<K, V>` with `Map<K, V>` properties. Type aliases and inherited generic property types are resolved before entry conversion. Compatible target projections are supported when the generated result is assignable to the requested map type.

Star-projected source arguments can be read through the built-in map parameter's nullable upper bound: a key of `Map<*, Int>` is treated as `Any?`. This permits value conversion while preserving keys; it does not invent a conversion from `Any?` to an unrelated concrete type.

Nested combinations use the same conversion rules recursively, including:

- `Map<Int, List<Int?>> -> Map<Long, MutableList<Long?>>`.
- `List<Map<Int, Int>?> -> List<MutableMap<Long, Long>?>`.
- `Map<Int, Map<Int, Int>?> -> Map<Long, Map<Long, Long>?>`.

Custom object keys and values need an accessible corresponding mapping extension or a registered converter. Their use as keys does not bypass equality or hashing: collisions are determined by the converted key objects.

## Supported boundaries

Automatic transformations handle properties declared using the supported `Map` and `MutableMap` interfaces. A concrete implementation can still be assigned when its type is compatible, but arbitrary implementations, sorted maps, and comparator preservation do not have a general construction strategy. Use a converter when the concrete map type or ordering policy is part of the contract.

Map-to-list and list-to-map transformations require a converter. `@AutoMapper` root declarations still use data-class, enum, or sealed pairs; wrap maps in model properties or use an ordinary function for a standalone container transformation.
