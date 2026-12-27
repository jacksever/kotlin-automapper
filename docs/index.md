---
title: Kotlin object and DTO mapping with KSP
description: Generate bidirectional Kotlin mapping functions with KSP for Kotlin Multiplatform, Android, and JVM. Map DTOs, nested objects, collections, and sealed types.
---

<div class="automapper-brand">
  <img class="automapper-light" src="assets/brand/readme-light.svg" alt="Kotlin AutoMapper — connected models, generated Kotlin" width="1120" height="240">
  <img class="automapper-dark" src="assets/brand/readme-dark.svg" alt="Kotlin AutoMapper — connected models, generated Kotlin" width="1120" height="240">
</div>

[![Maven Central](https://img.shields.io/maven-central/v/io.github.jacksever.automapper/annotation)](https://central.sonatype.com/artifact/io.github.jacksever.automapper/annotation) ![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin-Multiplatform-blue)

<h1 class="automapper-intro">Compile-time object and DTO mapping for Kotlin Multiplatform</h1>

Declare a mapping once. Kotlin AutoMapper uses **Kotlin Symbol Processing (KSP)** to generate extension functions in both directions. Use `user.asUserDto()` to prepare a request body and `dto.asUser()` to turn a response into a domain model.

[Get started](setup.md){ .md-button .md-button--primary }
[View on GitHub](https://github.com/jacksever/kotlin-automapper){ .md-button }

<div id="from-a-declaration-to-a-function-call"></div>

## See it in action

Your app stores a user ID as an `Int`. The API expects a `Long`. Declare the two types and let KSP generate the conversion.

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class User(val id: Int, val name: String)
    data class UserDto(val id: Long, val name: String)

    @AutoMapperModule
    internal interface UserMapperModule {

        @AutoMapper
        fun userMapper(user: User): UserDto
    }
    ```

=== "Generated code"

    KSP writes both extensions to `UserMapper.kt` under `build/generated/ksp/`. Here are the function bodies.

    ```kotlin
    internal fun User.asUserDto(): UserDto = UserDto(
        id = id.toLong(),
        name = name,
    )

    internal fun UserDto.asUser(): User = User(
        id = id.toInt(),
        name = name,
    )
    ```

=== "Usage"

    After [installation](setup.md), copy **Declaration** and this function into `src/main/kotlin/Main.kt` in a Kotlin/JVM module. Build the module and run `main()` from your IDE.

    ```kotlin
    fun main() {
        val user = User(id = 7, name = "Ada")
        val dto = user.asUserDto()

        check(dto.id == 7L)
        check(dto.asUser() == user)
        println(dto)
    }
    ```

    ```text title="Output"
    UserDto(id=7, name=Ada)
    ```

??? tip "Can the reverse mapping lose data?"

    Yes. `toInt()` can lose data outside the `Int` range. Keep `Long` in both models for larger IDs, or [generate just the forward mapping](advanced/unidirectional-mapping.md) if you only send requests.

<div id="where-it-fits"></div>

## Why Kotlin AutoMapper?

<div class="grid cards" markdown>

-   :material-code-braces: **Designed for Kotlin**

    ---

    Keep annotations on a mapper interface. Call extensions on your models, including from [shared Kotlin code](platforms/kotlin-multiplatform.md).

-   :material-layers-outline: **Built for real-world models**

    ---

    [Map an API response](recipes.md) with a typed ID, a nullable display name, and a tenant ID supplied by the caller.

</div>

<div class="grid cards" markdown>

-   :material-file-search-outline: **Predictable by design**

    ---

    KSP reports conflicting rules at build time. Step through [generated Kotlin](reference/generated-code.md) in your debugger and follow the KDoc link to the original declaration. The mapper calls constructors and converters directly, without reflection or a runtime mapping engine.

</div>

<div id="find-the-guide-you-need"></div>

## Explore mapping capabilities

<div class="grid cards" markdown>

-   :material-code-tags: **Data classes**

    ---

    Read `qty` from a DTO and write it to `quantity` in your domain model.

    [Constructor mapping](guides/data-classes.md) · [Rename fields](advanced/property-mapping.md)

-   :material-source-branch: **Enums and sealed types**

    ---

    Match variants by name or rename a variant together with its fields.

    [Map variants](guides/enums-and-sealed.md)

-   :material-format-list-bulleted: **Collections and maps**

    ---

    Convert `List<Item>` to `List<ItemDto>` or parse map keys and handle collisions.

    [Lists and sets](guides/collections.md) · [Maps](guides/maps.md)

-   :material-code-braces: **Generic types**

    ---

    Convert `Packet<Int>` to `PacketDto<Long>` or keep the payload type open.

    [Map generic models](advanced/generic-mapping.md)

-   :material-help-circle-outline: **Nullability and defaults**

    ---

    Keep `null`, supply a fallback, or ask the caller for a missing value.

    [Handle nulls](guides/nullability.md) · [Set defaults](advanced/default-values.md)

-   :material-swap-horizontal: **Custom converters**

    ---

    Validate a numeric ID before wrapping it in a domain type such as `UserId`.

    [Register a converter](advanced/custom-type-conversion.md)

-   :material-file-tree-outline: **Nested objects**

    ---

    Map an existing address or build one from flat fields such as `city`.

    [Map nested objects](advanced/nested-object-mapping.md)

-   :material-tune: **Context parameters**

    ---

    Let each caller choose a formatter without storing it on the model.

    [Pass a dependency](advanced/context-parameters.md)

</div>

## Platform support

Use Kotlin AutoMapper on JVM, Android, JavaScript, Wasm, iOS, macOS, watchOS, tvOS, and Linux.

- **JVM and Android** — [apply KSP](setup.md#2-configure-the-module) in the module that declares your mappers.
- **Kotlin Multiplatform** — [generate once for `commonMain`](platforms/kotlin-multiplatform.md#generate-shared-mappers-for-commonmain) or [configure individual targets](platforms/kotlin-multiplatform.md#configure-the-targets-you-use).

See the [sample project](https://github.com/jacksever/kotlin-automapper/tree/main/sample) for the same order mapper running on JVM, JS, iOS, and macOS.

## Where to start

1. [Install Kotlin AutoMapper](setup.md) with a Gradle version catalog and KSP.
2. [Build your first mapper](how-to-use.md) and test the round trip from `User` to `UserDto` and back.
3. [Choose a mapping feature](features.md) for the first place your models differ.

If a generated function is missing, [check the KSP configuration and imports](troubleshooting.md#no-generated-file-or-unresolved-extension).

## Project and community

Found a mapping that surprised you? [Report an issue](contributing.md#report-a-bug) with the model pair, the expected result, and the generated code. To contribute a fix, [run the focused tests](contributing.md#work-on-the-project).

[Release notes](https://github.com/jacksever/kotlin-automapper/releases) · [FAQ](faq.md) · [Apache License 2.0](https://github.com/jacksever/kotlin-automapper/blob/main/LICENSE)
