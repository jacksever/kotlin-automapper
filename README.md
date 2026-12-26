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

Declare a mapping once. Use it both ways.

Kotlin AutoMapper uses Kotlin Symbol Processing (KSP) to generate ordinary Kotlin extension functions for DTOs, domain models, and entities. Mapping rules stay separate from your models, and the generated code is yours to inspect and debug. No model annotations, reflection, or runtime mapping library are required.

[Quick start](#one-rename-four-functions) · [Installation](#installation) · [Mapping guides](#mapping-guides) · [Documentation](https://jacksever.github.io/kotlin-automapper/) · [Releases](https://github.com/jacksever/kotlin-automapper/releases)

## One rename, four functions

Your API calls it `qty`. Your app calls it `quantity`. Every item in an order needs that translation when you load the order and when you save it.

After [installation](#installation), put these models and mapping rules in `src/main/kotlin/example/Orders.kt`:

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

Append this `main` function to the same file. Double the quantities for a repeat order: your application uses `quantity`, and the outgoing DTO uses `qty` again.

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

Build with `./gradlew build`, then run `main()` from your IDE:

```text
OrderDto(id=42, note=null, items=[ItemDto(qty=4, sku=A7)])
```

KSP generates an extension for each direction of each pair. The order functions call the item functions for every element in the list. There is no mapper instance to create.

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

## Installation

For Kotlin/JVM, use a Gradle version catalog. Add these entries to `gradle/libs.versions.toml`, keeping any existing Kotlin or KSP aliases:

```toml
[versions]
kotlin = "2.4.21"
ksp = "2.3.16"
kotlin-automapper = "0.13.0"

[libraries]
kotlin-automapper-processor = { module = "io.github.jacksever.automapper:processor", version.ref = "kotlin-automapper" }
kotlin-automapper-annotation = { module = "io.github.jacksever.automapper:annotation", version.ref = "kotlin-automapper" }

[plugins]
kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
```

Then configure `build.gradle.kts`:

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

For Android, keep your existing Android and Kotlin plugin setup and follow the [Android installation instructions](https://jacksever.github.io/kotlin-automapper/setup/#2-configure-the-module). Check the [processor's build-JVM requirement](https://jacksever.github.io/kotlin-automapper/setup/#2-configure-the-module) separately from your application's JVM bytecode target.

### Kotlin Multiplatform

**Where will you call the extensions?** You can declare the models and mapper interface in `commonMain` with either setup.

- **From shared code** — use [shared generation](https://jacksever.github.io/kotlin-automapper/platforms/kotlin-multiplatform/#generate-shared-mappers-for-commonmain) with `kspCommonMainMetadata`. Wire the generated directory and its producer into `commonMain`.
- **From platform code only** — configure [KSP per target](https://jacksever.github.io/kotlin-automapper/platforms/kotlin-multiplatform/#configure-the-targets-you-use), for example `kspJvm` or `kspIosArm64`. Target output alone is invisible to `commonMain`.

Choose one setup for the same declarations to avoid duplicate functions. See the [sample project](sample/README.md) for a shared order mapper used from JVM, JS, iOS and macOS.

The repository's [version catalog](gradle/libs.versions.toml) and [Gradle wrapper](gradle/wrapper/gradle-wrapper.properties) record its current toolchain. Check the [release notes](https://github.com/jacksever/kotlin-automapper/releases) for changes in published versions.

## Mapping guides

| I want to…                                                   | Start here                                                                                                                                                                                             |
| ------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Read an API response without generating a write path         | [One-way mapping](https://jacksever.github.io/kotlin-automapper/advanced/unidirectional-mapping/)                                                                                                      |
| Rename a field or supply a fallback for `null`               | [Property mapping](https://jacksever.github.io/kotlin-automapper/advanced/property-mapping/) · [Defaults](https://jacksever.github.io/kotlin-automapper/advanced/default-values/)                      |
| Parse an ID or pass in a currency                            | [Custom converters](https://jacksever.github.io/kotlin-automapper/advanced/custom-type-conversion/) · [Context parameters](https://jacksever.github.io/kotlin-automapper/advanced/context-parameters/) |
| Convert list elements, map keys or values                    | [Collections](https://jacksever.github.io/kotlin-automapper/guides/collections/) · [Maps](https://jacksever.github.io/kotlin-automapper/guides/maps/)                                                  |
| Map enum entries or sealed variants                          | [Enums and sealed hierarchies](https://jacksever.github.io/kotlin-automapper/guides/enums-and-sealed/)                                                                                                 |
| Build a nested object from flat fields or map a generic page | [Nested objects](https://jacksever.github.io/kotlin-automapper/advanced/nested-object-mapping/) · [Generics](https://jacksever.github.io/kotlin-automapper/advanced/generic-mapping/)                  |

Custom converters take precedence over built-in conversions. Required `@OptIn` markers from the converters actually used are propagated to generated functions.

## When to go one way

A simple rename can work in both directions. A fallback like `null → "Guest"` loses information. Use `@AutoMapper(reversible = false)` when the reverse transformation would need to guess.

A nullable source mapped to a required value without a fallback can generate `!!`. Parsing and custom converters can also throw. [Check the mapping limits](https://jacksever.github.io/kotlin-automapper/reference/limitations/) before choosing defaults for untrusted input.

## Have a mapping we missed?

[Share a small example](https://github.com/jacksever/kotlin-automapper/issues/new) with your two model types, the result you expect and your target platform. If the generated Kotlin surprised you, include that snippet too. Please remove private data.

Explore the [sample module](sample) and its [behavior tests](sample/README.md#find-a-test-case) for more complete mapping scenarios.

[Contributing](CONTRIBUTING.md) · [Apache License 2.0](LICENSE)
