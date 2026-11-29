---
title: Nested objects and delegated properties
description: Map flat Kotlin models into nested constructors, use generated extensions for nested properties, and read inherited or delegated interface properties correctly.
---

# Nested objects and delegated properties

Two different mechanisms can handle nested structures: converting a source property that already exists, and constructing a missing nested target from the current source's flat properties.

## Convert an existing nested property

```kotlin
data class Address(val city: String)
data class AddressDto(val city: String)

data class User(val address: Address)
data class UserDto(val address: AddressDto)

@AutoMapperModule
internal interface UserMapperModule {

    @AutoMapper
    fun addressMapper(source: Address): AddressDto

    @AutoMapper
    fun userMapper(source: User): UserDto
}
```

The generated `User.asUserDto()` calls `address.asAddressDto()`. The nested mapper is declared explicitly; the processor does not recursively invent every required mapper declaration.

Keep the needed extension accessible from the generated file. Declaring nested mappings in the same package is the simplest arrangement. Otherwise, use a registered converter that can call the desired mapping. The current object conversion path assumes the conventional `asTarget()` extension exists; a missing extension is detected by Kotlin compilation.

Compatible nested property types are assigned directly and may share references. See [object identity](../guides/data-classes.md#object-identity-and-copying).

## Construct a missing nested target from flat properties

=== "Declaration"

    ```kotlin
    data class FlatRecord(val id: Int, val description: String)
    data class Details(val id: Int, val description: String)
    data class NestedRecord(val details: Details)

    @AutoMapperModule
    internal interface RecordMapperModule {

        @AutoMapper(reversible = false)
        fun recordMapper(source: FlatRecord): NestedRecord
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun FlatRecord.asNestedRecord(): NestedRecord = NestedRecord(
        details = Details(
            id = id,
            description = description,
        ),
    )
    ```

This happens when the target's required `details` parameter has no matching source property and no earlier fallback applies. Its eligible custom class constructor is populated from **the same flat source**. A constructor default or nullable target parameter is resolved before this recursive construction.

!!! warning "Automatic construction is not arbitrary flattening"

    The reverse direction cannot automatically read `details.id` as a top-level `id`. Use `reversible = false`, expose readable delegated properties, or define a converter for the reverse transformation. String paths such as `"details.id"` are not supported property rules.

Outer `propertyMappings` and `defaultValues` are not automatically forwarded to this nested constructor step. Use constructor defaults or explicit nested conversion when a nested object needs its own policy. Recursive or otherwise unconstructible graphs should use explicit converters.

## Mapping with interface delegation (`by`)

Delegation can expose a nested object's properties as readable properties on its wrapper:

```kotlin
interface Product {
    val id: String
    val name: String
}

data class CoreProduct(
    override val id: String,
    override val name: String,
) : Product

data class OnlineProduct(
    private val product: CoreProduct,
    val url: String,
) : Product by product

data class ProductEntity(val id: String, val name: String, val url: String)

@AutoMapperModule
internal interface ProductMapperModule {

    @AutoMapper
    fun productMapper(source: ProductEntity): OnlineProduct
}
```

The forward mapping constructs `CoreProduct` from `id` and `name`. The reverse mapping reads the delegated `id` and `name` properties directly:

```kotlin
internal fun OnlineProduct.asProductEntity(): ProductEntity = ProductEntity(
    id = id,
    name = name,
    url = url,
)
```

This works because `id` and `name` are publicly exposed by the delegated interface. It does not require reading the private backing `product` property.

## Choose the simplest model boundary

Use direct constructor mapping for structural differences, a separate nested mapper for an existing object, and a converter for a transformation involving multiple rules or domain decisions. Keep validation and graph traversal explicit rather than relying on recursive constructor matching for complex object graphs.
