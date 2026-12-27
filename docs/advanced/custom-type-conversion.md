---
title: Custom type converters and selection rules
description: Complete Kotlin AutoMapper converter examples for registration, local overrides, nullability, collection elements, whole collections, generics, context parameters, and opt-ins.
---

# Custom type converters

Use `@AutoConverter` for representation changes and domain-specific transformations that constructor matching cannot express. A converter is an ordinary Kotlin function with **one input parameter and a result type other than `Unit` or `Unit?`**. Register its owner with `@AutoMapperModule` or `@AutoMapper`; the generated extension calls the selected function directly.

## Choose an example

Each declaration and usage pair is independent. Put its declarations in one package, build with KSP, and call the generated extensions from a function or test in that package. Import the extensions when calling them from another package. Generated-code tabs show the essential bodies without file headers, KDoc, or generated JVM names.

| Your task                                                | Example                                                                                   |
|----------------------------------------------------------|-------------------------------------------------------------------------------------------|
| Convert a domain value in both directions                | [Define and register a converter](#define-and-register-a-converter)                       |
| Override a shared rule for one mapping                   | [Module and mapping scope](#module-scope-and-mapping-scope)                               |
| Preserve null without calling the converter              | [Adapt a non-null converter](#preserve-null-with-a-non-null-converter)                    |
| Give null its own representation                         | [Receive null in the converter](#choose-between-nullable-and-non-null-inputs)             |
| Replace a null conversion result                         | [Nullable results and runtime fallbacks](#provide-a-fallback-for-a-nullable-result)       |
| Convert individual elements or filter a whole collection | [Elements and whole collections](#collection-elements-and-whole-collections)              |
| Reuse a rule across type arguments                       | [Generic converters](#convert-generic-properties)                                         |
| Combine a generic rule with a concrete override          | [Concrete and generic signatures](#prefer-a-concrete-signature)                           |
| Check owner visibility and inline access                 | [Callable converter owners](#callable-converter-owners)                                   |
| Use an annotated converter from a compiled dependency    | [Register a converter from another module](#reuse-a-converter-from-a-compiled-dependency) |
| Inherit a converter with a fixed type argument           | [Inherited converters](#register-an-inherited-converter)                                  |
| Supply caller-owned formatting settings                  | [Contextual converters](#contextual-converters)                                           |
| Use an experimental conversion API                       | [Experimental API opt-ins](#experimental-api-opt-ins)                                     |

## Define and register a converter

Provide a function for each direction you need. A forward converter is not automatically inverted.

=== "Declaration"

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

=== "Generated extensions"

    ```kotlin
    internal fun Customer.asCustomerDto(): CustomerDto = CustomerDto(
        id = CustomerIdConverter.encode(value = id),
    )

    internal fun CustomerDto.asCustomer(): Customer = Customer(
        id = CustomerIdConverter.decode(value = id),
    )
    ```

=== "Usage"

    ```kotlin
    val source = Customer(id = CustomerId(raw = "customer-7"))
    val dto = source.asCustomerDto()
    val restored = dto.asCustomer()

    check(value = dto.id == "customer-7")
    check(value = restored == source)
    ```

Registering an owner makes its annotated methods available; an `object` is the straightforward choice for callable converter functions. AutoMapper does not instantiate an ordinary converter class or integrate with a DI container. Generated calls include the converter object name so a method on the source model with the same name cannot intercept the conversion.

If a source property, runtime parameter or context parameter has the same name as the converter object, AutoMapper imports the object under an unused alias. For example, a property named `Rates` can coexist with a converter call such as `MappingRates.scale(amount)`. You can keep the original model and mapper declarations.

Use `reversible = false` when only one direction is meaningful or the reverse conversion is not available. Reverse mapping considers the registered functions again for the swapped types; it does not promise a lossless round trip.

## Callable converter owners

AutoMapper emits a direct call such as `Parser.parse(source.amount)`. It checks every annotated method on a registered owner at the registration site, even when a particular mapping uses only one of them.

| Declaration                   | How to register it                                              |
|-------------------------------|-----------------------------------------------------------------|
| Kotlin `object Parser`        | `converters = [Parser::class]`                                  |
| Companion object of `Parser`  | `converters = [Parser.Companion::class]` or the named companion |
| Inherited method              | Register the concrete object that inherits the method           |
| Java static method on the JVM | Register the Java class declaring the static method             |

A generated extension cannot construct an instance, supply a member extension receiver, or call a `suspend` method. Pass the input as one ordinary parameter. For asynchronous work, fetch the value before mapping and pass it through the source model or a [runtime parameter](default-values.md#required-runtime-values).

The method, registered owner and enclosing declarations must be accessible from the generated file. A top-level `private object` is file-private even when declared beside the mapper. An `internal` converter can be used within the same Kotlin module, but a consumer of a compiled dependency needs an accessible API.

### Public inline mappings

A reified mapper method produces an inline extension. Its visibility comes from the mapper module. With a public module, callers in another module can receive the inlined body, so every converter selected for that body must be part of the public API.

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Box<T>(val item: T, val amount: String)
    data class View<T>(val item: T, val amount: Int)

    @PublishedApi
    internal object Parser {

        @AutoConverter
        fun parse(text: String): Int = text.toInt()
    }

    @AutoMapperModule(converters = [Parser::class])
    interface MapperModule {

        @AutoMapper(reversible = false)
        private inline fun <reified T> map(source: Box<T>): View<T> =
            error(message = "This method only declares a mapping")
    }
    ```

=== "Usage"

    ```kotlin
    val source = Box(item = "book", amount = "3")
    val target = source.asView()

    check(value = target == View(item = "book", amount = 3))
    ```

!!! warning "Choose the API boundary deliberately"
    `@PublishedApi` makes an internal declaration part of the binary API. In the example, `parse` is public inside an internal object. If the method is also internal, mark it separately. The same rule applies to enclosing internal owners. Alternatively, expose a public wrapper or make the mapper module internal if the extension is only for local use.

An ordinary public function can call a same-module internal converter. An unused internal converter also does not restrict a public inline mapping. The processor checks inline visibility only after selecting the converter, including inside collections and maps.

## Reuse a converter from a compiled dependency

The `billing` module converts rubles to kopecks. The `checkout` module depends on `billing` and registers its converter owner. Compile `billing` with an annotation artifact that uses `BINARY` retention for `@AutoConverter`.

=== "Dependency"

    ```kotlin
    package billing

    import io.github.jacksever.automapper.annotation.AutoConverter

    object BillingConverters {

        @AutoConverter
        fun toKopecks(rubles: Int): Long = rubles * 100L
    }
    ```

=== "Mapper declaration"

    ```kotlin
    package checkout

    import billing.BillingConverters
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.PropertyMapping

    data class Receipt(val totalKopecks: Long)
    data class CheckoutResponse(val totalRubles: Int)

    @AutoMapperModule(converters = [BillingConverters::class])
    internal interface CheckoutMapper {

        @AutoMapper(
            reversible = false,
            propertyMappings = [PropertyMapping(from = "totalRubles", to = "totalKopecks")],
        )
        fun map(source: CheckoutResponse): Receipt
    }
    ```

=== "Generated extension"

    ```kotlin
    package checkout

    import billing.BillingConverters.toKopecks

    internal fun CheckoutResponse.asReceipt(): Receipt = Receipt(
        totalKopecks = toKopecks(totalRubles),
    )
    ```

=== "Usage"

    ```kotlin
    val response = CheckoutResponse(totalRubles = 1_250)
    val receipt = response.asReceipt()

    check(value = receipt.totalKopecks == 125_000L)
    ```

Add the `billing` dependency to the `checkout` compilation that declares and calls the mapper. For example, use `implementation(project(":billing"))` in a JVM project. See [converter dependencies in KMP](../platforms/kotlin-multiplatform.md#use-converters-from-dependencies) for source-set wiring.

### Migrate a dependency compiled with source retention

Rebuild the dependency with the updated annotation artifact and regenerate the consumer's mappers. A newly discovered converter can take precedence over a direct assignment or built-in conversion. In this example, a dependency without the marker can leave the built-in `totalRubles.toLong()` conversion in place. That produces `1_250` instead of `125_000` kopecks.

If you cannot rebuild the dependency, create an annotated wrapper in `checkout` and register `CheckoutAmountConverter::class` in place of `BillingConverters::class`.

```kotlin
package checkout

import billing.BillingConverters
import io.github.jacksever.automapper.annotation.AutoConverter

internal object CheckoutAmountConverter {

    @AutoConverter
    fun toKopecks(rubles: Int): Long = BillingConverters.toKopecks(rubles = rubles)
}
```

An owner with no discoverable `@AutoConverter` functions produces a warning. A built-in conversion or direct assignment can still apply.

## Module scope and mapping scope

Module registration is available to every annotated method in that module. Method registration adds converters for that mapping, including its generated reverse direction.

For the **same declared input/output types and context requirements**, the method-level converter takes priority over the module-level one. Here the shared rule formats an integer as `count:7`, while one mapping replaces it with `#7`:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Counter(val value: Int)
    data class CounterDto(val value: String)
    data class CounterLabel(val value: String)

    object SharedCounterConverter {

        @AutoConverter
        fun encode(value: Int): String = "count:$value"
    }

    object LabelCounterConverter {

        @AutoConverter
        fun encode(value: Int): String = "#$value"
    }

    @AutoMapperModule(converters = [SharedCounterConverter::class])
    internal interface CounterMapperModule {

        @AutoMapper(reversible = false)
        fun dtoMapper(source: Counter): CounterDto

        @AutoMapper(reversible = false, converters = [LabelCounterConverter::class])
        fun labelMapper(source: Counter): CounterLabel
    }
    ```

=== "Usage"

    ```kotlin
    val source = Counter(value = 7)
    val dto = source.asCounterDto()
    val label = source.asCounterLabel()

    check(value = dto.value == "count:7")
    check(value = label.value == "#7")
    ```

Both rules take precedence over the built-in `Int -> String` conversion, which would produce `"7"`. Local registration does not universally override a different, more specific signature: applicable signatures still go through the selection rules below.

### Reading registration warnings

For the example above, the processor keeps the method registration for this signature.

```text
Found multiple converters for Int -> String.
Mapper: CounterMapperModule.labelMapper
Selected: LabelCounterConverter.encode (@AutoMapper)
Ignored: SharedCounterConverter.encode (@AutoMapperModule)
Hint: Method registrations take priority.
```

If several distinct converters share the same signature in the winning scope, the first one encountered wins. For example, suppose the module registers `Shared` and the method registers `Compact` followed by `Verbose`, all with an `Int -> String` converter.

```text
Found multiple converters for Int -> String.
Mapper: CounterMapperModule.labelMapper
Selected: Compact.encode (@AutoMapper)
Ignored: Verbose.encode (@AutoMapper), Shared.encode (@AutoMapperModule)
Hint: Method registrations take priority. The first registration wins within @AutoMapper. Keep only one converter for this signature in @AutoMapper.
```

Keep the intended method converter and remove the competing method registration. The module converter can still serve other mappings.

A `Repeated` line identifies another registration of the **same method on the same owner**. For example, listing `Shared::class` twice on the module produces this warning.

```text
Repeated converter registration for Int -> String.
Mapper: CounterMapperModule.labelMapper
Selected: Shared.encode (@AutoMapperModule)
Repeated: Shared.encode (@AutoMapperModule)
Hint: Remove repeated registrations of the same converter.
```

A warning can contain both `Ignored` and `Repeated` lines. Each registration warning describes one declared signature. A separate `Ambiguous converters` warning means different signatures remain equally applicable to a particular property. Check the property path and the selected call before removing a candidate.

!!! note "Rules apply by type, not property name"

    A registered `String -> String` normalizer can replace compatible direct assignment for every matching property in its scope. The same applies to string collection elements and map keys or values. Use separate mappings, distinct domain types, or a whole-property converter when different properties need different policies.

## How converters are selected

1. Find applicable converters, resolving generic arguments, checking their bounds, and ensuring every required context has one available argument.
2. Prefer candidates whose input nullability matches the source property's nullability.
3. Prefer more specific compatible input/output signatures; generic constraints also participate when instantiated signatures match.
4. Discard each candidate for which a more specific candidate exists. If several remain, select the first of those candidates in discovery order and list only those tied candidates in the warning.

For example, consider an `Int` property mapped to `Long` with three converters registered in this order.

| Input             | Result | Selection                                                             |
|-------------------|--------|-----------------------------------------------------------------------|
| `Any`             | `Long` | Both other converters accept narrower inputs.                         |
| `Number`          | `Long` | Selected because it appears first among the two remaining candidates. |
| `Comparable<Int>` | `Long` | Equally applicable to this value. Listed in the warning.              |

Reversing the last two registrations selects the `Comparable<Int>` converter. Adding an exact `Int` to `Long` converter resolves the ambiguity. The same rules apply to collection elements, map keys and map values.

Avoid relying on discovery order for ambiguous conversions. Narrow the registered scope or signatures until the intended rule is unambiguous. Missing or ambiguous context dependencies have their own [diagnostics](context-parameters.md#dependency-resolution).

A matching converter is considered **before built-in conversion or compatible direct assignment**. Converter selection is not a pipeline: registering `A -> B` and `B -> C` does not automatically compose an `A -> C` conversion. Write an `A -> C` converter that calls the helpers explicitly if that is the required transformation.

### Preserve the selected overload

The processor selects only functions marked with `@AutoConverter`, but Kotlin resolves the generated call among all accessible overloads of that method, including unannotated and inherited methods. AutoMapper preserves the selected call by fixing its input type and, for generic functions, its inferred type arguments when overloads are present. For example, an annotated `scale(Number)` remains the selected conversion for an `Int` property even when the owner also declares an unannotated `scale(Int)`.

For example, the owner can contain both methods:

```kotlin
object AmountConverters {

    @AutoConverter
    fun scale(amount: Number): Long = amount.toLong() * 100L

    fun scale(amount: Int): Long = amount * 7L
}
```

For an `Int` property with value `7`, an ordinary `scale(amount)` could call the unannotated method and produce `49`. The generated call `AmountConverters.scale(amount as Number)` invokes the annotated conversion and produces `700`. Generic calls can similarly include inferred arguments, such as `GenericConverters.scale<Int>(amount)`, when needed to preserve the selected declaration. This adaptation applies to properties, list/set elements, and map keys/values, including nullable inputs and inherited methods.

If overlapping generic or contextual signatures prevent AutoMapper from guaranteeing that call, processing fails with `Cannot safely invoke selected converter`. Give those converter functions distinct names. Registering an owner does not hide its unannotated overloads from the Kotlin compiler. Context parameters do not make an overload more specific; methods that differ only by context requirements are not a supported way to distinguish converter calls.

## Nullability adaptation

| Converter signature | Source/target situation | Behavior                                      |
|---------------------|-------------------------|-----------------------------------------------|
| `A -> B`            | Source is `A?`          | Converter is called only for a non-null value |
| `A? -> B`           | Source is nullable      | Converter receives null directly              |
| `A -> B?`           | Target requires `B`     | Explicit fallback or `!!`                     |
| `A -> B`            | Target is `B?`          | Result can be assigned directly               |

### Preserve null with a non-null converter

The converter handles only a present `LabelCode`. AutoMapper adds the safe call needed by a nullable property:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class LabelCode(val raw: String)
    data class LabelSource(val label: LabelCode?)
    data class LabelTarget(val label: String?)

    object LabelCodeConverter {

        @AutoConverter
        fun encode(value: LabelCode): String = "label:${value.raw}"
    }

    @AutoMapperModule(converters = [LabelCodeConverter::class])
    internal interface LabelMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: LabelSource): LabelTarget
    }
    ```

=== "Usage"

    ```kotlin
    val present = LabelSource(label = LabelCode(raw = "A-1"))
    val absent = LabelSource(label = null)

    val presentTarget = present.asLabelTarget()
    val absentTarget = absent.asLabelTarget()

    check(value = presentTarget.label == "label:A-1")
    check(value = absentTarget.label == null)
    ```

The generated assignment is equivalent to `label?.let { value -> LabelCodeConverter.encode(value = value) }`. The converter never receives null, and no fallback is needed because the target property is nullable.

### Choose between nullable and non-null inputs

A nullable-input converter can turn null into a domain-specific value. When both input signatures apply, preference follows the **declared source property type**, including when a nullable property currently holds a non-null value:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class OptionalName(val name: String?)
    data class RequiredName(val name: String)
    data class NameDto(val name: String)

    object NameConverter {

        @AutoConverter
        fun encodeOptional(value: String?): String =
            value?.let { name -> "optional:${name.trim()}" } ?: "Guest"

        @AutoConverter
        fun encodeRequired(value: String): String = "required:${value.trim()}"
    }

    @AutoMapperModule(converters = [NameConverter::class])
    internal interface NameMapperModule {

        @AutoMapper(reversible = false)
        fun optionalMapper(source: OptionalName): NameDto

        @AutoMapper(reversible = false)
        fun requiredMapper(source: RequiredName): NameDto
    }
    ```

=== "Usage"

    ```kotlin
    val absent = OptionalName(name = null)
    val present = OptionalName(name = " Ada ")
    val required = RequiredName(name = " Ada ")

    val absentDto = absent.asNameDto()
    val presentDto = present.asNameDto()
    val requiredDto = required.asNameDto()

    check(value = absentDto.name == "Guest")
    check(value = presentDto.name == "optional:Ada")
    check(value = requiredDto.name == "required:Ada")
    ```

These are converter policies, not `DefaultValue` rules. The converter returns a non-null value for every input in this example.

### Provide a fallback for a nullable result

A converter can return null even when its input is non-null. Configure a fallback for the **mapped result** when the target requires a value:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.DefaultValue
    import io.github.jacksever.automapper.annotation.DefaultValueSource

    data class QuantityText(val quantity: String)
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
        fun map(source: QuantityText): ParsedQuantity
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun QuantityText.asParsedQuantity(quantity: Int): ParsedQuantity = ParsedQuantity(
        quantity = QuantityConverter.decode(value = this.quantity) ?: quantity,
    )
    ```

=== "Usage"

    ```kotlin
    val valid = QuantityText(quantity = "12")
    val invalid = QuantityText(quantity = "many")

    val parsed = valid.asParsedQuantity(quantity = 0)
    val replaced = invalid.asParsedQuantity(quantity = 0)

    check(value = parsed.quantity == 12)
    check(value = replaced.quantity == 0)
    ```

The supplied `quantity` is a fallback; a successfully parsed value wins. Use [inline or optional runtime defaults](default-values.md) for other fallback policies. With a nullable target, the result can remain null. With a required target and no explicit fallback, the generated code uses `!!`, so a null result fails at runtime.

!!! warning "Fallbacks do not catch exceptions"

    This example uses `toIntOrNull()`. Replacing it with `toInt()` makes malformed input throw instead of returning null. AutoMapper propagates converter exceptions; a `DefaultValue` rule does not catch them. Validate in the converter, return a nullable result deliberately, or handle failures at the call site according to your domain policy.

## Collection elements and whole collections

An element converter also applies inside supported lists and sets. A matching whole-property converter wins before built-in element mapping and can implement filtering or batch logic. Its body controls which helpers run; AutoMapper does not additionally apply an element converter to its result.

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class CustomerId(val raw: String)
    data class Directory(val ids: List<CustomerId>)
    data class DirectorySet(val ids: Set<String>)
    data class FilteredDirectory(val ids: List<String>)

    object CustomerIdConverter {

        @AutoConverter
        fun encode(value: CustomerId): String = value.raw.trim()
    }

    object DirectoryConverter {

        @AutoConverter
        fun encode(value: List<CustomerId>): List<String> = value
            .filter { identifier -> identifier.raw.isNotBlank() }
            .map { identifier -> CustomerIdConverter.encode(value = identifier) }
    }

    @AutoMapperModule(converters = [CustomerIdConverter::class])
    internal interface DirectoryMapperModule {

        @AutoMapper(reversible = false)
        fun setMapper(source: Directory): DirectorySet

        @AutoMapper(reversible = false, converters = [DirectoryConverter::class])
        fun filteredMapper(source: Directory): FilteredDirectory
    }
    ```

=== "Usage"

    ```kotlin
    val source = Directory(
        ids = listOf(
            CustomerId(raw = " A-1 "),
            CustomerId(raw = ""),
            CustomerId(raw = " A-1 "),
        ),
    )

    val set = source.asDirectorySet()
    val filtered = source.asFilteredDirectory()

    check(value = set.ids == setOf("A-1", ""))
    check(value = filtered.ids == listOf("A-1", "A-1"))
    check(value = source.ids.size == 3)
    ```

`DirectorySet` maps each element with `CustomerIdConverter` and constructs a set, removing duplicates while retaining the empty string. `FilteredDirectory` calls `DirectoryConverter` once for the whole list; that converter removes blank IDs and explicitly reuses the element helper. It returns a list that keeps duplicate IDs.

The same selection rules apply independently to [map keys and values](../guides/maps.md#custom-converters-and-context-dependencies), including generic and contextual converters. A registered whole-map converter wins before entry conversion. See the [complete whole-map example](../guides/maps.md#convert-a-whole-map) for filtering entries.

Container fallbacks replace a null container, not null elements. Use nullable-input element converters when individual null elements need a policy. See [collection mapping](../guides/collections.md) for mutable targets, null elements, and allocation behavior, and [nullable map entries](../guides/maps.md#convert-null-values-explicitly) for an entry-level example.

## Generic and inherited converters

### Convert generic properties

The processor infers converter arguments from compatible property types. Keep the mapper generic when the same structural rule works for multiple payload types:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Box<T>(val value: T)
    data class BoxDto<T>(val value: T)
    data class BoxSource<T>(val payload: Box<T>)
    data class BoxTarget<T>(val payload: BoxDto<T>)

    object BoxConverter {

        @AutoConverter
        fun <T> encode(value: Box<T>): BoxDto<T> = BoxDto(value = value.value)

        @AutoConverter
        fun <T> decode(value: BoxDto<T>): Box<T> = Box(value = value.value)
    }

    @AutoMapperModule(converters = [BoxConverter::class])
    internal interface BoxMapperModule {

        @AutoMapper
        fun <T> map(source: BoxSource<T>): BoxTarget<T>
    }
    ```

=== "Usage"

    ```kotlin
    val numbers = BoxSource(payload = Box(value = 7))
    val nullableText = BoxSource(payload = Box<String?>(value = null))

    val numberTarget = numbers.asBoxTarget()
    val textTarget = nullableText.asBoxTarget()
    val restored = numberTarget.asBoxSource()

    check(value = numberTarget.payload == BoxDto(value = 7))
    check(value = textTarget.payload.value == null)
    check(value = restored == numbers)
    ```

The generated extensions retain `<T>`, and both property conversions call `BoxConverter`. The nullable payload is an argument inside a non-null `Box`, so it does not need nullable-container adaptation.

### Prefer a concrete signature

Use a bounded generic rule for a family of values and a concrete signature for a special case. When both match, the more specific converter is preferred:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Metrics(val count: Int, val weight: Double)
    data class MetricsDto(val count: String, val weight: String)

    object MetricsConverter {

        @AutoConverter
        fun <T : Number> encodeNumber(value: T): String = "number:$value"

        @AutoConverter
        fun encodeCount(value: Int): String = "count:$value"
    }

    @AutoMapperModule(converters = [MetricsConverter::class])
    internal interface MetricsMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: Metrics): MetricsDto
    }
    ```

=== "Usage"

    ```kotlin
    val source = Metrics(count = 7, weight = 2.5)
    val target = source.asMetricsDto()

    check(value = target.count == "count:7")
    check(value = target.weight == "number:2.5")
    ```

`Int` uses the concrete signature; `Double` satisfies the generic `Number` bound. Converter names do not choose which property they apply to. For projected types, upper bounds, and reified constraints, see [generic converter rules](generic-mapping.md#generic-converters) and [reified converters](generic-mapping.md#reified-converters).

### Register an inherited converter

Register the callable owner that fixes the base class's type argument. Inherited annotated methods are collected in that owner's type context:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Ticket(val code: Long)
    data class TicketDto(val code: String)

    open class CodeConverterBase<T> {

        @AutoConverter
        fun encode(value: T): String = "code:$value"
    }

    object TicketCodeConverter : CodeConverterBase<Long>()

    @AutoMapperModule(converters = [TicketCodeConverter::class])
    internal interface TicketMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: Ticket): TicketDto
    }
    ```

=== "Usage"

    ```kotlin
    val source = Ticket(code = 42L)
    val target = source.asTicketDto()

    check(value = target.code == "code:42")
    ```

For this owner, the inherited signature is `Long -> String`. AutoMapper calls through the registered object; it does not create an instance of `CodeConverterBase`.

## Contextual converters

Converters may declare Kotlin context parameters in addition to their one ordinary input parameter. Declare the dependency explicitly on the `@AutoMapper` method too. The generated extensions retain it, and the caller supplies the value:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Price(val amount: Int)
    data class PriceDto(val amount: String)
    data class PriceFormat(val prefix: String)

    object PriceConverter {

        @AutoConverter
        context(format: PriceFormat)
        fun encode(value: Int): String = "${format.prefix}$value"

        @AutoConverter
        context(format: PriceFormat)
        fun decode(value: String): Int = value.removePrefix(prefix = format.prefix).toInt()
    }

    @AutoMapperModule(converters = [PriceConverter::class])
    internal interface PriceMapperModule {

        @AutoMapper
        context(format: PriceFormat)
        fun map(source: Price): PriceDto
    }
    ```

=== "Usage"

    ```kotlin
    val source = Price(amount = 12)
    val format = PriceFormat(prefix = "EUR ")

    val dto = with(receiver = format) { source.asPriceDto() }
    val restored = with(receiver = format) { dto.asPrice() }

    check(value = dto.amount == "EUR 12")
    check(value = restored == source)
    ```

This example deliberately formats whole units; it is not a general money representation. The same dependency is required in both generated directions, even if a particular body does not use it. Use separate one-way mappings when the directions need different contexts.

AutoMapper does not construct `PriceFormat` or infer undeclared mapper dependencies from converter requirements. Compatible context types also participate in generic converter inference. See [context parameters](context-parameters.md) for Kotlin configuration, multiple dependencies, generic contexts, and missing/ambiguous dependency diagnostics.

## Experimental API opt-ins

When a selected converter requires an opt-in, AutoMapper adds the required `@OptIn` to the generated extension. This permits its generated call to that API:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    @RequiresOptIn
    @Retention(AnnotationRetention.BINARY)
    @Target(AnnotationTarget.FUNCTION)
    annotation class ExperimentalCodeFormat

    data class Order(val code: Long)
    data class OrderDto(val code: String)

    object OrderCodeConverter {

        @AutoConverter
        @ExperimentalCodeFormat
        fun encode(value: Long): String = "order:$value"
    }

    @AutoMapperModule(converters = [OrderCodeConverter::class])
    internal interface OrderMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: Order): OrderDto
    }
    ```

=== "Generated extension"

    ```kotlin
    @OptIn(ExperimentalCodeFormat::class)
    internal fun Order.asOrderDto(): OrderDto = OrderDto(
        code = OrderCodeConverter.encode(value = code),
    )
    ```

=== "Usage"

    ```kotlin
    val source = Order(code = 7L)
    val target = source.asOrderDto()

    check(value = target.code == "order:7")
    ```

The generated annotation opts its own body into `ExperimentalCodeFormat`; a direct call to `OrderCodeConverter.encode` in your application still needs the appropriate opt-in. A converter whose implementation calls another experimental API must also declare the necessary opt-in for its own body.

The processor also checks inherited converter methods and converters used for collection elements, map keys, and map values. It combines their markers with those from the mapper method, source and target types, context types and bounds, and the [constructors and properties used in each direction](../reference/generated-code.md#experimental-apis-and-opt-in).

An opt-in on a generated function applies only to that function. Your own calls to experimental APIs still require opt-in.

## Converter boundaries

- Functions need exactly one ordinary input parameter; context parameters are separate dependencies.
- `Unit` and `Unit?` results are rejected, including aliases and inherited generic results resolved to `Unit`. A `Unit` input, a collection containing `Unit`, or a user-defined class named `Unit` remains valid.
- Registration provides callable functions, not converter instances or dependency injection. Make the owner, method, and relevant types accessible from the generated file.
- Converters are selected by types, nullability, contexts, and scope. Names do not associate a converter with a specific property, and conversion chains are not inferred.
- A converter's body controls its domain logic, copying, side effects, and failures. Whole-property converters also control the result container's mutability.
- Reverse mappings select converters again for the reverse types. Default rules are not copied to the reverse direction, and lossy conversions cannot reconstruct discarded information.

[Nullability](../guides/nullability.md) · [Default values](default-values.md) · [Collections](../guides/collections.md) · [Maps](../guides/maps.md) · [Context parameters](context-parameters.md)
