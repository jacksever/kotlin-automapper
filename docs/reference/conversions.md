---
title: Built-in conversions and precedence
description: Look up supported Kotlin primitive conversions and the order of custom converters, list/set and map transformations, object mapper calls, and direct assignments.
---

# Conversion reference

To predict how `id: String` becomes `id: Long`, first check for a registered converter. Without one, the generated expression is `id.toLong()`. That works for `"42"` and throws for `"unknown"`. Use a [custom converter](../advanced/custom-type-conversion.md) if invalid input needs a different outcome.

## Built-in primitive conversions

Read across from the source property type to the target constructor parameter type. The operations follow the same order as the targets.

| Source    | Targets                                     | Generated operation                                             |
|-----------|---------------------------------------------|-----------------------------------------------------------------|
| `String`  | `Int`, `Long`, `Float`, `Double`, `Boolean` | `toInt()`, `toLong()`, `toFloat()`, `toDouble()`, `toBoolean()` |
| `Int`     | `Long`, `String`                            | `toLong()`, `toString()`                                        |
| `Long`    | `Int`, `String`                             | `toInt()`, `toString()`                                         |
| `Float`   | `Double`, `String`                          | `toDouble()`, `toString()`                                      |
| `Double`  | `Float`, `String`                           | `toFloat()`, `toString()`                                       |
| `Boolean` | `String`                                    | `toString()`                                                    |

No automatic conversion is defined here for `Byte`, `Short`, unsigned numeric types, or `Char`. Compatible values can still be assigned directly. Supply a converter for other transformations. [Character defaults](../advanced/default-values.md#character-defaults) are formatted separately as escaped literals; they do not add a new conversion strategy.

!!! warning "Kotlin's conversion semantics still apply"

    Numeric string parsing can throw; narrowing numeric conversions can lose range or precision. `String.toBoolean()` is not strict validation: strings other than a case-insensitive `"true"` become false. Use a converter when invalid data should be rejected, replaced, or reported differently.

## Property conversion order

1. Resolve a suitable registered **custom converter**.
2. For compatible exact types with no converter work needed, assign directly.
3. Otherwise, try a registered built-in **primitive conversion**.
4. Try supported **list/set element conversion** or **map key/value conversion**, including container copying when required.
5. For compatible types, assign directly. For eligible different custom object types, emit the conventional **`asTarget()` extension call**.
6. If no suitable conversion can be generated for incompatible types, report a processing error.

Converter applicability includes [context requirements](../advanced/context-parameters.md#dependency-resolution). If registered converters match the input/output types but none can obtain unambiguous required context, processing fails instead of silently falling back to a built-in conversion or direct assignment.

After selecting a converter, AutoMapper also checks its [overloaded call](../advanced/custom-type-conversion.md#preserve-the-selected-overload). Unannotated methods do not become registered converters, but can participate in Kotlin overload resolution. If explicit call types cannot preserve the selected declaration, processing fails; this does not trigger a fallback to built-in conversion.

The custom object call assumes an accessible mapper exists. If it does not, Kotlin reports an unresolved extension during compilation. See [nested object mapping](../advanced/nested-object-mapping.md#convert-an-existing-nested-property).

Nullability is applied around the selected conversion: safe calls, fallbacks, or non-null assertions may be added. A converter can return nullable output even when the input is non-null.

## Assignability is not a request to copy

A `Dog` value can be passed to an `Animal` parameter when Kotlin considers it assignable. Likewise, matching generic values and compatible containers can be passed directly. This preserves references unless a converter or container transformation is required.

## Root mappings versus property conversions

`@AutoMapper` root declarations use matching data, enum, or sealed strategies. A primitive pair such as `String -> Int` is a supported **property conversion**, not a root data-class mapper declaration. Wrap values in models or use an ordinary function when you only need a scalar conversion.

[Collection conversions](../guides/collections.md) · [Map conversions](../guides/maps.md) · [Custom converters](../advanced/custom-type-conversion.md) · [Null handling](../guides/nullability.md)
