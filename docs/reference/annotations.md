---
title: Annotation API reference
description: Reference for AutoMapperModule, AutoMapper, AutoConverter, PropertyMapping, DefaultValue, and DefaultValueSource, with defaults, valid declarations, and guide links.
---

# Annotation API reference

Import annotations from `io.github.jacksever.automapper.annotation` in the `annotation` artifact.

| Task                                          | Annotation or option                                                            |
|-----------------------------------------------|---------------------------------------------------------------------------------|
| Group mappings and share converters           | [`@AutoMapperModule`](#automappermodule)                                        |
| Declare a source and target pair              | [`@AutoMapper`](#automapper)                                                    |
| Transform a value in Kotlin                   | [`@AutoConverter`](#autoconverter)                                              |
| Rename a field, enum entry, or sealed variant | [`PropertyMapping`](#propertymapping)                                           |
| Supply a missing value or handle null         | [`DefaultValue`](#defaultvalue) and [`DefaultValueSource`](#defaultvaluesource) |

`AutoConverter` has binary retention so a processor can discover converters in compiled dependencies. The other annotations have source retention.

`AutoMapperModule`, `AutoMapper`, and `AutoConverter` can be used through import aliases or Kotlin `typealias` declarations.

## `AutoMapperModule`

Marks the interface containing mapping declarations.

| Argument     | Type               | Default | Purpose                                                       |
|--------------|--------------------|---------|---------------------------------------------------------------|
| `mappers`    | `Array<KClass<*>>` | `[]`    | Mapper modules for nested calls across packages (0.14.0+)     |
| `converters` | `Array<KClass<*>>` | `[]`    | Owners of converter functions available throughout the module |

```kotlin
@AutoMapperModule
internal interface UserMapperModule {

    @AutoMapper
    fun map(source: User): UserDto
}
```

An `internal` module generates `internal` extensions. Other modules generate public extensions.

Mappers in the same package work together automatically. For [mappers in other packages](../advanced/nested-object-mapping.md#mappers-in-different-packages), use `@AutoMapperModule(mappers = [AddressMapperModule::class])`. Each entry must be an `@AutoMapperModule` in the same compilation. The caller does not inherit that module’s registrations.

Starting with **0.15.0**, AutoMapper checks whether Kotlin could select a different generated overload. If you need both, [choose one explicitly in a converter](../advanced/nested-object-mapping.md#select-an-overload-explicitly).

### Inherited methods

To generate an extension for an inherited method, override it in your mapper module and add `@AutoMapper` with the settings you want.

```kotlin
data class User(val id: Int)
data class UserDto(val id: Int)

interface BaseMapper {

    @AutoMapper(reversible = false)
    fun map(source: UserDto): User
}

@AutoMapperModule
interface UserMapper : BaseMapper {

    @AutoMapper(reversible = false)
    override fun map(source: UserDto): User
}
```

`UserMapper` generates only `UserDto.asUser()` because the override sets `reversible = false`.

- If KSP finds `@AutoMapper` only on base methods, it warns once and generates no extensions for the module.
- If the module declares its own annotated methods, KSP generates extensions for those methods and silently skips the inherited ones.

!!! note "Inherited methods from dependencies"
    Add `@AutoMapper` to the override even if the base method is already annotated.
    When the base interface comes from a compiled dependency, KSP can't warn you if you forget.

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

- **Owner.** Use a non-suspending method on an accessible Kotlin object or companion object. On the JVM, you can also register a Java static method. See [callable converter owners](../advanced/custom-type-conversion.md#callable-converter-owners) for receiver and public inline visibility rules.
- **Dependencies.** Each required context type must have exactly one matching value in scope, including after generic type inference.
- **Generics and inheritance.** The processor can use inherited methods and generic converters when it can resolve their signatures.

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
