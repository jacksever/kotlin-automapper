---
title: One-way and bidirectional mappings
description: Control Kotlin AutoMapper mapping directions with reversible. Understand reversed property rules, target defaults, lossy conversions, and separate one-way definitions.
---

# Mapping directions

`@AutoMapper` generates both the declared direction and the reverse direction by default:

```kotlin
@AutoMapper
fun userMapper(source: User): UserDto
```

This produces `User.asUserDto()` and `UserDto.asUser()` in the mapper module's package. The interface method remains a declaration; callers use the generated extensions.

## Generate one direction

```kotlin
@AutoMapperModule
internal interface PresentationMapperModule {

    @AutoMapper(reversible = false)
    fun userMapper(source: User): UiUser
}
```

Only `User.asUiUser()` is generated. This is useful for presentation models, flat-to-nested mapping, or a converter that only supports one direction.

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

```kotlin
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

Do not also leave automatic reverse generation enabled for the same pair: duplicate generated signatures can conflict. See [generated names and overloads](../reference/generated-code.md#overloads-and-name-conflicts).
