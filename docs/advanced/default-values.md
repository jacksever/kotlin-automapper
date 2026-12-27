---
title: Default values and runtime mapping parameters
description: Provide missing target values and null fallbacks with DefaultValue. Compare inline, required parameter, optional parameter, and Kotlin constructor default behavior.
---

# Default values and runtime parameters

`DefaultValue` supplies a value when a target constructor property has no matching source property, or supplies a null fallback when its mapped result must be non-null. It is configured inside `@AutoMapper.defaultValues`.

## Validation of default rules

`DefaultValue.property` must name a target primary-constructor parameter. This is checked for `INLINE`, `PARAMETER`, and `PARAMETER_WITH_DEFAULT`; a misspelled name is a processing error rather than an ignored fallback. Properties declared only in the target class body are not populated by constructor mapping.

Each target property may have one `DefaultValue`. Repeating a property is an error even when both rules have the same value or use different modes. For example, declaring both an inline fallback and a runtime parameter for `name` reports `Duplicate DefaultValue rules for property 'name'`. Choose the mode that expresses the intended fallback; the processor does not select the last declaration.

For sealed roots, inline defaults are checked against the constructor parameters of the mapped compatible leaves. A default may apply to only one leaf; object leaves and leaves without that property do not invalidate it. Runtime parameter modes still require a data-class target root.

A valid fallback is allowed to remain unused when a source value is present. Validation checks the target name and uniqueness, while the existing nullability and value-precedence rules determine when the fallback is applied. Defaults belong to the forward target and are not copied into an automatically generated reverse mapping.

## Choose a value source

| Mode                       | Generated API                                        | Use it for                                               |
|----------------------------|------------------------------------------------------|----------------------------------------------------------|
| `INLINE` (default)         | The value is written into the constructor expression | Fixed labels, numeric values, enum entries               |
| `PARAMETER`                | A required mapping-function parameter                | Tenant IDs or other target values supplied by the caller |
| `PARAMETER_WITH_DEFAULT`   | An optional parameter with a default expression      | A conventional fallback callers can override             |
| Kotlin constructor default | The argument is omitted when no source/rule exists   | Defaults already owned by the target model               |

Each declaration and usage pair is independent. Put its declarations in one package, build with KSP, and call the generated extensions from a function or test in that package. Import extensions when calling from another package. Generated-code tabs show essential bodies without file headers, KDoc, or generated JVM names. Runtime parameter modes currently require a **data-class target root**.

## Inline values

