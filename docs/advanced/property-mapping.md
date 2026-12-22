---
title: Rename properties, enum entries, and sealed variants
description: Use PropertyMapping to rename Kotlin data class properties, enum entries, and sealed variants. Learn how reverse mappings apply the same rules in reverse.
---

# Property and member renaming

Use `PropertyMapping(from = ..., to = ...)` inside `@AutoMapper.propertyMappings` when source and target names differ. Unlisted members continue to match by name.

## Rename data class properties

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.PropertyMapping

    data class User(val id: Long, val fullName: String)
    data class UserEntity(val userId: Long, val name: String)

    @AutoMapperModule
    internal interface UserMapperModule {

        @AutoMapper(
            propertyMappings = [
                PropertyMapping(from = "id", to = "userId"),
                PropertyMapping(from = "fullName", to = "name"),
            ],
        )
        fun userMapper(source: User): UserEntity
    }
    ```

=== "Generated extensions"

    ```kotlin
    internal fun User.asUserEntity(): UserEntity = UserEntity(
        userId = id,
        name = fullName,
    )

    internal fun UserEntity.asUser(): User = User(
        id = userId,
        fullName = name,
    )
    ```

=== "Usage"

    ```kotlin
    val source = User(id = 7L, fullName = "Ada")

    val target = source.asUserEntity()
    val restored = target.asUser()

    check(value = target == UserEntity(userId = 7L, name = "Ada"))
    check(value = restored == source)
    ```

Renaming chooses which source property to read; type conversion and nullability rules still apply to its value. For a default rule, use the **target** property name in `DefaultValue.property`. See [renaming with a fallback](default-values.md#combine-renaming-with-a-fallback) for a complete example.

## Rename enum entries

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.PropertyMapping

    enum class Status { OPEN, IN_PROGRESS, CLOSED }
    enum class UiStatus { Active, Pending, Done }

    @AutoMapperModule
    internal interface StatusMapperModule {

        @AutoMapper(
            propertyMappings = [
                PropertyMapping(from = "OPEN", to = "Active"),
                PropertyMapping(from = "IN_PROGRESS", to = "Pending"),
                PropertyMapping(from = "CLOSED", to = "Done"),
            ],
        )
        fun map(source: Status): UiStatus
    }
    ```

=== "Usage"

    ```kotlin
    val source = listOf(Status.OPEN, Status.IN_PROGRESS, Status.CLOSED)

    val target = source.map { status -> status.asUiStatus() }
    val restored = target.map { status -> status.asStatus() }

    check(value = target == listOf(UiStatus.Active, UiStatus.Pending, UiStatus.Done))
    check(value = restored == source)
    ```

These rules generate branches such as `Status.OPEN -> UiStatus.Active`. The reverse extension maps `UiStatus.Active` back to `Status.OPEN`. Missing enum entries follow the [warning and runtime exception behavior](../guides/enums-and-sealed.md#enum-entries).

## Rename sealed leaves

Use the leaf's simple class name, for example `PropertyMapping(from = "Success", to = "Ready")`. Leaf constructor properties can be renamed in the same array. See [sealed variant rules](../guides/enums-and-sealed.md#rename-a-variant-or-a-leaf-property) for how the processor distinguishes them.

A variant rename must identify exactly one compatible target leaf. If several target branches contain that simple name, processing stops with an [ambiguous leaf diagnostic](../guides/enums-and-sealed.md#ambiguous-leaf-names). Parent paths are not variant selectors.

## Keep rules unambiguous

Use one intended source per target property and check spelling against the model. Rules are names, not property-path expressions: `from = "address.city"` does not automatically traverse nested objects. Use [nested mapping](nested-object-mapping.md) or a converter for structural transformations.

When `reversible = true`, each rule is flipped for the reverse extension. Several source names mapped to one target name do not define an invertible transformation. Prefer separate one-way definitions when directions require different rules.
