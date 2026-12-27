---
title: Rename properties, enum entries, and sealed variants
description: Use PropertyMapping to rename Kotlin data class properties, enum entries, and sealed variants. Learn how reverse mappings apply the same rules in reverse.
---

# Property and member renaming

When `User.fullName` becomes `UserEntity.name`, use `PropertyMapping(from = "fullName", to = "name")`. Put the rule in `@AutoMapper.propertyMappings`. Other properties still match by name.

The same annotation can [rename an enum entry](#rename-enum-entries) or [match sealed variants](#rename-sealed-leaves). If the value itself changes, add a [converter](custom-type-conversion.md).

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

Use one intended source per target property. Explicit rules are validated instead of resolved by declaration order.

### Validation of explicit rules

Explicit rules are checked before functions are generated. A misspelled `from` or `to` is a processing error even when a nullable target or a Kotlin constructor default would otherwise let the mapper compile. Diagnostics identify the mapper method and the source → target direction; an invalid mapping group does not produce a generated file.

For example, `PropertyMapping(from = "nmae", to = "displayName")` can produce the following error when `name` is the only close match.

```text
Unknown source name 'nmae' in PropertyMapping.
Mapper: MapperModule.map
Mapping: Source -> Target
Hint: Did you mean 'name'?
```

Suggestions never change the rule. For sealed hierarchies, a misspelled source name can resemble a variant or a property. The processor considers both when suggesting a correction. When several names are equally close, check the source or target declaration for the intended name. Duplicate rules list the competing assignments so you can remove the redundant one.

| Strategy               | Names used by a rule                                                           | Duplicate assignment rejected          |
|------------------------|--------------------------------------------------------------------------------|----------------------------------------|
| Data classes           | Readable source property names and target primary-constructor parameter names  | Two rules with the same `to`           |
| Enums                  | Source and target entry names                                                  | Two rules with the same `from`         |
| Sealed variants        | Compatible leaf simple names, after generic filtering                          | Two variant rules with the same `from` |
| Sealed leaf properties | Source properties and target constructor parameters in the selected leaf pairs | Two property rules with the same `to`  |

Identical copies of a rule are duplicates too. The processor does not use first-rule or last-rule precedence to resolve these assignments. Inherited source properties are accepted; a property declared only in the target class body is not a constructor assignment.

For sealed mappings, a shared property rule must apply to at least one actual source/target leaf pair. It need not apply to every leaf: a rename used by a data-class leaf can coexist with object leaves and unrelated class leaves. A source name in one pair and a target name found only in another pair do not make a valid rule. Variant and property rules retain the [shared namespace](../guides/enums-and-sealed.md#rename-a-variant-or-a-leaf-property) described in the sealed guide.

The processor rejects a [shared rename](../guides/enums-and-sealed.md#shared-property-renames) when a leaf lacks the requested source property but already has a property matching the target parameter. A default value or a nullable target could otherwise hide the lost value.

Rules are names, not property-path expressions: `from = "address.city"` does not traverse nested objects. Use [nested mapping](nested-object-mapping.md) or a converter for structural transformations.

### One source property can populate several targets

Repeating `from` is valid for data-class properties when the assignments target different parameters:

```kotlin
import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.PropertyMapping

data class UserName(val name: String)

data class DisplayName(
    val login: String,
    val displayName: String,
)

@AutoMapperModule
internal interface NameMapperModule {

    @AutoMapper(
        reversible = false,
        propertyMappings = [
            PropertyMapping(from = "name", to = "login"),
            PropertyMapping(from = "name", to = "displayName"),
        ],
    )
    fun map(source: UserName): DisplayName
}
```

`UserName(name = "Ada").asDisplayName()` produces `DisplayName(login = "Ada", displayName = "Ada")`.

With automatic reverse generation, these rules would become two assignments to `UserName.name`, so validation rejects that reverse direction. Use `reversible = false` for an intended one-way mapping, or declare separate directions with their own rules. Enum and sealed variant rules can similarly map several distinct source variants to one target variant in a one-way mapping; assigning one source variant twice is a conflict.

### Explicit rules can collide with implicit name matches

Duplicate checks also account for [ambiguous automatic inverses](unidirectional-mapping.md#ambiguous-automatic-reverse-mappings). With `reversible = true`, a rule such as `name → displayName` is ambiguous if the forward data-class mapper also copies the same source value into a target constructor parameter named `name`. For enum or sealed variants, an explicit `OLD → NEW` rename similarly conflicts with an implicit `NEW → NEW` match when both merge into one target variant.

The diagnostic `Ambiguous automatic reverse mapping` lists the actual assignments and their origins. Explicit swaps remain valid because their rules replace the implicit matches. Use `reversible = false` for an intentional one-way transformation, or declare the reverse separately to choose a canonical variant or property.

### Updating existing declarations

Configurations that previously ignored misspelled names or selected one duplicate now fail processing. Correct the name or remove the redundant rule. A constructor default or a [DefaultValue](default-values.md#validation-of-default-rules) does not make an invalid explicit rename valid. Each generated direction is checked independently; successful validation does not guarantee a lossless round trip.
