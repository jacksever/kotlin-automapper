---
title: One-way and bidirectional mappings
description: Control Kotlin AutoMapper mapping directions with reversible. Understand reversed property rules, target defaults, lossy conversions, and separate one-way definitions.
---

# Mapping directions

`@AutoMapper` generates both the declared direction and the reverse direction by default. Call the generated extensions; the interface method remains a declaration:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class User(val id: Int, val name: String)
    data class UserDto(val id: Long, val name: String)

    @AutoMapperModule
    internal interface UserMapperModule {

        @AutoMapper
        fun map(source: User): UserDto
    }
    ```

=== "Generated extensions"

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

    ```kotlin
    val source = User(id = 7, name = "Ada")

    val target = source.asUserDto()
    val restored = target.asUser()

    check(value = target == UserDto(id = 7L, name = "Ada"))
    check(value = restored == source)
    ```

Both extensions are generated in the mapper module's package. This round trip preserves the values shown; the numeric conversion rules still matter for values introduced in the reverse direction.

## Generate one direction

Use `reversible = false` for a projection that drops source information or only needs one conversion direction:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class User(val id: Int, val name: String, val internalNote: String)
    data class UiUser(val id: Long, val name: String)

    @AutoMapperModule
    internal interface PresentationMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: User): UiUser
    }
    ```

=== "Usage"

    ```kotlin
    val source = User(id = 7, name = "Ada", internalNote = "Reviewed")
    val target = source.asUiUser()

    check(value = target == UiUser(id = 7L, name = "Ada"))
    ```

Only `User.asUiUser()` is generated. The unused `internalNote` is omitted, and the declaration does not request a reverse mapping that would need to reconstruct it. One-way generation is also useful for flat-to-nested models or a converter that only supports one direction.

## What changes in the reverse direction

| Setting                     | Reverse extension behavior                                         |
|-----------------------------|--------------------------------------------------------------------|
| Source and target           | Swapped                                                            |
| `PropertyMapping(from, to)` | Flipped to `PropertyMapping(to, from)`                             |
| Available converters        | The same registered functions are considered for the new type pair |
| Declared context parameters | Retained, including dependencies unused by the reverse body        |
| `DefaultValue` rules        | Not copied; they belong to the original target                     |
| Module visibility           | Preserved                                                          |

A forward `A -> B` converter does not provide `B -> A`. Supply a separate reverse converter when needed.

## Two functions do not guarantee a lossless round trip

Narrowing numbers, removing set duplicates, overwriting [colliding map keys](../guides/maps.md#collisions-and-iteration-order), dropping source properties, and replacing nulls can lose information. Test round trips only where your domain actually requires them.

## Different rules for each direction

Declare two one-way mappings when each direction needs its own defaults, converter scope, or context dependencies:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue

    data class Draft(val title: String?)
    data class Published(val title: String)

    @AutoMapperModule
    internal interface ArticleMapperModule {

        @AutoMapper(
            reversible = false,
            defaultValues = [DefaultValue(property = "title", value = "Untitled")],
        )
        fun publish(source: Draft): Published

        @AutoMapper(reversible = false)
        fun edit(source: Published): Draft
    }
    ```

=== "Generated extensions"

    ```kotlin
    internal fun Draft.asPublished(): Published = Published(
        title = title ?: "Untitled",
    )

    internal fun Published.asDraft(): Draft = Draft(
        title = title,
    )
    ```

=== "Usage"

    ```kotlin
    val absent = Draft(title = null)
    val present = Draft(title = "Notes")

    val publishedFallback = absent.asPublished()
    val restoredFallback = publishedFallback.asDraft()
    val publishedTitle = present.asPublished()
    val restoredTitle = publishedTitle.asDraft()

    check(value = publishedFallback.title == "Untitled")
    check(value = restoredFallback == Draft(title = "Untitled"))
    check(value = restoredFallback != absent)
    check(value = publishedTitle.title == "Notes")
    check(value = restoredTitle == present)
    ```

Publishing replaces null with a title. Editing preserves that title; it cannot recover the original null. Keep automatic reverse generation disabled on both declarations for this pair: duplicate generated signatures can conflict. See [generated names and overloads](../reference/generated-code.md#overloads-and-name-conflicts).