Use fixed values for missing properties or null fallbacks. A present source value wins over the fallback:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue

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
        fun map(source: User): UserEntity
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun User.asUserEntity(): UserEntity = UserEntity(
        id = id,
        address = address ?: "Unknown",
        role = Role.GUEST,
    )
    ```

=== "Usage"

    ```kotlin
    val present = User(id = 7L, address = "Oslo")
    val absent = User(id = 8L, address = null)

    val presentTarget = present.asUserEntity()
    val absentTarget = absent.asUserEntity()

    check(value = presentTarget == UserEntity(id = 7L, address = "Oslo", role = Role.GUEST))
    check(value = absentTarget == UserEntity(id = 8L, address = "Unknown", role = Role.GUEST))
    ```

The source has no `role`, so the rule supplies `Role.GUEST`. Its `address` property exists but can be null, so the rule acts as a fallback for that required target value.

### How value strings become Kotlin code

| Target type                   | Example `value`               | Interpretation                                                              |
|-------------------------------|-------------------------------|-----------------------------------------------------------------------------|
| `String`                      | `"Unknown"`                   | A quoted Kotlin string literal is generated; do not add expression syntax   |
| [Char](#character-defaults)   | `"X"`, `"\n"`, `"\\"`         | An escaped Kotlin character literal                                         |
| Enum                          | `"GUEST"` or `"Role.GUEST"`   | Member of the target enum type                                              |
| Sealed type                   | `"Empty"`                     | Member reference such as `Result.Empty`; suitable for an object leaf        |
| Other types                   | `"0"`, `"42L"`, `"true"`      | Kotlin code emitted as an expression                                        |

Values are not an arbitrary expression language with automatic imports. Referenced symbols must resolve in the generated file. Prefer runtime parameters or converters for computed objects and complex expressions.

### Empty and blank defaults

Omitting `value` is equivalent to passing `value = ""`. For a missing `count: Int`, the rule `DefaultValue(property = "count")` leaves the generated assignment without an expression. KSP reports `Empty default value for type 'Int'` at the mapper declaration and identifies the target property.

Choose who supplies the value:

=== "Fixed fallback"

    ```kotlin
    DefaultValue(property = "count", value = "0")
    ```

    The constructor receives `count = 0`.

=== "Caller must supply it"

    ```kotlin
    DefaultValue(property = "count", source = DefaultValueSource.PARAMETER)
    ```

    The extension requires `count: Int`. The processor ignores the annotation's `value`.

=== "Caller can override it"

    ```kotlin
    DefaultValue(
        property = "count",
        value = "0",
        source = DefaultValueSource.PARAMETER_WITH_DEFAULT,
    )
    ```

    The extension declares `count: Int = 0`.

An inline fallback is formatted only when the generated body uses it. For example, mapping `Int` directly to `Int` needs no fallback, while mapping `Int?` to `Int` with an explicit fallback needs a valid expression after `?:`. An optional runtime parameter always needs its default expression, even when the source property is non-null.

!!! note "Whitespace can be data"
    A `String` preserves empty text and spaces. A single space is a valid `Char`. Enum and sealed references need a non-blank member name after the final dot, so use `"Role.GUEST"` instead of `"Role."`. Other expressions must contain at least one non-whitespace character. The Kotlin compiler checks expression syntax and resolves referenced names.

## Character defaults

`Char` values are read from the annotation's Kotlin string and emitted as escaped character literals. Both `INLINE` and `PARAMETER_WITH_DEFAULT` use this formatting. You can provide one raw character or surround that character with one pair of single quotes:

| Annotation `value`   | Generated literal   | Character                                       |
|----------------------|---------------------|-------------------------------------------------|
| `"X"`                | `'X'`               | Ordinary character                              |
| `"'X'"`              | `'X'`               | The same character with optional outer quotes   |
| `"'"`                | `'\''`              | Apostrophe                                      |
| `"\\"`               | `'\\'`              | Backslash                                       |
| `"\n"`               | `'\n'`              | Line feed                                       |
| `"\r"`               | `'\r'`              | Carriage return                                 |
| `"\t"`               | `'\t'`              | Tab                                             |
| `"\u0000"`           | `'\u0000'`          | NUL                                             |
| `"\u0416"`           | `'Ж'`               | Unicode BMP character                           |

Kotlin decodes escapes in the annotation string before processing. `value = "\n"` contains one LF character; `value = "\\n"` contains a backslash and the letter `n`, so it is not one `Char`. The processor does not interpret textual escape sequences a second time. Only one surrounding pair of quotes is removed, and the result must contain one character. A bare apostrophe is itself a valid character; an empty quoted value or extra quote wrappers around another character are rejected.

A Kotlin `Char` is one UTF-16 code unit. Empty values, values containing several units, and supplementary characters represented by a surrogate pair cannot be formatted as one character literal. When a character literal is needed, invalid values report **`Invalid Char default value`**, including the property and mapper method, before the mapper file is written. Use `String` when the value needs more than one code unit.

### Override a character fallback

This example declares a backslash as the optional fallback and allows a caller to supply another character:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue
    import io.github.jacksever.automapper.annotation.DefaultValueSource

    data class CharacterInput(val marker: Char?)
    data class CharacterOutput(val marker: Char)

    @AutoMapperModule
    internal interface CharacterMapperModule {

        @AutoMapper(
            reversible = false,
            defaultValues = [
                DefaultValue(
                    property = "marker",
                    value = "\\",
                    source = DefaultValueSource.PARAMETER_WITH_DEFAULT,
                ),
            ],
        )
        fun map(source: CharacterInput): CharacterOutput
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun CharacterInput.asCharacterOutput(marker: Char = '\\'): CharacterOutput = CharacterOutput(
        marker = this.marker ?: marker,
    )
    ```

