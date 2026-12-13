---
title: Nullability and required target values
description: Understand nullable property mapping in Kotlin AutoMapper, including safe calls, non-null assertions, converter results, and explicit defaults for required values.
---

# Nullability and required values

Nullable properties are supported. Root mapper signatures must use non-nullable source and target models; handle a nullable root at the call site with `source?.asTarget()`.

## Property nullability rules

| Source property | Target property | Generated behavior without an explicit fallback                |
|-----------------|-----------------|----------------------------------------------------------------|
| Non-null        | Non-null        | Assign or convert normally                                     |
| Non-null        | Nullable        | Assign or convert normally                                     |
| Nullable        | Nullable        | Preserve null; use a safe call when conversion is needed       |
| Nullable        | Non-null        | Assert non-null with `!!` before or after conversion as needed |

!!! warning "A generated function can throw on null"

    Nullable-to-required mapping without a fallback is allowed, and a null value can cause a `NullPointerException`. Generation does not establish that your runtime data is non-null. Add a `DefaultValue` rule or a converter with the desired policy.

## Supply a fallback

```kotlin
data class OptionalProfile(val name: String?)
data class RequiredProfile(val name: String)

@AutoMapperModule
internal interface ProfileMapperModule {

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "name", value = "Anonymous")],
    )
    fun profileMapper(source: OptionalProfile): RequiredProfile
}
```

The generated expression is `name = name ?: "Anonymous"`. A non-null source name remains unchanged. For a runtime fallback, use [DefaultValueSource.PARAMETER](../advanced/default-values.md#required-runtime-values).

An explicit fallback is used for a null mapped result when the target requires a non-null value. It is not a general replacement for every null: a nullable target can retain null even when a default rule is present.

## Conversion can introduce a safe call

Mapping `Int?` to `Long?` uses `value?.toLong()`. Mapping `Int?` to `Long` without a fallback uses `value!!.toLong()`. With a fallback for the `Long` target, it uses a safe conversion followed by an Elvis expression.

For custom converters:

- A nullable source passed to a non-null converter uses `?.let { value -> ... }`.
- A converter that accepts nullable input receives the null value and can decide what it means.
- A nullable converter result going into a required target needs a fallback or a non-null assertion, even when the original source was non-null.

Converter exceptions propagate to the caller. A fallback handles a null result; it does not catch parsing exceptions or exceptions thrown by your code.

## Containers and elements have separate nullability

`List<String>?`, `List<String?>`, and `List<String?>?` express different contracts. The collection's nullability controls whether the container can be null; element nullability controls conversion of each element.

For [maps](maps.md#nullable-maps-keys-and-values), the map property, keys, and values have independent nullability. A default for the map property does not replace individual null keys or values.

Default rules apply to target constructor properties, not individually to collection elements. Use a nullable-aware element converter or a whole-collection converter when you need to replace or discard null elements.

## Test the data boundary

Test null, non-null, missing-property defaults, and nullable converter results for your actual mapper. A successful build checks generated Kotlin types, while these tests check the policy you intend for runtime data.

[Default value modes](../advanced/default-values.md) · [Converter selection](../advanced/custom-type-conversion.md#how-converters-are-selected)
