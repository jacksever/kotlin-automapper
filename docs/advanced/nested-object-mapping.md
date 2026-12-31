---
title: Nested objects and delegated properties
description: Complete Kotlin nested mapping examples for existing properties, flat-to-nested constructors, context forwarding, explicit runtime arguments, and interface delegation.
---

# Nested objects and delegated properties

If `User` has an `address`, map that object. If it only has `city`, AutoMapper can build a required `AddressDto` from the flat fields.

<div class="example-index" id="choose-an-example" markdown>

??? abstract "Browse nested mapping examples"

    - **Structure**
        - [Nested properties](#convert-an-existing-nested-property)
        - [Different mapper packages](#mappers-in-different-packages)
        - [Overloaded extensions](#select-an-overload-explicitly)
        - [Flat fields](#construct-a-missing-nested-target-from-flat-properties)
    - **Inputs**
        - [Context](#pass-context-to-a-nested-mapper)
        - [Runtime parameters](#supply-nested-runtime-arguments-explicitly)
        - [Delegation](#mapping-with-interface-delegation-by)

</div>

## Convert an existing nested property

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Address(val city: String)
    data class AddressDto(val city: String)

    data class User(val address: Address)
    data class UserDto(val address: AddressDto)

    @AutoMapperModule
    internal interface UserMapperModule {

        @AutoMapper
        fun userMapper(source: User): UserDto

        @AutoMapper
        fun addressMapper(source: Address): AddressDto
    }
    ```

=== "Generated extensions"

    ```kotlin
    internal fun User.asUserDto(): UserDto = UserDto(
        address = address.asAddressDto(),
    )

    internal fun UserDto.asUser(): User = User(
        address = address.asAddress(),
    )
    ```

=== "Usage"

    ```kotlin
    val source = User(address = Address(city = "Oslo"))

    val target = source.asUserDto()
    val restored = target.asUser()

    check(value = target.address == AddressDto(city = "Oslo"))
    check(value = restored == source)
    ```

## Mappers in different packages

Mappers in the **same package** work together automatically. For a mapper in another package, list its module in `@AutoMapperModule(mappers = [AddressMapperModule::class])` on the caller. This option is available from **0.14.0**.

Here, `UserMapperModule` in `users` uses `AddressMapperModule` in `addresses`. Both modules compile together. Their models live in a third package.

=== "Models"

    ```kotlin title="models/Models.kt"
    package models

    data class Address(val city: String)
    data class AddressDto(val city: String)

    data class User(val address: Address)
    data class UserDto(val address: AddressDto)
    ```

=== "Address mapper"

    ```kotlin title="addresses/AddressMapperModule.kt"
    package addresses

    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import models.Address
    import models.AddressDto

    @AutoMapperModule
    internal interface AddressMapperModule {

        @AutoMapper
        fun map(source: Address): AddressDto
    }
    ```

=== "User mapper"

    ```kotlin title="users/UserMapperModule.kt"
    package users

    import addresses.AddressMapperModule
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import models.User
    import models.UserDto

    @AutoMapperModule(mappers = [AddressMapperModule::class])
    internal interface UserMapperModule {

        @AutoMapper
        fun map(source: User): UserDto
    }
    ```

=== "Usage"

    ```kotlin title="app/Main.kt"
    package app

    import models.Address
    import models.AddressDto
    import models.User
    import users.asUser
    import users.asUserDto

    fun main() {
        val user = User(address = Address(city = "Oslo"))
        val dto = user.asUserDto()

        check(dto.address == AddressDto(city = "Oslo"))
        check(dto.asUser() == user)
    }
    ```

The generated `UserMapper.kt` imports `addresses.asAddressDto` and `addresses.asAddress`. Your application only imports the user extensions it calls. The same lookup applies to [collection elements](../guides/collections.md#map-model-elements-with-generated-extensions), [map keys and values](../guides/maps.md#map-nested-object-values) and nullable properties.

### Which mapper is called?

1. **Check converters first.** An applicable [registered converter](custom-type-conversion.md#define-and-register-a-converter) takes priority. Otherwise, AutoMapper assigns compatible values directly, which can [preserve object identity](../guides/data-classes.md#object-identity-and-copying).
2. **Look in `mappers`.** For a nested call, the source and target classes must match, including compatible type arguments. You must be able to call the extension without explicit arguments, and its [context](#pass-context-to-a-nested-mapper) must be available. Use an adapter for [required runtime arguments](#supply-nested-runtime-arguments-explicitly).
3. **Fall back to the caller’s package.** If no registration matches, Kotlin looks for a local extension, including one you wrote yourself. If none applies, the call fails to compile.

If several registered mappings match, KSP reports `Ambiguous nested mapping` with the property path and candidate methods. Starting with **0.15.0**, this includes candidates in the same package. Keep only the intended mapping or [select an overload explicitly](#select-an-overload-explicitly).

Each module uses its own mapper and converter registrations. To call an extension from a compiled dependency, import it in a registered converter. On 0.13.0, use the same adapter or keep the mapper declarations together.

For nullable properties, see [how a safe call preserves a null value](../guides/nullability.md#map-a-nullable-nested-object).

!!! note "Which packages qualify for nested mapping?"

    AutoMapper treats `kotlindemo.model`, `kotlinshop.domain` and `kotlinx.*` like any other model package. For example, an `Address` in `kotlindemo.model` can use the same `asAddressDto()` extension shown above.

    Only `kotlin` and its subpackages, such as `kotlin.time`, are excluded by the package check. AutoMapper skips the nested extension call if either type belongs to these packages. It also skips automatic construction of a missing target of such a type. Direct assignment, built-in conversions and registered converters still apply.

!!! warning "Model members can intercept nested mapping calls"

    If `Address` already declares an applicable `asAddressDto()` member, Kotlin can select it instead of the generated extension. A shadowing warning on the address mapper does not rewrite the outer mapping. Use a registered converter that imports the generated extension with an alias; see the [complete nested selection example](../reference/generated-code.md#model-members-shadowing-extensions).

### Select an overload explicitly

Suppose you expect `order.item.tag` to be `"chosen"`, but `dto.asItem()` returns an item tagged `"base"`. Even if you register only `Preferred`, the import `catalog.asItem` brings both overloads into scope.

- `Preferred` generates `ItemDto.asItem(tag: String = "chosen")`.
- `Reverse` generates `ItemDto.asItem()` automatically for the reverse direction. It uses the constructor default `"base"`.

Kotlin prefers the second overload for `dto.asItem()` because it uses fewer default arguments. An import alias still brings both overloads into scope.

Starting with **0.15.0**, AutoMapper reports `Conflicting nested mapper overload` when it cannot guarantee that Kotlin will call the registered mapper. The diagnostic identifies the property, the selected mapper and the competing overloads.

**Pass `tag` explicitly** in a converter to keep both overloads. Here, `ItemAdapter` calls `asItem` directly, so `Orders` needs only the converter. The same approach works for list elements, map keys and map values.

=== "Item mappers"

    ```kotlin title="catalog/Items.kt"
    package catalog

    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue
    import io.github.jacksever.automapper.annotation.DefaultValueSource

    data class ItemDto(val id: Int)
    data class Item(val id: Int, val tag: String = "base")

    @AutoMapperModule
    interface Preferred {

        @AutoMapper(
            reversible = false,
            defaultValues = [
                DefaultValue(
                    property = "tag",
                    value = "chosen",
                    source = DefaultValueSource.PARAMETER_WITH_DEFAULT,
                ),
            ],
        )
        fun map(source: ItemDto): Item
    }

    @AutoMapperModule
    interface Reverse {

        @AutoMapper
        fun map(source: Item): ItemDto
    }
    ```

=== "Order mapper and usage"

    ```kotlin title="checkout/Orders.kt"
    package checkout

    import catalog.Item
    import catalog.ItemDto
    import catalog.asItem
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class OrderDto(val item: ItemDto)
    data class Order(val item: Item)

    object ItemAdapter {

        @AutoConverter
        fun convert(source: ItemDto): Item = source.asItem(tag = "chosen")
    }

    @AutoMapperModule
    interface Orders {

        @AutoMapper(reversible = false, converters = [ItemAdapter::class])
        fun map(source: OrderDto): Order
    }

    fun example() {
        val dto = ItemDto(id = 1)
        val order = OrderDto(item = dto).asOrder()

        check(value = dto.asItem().tag == "base")
        check(value = order.item.tag == "chosen")
    }
    ```

## Construct a missing nested target from flat properties

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class FlatRecord(val id: Int, val description: String)
    data class Details(val id: Int, val description: String)
    data class NestedRecord(val details: Details)

    @AutoMapperModule
    internal interface RecordMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: FlatRecord): NestedRecord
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

=== "Usage"

    ```kotlin
    val source = FlatRecord(id = 7, description = "Notebook")
    val target = source.asNestedRecord()

    check(value = target.details == Details(id = 7, description = "Notebook"))
    ```

`FlatRecord` has no `details` property, so AutoMapper builds `Details` from **the same flat source**. This only happens for a required parameter. An explicit fallback, a Kotlin constructor default or a nullable parameter takes precedence.

!!! warning "Automatic construction is not arbitrary flattening"

    The reverse direction cannot automatically read `details.id` as a top-level `id`. Use `reversible = false`, expose readable delegated properties, or define a converter for the reverse transformation. String paths such as `"details.id"` are not supported property rules.

Outer `propertyMappings` and `defaultValues` are not automatically forwarded to this nested constructor step. Use constructor defaults or explicit nested conversion when a nested object needs its own policy. Registered converters and declared context dependencies remain available during construction.

### Which nested types can AutoMapper construct?

AutoMapper can call `Order.Details(id)` if `Details` is a regular nested class with an accessible primary constructor. Other declarations can require more than the fields in the source.

- An `abstract` or `sealed` class needs a concrete subtype. AutoMapper cannot choose one from flat fields alone.
- An `inner` class needs a specific outer instance. For example, `order.Details(id)` requires an `order` to create the object.

If the source already has a compatible `details` property, the mapper can pass that instance through unchanged. Otherwise, use a [converter](custom-type-conversion.md#define-and-register-a-converter) on a matching source property or supply a missing top-level parameter as a [runtime argument](default-values.md#required-runtime-values).

Starting with **0.15.0**, KSP points to the mapper method and names the parameter that needs a value. Here’s the diagnostic for `RecordMapperModule` if you declare `Details` as an abstract class in the `example` package.

```text
Cannot construct 'example.Details': an abstract class cannot be instantiated.
Mapper: RecordMapperModule.map
Mapping: FlatRecord -> NestedRecord
Property: NestedRecord.details
Hint: Select a concrete target class or write an explicit mapping function.
```

### Constructor visibility

When building a nested object from flat fields, AutoMapper checks the same [constructor and property access rules](../guides/data-classes.md#constructor-and-property-access) as for the root object. If a source field is inaccessible, the diagnostic shows the full target path, such as `Order.customer.id`.

| Kotlin primary constructor | Can the generated extension call it?                                                       |
|----------------------------|--------------------------------------------------------------------------------------------|
| `public`                   | Yes, if the class and its enclosing types are accessible.                                  |
| `internal`                 | Yes, within the same module. An ordinary consumer of a compiled dependency cannot call it. |
| `private` or `protected`   | No, the extension is a top-level function.                                                 |

A public inline extension also requires public API access. Within the same module, an internal constructor can use `@PublishedApi` if you intend to expose it to inline callers. This annotation does not grant another module access to the constructor.

For example, trying to construct an address with a private constructor from flat fields produces a KSP diagnostic on the mapper method.

```text
Cannot construct 'example.Address': the primary constructor is private and inaccessible from the generated file.
Mapper: MapperModule.map
Mapping: Source -> Target
Property: Target.address
Hint: Make the primary constructor accessible to the mapper or write an explicit mapping function.
```

If the model belongs to a library, supply an existing address or map a source property through a [converter](custom-type-conversion.md#define-and-register-a-converter) that calls the library's public factory. A constructor default or a nullable fallback also avoids the call. Each mapping direction is checked independently.

### Recursive constructor paths

A recursive model works when the mapper can supply a value that ends the chain. For example, mapping a flat source with only an `id` to the following target sets `next` to `null`:

```kotlin
data class Node(val id: Int, val next: Node?)
```

If `next` is required and has type `Node`, the mapper would have to construct another `Node` indefinitely. KSP reports `Recursive nested construction` at `Node.next`. Supply the missing value through a source property, a constructor default or a [runtime parameter](default-values.md).

The check applies to each constructor path separately. Two sibling properties can use the same type. A finite chain such as `Box<Box<Node>>` also works because each step has different type arguments.

Automatic construction allows **32 nested constructors per path**, excluding the root. This stops growing types such as `Chain<T>(val next: Chain<List<T>>)` even when no exact type repeats. For deeper models, supply a prebuilt nested value or split the mapping into smaller steps.

## Pass context to a nested mapper

Declare the dependency on **both** mapper methods. The outer extension's context stays in scope when it calls the nested extension; the caller supplies the dependency once for the outer call:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Address(val zone: Int)
    data class AddressDto(val zone: String)

    data class Profile(val address: Address?)
    data class ProfileDto(val address: AddressDto?)

    data class ZoneFormat(val prefix: String)

    object ZoneConverter {

        @AutoConverter
        context(format: ZoneFormat)
        fun encode(value: Int): String = "${format.prefix}$value"

        @AutoConverter
        context(format: ZoneFormat)
        fun decode(value: String): Int = value.removePrefix(prefix = format.prefix).toInt()
    }

    @AutoMapperModule
    internal interface ProfileMapperModule {

        @AutoMapper(converters = [ZoneConverter::class])
        context(format: ZoneFormat)
        fun addressMapper(source: Address): AddressDto

        @AutoMapper
        context(format: ZoneFormat)
        fun profileMapper(source: Profile): ProfileDto
    }
    ```

=== "Generated extensions"

    ```kotlin
    context(format: ZoneFormat)
    internal fun Profile.asProfileDto(): ProfileDto = ProfileDto(
        address = address?.asAddressDto(),
    )

    context(format: ZoneFormat)
    internal fun Address.asAddressDto(): AddressDto = AddressDto(
        zone = ZoneConverter.encode(value = zone),
    )
    ```

=== "Usage"

    ```kotlin
    val source = Profile(address = Address(zone = 7))
    val absent = Profile(address = null)

    val format = ZoneFormat(prefix = "zone:")
    val alternate = ZoneFormat(prefix = "region:")

    val target = with(receiver = format) { source.asProfileDto() }
    val restored = with(receiver = format) { target.asProfile() }
    val absentTarget = with(receiver = format) { absent.asProfileDto() }
    val alternateTarget = with(receiver = alternate) { source.asProfileDto() }

    check(value = target.address == AddressDto(zone = "zone:7"))
    check(value = restored == source)
    check(value = absentTarget.address == null)
    check(value = alternateTarget.address == AddressDto(zone = "region:7"))
    ```

Only the nested declaration registers `ZoneConverter`, because it owns the `Int -> String` conversion. The outer declaration maps `Address? -> AddressDto?` through the nested extension. It still needs to declare `ZoneFormat` so Kotlin can satisfy that extension's context requirement.

The generated reverse extensions retain the same declared context and use the registered reverse converter. A null nested object skips the nested call, but the outer signature still requires its context. Context arguments are resolved by type; parameter names do not route dependencies. AutoMapper does not add an undeclared outer context by inspecting nested calls. Kotlin checks those calls when compiling generated code. See [context parameters](context-parameters.md) for missing or ambiguous dependencies and generic contexts.

### Supply nested runtime arguments explicitly

Context dependencies are implicit Kotlin arguments. Generated runtime default parameters are ordinary arguments, and the outer object-mapping call does not automatically forward them. A converter adapter can supply a required nested argument explicitly:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue
    import io.github.jacksever.automapper.annotation.DefaultValueSource

    data class Address(val city: String)
    data class AddressDto(val city: String, val country: String)

    data class Profile(val address: Address)
    data class ProfileDto(val address: AddressDto)

    data class AddressPolicy(val country: String)

    object AddressConverter {

        @AutoConverter
        context(policy: AddressPolicy)
        fun encode(value: Address): AddressDto = value.asAddressDto(country = policy.country)
    }

    @AutoMapperModule
    internal interface ProfileMapperModule {

        @AutoMapper(
            reversible = false,
            defaultValues = [
                DefaultValue(property = "country", source = DefaultValueSource.PARAMETER),
            ],
        )
        fun addressMapper(source: Address): AddressDto

        @AutoMapper(reversible = false, converters = [AddressConverter::class])
        context(policy: AddressPolicy)
        fun profileMapper(source: Profile): ProfileDto
    }
    ```

=== "Usage"

    ```kotlin
    val source = Profile(address = Address(city = "Oslo"))
    val policy = AddressPolicy(country = "NO")

    val target = with(receiver = policy) { source.asProfileDto() }
    val direct = source.address.asAddressDto(country = "SE")

    check(value = target.address == AddressDto(city = "Oslo", country = "NO"))
    check(value = direct == AddressDto(city = "Oslo", country = "SE"))
    ```

The nested extension requires `country: String`. The adapter reads the caller-owned policy and passes `country` by name; the context itself does not populate the target property. A nested parameter with a Kotlin default can use that default when omitted, but an outer runtime value does not automatically override it. Use a converter adapter when the argument must come from the caller's dependency or another explicit rule.

## Mapping with interface delegation (`by`)

Delegation can expose a nested object's properties as readable properties on its wrapper:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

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
        fun map(source: ProductEntity): OnlineProduct
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun OnlineProduct.asProductEntity(): ProductEntity = ProductEntity(
        id = id,
        name = name,
        url = url,
    )
    ```

=== "Usage"

    ```kotlin
    val source = ProductEntity(id = "product-7", name = "Notebook", url = "/products/7")

    val target = source.asOnlineProduct()
    val restored = target.asProductEntity()

    check(value = target.id == "product-7")
    check(value = target.name == "Notebook")
    check(value = target.url == "/products/7")
    check(value = restored == source)
    ```

The forward mapping constructs `CoreProduct` from the flat `id` and `name`. The reverse mapping reads these properties through the delegated interface, along with `url`. It does not need to read the private backing `product` property.

## Choose the simplest model boundary

Use direct constructor mapping for structural differences, a separate nested mapper for an existing object, and a converter for transformations involving multiple rules or domain decisions. Context dependencies can flow through nested calls when declared on the relevant functions; ordinary runtime values need explicit wiring. Keep validation and graph traversal explicit for complex object graphs.
