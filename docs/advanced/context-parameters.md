---
title: Kotlin context parameters in mappers and converters
description: Supply caller-owned dependencies to Kotlin AutoMapper with context parameters. Generate context-aware mapping extensions for converters, collections, generics, and reverse mappings.
---

# Context parameters

Use Kotlin context parameters when a conversion depends on a service or settings supplied by the caller: a formatter, a lookup table, or a conversion policy. Declare the dependency on the mapper method and require it in a registered converter. The generated extension retains that context and calls the converter directly.

!!! tip "Choose the right input"

    Use a source property for model data, a [runtime default parameter](default-values.md#required-runtime-values) for a fallback value, and a context parameter for a dependency that converters need during the call. A context value does not automatically populate target properties.

## A complete example

```kotlin title="Models, converter, and mapper declaration"
import io.github.jacksever.automapper.annotation.AutoConverter
import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule

data class Item(val quantity: Int)
data class ItemDto(val quantity: String)
data class NumberFormat(val prefix: String)

object QuantityConverter {

    @AutoConverter
    context(format: NumberFormat)
    fun encode(value: Int): String = "${format.prefix}$value"

    @AutoConverter
    context(format: NumberFormat)
    fun decode(value: String): Int = value.removePrefix(prefix = format.prefix).toInt()
}

@AutoMapperModule(converters = [QuantityConverter::class])
internal interface ItemMapperModule {

    @AutoMapper
    context(format: NumberFormat)
    fun itemMapper(source: Item): ItemDto
}
```

The source remains the method's **one ordinary parameter**. Context parameters are additional implicit dependencies; they do not count as extra source parameters.

The generated functions have these signatures and bodies; file headers and KDoc are omitted here:

```kotlin title="Generated extensions"
context(format: NumberFormat)
internal fun Item.asItemDto(): ItemDto = ItemDto(
    quantity = QuantityConverter.encode(value = quantity),
)

context(format: NumberFormat)
internal fun ItemDto.asItem(): Item = Item(
    quantity = QuantityConverter.decode(value = quantity),
)
```

The actual generated code may import converter functions and call them without the owner qualifier. Supply the dependency using a Kotlin context scope:

```kotlin title="Call the generated extensions"
val format = NumberFormat(prefix = "qty:")
val item = Item(quantity = 12)

val dto = with(receiver = format) { item.asItemDto() }
val restored = with(receiver = format) { dto.asItem() }

check(value = dto.quantity == "qty:12")
check(value = restored == item)
```

!!! note "Kotlin configuration"

    Use a Kotlin/KSP combination that supports context parameters. The repository's current compiler setup compiles these declarations without additional context flags. This feature uses named context parameters, including `_`, rather than the older context receivers syntax. See the [Kotlin context parameters guide](https://kotlinlang.org/docs/context-parameters.html) for your compiler version.

## Dependency resolution

Kotlin resolves context arguments **by type**, not by parameter name. A mapper can use `settings` while its converter uses `format`; the types determine compatibility. Type aliases and compatible subtypes are supported.

For each registered converter with a compatible input and result, the processor checks whether every context requirement has exactly one compatible value in the generated function's scope. That scope includes declared context parameters and the extension receiver itself. A more specific subtype does not resolve ambiguity between two matching values at the same scope.

| Situation                                                                      | Result                                                       |
|--------------------------------------------------------------------------------|--------------------------------------------------------------|
| One compatible value for every required context type                           | Converter participates in normal selection                   |
| A nullable value for a non-nullable requirement                                | Dependency is not satisfied                                  |
| Multiple matching values for one requirement                                   | Context is ambiguous                                         |
| No usable candidate, but a registered converter matches the input/result types | Processing error explaining the missing or ambiguous context |
| Another applicable converter has all dependencies available                    | Selection proceeds with the available candidates             |

Missing context does not silently replace an intended converter with a built-in representation change. Normal [nullability and specificity rules](custom-type-conversion.md#how-converters-are-selected) still apply to the available candidates.

Context dependency checks select among registered converters; they do not restrict the Kotlin compiler to annotated methods. Other overloads on the selected owner can still conflict with the generated call. AutoMapper fixes the call types or reports a [converter overload diagnostic](custom-type-conversion.md#preserve-the-selected-overload) when the selected declaration cannot be guaranteed.

## Multiple, anonymous, and nullable contexts

These declaration fragments illustrate the supported forms; use your own model and dependency types:

=== "Multiple dependencies"

    ```kotlin
    @AutoMapper(reversible = false)
    context(format: NumberFormat, catalog: ProductCatalog)
    fun productMapper(source: Product): ProductDto
    ```

    A converter may require either dependency or both. Supply both at the call site with nested `with` scopes, or call from a function that already declares the required context.

=== "Anonymous dependency"

    ```kotlin
    @AutoMapper
    context(_: NumberFormat)
    fun itemMapper(source: Item): ItemDto
    ```

    `_` preserves the dependency without introducing a name into the generated body. It is still available to contextual converters.

=== "Nullable dependency"

    ```kotlin
    @AutoConverter
    context(format: NumberFormat?)
    fun encode(value: Int): String = "${format?.prefix.orEmpty()}$value"
    ```

    Declare a compatible context on the mapper. A nullable requirement still needs an implicit argument; callers may supply a nullable value whose value is null. It is not an optional argument.

Named context parameters are retained in generated KDoc. If a context name matches a source property, the generated assignment qualifies that property with `this.`. A name that conflicts with a generated runtime default parameter produces a diagnostic: rename the context parameter or use `_`.

## Generic contexts and converters

Context types participate in generic inference. Type variables used only by a context parameter are retained on the generated function, including their bounds.

```kotlin
interface ValueFormatter<T> {
    fun format(value: T): String
}

data class Value<T>(val payload: T)
data class FormattedValue(val payload: String)

object ValueConverter {

    @AutoConverter
    context(formatter: ValueFormatter<T>)
    fun <T> encode(value: T): String = formatter.format(value = value)
}

@AutoMapperModule(converters = [ValueConverter::class])
internal interface ValueMapperModule {

    @AutoMapper(reversible = false)
    context(formatter: ValueFormatter<T>)
    fun <T> valueMapper(source: Value<T>): FormattedValue
}
```

The generated signature is `context(formatter: ValueFormatter<T>) fun <T> Value<T>.asFormattedValue(): FormattedValue`. Converter type arguments can be inferred from input, result, and available context types. Inherited converter context types retain the registered owner's concrete type arguments.

If context alone leaves a variable unresolved, or yields multiple valid converter instantiations, processing fails with a diagnostic. Give the mapper a context type that determines one instantiation. See [generic mapping](generic-mapping.md) for the other generic constraints.

## Collections, nested mapping, and reverse direction

- Contextual converters work for individual properties, supported collection elements, and [map keys/values](../guides/maps.md#custom-converters-and-context-dependencies), including nullable containers and entries.
- Context remains in scope during recursive target construction and calls to nested mapping extensions. A nested extension must be accessible and its context requirements must be satisfiable; Kotlin checks those calls when compiling generated code.
- Enum and sealed mappings retain the declared contexts too. Data-class leaves can use them for property conversion.
- Both generated directions retain the **same declared context parameters**, even if one direction does not use all of them. Use separate one-way declarations when the two directions need different dependencies.
- Context types remain in generated signatures, and overloads receive distinct JVM names where necessary. This does not give a contextual declaration higher priority during Kotlin overload resolution. Calls can still be ambiguous when several overloads are applicable, especially when otherwise matching contextual and context-free declarations coexist. See [overloads and name conflicts](../reference/generated-code.md#overloads-and-name-conflicts).
- Required opt-ins are propagated from mapper declarations and context types, including generic arguments and bounds, to generated functions.

## Ownership and boundaries

The caller owns context values and their lifetime. AutoMapper does not construct services, consult a DI container, discover new mapper dependencies from converter requirements, or turn context values into target property assignments. Converter owners must still be callable; an `object` with contextual methods is a convenient way to use caller-owned services without instantiating the converter itself.

The generated API follows Kotlin's context argument rules. Declaring a context on a module interface, rather than its annotated method, is not a way to add dependencies to the generated extension. Per-target [KMP generation](../platforms/kotlin-multiplatform.md) and source-set visibility remain unchanged.
