---
title: Data class and constructor mapping
description: Learn how Kotlin AutoMapper matches data class properties to constructor parameters, handles missing values, reads inherited properties, and preserves references.
---

# Data class mapping

For a data-class pair, AutoMapper creates a new target instance through its primary constructor. Target constructor parameter names are matched to source properties unless a [property mapping](../advanced/property-mapping.md) supplies another name.

## Map matching properties

=== "Declaration"

    ```kotlin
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

Guide snippets use annotations from `io.github.jacksever.automapper.annotation`. The [quick start](../how-to-use.md) shows complete packages and imports.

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

The generated constructor passes `id` and `note = null`. It omits `label`, so Kotlin applies `"Untitled"`. Source fields that the target constructor does not need are ignored.

## Inherited and delegated properties

Readable properties exposed by a superclass or a delegated interface can be matched as source properties. Generic inherited properties are resolved with the source's actual arguments. See [inherited generic properties](../advanced/generic-mapping.md#inherited-generic-properties) and [interface delegation](../advanced/nested-object-mapping.md#mapping-with-interface-delegation-by).

Only target primary-constructor parameters are populated. Properties declared in the target body, setters, secondary constructors, and mutation of an existing instance are outside this mapping strategy.

## Object identity and copying

The target root is a new instance, but compatible property values can be assigned directly. For example, an `Animal` property can receive a source `Dog` without a generated conversion. This preserves the property's object reference.

That also means AutoMapper is **not a deep-copy facility**. A compatible mutable collection or nested object may be shared by source and target. Register a converter when copying or normalization is part of your contract, and test the identity or mutation behavior you need.

[Collection allocation rules](collections.md#allocation-and-shared-references) · [Conversion reference](../reference/conversions.md)
