---
title: List, set, and mutable collection mapping
description: Map Kotlin lists and sets with element conversions and custom converters. Understand mutable targets, duplicate removal, allocations, and reference sharing.
---

# Collection mapping

AutoMapper supports property conversions between Kotlin `List`, `Set`, `MutableList`, and `MutableSet`. Element conversions use the same supported primitive, object-mapper, and custom-converter rules as other properties. For key/value containers, see [Map and MutableMap mapping](maps.md).

## Convert elements and choose a container

=== "Declaration"

    ```kotlin
    data class Batch(val ids: List<Int>)
    data class BatchDto(val ids: MutableSet<Long>)

    @AutoMapperModule
    internal interface BatchMapperModule {

        @AutoMapper(reversible = false)
        fun batchMapper(source: Batch): BatchDto
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun Batch.asBatchDto(): BatchDto = BatchDto(
        ids = ids.mapTo(mutableSetOf()) { value -> value.toLong() },
    )
    ```

=== "Usage"

    ```kotlin
    val result = Batch(ids = listOf(1, 1, 2)).asBatchDto()
    check(result.ids == mutableSetOf(1L, 2L))
    result.ids.add(3L)
    ```

Mapping to a set removes duplicates according to equality **after conversion**. Do not expect a list-to-set-to-list round trip to restore duplicate elements.

## Allocation and shared references

| Situation                                                        | Current behavior                                            |
|------------------------------------------------------------------|-------------------------------------------------------------|
| Compatible property assignment with no needed element conversion | May reuse the original container reference                  |
| Read-only source to a requested mutable target                   | Creates a mutable copy                                      |
| Element conversion to a mutable target                           | Uses `mapTo(mutableListOf())` or `mapTo(mutableSetOf())`    |
| Element conversion to a read-only list target                    | Uses `map`                                                  |
| Conversion to a read-only set requiring transformation           | Uses `map` followed by `toSet`                              |
| Registered converter for the whole property                      | Uses that converter; its implementation controls allocation |

The mutable `mapTo` path fills the destination directly without first constructing an intermediate mapped list. Read-only set transformations currently can use an intermediate list. These are implementation details to help you inspect generated code, not a zero-allocation guarantee.

Kotlin read-only collections do not imply immutability. If a compatible mutable source is assigned directly, later mutations can be visible through both models. Use a [converter](../advanced/custom-type-conversion.md) if a defensive copy is required.

## Custom element converters

Register an ordinary converter for the element pair; it will also be considered within supported collections:

```kotlin
object IdentifierConverter {

    @AutoConverter
    fun encode(value: Int): String = "id:$value"
}
```

With this converter registered, `List<Int>` can map to `List<String>`. Converters can also transform elements whose source and target types are equal, for example to normalize strings.

A matching whole-property converter is selected before built-in collection mapping. Register `List<A> -> List<B>` when you need batch logic such as filtering, sorting, or validation rather than independent element conversion.

## Nested and nullable elements

Supported collection conversions are resolved recursively, including nested lists and substituted [generic arguments](../advanced/generic-mapping.md#collection-element-types). Custom model elements require an accessible matching extension or converter, just like non-collection object properties.

Null containers and null elements are handled separately. A required target element can still trigger a non-null assertion. Property defaults do not supply per-element fallbacks; see [nullability](nullability.md#containers-and-elements-have-separate-nullability).

## Other collection types

Map key/value transformations are covered separately in [map mapping](maps.md). Do not assume automatic element mapping for `Sequence`, `Array`, primitive arrays, arbitrary collection implementations, or every subtype of `Collection`. Compatible values may be assigned directly; unsupported transformations require a custom converter.

For large collections, inspect the generated code and measure with your workload before making performance claims.
