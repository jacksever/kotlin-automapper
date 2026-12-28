<p>
  <a href="https://jacksever.github.io/kotlin-automapper/#gh-light-mode-only">
    <img src="docs/assets/brand/readme-light.svg" alt="Kotlin AutoMapper — connected models, generated Kotlin" width="1120" height="240">
  </a>
  <a href="https://jacksever.github.io/kotlin-automapper/#gh-dark-mode-only">
    <img src="docs/assets/brand/readme-dark.svg" alt="Kotlin AutoMapper — connected models, generated Kotlin" width="1120" height="240">
  </a>
</p>

[![Maven Central](https://img.shields.io/maven-central/v/io.github.jacksever.automapper/annotation)](https://central.sonatype.com/artifact/io.github.jacksever.automapper/annotation)
[![Build and Test](https://github.com/jacksever/kotlin-automapper/actions/workflows/build-and-test.yml/badge.svg?branch=main)](https://github.com/jacksever/kotlin-automapper/actions/workflows/build-and-test.yml)
[![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?logo=kotlin)](https://kotlinlang.org/multiplatform/)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)

**Compile-time object and DTO mapping for Kotlin Multiplatform, Android and JVM.**

Kotlin AutoMapper uses Kotlin Symbol Processing (KSP) to generate type-safe extension functions. Declare the mapping from `UserDto` to `User` once and use it in both directions.

[Installation](#installation) · [Order example](#one-rename-four-functions) · [Mapping guides](#mapping-guides) · [Documentation](https://jacksever.github.io/kotlin-automapper/) · [Releases](https://github.com/jacksever/kotlin-automapper/releases)

## Quick start

```kotlin
import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule

data class User(val id: Long, val name: String)
data class UserDto(val id: Long, val name: String)

@AutoMapperModule
internal interface UserMapperModule {

    @AutoMapper
    fun map(source: UserDto): User
}

fun main() {
    val dto = UserDto(id = 7L, name = "Ada")
    val user = dto.asUser()

    check(user.asUserDto() == dto)
}
```

After [installation](#installation), save this as `src/main/kotlin/Main.kt` in a Kotlin/JVM module. Run `./gradlew build` and open `UserDtoMapper.kt` under `build/generated/ksp/` to see both functions. Run `main()` from your IDE to check the round trip. It finishes silently if the original DTO and the result match.

## Why Kotlin AutoMapper?

### Designed for Kotlin

- **Plain Kotlin models.** Keep mapping rules on an interface and call extensions directly on your DTOs, domain models, and entities.
- **Kotlin Multiplatform.** Call generated extensions from `commonMain` or generate them [per target](#kotlin-multiplatform).
- **Context parameters.** Pass a formatter or lookup service to a converter without adding it to your models.

### Built for real-world models

- **Bidirectional mapping.** [Rename a field once](#one-rename-four-functions) and use the rule in both directions. Choose [one-way mapping](#when-to-go-one-way) when the conversion loses information.
- **Nested and generic types.** Build nested objects from flat fields, map a `Page<T>`, or match enum entries and sealed variants by name.
- **Reusable converters.** Apply the same converter to a property, a list element, or a map key. Share converters across modules through compiled dependencies.
- **Explicit null handling.** Preserve nulls, choose a fallback, or supply a missing value when you call the mapper.

### Predictable by design

- **Build-time diagnostics.** KSP rejects misspelled property rules and conflicting mappings. If converters tie for the best match, it warns and uses the first of them.
- **No runtime mapping engine.** Generated Kotlin calls constructors and converters directly, without reflection.
- **Traceable code.** Step through a generated extension in your debugger and follow its KDoc link back to the mapper declaration.

## Installation

### JVM requirements

Starting with Kotlin AutoMapper **0.14.0**, the KSP processor requires **JDK 17+**. The JVM annotations target **Java 8**. Generated functions use your project's `jvmTarget`. [Version 0.13.0 requires JDK 21](https://jacksever.github.io/kotlin-automapper/setup/#compatibility-and-upgrades).

### Kotlin/JVM

Add these entries to `gradle/libs.versions.toml`, keeping any existing Kotlin or KSP aliases:

```toml
[versions]
kotlin = "2.4.21"
ksp = "2.3.16"
kotlin-automapper = "0.14.0"

[libraries]
kotlin-automapper-processor = { module = "io.github.jacksever.automapper:processor", version.ref = "kotlin-automapper" }
kotlin-automapper-annotation = { module = "io.github.jacksever.automapper:annotation", version.ref = "kotlin-automapper" }

[plugins]
kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
```

Apply KSP in the module that contains your mapper declarations. In `build.gradle.kts`, add the annotations to `implementation` and the processor to `ksp`.

```kotlin
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ksp)
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.kotlin.automapper.annotation)
    ksp(libs.kotlin.automapper.processor)
}
```

### Android

Keep your existing Android and Kotlin plugin setup and follow the [Android installation instructions](https://jacksever.github.io/kotlin-automapper/setup/#2-configure-the-module).

### Kotlin Multiplatform

**Where will you call the extensions?** You can declare the models and mapper interface in `commonMain` with either setup.

- **From shared code** — use [shared generation](https://jacksever.github.io/kotlin-automapper/platforms/kotlin-multiplatform/#generate-shared-mappers-for-commonmain) with `kspCommonMainMetadata`. Wire the generated directory and its producer into `commonMain`.
- **From platform code only** — configure [KSP per target](https://jacksever.github.io/kotlin-automapper/platforms/kotlin-multiplatform/#configure-the-targets-you-use), for example `kspJvm` or `kspIosArm64`. Target output alone is invisible to `commonMain`.

Choose one setup for the same declarations to avoid duplicate functions. See the [sample project](sample/README.md) for a shared order mapper used from JVM, JS, iOS and macOS.

## One rename, four functions

Your API sends `qty`. Your app uses `quantity`. When a customer repeats an order, the app doubles each item's `quantity` and sends the new value back as `qty`.

<details>
<summary><strong>Models and imports for Orders.kt</strong></summary>

Create `src/main/kotlin/example/Orders.kt` in your Kotlin/JVM module and start with these declarations.

```kotlin
package example

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.PropertyMapping

data class Item(
    val sku: String,
    val quantity: Int,
)

data class ItemDto(
    val qty: Int,
    val sku: String,
)

data class Order(
    val id: Long,
    val note: String?,
    val items: List<Item>,
)

data class OrderDto(
    val id: Long,
    val note: String?,
    val items: List<ItemDto>,
)
```

</details>

Add these two mappings to the same file. Only the item needs a rename rule.

```kotlin
@AutoMapperModule
internal interface OrderMapperModule {

    @AutoMapper
    fun orderMapper(source: OrderDto): Order

    @AutoMapper(
        propertyMappings = [PropertyMapping(from = "qty", to = "quantity")],
    )
    fun itemMapper(source: ItemDto): Item
}
```

The generated `asOrder()` maps each item in the list. After editing the order, call `asOrderDto()` to build the request body.

```kotlin
fun main() {
    val dto = OrderDto(
        id = 42L,
        note = null,
        items = listOf(ItemDto(qty = 2, sku = "A7")),
    )
    val order = dto.asOrder()

    val edited = order.copy(
        items = order.items.map { item ->
            item.copy(quantity = item.quantity * 2)
        },
    )

    val body = edited.asOrderDto()

    check(value = body.items.single().qty == 4)
    check(value = order.items.single().quantity == 2)

    println(body)
}
```

Run `./gradlew build`, then run `main()` in `Orders.kt` from your IDE. The output shows the updated quantity under the API field name.

```text
OrderDto(id=42, note=null, items=[ItemDto(qty=4, sku=A7)])
```

KSP generates two extensions for `Order` and `OrderDto`, plus two for `Item` and `ItemDto`. The order extensions call the item extensions inside `items.map { … }`.

<details>
<summary><strong>See all four generated functions</strong></summary>

File headers and KDoc are omitted here.

```kotlin
internal fun OrderDto.asOrder(): Order = Order(
    id = id,
    note = note,
    items = items.map { value -> value.asItem() },
)

internal fun Order.asOrderDto(): OrderDto = OrderDto(
    id = id,
    note = note,
    items = items.map { value -> value.asItemDto() },
)

internal fun ItemDto.asItem(): Item = Item(
    sku = sku,
    quantity = qty,
)

internal fun Item.asItemDto(): ItemDto = ItemDto(
    qty = quantity,
    sku = sku,
)
```

</details>

**What if the API changes?** If the backend renames `qty` to `units`, update `ItemDto` and change `from = "qty"` to `from = "units"`. Both directions pick up the change. Your domain model and its callers still use `quantity`.

Generated extensions live in the mapper module's package (`example` here). Import them when calling from another package. An `internal` mapper module generates `internal` extensions.

## Mapping guides

| I want to…                                                   | Start here                                                                                                                                                                                             |
| ------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Map an API response to a domain model                        | [Data classes](https://jacksever.github.io/kotlin-automapper/guides/data-classes/) · [DTO-to-domain recipe](https://jacksever.github.io/kotlin-automapper/recipes/)                                    |
| Read an API response without generating a write path         | [One-way mapping](https://jacksever.github.io/kotlin-automapper/advanced/unidirectional-mapping/)                                                                                                      |
| Rename a field or change how a value is represented          | [Property mapping](https://jacksever.github.io/kotlin-automapper/advanced/property-mapping/) · [Built-in conversions](https://jacksever.github.io/kotlin-automapper/reference/conversions/)            |
| Handle nulls or supply a missing constructor argument        | [Nullability](https://jacksever.github.io/kotlin-automapper/guides/nullability/) · [Default values](https://jacksever.github.io/kotlin-automapper/advanced/default-values/)                            |
| Parse an ID or pass in a currency                            | [Custom converters](https://jacksever.github.io/kotlin-automapper/advanced/custom-type-conversion/) · [Context parameters](https://jacksever.github.io/kotlin-automapper/advanced/context-parameters/) |
| Convert list elements, map keys or values                    | [Collections](https://jacksever.github.io/kotlin-automapper/guides/collections/) · [Maps](https://jacksever.github.io/kotlin-automapper/guides/maps/)                                                  |
| Map enum entries or sealed variants                          | [Enums and sealed hierarchies](https://jacksever.github.io/kotlin-automapper/guides/enums-and-sealed/)                                                                                                 |
| Build a nested object from flat fields or map a generic page | [Nested objects](https://jacksever.github.io/kotlin-automapper/advanced/nested-object-mapping/) · [Generics](https://jacksever.github.io/kotlin-automapper/advanced/generic-mapping/)                  |
| Find a generated file or diagnose a build failure            | [Generated code](https://jacksever.github.io/kotlin-automapper/reference/generated-code/) · [Troubleshooting](https://jacksever.github.io/kotlin-automapper/troubleshooting/)                          |

## When to go one way

A simple rename can work in both directions. A fallback like `null → "Guest"` loses information. Use `@AutoMapper(reversible = false)` when the reverse transformation would need to guess.

A nullable source mapped to a required value without a fallback can generate `!!`. Parsing and custom converters can also throw. [Check the mapping limits](https://jacksever.github.io/kotlin-automapper/reference/limitations/) before choosing defaults for untrusted input.

## Contributing

Have a mapping that behaves differently than you expected? [Open an issue](https://github.com/jacksever/kotlin-automapper/issues/new) with a small example, the expected result, and your target platform. Include the relevant generated code and remove any private data.

To contribute a fix, [find a similar test](sample/README.md#find-a-test-case) and add a case that reproduces the problem. The [contributing guide](CONTRIBUTING.md) explains how to run it locally.

## License

Kotlin AutoMapper is available under the [Apache License 2.0](LICENSE).