=== "Usage"

    ```kotlin
    val missing = CharacterInput(marker = null)
    val present = CharacterInput(marker = 'P')

    check(value = missing.asCharacterOutput().marker == '\\')
    check(value = missing.asCharacterOutput(marker = '\t').marker == '\t')
    check(value = present.asCharacterOutput(marker = 'X').marker == 'P')
    ```

The caller's character is a fallback: a present source value still wins. With `PARAMETER`, the caller supplies the `Char` directly and the annotation's `value` string is not formatted.

## Required runtime values

Use `PARAMETER` when the caller must supply a missing target value:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue
    import io.github.jacksever.automapper.annotation.DefaultValueSource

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
        fun map(source: Document): StoredDocument
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun Document.asStoredDocument(tenantId: String): StoredDocument = StoredDocument(
        title = title,
        tenantId = tenantId,
    )
    ```

=== "Usage"

    ```kotlin
    val source = Document(title = "Notes")

    val first = source.asStoredDocument(tenantId = "tenant-7")
    val second = source.asStoredDocument(tenantId = "tenant-8")

    check(value = first == StoredDocument(title = "Notes", tenantId = "tenant-7"))
    check(value = second == StoredDocument(title = "Notes", tenantId = "tenant-8"))
    ```

The runtime parameter type is the resolved target constructor type, including generic arguments. The mapper declaration itself still has exactly one ordinary source parameter. If a matching nullable source property exists instead, a runtime parameter can supply its required null fallback; see [runtime null fallbacks](../guides/nullability.md#choose-a-fallback-at-the-call-site).

For a service or settings dependency used by converters, declare [context parameters](context-parameters.md). Context values do not automatically supply a missing target value or runtime fallback argument.

## Optional runtime fallbacks

Use `PARAMETER_WITH_DEFAULT` for a conventional fallback that callers can override:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue
    import io.github.jacksever.automapper.annotation.DefaultValueSource

    data class OptionalLabel(val label: String?)
    data class RequiredLabel(val label: String)

    @AutoMapperModule
    internal interface LabelMapperModule {

        @AutoMapper(
            reversible = false,
            defaultValues = [
                DefaultValue(
                    property = "label",
                    value = "Untitled",
                    source = DefaultValueSource.PARAMETER_WITH_DEFAULT,
                ),
            ],
        )
        fun map(source: OptionalLabel): RequiredLabel
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun OptionalLabel.asRequiredLabel(label: String = "Untitled"): RequiredLabel = RequiredLabel(
        label = this.label ?: label,
    )
    ```

=== "Usage"

    ```kotlin
    val absent = OptionalLabel(label = null)
    val present = OptionalLabel(label = "Saved")

    val conventional = absent.asRequiredLabel()
    val overridden = absent.asRequiredLabel(label = "Draft")
    val preserved = present.asRequiredLabel(label = "Draft")

    check(value = conventional.label == "Untitled")
    check(value = overridden.label == "Draft")
    check(value = preserved.label == "Saved")
    ```

The generated assignment qualifies `this.label` to distinguish the source property from the runtime parameter. The argument remains a fallback, so an existing non-null source value is retained.

## Overloads with runtime parameters

