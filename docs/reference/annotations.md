---
title: Annotation API reference
description: Reference for AutoMapperModule, AutoMapper, AutoConverter, PropertyMapping, DefaultValue, and DefaultValueSource, with defaults, valid declarations, and guide links.
---

# Annotation API reference

All public annotations and `DefaultValueSource` are in `io.github.jacksever.automapper.annotation`, supplied by the `annotation` artifact. `AutoConverter` has binary retention. The other annotations have source retention and configure build-time generation.

`AutoMapperModule`, `AutoMapper`, and `AutoConverter` can be used through import aliases or Kotlin `typealias` declarations.

## `AutoMapperModule`

Marks the interface containing mapping declarations.

| Argument     | Type               | Default | Purpose                                                       |
|--------------|--------------------|---------|---------------------------------------------------------------|
| `converters` | `Array<KClass<*>>` | `[]`    | Owners of converter functions available throughout the module |

```kotlin
@AutoMapperModule
internal interface UserMapperModule {

    @AutoMapper
    fun map(source: User): UserDto
}
```

An `internal` module generates internal functions; otherwise generated functions are public. Keep modules public or internal as intended for your API. Only annotated methods declared in the module are collected; inherited mapper declarations are not a module-composition mechanism.

## `AutoMapper`

Marks a mapper declaration with one ordinary source parameter and an explicit target return type. Root source and target types must be non-nullable. Explicit [context parameters](../advanced/context-parameters.md) are retained on the generated forward and reverse functions; they are separate from the source parameter.

| Argument           | Type                     | Default | Purpose                                                                        |
|--------------------|--------------------------|---------|--------------------------------------------------------------------------------|
| `reversible`       | `Boolean`                | `true`  | Also generate the reverse extension                                            |
| `converters`       | `Array<KClass<*>>`       | `[]`    | Additional converter owners for this mapping                                   |
| `defaultValues`    | `Array<DefaultValue>`    | `[]`    | Values for missing properties or required null fallbacks in the forward target |
| `propertyMappings` | `Array<PropertyMapping>` | `[]`    | Rename properties, enum entries, or sealed leaves                              |

The declaration's method name appears in diagnostics, KDoc source links, and disambiguating JVM names. It does not set the Kotlin extension name. Root strategies support data/data, enum/enum, and sealed/sealed pairs; generic arguments are resolved within those strategies.

[Quick start](../how-to-use.md) · [Directions](../advanced/unidirectional-mapping.md) · [Generated names](generated-code.md)

## `AutoConverter`

Marks a conversion function inside a registered owner. The annotation has no arguments.

```kotlin
object CodeConverter {

    @AutoConverter
    fun normalize(value: String): String = value.trim()
}
```

Use one ordinary input parameter and a result type other than `Unit` or `Unit?`. Aliases of these types and inherited generic results resolved to `Unit` are rejected too.

Context parameters are supported as implicit dependencies, including generic requirements; the generated mapping must provide one unambiguous value for each required type. Register a non-suspending method on an accessible object, companion object, or a Java static method on the JVM. See [callable converter owners](../advanced/custom-type-conversion.md#callable-converter-owners) for receiver and public inline visibility rules. Generic and inherited converter functions are supported within the resolver's constraints.

[Registration and selection](../advanced/custom-type-conversion.md) · [Compiled converter dependencies](../advanced/custom-type-conversion.md#reuse-a-converter-from-a-compiled-dependency) · [Generic converters](../advanced/generic-mapping.md#generic-converters) · [Context parameters](../advanced/context-parameters.md)

## `PropertyMapping`

Nested configuration used inside `AutoMapper.propertyMappings`.

| Argument | Type     | Required | Purpose                        |
|----------|----------|----------|--------------------------------|
| `from`   | `String` | Yes      | Source property or member name |
| `to`     | `String` | Yes      | Target property or member name |

```kotlin
PropertyMapping(from = "fullName", to = "name")
```

Names are not nested property paths. Automatic reverse generation flips `from` and `to`.

[Property and member renaming](../advanced/property-mapping.md)

## `DefaultValue`

Nested configuration used inside `AutoMapper.defaultValues`.

| Argument   | Type                 | Default  | Purpose                                                    |
|------------|----------------------|----------|------------------------------------------------------------|
| `property` | `String`             | Required | Forward target constructor property name                   |
| `value`    | `String`             | `""`     | Text formatted as a target-typed inline/default expression |
| `source`   | `DefaultValueSource` | `INLINE` | How the value is supplied                                  |

An omitted `value` gives a `String` target an empty string. Other types require a valid character, member name or expression when the default is emitted. See [empty and blank defaults](../advanced/default-values.md#empty-and-blank-defaults). `PARAMETER` ignores `value` and takes its argument at the call site. Default rules are not copied to the reverse direction.

## `DefaultValueSource`

| Entry                    | Meaning                                                         |
|--------------------------|-----------------------------------------------------------------|
| `INLINE`                 | Emit a value expression directly into the generated mapping     |
| `PARAMETER`              | Add a required parameter of the resolved target property's type |
| `PARAMETER_WITH_DEFAULT` | Add an optional parameter with the formatted default expression |

Runtime parameters are currently supported for data-class target roots. See [default values](../advanced/default-values.md) for complete examples and the distinction between fallbacks and overrides.
