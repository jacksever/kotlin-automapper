---
title: Custom type converters and selection rules
description: Register AutoConverter functions for Kotlin properties and collection elements. Learn scopes, context dependencies, generic inference, nullability, precedence, and opt-ins.
---

# Custom type converters

Use `@AutoConverter` for representation changes and domain-specific transformations that constructor matching cannot express. Define callable functions with **one input parameter and a result type other than `Unit` or `Unit?`**, and register their owner in a mapper module or mapping declaration.

Aliases of `Unit` and inherited generic results resolved to `Unit` are rejected as well. A `Unit` input, a collection containing `Unit`, or a user-defined class named `Unit` remains valid.

## Define and register a converter

```kotlin
import io.github.jacksever.automapper.annotation.AutoConverter
import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule

data class CustomerId(val raw: String)
data class Customer(val id: CustomerId)
data class CustomerDto(val id: String)

object CustomerIdConverter {

    @AutoConverter
    fun encode(value: CustomerId): String = value.raw

    @AutoConverter
    fun decode(value: String): CustomerId = CustomerId(raw = value)
}

@AutoMapperModule(converters = [CustomerIdConverter::class])
internal interface CustomerMapperModule {

    @AutoMapper
    fun customerMapper(source: Customer): CustomerDto
}
```

The generated property assignments call `encode(id)` and `decode(id)` respectively, with imports for the converter functions. Registering an owner makes its annotated methods available; it does not instantiate an ordinary converter class or integrate with a DI container. An `object` is the straightforward choice for callable converter functions.

## Module scope and mapping scope

```kotlin
@AutoMapperModule(converters = [SharedConverter::class])
internal interface MapperModule {

    @AutoMapper(converters = [SpecificConverter::class])
    fun map(source: Source): Target
}
```

This is a scope illustration: substitute your own converter owners and models. Module registration is available to every annotated method in that module. Method registration adds converters for that mapping, including its generated reverse direction.

For the **same declared input/output types and context requirements**, the method-level converter takes priority over the module-level one. Different applicable signatures still go through nullability and specificity selection; local registration does not universally override a more specific signature.

## How converters are selected

1. Find applicable converters, resolving generic arguments, checking their bounds, and ensuring every required context has one available argument.
2. Prefer candidates whose input nullability matches the source property's nullability.
3. Prefer more specific compatible input/output signatures; generic constraints also participate when instantiated signatures match.
4. If candidates remain ambiguous, emit a warning and select the first candidate found.

Avoid relying on discovery order for ambiguous conversions. Narrow the registered scope or signatures until the intended rule is unambiguous.

A matching converter is considered **before built-in conversion or compatible direct assignment**. This lets you normalize a `String -> String` property or override the built-in `Int -> String` representation.

## Nullability adaptation

| Converter signature | Source/target situation | Behavior                               |
|---------------------|-------------------------|----------------------------------------|
| `A -> B`            | Source is `A?`          | Safe call via `?.let { value -> ... }` |
| `A? -> B`           | Source is nullable      | Converter receives null directly       |
| `A -> B?`           | Target requires `B`     | Explicit fallback or `!!`              |
| `A -> B`            | Target is `B?`          | Result can be assigned directly        |

If both a nullable-input and a non-null-input converter apply to an `A?` property, the nullable-input match is preferred. Supply a [DefaultValue](default-values.md) rule to handle a nullable mapped result for a required target. Exceptions thrown inside a converter still propagate.

## Collection elements and whole collections

An element converter such as `CustomerId -> String` also applies inside supported lists and sets. A matching whole-property converter such as `List<CustomerId> -> List<String>` wins before built-in element mapping and can implement filtering or batch logic.

The same rules apply independently to [map keys and values](../guides/maps.md#custom-converters-and-context-dependencies), including generic and contextual converters. A registered whole-map converter wins before entry conversion.

See [collection mapping](../guides/collections.md) for mutable targets, null elements, and allocation behavior.

## Generic and inherited converters

```kotlin
data class Box<T>(val value: T)
data class BoxDto<T>(val value: T)

object BoxConverter {

    @AutoConverter
    fun <T> convert(value: Box<T>): BoxDto<T> = BoxDto(value = value.value)
}
```

Registering `BoxConverter` allows inference of `T` for compatible properties and collection elements. This example provides only the forward conversion. Upper bounds, inherited owner arguments, projected types, and reified constraints are covered in [generic mapping](generic-mapping.md#generic-converters).

## Contextual converters

Converters may declare Kotlin context parameters in addition to their one ordinary input parameter. Declare the needed context explicitly on the `@AutoMapper` method; the generated extension retains it. Compatible context types also participate in generic converter inference.

See [context parameters](context-parameters.md) for a complete example, missing/ambiguous dependency diagnostics, and reverse-mapping behavior. Registration still does not instantiate a converter or its dependencies.

## Experimental API opt-ins

The processor collects applicable opt-in markers from source/target types, the mapper method, context types, and the converters actually used. This includes generic context arguments and type-variable bounds, collection element converters, and inherited converter methods. Required `@OptIn` annotations are added to the generated mapping function.

That does not opt your application code into unrelated experimental APIs. Keep converter declarations and their call sites valid for your Kotlin version.
