---
title: Nullability and required target values
description: Complete Kotlin AutoMapper nullability examples for nullable roots and properties, missing values, constructor defaults, runtime fallbacks, converter results, nested objects, and collection or map entries.
---

# Nullability and required values

Nullable properties are supported. Choose what null means at each boundary: preserve it in a nullable target, provide a fallback for a required value, or handle it in a converter. Generated Kotlin follows that policy; a successful build does not prove that runtime values are non-null.

## Choose an example

Each declaration and usage pair is independent. Put its declarations in one package, build with KSP, and call the generated extensions from a function or test in that package. Import the extensions when calling them from another package. Generated-code tabs show the essential bodies without file headers, KDoc, or generated JVM names.

| Your task                                                | Example                                                                                       |
|----------------------------------------------------------|-----------------------------------------------------------------------------------------------|
| Map a nullable model reference                           | [Handle a nullable root at the call site](#handle-a-nullable-root-at-the-call-site)           |
| Understand a nullable-to-required failure                | [Required values without a fallback](#map-to-a-required-property-without-a-fallback)          |
| Replace null with a fixed value                          | [Supply a fallback](#supply-a-fallback)                                                       |
| Let callers choose a replacement                         | [Required and optional runtime fallbacks](#choose-a-fallback-at-the-call-site)                |
| Distinguish an absent property from a null value         | [Missing properties and constructor defaults](#missing-properties-and-constructor-defaults)   |
| Understand defaults on nullable targets                  | [Nullable targets can retain null](#nullable-targets-can-retain-null)                         |
| Convert a nullable number safely                         | [Safe primitive conversions](#conversion-can-introduce-a-safe-call)                           |
| Replace a null converter result                          | [Nullable converter results](#provide-a-fallback-for-a-null-converter-result)                 |
| Understand why a fallback did not prevent an exception   | [Converter exceptions](#fallbacks-do-not-catch-converter-exceptions)                          |
| Map an optional nested model                             | [Nullable nested objects](#map-a-nullable-nested-object)                                      |
| Separate collection and element policies                 | [Null containers and null elements](#containers-and-elements-have-separate-nullability)       |
| Give each null element a replacement                     | [Nullable-input element converters](#replace-null-elements-with-a-converter)                  |
| Handle null maps, keys, and values                       | [Independent map nullability](#maps-keys-and-values-have-independent-nullability)             |

## Property nullability rules

This table describes ordinary assignment and built-in conversions without an explicit fallback or a custom converter changing the null policy:

| Source property   | Target property   | Behavior                                                         |
|-------------------|-------------------|------------------------------------------------------------------|
| Non-null          | Non-null          | Assign or convert normally                                       |
| Non-null          | Nullable          | Assign or convert normally                                       |
| Nullable          | Nullable          | Preserve null; use a safe call when conversion is needed         |
| Nullable          | Non-null          | Assert non-null with `!!` before or after conversion as needed   |

A custom converter can accept nullable input or return a nullable result independently of the property declarations. Its contract participates in [converter selection](../advanced/custom-type-conversion.md#how-converters-are-selected).

### Handle a nullable root at the call site

Root mapper declarations must use **non-nullable source and target models**. Keep the generated function non-nullable and decide what to do with an absent model at the call site:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class User(val id: Int)
    data class UserDto(val id: Long)

    @AutoMapperModule
    internal interface UserMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: User): UserDto
    }
    ```

=== "Usage"

    ```kotlin
    val present: User? = User(id = 7)
    val absent: User? = null

    val presentDto = present?.asUserDto()
    val absentDto = absent?.asUserDto()

    check(value = presentDto == UserDto(id = 7L))
    check(value = absentDto == null)
    ```

The generated receiver is `User`, not `User?`. The caller's safe call skips mapping for an absent root. Use your own Elvis expression or validation if the calling API requires a result even when the entire source model is absent.

### Map to a required property without a fallback

Nullable-to-required mapping is allowed. Without an explicit policy, a non-null assertion makes the generated code type-correct but can fail for null data:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class OptionalName(val name: String?)
    data class RequiredName(val name: String)

    @AutoMapperModule
    internal interface NameMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: OptionalName): RequiredName
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun OptionalName.asRequiredName(): RequiredName = RequiredName(
        name = name!!,
    )
    ```

=== "Usage"

    ```kotlin
    val present = OptionalName(name = "Ada")
    val absent = OptionalName(name = null)

    val target = present.asRequiredName()
    val failure = runCatching { absent.asRequiredName() }.exceptionOrNull()

    check(value = target.name == "Ada")
    check(value = failure is NullPointerException)
    ```

!!! warning "Generation does not validate runtime data"

    A generated function can throw on null. Add a `DefaultValue` rule, use a nullable target, or provide a converter with the intended null policy. Test the null case even if all your usual fixtures contain values.

## Supply a fallback

An inline `DefaultValue` replaces a null mapped value when the target property requires a non-null value. A present value remains unchanged:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue

    data class OptionalProfile(val name: String?)
    data class RequiredProfile(val name: String)

    @AutoMapperModule
    internal interface ProfileMapperModule {

        @AutoMapper(
            reversible = false,
            defaultValues = [DefaultValue(property = "name", value = "Anonymous")],
        )
        fun map(source: OptionalProfile): RequiredProfile
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun OptionalProfile.asRequiredProfile(): RequiredProfile = RequiredProfile(
        name = name ?: "Anonymous",
    )
    ```

=== "Usage"

    ```kotlin
    val present = OptionalProfile(name = "Ada")
    val absent = OptionalProfile(name = null)
    val blank = OptionalProfile(name = "")

    val presentTarget = present.asRequiredProfile()
    val absentTarget = absent.asRequiredProfile()
    val blankTarget = blank.asRequiredProfile()

    check(value = presentTarget.name == "Ada")
    check(value = absentTarget.name == "Anonymous")
    check(value = blankTarget.name == "")
    ```

A null fallback does not also replace empty strings, zeroes, or empty containers. Normalize those values explicitly in a converter if your domain treats them as missing. After a property rename, `DefaultValue.property` names the **target** property.

### Choose a fallback at the call site

Use a required runtime parameter when the caller must choose a value, or an optional runtime parameter for a conventional replacement that callers can override:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue
    import io.github.jacksever.automapper.annotation.DefaultValueSource

    data class OptionalLabel(val label: String?)
    data class RequiredLabel(val label: String)
    data class PreferredLabel(val label: String)

    @AutoMapperModule
    internal interface LabelMapperModule {

        @AutoMapper(
            reversible = false,
            defaultValues = [
                DefaultValue(property = "label", source = DefaultValueSource.PARAMETER),
            ],
        )
        fun requiredMapper(source: OptionalLabel): RequiredLabel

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
        fun preferredMapper(source: OptionalLabel): PreferredLabel
    }
    ```

=== "Usage"

    ```kotlin
    val absent = OptionalLabel(label = null)
    val present = OptionalLabel(label = "Saved")

    val required = absent.asRequiredLabel(label = "No label")
    val conventional = absent.asPreferredLabel()
    val overridden = absent.asPreferredLabel(label = "Draft")
    val preserved = present.asPreferredLabel(label = "Draft")

    check(value = required.label == "No label")
    check(value = conventional.label == "Untitled")
    check(value = overridden.label == "Draft")
    check(value = preserved.label == "Saved")
    ```

The generated functions have `label: String` and `label: String = "Untitled"` parameters respectively. Their assignments use `this.label ?: label`, qualifying the source property to distinguish it from the parameter. These are fallback arguments, not unconditional overrides. See [default value modes](../advanced/default-values.md) for expression formatting and target restrictions.

## Missing properties and constructor defaults

An absent source property and a matching property whose value is null take different paths:

| Situation                                                        | Behavior                                                                         |
|------------------------------------------------------------------|----------------------------------------------------------------------------------|
| No matching source property, explicit `DefaultValue`             | Use the configured value                                                         |
| No matching source property, target constructor default          | Omit the argument so Kotlin uses the constructor default                         |
| No matching source property, nullable target without a default   | Assign null                                                                      |
| Matching source property whose mapped result is null             | Apply the target's nullability policy; a constructor default is not a fallback   |

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class SparseProfile(val id: Int)
    data class NullableProfile(val id: Int, val displayName: String?)
    data class ProfileDto(
        val id: Int,
        val displayName: String? = "From constructor",
        val note: String?,
    )

    @AutoMapperModule
    internal interface ProfileMapperModule {

        @AutoMapper(reversible = false)
        fun sparseMapper(source: SparseProfile): ProfileDto

        @AutoMapper(reversible = false)
        fun nullableMapper(source: NullableProfile): ProfileDto
    }
    ```

=== "Usage"

    ```kotlin
    val missingProperty = SparseProfile(id = 7)
    val nullProperty = NullableProfile(id = 7, displayName = null)
    val presentProperty = NullableProfile(id = 7, displayName = "Ada")

    val missingDto = missingProperty.asProfileDto()
    val nullDto = nullProperty.asProfileDto()
    val presentDto = presentProperty.asProfileDto()

    check(value = missingDto.displayName == "From constructor")
    check(value = nullDto.displayName == null)
    check(value = presentDto.displayName == "Ada")
    check(value = missingDto.note == null && nullDto.note == null && presentDto.note == null)
    ```

For `SparseProfile`, the generated constructor omits `displayName`. For `NullableProfile`, it explicitly supplies the source value, including null. Neither source has `note`, so the nullable target property receives null.

A required missing property without a default must be constructible by the supported [nested-object rules](../advanced/nested-object-mapping.md), or processing fails. See [missing-property diagnostics](../troubleshooting.md) when no source value or construction strategy is available.

### Nullable targets can retain null

An explicit default fills a missing property, including a nullable one. It does not generally replace a matching source property's null value when the target itself is nullable:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue

    data class MissingLabel(val id: Int)
    data class OptionalLabel(val id: Int, val label: String?)
    data class LabelDto(val id: Int, val label: String? = "From constructor")

    @AutoMapperModule
    internal interface LabelMapperModule {

        @AutoMapper(
            reversible = false,
            defaultValues = [DefaultValue(property = "label", value = "Anonymous")],
        )
        fun missingMapper(source: MissingLabel): LabelDto

        @AutoMapper(
            reversible = false,
            defaultValues = [DefaultValue(property = "label", value = "Anonymous")],
        )
        fun optionalMapper(source: OptionalLabel): LabelDto
    }
    ```

=== "Usage"

    ```kotlin
    val missing = MissingLabel(id = 7)
    val absent = OptionalLabel(id = 7, label = null)
    val present = OptionalLabel(id = 7, label = "Saved")

    val missingDto = missing.asLabelDto()
    val absentDto = absent.asLabelDto()
    val presentDto = present.asLabelDto()

    check(value = missingDto.label == "Anonymous")
    check(value = absentDto.label == null)
    check(value = presentDto.label == "Saved")
    ```

The explicit rule overrides the constructor default for the missing property. For the matching nullable property, the generated assignment preserves null. To replace that null while keeping a nullable target type, register a nullable-input converter that returns the desired replacement. See [nullable-input converter examples](../advanced/custom-type-conversion.md#choose-between-nullable-and-non-null-inputs).

## Conversion can introduce a safe call

Built-in conversions preserve null for a nullable target. For a required target with a fallback, conversion runs only for a present value and the fallback supplies the required target type:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue

    data class OptionalCount(val count: Int?)
    data class NullableCountDto(val count: Long?)
    data class RequiredCountDto(val count: Long)

    @AutoMapperModule
    internal interface CountMapperModule {

        @AutoMapper(reversible = false)
        fun nullableMapper(source: OptionalCount): NullableCountDto

        @AutoMapper(
            reversible = false,
            defaultValues = [DefaultValue(property = "count", value = "0L")],
        )
        fun requiredMapper(source: OptionalCount): RequiredCountDto
    }
    ```

=== "Generated extensions"

    ```kotlin
    internal fun OptionalCount.asNullableCountDto(): NullableCountDto = NullableCountDto(
        count = count?.toLong(),
    )

    internal fun OptionalCount.asRequiredCountDto(): RequiredCountDto = RequiredCountDto(
        count = count?.toLong() ?: 0L,
    )
    ```

=== "Usage"

    ```kotlin
    val present = OptionalCount(count = 7)
    val absent = OptionalCount(count = null)

    val presentNullable = present.asNullableCountDto()
    val absentNullable = absent.asNullableCountDto()
    val presentRequired = present.asRequiredCountDto()
    val absentRequired = absent.asRequiredCountDto()

    check(value = presentNullable.count == 7L)
    check(value = absentNullable.count == null)
    check(value = presentRequired.count == 7L)
    check(value = absentRequired.count == 0L)
    ```

Without the explicit fallback, the required-target expression would be `count!!.toLong()` and a null source value would fail. Safe calls protect against null receivers; they do not catch an exception thrown by a conversion such as `String.toInt()`.

### Provide a fallback for a null converter result

Null can arise from the source property or from a converter. A non-null-input converter is skipped for a null source; its own nullable return type can also produce null for a present source value:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue
    import io.github.jacksever.automapper.annotation.DefaultValueSource

    data class OptionalQuantity(val quantity: String?)
    data class ParsedQuantity(val quantity: Int)

    object QuantityConverter {

        @AutoConverter
        fun decode(value: String): Int? = value.toIntOrNull()
    }

    @AutoMapperModule(converters = [QuantityConverter::class])
    internal interface QuantityMapperModule {

        @AutoMapper(
            reversible = false,
            defaultValues = [
                DefaultValue(property = "quantity", source = DefaultValueSource.PARAMETER),
            ],
        )
        fun map(source: OptionalQuantity): ParsedQuantity
    }
    ```

=== "Usage"

    ```kotlin
    val valid = OptionalQuantity(quantity = "12")
    val invalid = OptionalQuantity(quantity = "many")
    val absent = OptionalQuantity(quantity = null)

    val parsed = valid.asParsedQuantity(quantity = 0)
    val invalidResult = invalid.asParsedQuantity(quantity = 0)
    val absentResult = absent.asParsedQuantity(quantity = 0)

    check(value = parsed.quantity == 12)
    check(value = invalidResult.quantity == 0)
    check(value = absentResult.quantity == 0)
    ```

The assignment is equivalent to `this.quantity?.let { value -> QuantityConverter.decode(value = value) } ?: quantity`. The fallback covers both null paths. A converter accepting `String?` would receive null directly instead; see [converter nullability adaptation](../advanced/custom-type-conversion.md#nullability-adaptation).

### Fallbacks do not catch converter exceptions

Returning null and throwing an exception are different outcomes. A fallback can handle the first; an exception propagates to the caller:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue

    data class QuantityText(val quantity: String?)
    data class QuantityDto(val quantity: Int)

    object StrictQuantityConverter {

        @AutoConverter
        fun decode(value: String): Int = value.toInt()
    }

    @AutoMapperModule(converters = [StrictQuantityConverter::class])
    internal interface QuantityMapperModule {

        @AutoMapper(
            reversible = false,
            defaultValues = [DefaultValue(property = "quantity", value = "0")],
        )
        fun map(source: QuantityText): QuantityDto
    }
    ```

=== "Usage"

    ```kotlin
    val valid = QuantityText(quantity = "12")
    val absent = QuantityText(quantity = null)
    val invalid = QuantityText(quantity = "many")

    val parsed = valid.asQuantityDto()
    val replaced = absent.asQuantityDto()
    val failure = runCatching { invalid.asQuantityDto() }.exceptionOrNull()

    check(value = parsed.quantity == 12)
    check(value = replaced.quantity == 0)
    check(value = failure is NumberFormatException)
    ```

The safe call skips the converter for a null source. It still invokes `toInt()` for `"many"`, so the fallback does not run. Use a deliberately nullable conversion such as `toIntOrNull()` when malformed text should enter the fallback path, or handle the exception at the application's boundary.

### Map a nullable nested object

Declare an accessible mapping for the nested model pair. A nullable nested source uses a safe call when its target property is nullable:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Address(val city: String)
    data class AddressDto(val city: String)
    data class Profile(val address: Address?)
    data class ProfileDto(val address: AddressDto?)

    @AutoMapperModule
    internal interface ProfileMapperModule {

        @AutoMapper(reversible = false)
        fun addressMapper(source: Address): AddressDto

        @AutoMapper(reversible = false)
        fun profileMapper(source: Profile): ProfileDto
    }
    ```

=== "Usage"

    ```kotlin
    val present = Profile(address = Address(city = "Oslo"))
    val absent = Profile(address = null)

    val presentDto = present.asProfileDto()
    val absentDto = absent.asProfileDto()

    check(value = presentDto.address == AddressDto(city = "Oslo"))
    check(value = absentDto.address == null)
    ```

The generated assignment calls `address?.asAddressDto()`. This handles a matching nested property. Constructing a missing nested property from flat source fields has separate [nested-object rules](../advanced/nested-object-mapping.md); outer default rules are not automatically forwarded into that construction.

## Containers and elements have separate nullability

`List<Int>?` permits a null container, `List<Int?>` permits null elements, and `List<Int?>?` permits both. A property fallback replaces a null container; it is not passed into the conversion of each element.

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue
    import io.github.jacksever.automapper.annotation.DefaultValueSource

    data class OptionalBatch(val items: List<Int?>?)
    data class NullableBatchDto(val items: List<Long?>?)
    data class RequiredBatchDto(val items: List<Long?>)
    data class StrictBatchDto(val items: List<Long>)

    @AutoMapperModule
    internal interface BatchMapperModule {

        @AutoMapper(reversible = false)
        fun nullableMapper(source: OptionalBatch): NullableBatchDto

        @AutoMapper(
            reversible = false,
            defaultValues = [
                DefaultValue(property = "items", source = DefaultValueSource.PARAMETER),
            ],
        )
        fun requiredMapper(source: OptionalBatch): RequiredBatchDto

        @AutoMapper(
            reversible = false,
            defaultValues = [
                DefaultValue(property = "items", source = DefaultValueSource.PARAMETER),
            ],
        )
        fun strictMapper(source: OptionalBatch): StrictBatchDto
    }
    ```

=== "Usage"

    ```kotlin
    val absent = OptionalBatch(items = null)
    val entries = OptionalBatch(items = listOf(1, null))
    val empty = OptionalBatch(items = emptyList())
    val fallback = listOf(99L)

    val nullable = absent.asNullableBatchDto()
    val replaced = absent.asRequiredBatchDto(items = fallback)
    val preserved = entries.asRequiredBatchDto(items = fallback)
    val keptEmpty = empty.asRequiredBatchDto(items = fallback)
    val failure = runCatching { entries.asStrictBatchDto(items = fallback) }.exceptionOrNull()

    check(value = nullable.items == null)
    check(value = replaced.items === fallback)
    check(value = preserved.items == listOf(1L, null))
    check(value = keptEmpty.items.isEmpty())
    check(value = failure is NullPointerException)
    ```

`RequiredBatchDto` requires the container but allows null entries, so `[1, null]` becomes `[1L, null]`. `StrictBatchDto` requires each element too: its element assertion fails before the outer fallback can help. An empty list remains empty because it is non-null.

The same distinction applies to supported sets and mutable collections. A runtime container fallback is used by reference; it does not promise a new container or a deep copy. See [collection allocation and sharing](collections.md#allocation-and-shared-references).

### Replace null elements with a converter

Give a nullable-input element converter the per-entry policy. Here null entries become `0L`, while a null container still uses the caller's separate fallback:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue
    import io.github.jacksever.automapper.annotation.DefaultValueSource

    data class OptionalBatch(val items: List<Int?>?)
    data class BatchDto(val items: List<Long>)

    object BatchElementConverter {

        @AutoConverter
        fun encode(value: Int?): Long = value?.toLong() ?: 0L
    }

    @AutoMapperModule(converters = [BatchElementConverter::class])
    internal interface BatchMapperModule {

        @AutoMapper(
            reversible = false,
            defaultValues = [
                DefaultValue(property = "items", source = DefaultValueSource.PARAMETER),
            ],
        )
        fun map(source: OptionalBatch): BatchDto
    }
    ```

=== "Usage"

    ```kotlin
    val entries = OptionalBatch(items = listOf(1, null, 2))
    val absent = OptionalBatch(items = null)

    val converted = entries.asBatchDto(items = listOf(99L))
    val replaced = absent.asBatchDto(items = listOf(99L))

    check(value = converted.items == listOf(1L, 0L, 2L))
    check(value = replaced.items == listOf(99L))
    ```

The element converter receives null directly because its input type is `Int?`. Its return type is non-null, satisfying the required target element. For a policy that drops entries, register a [whole-collection converter](../advanced/custom-type-conversion.md#collection-elements-and-whole-collections) and implement the filtering explicitly.

### Maps, keys, and values have independent nullability

A null map and a null entry component need separate decisions. Nullable target keys and values preserve those nulls during conversion; the property fallback handles an absent map:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue
    import io.github.jacksever.automapper.annotation.DefaultValueSource

    data class OptionalScores(val scores: Map<Int?, Int?>?)
    data class ScoresDto(val scores: Map<Long?, Long?>)

    @AutoMapperModule
    internal interface ScoresMapperModule {

        @AutoMapper(
            reversible = false,
            defaultValues = [
                DefaultValue(property = "scores", source = DefaultValueSource.PARAMETER),
            ],
        )
        fun map(source: OptionalScores): ScoresDto
    }
    ```

=== "Usage"

    ```kotlin
    val entries = OptionalScores(scores = linkedMapOf(null to 1, 2 to null))
    val absent = OptionalScores(scores = null)
    val fallback = mapOf<Long?, Long?>(99L to 100L)

    val converted = entries.asScoresDto(scores = fallback)
    val replaced = absent.asScoresDto(scores = fallback)

    check(value = converted.scores == mapOf(null to 1L, 2L to null))
    check(value = replaced.scores === fallback)
    ```

A required target key or value can introduce an assertion for that component, just like a required collection element. Supply nullable-input key/value converters or a whole-map converter for a different policy. Replacing several null or distinct keys with the same key can create collisions; the [last source entry wins](maps.md#collisions-and-iteration-order). See the [map nullability examples](maps.md#nullable-maps-keys-and-values) for further combinations.

## Test the data boundary

For your own mapper, choose cases that distinguish the policies you depend on:

- A present root and an absent root handled by the caller.
- A present value, null, and any domain-specific empty value such as `""` or an empty list.
- An absent source property versus a matching property whose value is null.
- A converter returning a value, returning null, and throwing an exception.
- Null containers, empty containers, and present containers with null entries.
- A reverse call when enabled: explicit default rules are not copied into the reverse direction, and a forward replacement cannot reconstruct the original null.

A successful build checks generated Kotlin types. Runtime assertions check whether replacement, preservation, and failure behavior match your domain policy.

[Default value modes](../advanced/default-values.md) · [Converter selection](../advanced/custom-type-conversion.md#how-converters-are-selected) · [Collections](collections.md) · [Maps](maps.md)
