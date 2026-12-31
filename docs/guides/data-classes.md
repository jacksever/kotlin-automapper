---
title: Data class and constructor mapping
description: Learn how Kotlin AutoMapper matches data class properties to constructor parameters, handles missing values, reads inherited properties, and preserves references.
---

# Data class mapping

Start with the target’s primary constructor. For `AccountDto(val id: Long, val label: String)`, AutoMapper reads `id` and `label` from `Account`. It converts the `Int` ID with `toLong()` and passes the label through unchanged.

## Map matching properties

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Account(val id: Int, val label: String)
    data class AccountDto(val id: Long, val label: String)

    @AutoMapperModule
    internal interface AccountMapperModule {

        @AutoMapper
        fun accountMapper(source: Account): AccountDto
    }
    ```

=== "Generated extensions"

    ```kotlin
    internal fun Account.asAccountDto(): AccountDto = AccountDto(
        id = id.toLong(),
        label = label,
    )

    internal fun AccountDto.asAccount(): Account = Account(
        id = id.toInt(),
        label = label,
    )
    ```

=== "Usage"

    ```kotlin
    val account = Account(id = 7, label = "Savings")
    val dto = account.asAccountDto()

    check(dto == AccountDto(id = 7L, label = "Savings"))
    check(dto.asAccount() == account)
    ```

## How constructor arguments are chosen

For each target primary-constructor parameter, the processor follows this order:

1. Find a source property with the same name, or the explicit `PropertyMapping.from` name. Use a registered converter if applicable; otherwise use a supported conversion or assignment.
2. If no source property exists, use an explicit `DefaultValue` rule when present.
3. Otherwise, omit a constructor parameter that already has a Kotlin default.
4. Otherwise, pass `null` for a nullable parameter.
5. Otherwise, attempt [nested constructor mapping](../advanced/nested-object-mapping.md) for an eligible custom class, or report a mapping error.

!!! note "A constructor default does not override a matching source value"

    For `val label: String = "Untitled"`, a matching source property is mapped first. If that source property is nullable, the constructor default is not automatically used when it is null. Add an explicit [null fallback](../advanced/default-values.md).

## Missing properties and Kotlin defaults

```kotlin
data class Summary(val id: Int)
data class SummaryDto(
    val id: Int,
    val label: String = "Untitled",
    val note: String?,
)

@AutoMapperModule
internal interface SummaryMapperModule {

    @AutoMapper(reversible = false)
    fun summaryMapper(source: Summary): SummaryDto
}
```

The generated call omits `label`, so Kotlin supplies `"Untitled"`. The nullable `note` has no constructor default, so the mapper passes `null` explicitly.

```kotlin title="Generated extension"
internal fun Summary.asSummaryDto(): SummaryDto = SummaryDto(
    id = id,
    note = null,
)
```

## Constructor and property access

A mapper reads properties on the source and calls the target’s primary constructor. **Each direction needs different access.** For example, an account can expose its ID while keeping construction private.

```kotlin
import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule

@ConsistentCopyVisibility
data class Account private constructor(val id: Int) {

    companion object {

        fun open(id: Int): Account = Account(id = id)
    }
}

data class AccountDto(val id: Int)

@AutoMapperModule
internal interface AccountMapperModule {

    @AutoMapper(reversible = false)
    fun map(source: Account): AccountDto
}

fun example() {
    val account = Account.open(id = 7)
    check(value = account.asAccountDto() == AccountDto(id = 7))
}
```

The forward mapping reads `account.id`. The reverse would call the private `Account` constructor. `@ConsistentCopyVisibility` keeps Kotlin’s `copy()` private too.

If you also need the reverse direction, write `fun AccountDto.asAccount(): Account = Account.open(id = id)` alongside the one-way mapper.

Starting with **0.15.0**, KSP reports inaccessible constructors and property reads on the mapper method. Check the direction in the [diagnostic](../troubleshooting.md#read-a-mapping-error).

- A private source property matters only if the mapper reads it. You can [map a different property](../advanced/property-mapping.md) or expose a public getter. A private setter is fine.
- A public constructor can accept an argument for a private target property. Reading that property in reverse still requires access.

## Inherited and delegated properties

Readable properties exposed by a superclass or a delegated interface can be matched as source properties. Generic inherited properties are resolved with the source's actual arguments. See [inherited generic properties](../advanced/generic-mapping.md#inherited-generic-properties) and [interface delegation](../advanced/nested-object-mapping.md#mapping-with-interface-delegation-by).

Only target primary-constructor parameters are populated. Properties declared in the target body, setters, secondary constructors, and mutation of an existing instance are outside this mapping strategy.

## Object identity and copying

The target root is a new instance, but compatible property values can be assigned directly. For example, an `Animal` property can receive a source `Dog` without a generated conversion. This preserves the property's object reference.

That also means AutoMapper is **not a deep-copy facility**. A compatible mutable collection or nested object may be shared by source and target. Register a converter when copying or normalization is part of your contract, and test the identity or mutation behavior you need.

[Collection allocation rules](collections.md#allocation-and-shared-references) · [Conversion reference](../reference/conversions.md)