Suppose a search filter accepts either text or numeric IDs. Both mappings use the same receiver and target. The runtime parameter selects which field to populate.

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue
    import io.github.jacksever.automapper.annotation.DefaultValueSource

    data class Query(val limit: Int)

    data class Filter(
        val limit: Int,
        val ids: List<Int> = emptyList(),
        val words: List<String> = emptyList(),
    )

    @AutoMapperModule
    internal interface QueryMapperModule {

        @AutoMapper(
            reversible = false,
            defaultValues = [DefaultValue(property = "ids", source = DefaultValueSource.PARAMETER)],
        )
        fun withIds(source: Query): Filter

        @AutoMapper(
            reversible = false,
            defaultValues = [DefaultValue(property = "words", source = DefaultValueSource.PARAMETER)],
        )
        fun withWords(source: Query): Filter
    }
    ```

=== "Usage"

    ```kotlin
    val query = Query(limit = 10)

    val text = query.asFilter(words = listOf("Kotlin"))
    val selected = query.asFilter(ids = listOf(7, 42))

    check(value = selected == Filter(limit = 10, ids = listOf(7, 42)))
    check(value = text == Filter(limit = 10, words = listOf("Kotlin")))
    ```

=== "Generated extensions"

    ```kotlin
    import kotlin.jvm.JvmName

    @JvmName("asFilter_withIds")
    internal fun Query.asFilter(ids: List<Int>): Filter = Filter(
        limit = limit,
        ids = ids,
    )

    @JvmName("asFilter_withWords")
    internal fun Query.asFilter(words: List<String>): Filter = Filter(
        limit = limit,
        words = words,
    )
    ```

Both lists erase to `java.util.List` on the JVM. AutoMapper assigns [distinct JVM names](../reference/generated-code.md#overloads-and-name-conflicts) automatically. Kotlin callers use `asFilter` in both cases. This also applies to `PARAMETER_WITH_DEFAULT`.

!!! tip "Disambiguate empty or omitted arguments"
    Use `query.asFilter(ids = emptyList())` or `query.asFilter(emptyList<Int>())` when the element type would otherwise be unclear. If both overloads have optional parameters, passing no arguments can be ambiguous.

## Combine renaming with a fallback

`PropertyMapping.from` names the source property. `DefaultValue.property` names the **target** property after that rename:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue
    import io.github.jacksever.automapper.annotation.PropertyMapping

    data class IncomingProfile(val displayName: String?)
    data class Profile(val name: String)

    @AutoMapperModule
    internal interface ProfileMapperModule {

        @AutoMapper(
            reversible = false,
            propertyMappings = [PropertyMapping(from = "displayName", to = "name")],
            defaultValues = [DefaultValue(property = "name", value = "Anonymous")],
        )
        fun map(source: IncomingProfile): Profile
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun IncomingProfile.asProfile(): Profile = Profile(
        name = displayName ?: "Anonymous",
    )
    ```

=== "Usage"

    ```kotlin
    val present = IncomingProfile(displayName = "Ada")
    val absent = IncomingProfile(displayName = null)

    val presentTarget = present.asProfile()
    val absentTarget = absent.asProfile()

    check(value = presentTarget.name == "Ada")
    check(value = absentTarget.name == "Anonymous")
    ```

Using `property = "displayName"` would not configure the target's `name` fallback. Constructor defaults, missing source properties, and nullable targets follow their own precedence rules; see the [missing-property and nullability examples](../guides/nullability.md#missing-properties-and-constructor-defaults).

## Rules that are easy to miss

- `property` names the target constructor property, including after a rename.
- A Kotlin constructor default is used only when the argument is omitted, not automatically when a matching source property is null.
- A nullable target can retain null; an explicit fallback is used for a null mapped value when the target requires non-null.
- Fallbacks do not catch exceptions from converters or parsing functions.
- Default rules are not copied into automatically generated reverse mappings.
- Outer rules are not automatically forwarded into a recursively constructed nested object. Use a suitable constructor default, a separate mapping, or a converter for nested policies.

[Nullability guide](../guides/nullability.md) · [Mapping directions](unidirectional-mapping.md) · [Generic runtime defaults](generic-mapping.md#runtime-defaults)
