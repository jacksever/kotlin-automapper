---
title: One-way and bidirectional mappings
description: Control Kotlin AutoMapper mapping directions with reversible. Understand reversed property rules, target defaults, lossy conversions, and separate one-way definitions.
---

# Mapping directions

Should every DTO be able to recreate the original model? By default, one `@AutoMapper` declaration generates both `user.asUserDto()` and `dto.asUser()`.

For a response that omits private fields, [set `reversible = false`](#generate-one-direction). If reads and writes follow different rules, [declare each direction separately](#different-rules-for-each-direction).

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

## Ambiguous automatic reverse mappings

Automatic reverse validation considers effective name assignments, including unlisted members that match by name. An explicit rename can collide with such a match even when the annotation contains only one rule.

For example, these enum models merge two source entries into one target entry. Place the models and your chosen mapper module in separate files in the same `example` package:

```kotlin title="Models.kt"
package example

enum class Source {
    OLD,
    NEW,
    ;
}

enum class Target {
    NEW,
    ;
}
```

=== "Ambiguous automatic reverse"

    ```kotlin title="MapperModule.kt"
    package example

    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.PropertyMapping

    @AutoMapperModule
    internal interface MapperModule {

        @AutoMapper(propertyMappings = [PropertyMapping(from = "OLD", to = "NEW")])
        fun map(source: Source): Target
    }
    ```

    `Source.OLD` maps to `Target.NEW` through the rule, and `Source.NEW` maps to the same entry by name. This reports **`Ambiguous automatic reverse mapping`** instead of silently generating a reverse that selects `Source.OLD`. The diagnostic identifies the mapper method, both assignments, and whether each came from an explicit rule or a name match. The mapper file is not written.

=== "Explicit one-way directions"

    ```kotlin title="ExplicitMapperModule.kt"
    package example

    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.PropertyMapping

    @AutoMapperModule
    internal interface ExplicitMapperModule {

        @AutoMapper(
            reversible = false,
            propertyMappings = [PropertyMapping(from = "OLD", to = "NEW")],
        )
        fun forward(source: Source): Target

        @AutoMapper(
            reversible = false,
            propertyMappings = [PropertyMapping(from = "NEW", to = "OLD")],
        )
        fun reverse(source: Target): Source
    }
    ```

    Both source entries still map to `Target.NEW`. The separate reverse declaration intentionally chooses `Source.OLD` as the canonical representation. If no reverse is needed, keep only the forward declaration with `reversible = false`.

The same check applies to sealed variants and to constructor properties. For properties, one source property copied into several target constructor parameters can leave the automatic reverse with competing reads: for example, `name → displayName` together with an implicit `name → name` copy. Choose the reverse field explicitly in a separate one-way declaration when that copying is intentional.

!!! info "The check follows actual assignments"

    An explicit swap such as `first → last` and `last → first` overrides both name matches and remains valid. An identity rename represents one assignment. Target body properties are not forward constructor assignments. Sealed generic arguments are filtered before checking variants, and property assignments are checked independently for each compatible leaf pair.

    This is a name-assignment check, not a proof of lossless conversion. Numeric narrowing, default substitution, dropped properties, and other value transformations still follow the behavior described below.

Configurations that previously combined an explicit rename with a conflicting implicit assignment now fail processing when automatic reverse generation is requested. The same forward mapping remains available with `reversible = false`; an intentional reverse can be declared separately.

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

Publishing replaces null with a title. Editing preserves that title; it cannot recover the original null. Set `reversible = false` on both declarations. Otherwise an automatic reverse can duplicate the explicit mapping in another file. KSP identifies both methods in the [duplicate signature diagnostic](../reference/generated-code.md#duplicate-directions-across-files).
