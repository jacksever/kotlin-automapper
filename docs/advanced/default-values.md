---
title: Default values and runtime mapping parameters
description: Provide missing target values and null fallbacks with DefaultValue. Compare inline, required parameter, optional parameter, and Kotlin constructor default behavior.
---

# Default values and runtime parameters

`DefaultValue` supplies a value when a target constructor property has no matching source property, or supplies a null fallback when its mapped result must be non-null. It is configured inside `@AutoMapper.defaultValues`.

## Choose a value source

| Mode                       | Generated API                                        | Use it for                                              |
|----------------------------|------------------------------------------------------|---------------------------------------------------------|
| `INLINE` (default)         | The value is written into the constructor expression | Fixed labels, numeric values, enum entries              |
| `PARAMETER`                | A required mapping-function parameter                | Tenant IDs or request context supplied at the call site |
| `PARAMETER_WITH_DEFAULT`   | An optional parameter with a default expression      | A conventional fallback callers can override            |
| Kotlin constructor default | The argument is omitted when no source/rule exists   | Defaults already owned by the target model              |

Annotations are imported from `io.github.jacksever.automapper.annotation`. Runtime parameter modes currently require a **data-class target root**.

## Inline values

```kotlin
enum class Role { GUEST, ADMIN }

data class User(val id: Long, val address: String?)
data class UserEntity(val id: Long, val address: String, val role: Role)

@AutoMapperModule
internal interface UserMapperModule {

    @AutoMapper(
        reversible = false,
        defaultValues = [
            DefaultValue(property = "role", value = "GUEST"),
            DefaultValue(property = "address", value = "Unknown"),
        ],
    )
    fun userMapper(source: User): UserEntity
}
```

The generated constructor uses `address = address ?: "Unknown"` and `role = Role.GUEST`. A non-null source address wins over the fallback.

### How value strings become Kotlin code

| Target type | Example `value`             | Interpretation                                                            |
|-------------|-----------------------------|---------------------------------------------------------------------------|
| `String`    | `"Unknown"`                 | A quoted Kotlin string literal is generated; do not add expression syntax |
| `Char`      | `"X"`                       | A single character literal                                                |
| Enum        | `"GUEST"` or `"Role.GUEST"` | Member of the target enum type                                            |
| Sealed type | `"Empty"`                   | Member reference such as `Result.Empty`; suitable for an object leaf      |
| Other types | `"0"`, `"42L"`, `"true"`    | Kotlin code emitted as an expression                                      |

Values are not an arbitrary expression language with automatic imports. Referenced symbols must resolve in the generated file. Prefer runtime parameters or converters for computed objects, complex expressions, or special character handling.

## Required runtime values

```kotlin
data class Document(val title: String)
data class StoredDocument(val title: String, val tenantId: String)

@AutoMapperModule
internal interface DocumentMapperModule {

    @AutoMapper(
        reversible = false,
        defaultValues = [
            DefaultValue(property = "tenantId", source = DefaultValueSource.PARAMETER),
        ],
    )
    fun documentMapper(source: Document): StoredDocument
}
```

The generated extension has the signature:

```kotlin
internal fun Document.asStoredDocument(tenantId: String): StoredDocument
```

Call it with the value available to your application:

```kotlin
val result = Document(title = "Notes").asStoredDocument(tenantId = "tenant-7")
```

The runtime parameter type is the resolved target constructor type, including generic arguments. The mapper declaration itself still has exactly one ordinary source parameter.

For a service or settings dependency used by converters, declare [context parameters](context-parameters.md) instead. Context values do not automatically supply a missing target value or runtime fallback argument.

## Optional runtime fallbacks

```kotlin
data class OptionalLabel(val label: String?)
data class RequiredLabel(val label: String)

@AutoMapperModule
internal interface LabelMapperModule {

    @AutoMapper(
        reversible = false,
        defaultValues = [
            DefaultValue(
                value = "Untitled",
                property = "label",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT,
            ),
        ],
    )
    fun labelMapper(source: OptionalLabel): RequiredLabel
}
```

The generated function qualifies the source property to avoid shadowing:

```kotlin
internal fun OptionalLabel.asRequiredLabel(label: String = "Untitled"): RequiredLabel = RequiredLabel(
    label = this.label ?: label,
)
```

Call `source.asRequiredLabel()` for the default, or `source.asRequiredLabel(label = "No title")` to supply a different fallback. It remains a fallback, so an existing non-null source value is retained.

## Rules that are easy to miss

- `property` names the target constructor property, including after a rename.
- A Kotlin constructor default is used only when the argument is omitted, not automatically when a matching source property is null.
- A nullable target can retain null; an explicit fallback is used for a null mapped value when the target requires non-null.
- Fallbacks do not catch exceptions from converters or parsing functions.
- Default rules are not copied into automatically generated reverse mappings.
- Outer rules are not automatically forwarded into a recursively constructed nested object. Use a suitable constructor default, a separate mapping, or a converter for nested policies.

[Nullability guide](../guides/nullability.md) · [Mapping directions](unidirectional-mapping.md) · [Generic runtime defaults](generic-mapping.md#runtime-defaults)
