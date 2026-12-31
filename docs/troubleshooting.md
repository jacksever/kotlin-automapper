---
title: Troubleshooting KSP generation and mapping errors
description: "Resolve Kotlin AutoMapper generation failures: missing extensions, invalid Unit converters, context dependencies, generic signatures, and runtime errors."
---

# Troubleshooting

Find the first error in the build output. A single failed mapper can cause several unresolved imports.

| Symptom                                             | Start here                                                                                |
|-----------------------------------------------------|-------------------------------------------------------------------------------------------|
| Gradle rejects a JVM variant or cannot load a class | [Check the processor JDK](#jvm-version-or-processor-loading-errors)                       |
| KSP reports a mapping error                         | [Read the diagnostic](#read-a-mapping-error) or [look up the message](#diagnostic-lookup) |
| Kotlin cannot resolve `asUserDto()`                 | [Check generation and imports](#no-generated-file-or-unresolved-extension)                |
| The code compiles but fails on a specific input     | [Trace the failing conversion](#the-build-succeeds-but-mapping-throws)                    |

## No generated file or unresolved extension

1. Confirm the KSP plugin is applied to the module containing the mapper declaration.
2. Confirm the processor is on that compilation's KSP configuration, not just an `implementation` dependency.
3. Check that an `@AutoMapperModule` interface contains a declared method annotated with `@AutoMapper`.
4. Build the relevant target/variant/test compilation and inspect `build/generated/ksp/`.
5. Import the extension from the mapper module's package and use its target-derived name, such as `asUserDto()`.

For mappers declared in tests, enable `kspTest` on JVM-only projects or the appropriate KMP configuration such as `kspJvmTest`. For a `commonMain` call, read the [source-set visibility explanation](platforms/kotlin-multiplatform.md#shared-declarations-are-different-from-shared-generated-output).

??? tip "The generated file exists, but the IDE still shows an error"

    First confirm that the command-line compilation succeeds. Refresh the Gradle project so the IDE sees KSP's generated source roots. Use a clean rebuild only after checking configuration and diagnostics; clearing caches does not correct a missing processor dependency or a wrong import.

## Read a mapping error

KSP points to the mapper declaration. Read the first line for the cause, then check the direction and the target property. For example, converting a `Map<String, List<Int>>` into a `Map<String, List<Boolean>>` can produce this diagnostic.

```text
e: [ksp] MapperModule.kt:13: No conversion available from 'Int' to 'Boolean'.
Mapper: MapperModule.map
Mapping: Source -> Target
Property: Target.items[value][]
Hint: Register an @AutoConverter that accepts Int and returns Boolean.
```

The map keys already match. Each list inside a map value needs an element conversion. If your API defines zero as false and every other integer as true, register this converter on the method or module.

```kotlin
object FlagConverter {

    @AutoConverter
    fun fromInt(value: Int): Boolean = value != 0
}
```

See [converter registration](advanced/custom-type-conversion.md) for a complete example. This rule loses the original integer, so choose a separate reverse policy if the mapping is reversible.

| Path                    | Where to look                                     |
|-------------------------|---------------------------------------------------|
| `Target.address.city`   | The `city` constructor parameter inside `address` |
| `Target.items[][]`      | An element inside two collection levels           |
| `Target.items[key]`     | The map key                                       |
| `Target.items[value][]` | A collection element inside a map value           |

!!! tip "Check the direction before changing a rule"

    An automatically generated reverse can fail even when the forward mapping is valid. If the diagnostic says `Mapping: Target -> Source`, look for the required property on `Source`. For an ambiguous reverse mapping, the lines under `Conflicting forward assignments` show which original assignments make that reverse impossible to infer. Set [`reversible = false`](advanced/unidirectional-mapping.md) only if you need one direction.

A warning (`w: [ksp]`) can accompany generated code. For example, mapping an unmatched enum constant will throw `IllegalArgumentException` at runtime. An error (`e: [ksp]`) stops successful processing. Fix the reported declaration before investigating follow-up errors about unresolved extensions.

## Diagnostic lookup

### Mapper declarations

| Message or symptom                              | Cause and fix                                                                                                                                                                              |
|-------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `returns Unit`                                  | The mapper omits its target or declares `Unit`. Declare the target explicitly, for example `fun map(source: Source): Target`.                                                              |
| `Unsupported mapping from`                      | The two roots have incompatible model kinds. Use two data classes, two enums, or two sealed hierarchies. For other pairs, write a conversion function.                                     |
| `must have exactly one parameter`               | The mapper or converter has too few or too many ordinary parameters. Use one ordinary source parameter. Pass dependencies through context parameters and fallbacks through `DefaultValue`. |
| `must use non-nullable source and target types` | A root mapper type is nullable. Declare non-null roots and call `source?.asTarget()`.                                                                                                      |
| `Cannot use source type`                        | The generated file cannot reference the receiver or an enclosing type. Check [model visibility](guides/data-classes.md#constructor-and-property-access).                                   |
| `Cannot construct`                              | Check [constructor access](guides/data-classes.md#constructor-and-property-access). If you see `Property:`, follow the path to the [nested object](#nested-objects).                       |

### Property rules and defaults

| Message or symptom                                                                  | Cause and fix                                                                                                                                                                                                                                                                             |
|-------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `Cannot read`                                                                       | The mapper cannot read the named source property. Check the target path, then expose a [readable property](guides/data-classes.md#constructor-and-property-access) or use [`PropertyMapping`](advanced/property-mapping.md) to select another one.                                        |
| `Unknown source name` / `Unknown target name` in `PropertyMapping`                  | An explicit rule names a member that does not exist in that mapping direction. Correct the [property or variant name](advanced/property-mapping.md#validation-of-explicit-rules) in the reported direction.                                                                               |
| `Duplicate PropertyMapping rules`                                                   | Several rules assign one target property or rename one source variant. Keep one assignment, or use separate one-way mappings when the reverse direction needs different rules.                                                                                                            |
| `Ambiguous automatic reverse mapping`                                               | An explicit assignment and an implicit name match compete in the automatic inverse. Check for [conflicting implicit and explicit assignments](advanced/unidirectional-mapping.md#ambiguous-automatic-reverse-mappings). Disable reverse generation or declare both directions separately. |
| `DefaultValue specified for non-existent property` / `Duplicate DefaultValue rules` | A fallback has an unknown target constructor property or repeats another declaration. Choose [one fallback](advanced/default-values.md#validation-of-default-rules) per target constructor parameter.                                                                                     |
| `Empty default value for type`                                                      | A required Kotlin expression is empty or contains only whitespace. Supply an expression such as `"0"` for `Int`, or [require a runtime argument](advanced/default-values.md#empty-and-blank-defaults).                                                                                    |
| `Missing enum entry name` / `Missing sealed object name`                            | The member name is blank or missing after the final dot. Use a [member name](advanced/default-values.md#how-value-strings-become-kotlin-code) such as `"GUEST"` or `"Role.GUEST"` instead of `"Role."`.                                                                                   |
| `Invalid Char default value`                                                        | A character default contains zero or multiple UTF-16 code units, or malformed outer quotes. Use a [single UTF-16 code unit](advanced/default-values.md#character-defaults) with Kotlin string escaping.                                                                                   |
| `Cannot map property` / `No matching property`                                      | Required target property has no source or usable default. Map an existing source property or supply a constructor default.                                                                                                                                                                |
| `Runtime default values are only supported for data classes`                        | A sealed mapper requests a runtime parameter for a leaf. Use an inline default or map the data class separately.                                                                                                                                                                          |

### Nested objects

| Message or symptom                              | Cause and fix                                                                                                                                                                                                   |
|-------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `cannot be instantiated`                        | The nested parameter has an abstract or sealed type. Choose a [concrete subtype](advanced/nested-object-mapping.md#which-nested-types-can-automapper-construct) or supply an existing value.                    |
| `an inner class requires an enclosing instance` | Create the object through its owner, for example `order.Details(id)`, and pass it to the mapper. If the class does not need its owner, remove `inner`.                                                          |
| `inaccessible from the generated file`          | Check [constructor visibility](advanced/nested-object-mapping.md#constructor-visibility), including enclosing types. For a private constructor, use a converter that calls a public factory.                    |
| `Recursive nested construction`                 | The same target type appears twice on an active constructor path. Supply a terminating value for the [recursive property](advanced/nested-object-mapping.md#recursive-constructor-paths).                       |
| `Nested construction depth limit`               | Automatic construction needs more than 32 nested constructors on one path. Split paths deeper than 32 nested constructors or supply a prebuilt nested object.                                                   |
| `Invalid mapper registration`                   | An entry in `mappers` is not an `@AutoMapperModule` in this compilation. Register a source module or wrap a compiled extension in a converter.                                                                  |
| `Ambiguous nested mapping`                      | Several registered mappers handle the same pair. [Keep one match in `mappers`](advanced/nested-object-mapping.md#which-mapper-is-called) or use a converter.                                                    |
| `Conflicting nested mapper overload`            | Kotlin may pick a different overload than the one registered. Remove the competing overload or [pass an argument explicitly](advanced/nested-object-mapping.md#select-an-overload-explicitly).                  |
| Unresolved `asNestedTarget()` in generated code | For another package, add its module to [`mappers`](advanced/nested-object-mapping.md#mappers-in-different-packages). Check the direction, context and required arguments.                                       |

### Enums and sealed variants

| Message or symptom                            | Cause and fix                                                                                                                                                                                                                                     |
|-----------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `Target hierarchy is missing implementations` | A sealed source leaf has no corresponding target leaf. Add a target leaf, rename it, or disable an unnecessary reverse direction.                                                                                                                 |
| `Ambiguous sealed leaf mapping`               | Several compatible target leaves have the requested simple name. Use distinct leaf names or [map the variants explicitly](guides/enums-and-sealed.md#ambiguous-leaf-names).                                                                       |
| `Incompatible sealed leaf mapping`            | A selected pair contains one object and one class. [Match objects to objects and classes to classes](guides/enums-and-sealed.md#incompatible-leaf-kinds), or write an explicit mapping.                                                           |
| `Cannot map sealed leaf to`                   | The selected target cannot be constructed or accessed in this direction. Check the reported leaf pair and [target constructor](guides/enums-and-sealed.md#target-constructors). Disable reverse generation if only the forward mapping is needed. |
| `Enum constant ... has no matching constant`  | KSP warns about an unmatched entry. Mapping that entry throws at runtime. Rename entries or provide explicit enum conversion logic.                                                                                                               |
| `does not apply to any mapped leaf pair`      | A sealed property rule combines names found only in different leaf pairs. Choose property names that exist together in one mapped source and target variant pair.                                                                                 |
| `would ignore source property`                | A shared sealed rename hides a matching property on another leaf. Check the leaf pair in the diagnostic. [Align property names or map the variants separately](guides/enums-and-sealed.md#shared-property-renames).                               |

### Converters

| Message or symptom                        | Cause and fix                                                                                                                                                                                                                                  |
|-------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `Found multiple converters`               | Different converters share input, output and context requirements. Check [registration priority](advanced/custom-type-conversion.md#reading-registration-warnings). Keep one converter per input, output, and context signature in each scope. |
| `Repeated converter registration`         | The same converter method is registered more than once. Remove the extra registration shown under `Repeated`. Keep the method on the module if other mappings need it.                                                                         |
| `must have a non-Unit return type`        | Converter result is `Unit`, `Unit?`, or an alias of either. Return a value of the [target type](#invalid-converter-return-types).                                                                                                              |
| `No conversion available`                 | Property types have no supported conversion. Register an applicable converter or change the representation.                                                                                                                                    |
| `No @AutoConverter functions found`       | KSP warns when it finds no marked methods on the registered owner. Annotate a function, rebuild the dependency, or [register a local wrapper](advanced/custom-type-conversion.md#reuse-a-converter-from-a-compiled-dependency).                |
| `Ambiguous converters`                    | Several converters tie for the best match. KSP warns and uses the first of them. Narrow the registration or signatures so only one candidate matches best.                                                                                     |
| `Cannot call registered converter`        | The method needs an instance, extension receiver or coroutine, or is inaccessible. Check [callable converter owners](advanced/custom-type-conversion.md#callable-converter-owners), visibility, receivers, and suspend modifiers.              |
| `from a public inline mapping`            | A selected method or owner is outside the public API. Ensure both the converter and its owner are [accessible to public inline code](advanced/custom-type-conversion.md#public-inline-mappings).                                               |
| `Cannot safely invoke selected converter` | Another overload could replace the selected converter during Kotlin compilation. Give [overloaded converter functions](advanced/custom-type-conversion.md#preserve-the-selected-overload) distinct names.                                      |

### Generated names and files

| Message or symptom                                | Cause and fix                                                                                                                                                                                                                               |
|---------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `No mappings generated for`                       | KSP found mapping annotations only on base methods. [Override each method you need](reference/annotations.md#inherited-methods) and add `@AutoMapper` to the override.                                                                      |
| `Generated mapping extension ... may be shadowed` | KSP warns that Kotlin may call a model method instead of the extension. Rename the model method or use an [import alias](reference/generated-code.md#model-members-shadowing-extensions). For nested calls, register an explicit converter. |
| `Conflicting generated mapping signature`         | Methods in the same package generate the same Kotlin extension. Remove the [duplicate direction](reference/generated-code.md#duplicate-directions-across-files) or set `reversible = false` on both explicit mappings.                      |
| `Conflicting generated mapper file`               | Several module/source groups claim the same generated package and file name. Keep one module per source group or use separate packages. See [file collisions](reference/generated-code.md#generated-file-collisions).                       |

## Invalid converter return types

The diagnostic `must have a non-Unit return type` rejects registered converters whose declared or inherited result is `Unit` or `Unit?`, including aliases and inherited generic results resolved to `Unit`. Return the converted value rather than only performing a side effect. A `Unit` input, `List<Unit>` result, or user-defined class named `Unit` remains valid.

See the [converter contract](advanced/custom-type-conversion.md) for valid declarations.

## Context parameter failures

| Diagnostic fragment                                     | Cause                                                                                   | What to change                                                                                                                                                            |
|---------------------------------------------------------|-----------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `requires context ... no matching value is available`   | An otherwise compatible converter has an unavailable dependency                         | Declare a compatible context on the `@AutoMapper` method and supply it at the call site; a nullable value cannot satisfy a non-nullable requirement                       |
| `requires context ... matching values are ambiguous`    | Several compatible implicit values exist at the same function scope                     | Provide one matching value; check both the declared contexts and extension receiver. Different parameter names or a more specific subtype do not resolve this ambiguity   |
| `Cannot infer context type arguments`                   | A converter variable cannot be inferred from its input, result, or available contexts   | Declare context types that determine the missing argument                                                                                                                 |
| `Ambiguous context type arguments`                      | Available contexts yield several valid generic converter instantiations                 | Narrow the declared context types to determine one instantiation                                                                                                          |
| `conflicts with a runtime default parameter`            | A named context and a generated fallback parameter have the same name                   | Rename the context parameter or use `_`                                                                                                                                   |

If `Available` lists `settings: Settings?` and the converter requires `Settings`, check whether callers can guarantee a non-null value. If so, change the existing parameter to `context(settings: Settings)`. Otherwise, handle the nullable case explicitly in your converter.

Context requirements are resolved by type. Renaming a parameter does not select a different implicit value. An otherwise compatible registered converter with unavailable or ambiguous context causes a processing error when no other converter is usable; it does not silently fall back to a built-in conversion or direct assignment.

For complete declarations and calls, see [context parameters](advanced/context-parameters.md). Resolving a context dependency is separate from choosing a Kotlin overload: context requirements do not make a declaration more specific. Distinct JVM names and renamed context parameters do not fix an ambiguous Kotlin call. See [generated overload boundaries](reference/generated-code.md#overloads-and-name-conflicts).

## Generic type failures

Check that target constructor arguments are constructible, every sealed leaf type variable can be inferred from the root, and a converter satisfies all upper bounds. A reified converter cannot use an ordinary type parameter directly as its runtime type.

Examples and supported projection cases are in [generic mapping](advanced/generic-mapping.md#overloads-and-diagnostics). Changing only a mapper method's name does not resolve a Kotlin overload conflict based on the same generated extension signature.

## JVM version or processor loading errors

For an incompatible variant or `UnsupportedClassVersionError`, run `./gradlew --version`. Compare the daemon JVM with the Gradle JDK in your IDE.

- **`processor`** — KSP needs JDK 17+ for 0.14.0 or JDK 21+ for 0.13.0. Changing `jvmTarget` won’t change the JVM that loads KSP.
- **`annotation-jvm`** — align both artifacts. For a Java 8 or 11 runtime, [upgrade both to 0.14.0](setup.md#compatibility-and-upgrades) and check your other dependencies.

Class file versions `52.0`, `61.0`, and `65.0` correspond to Java 8, 17, and 21. Check that Gradle, Kotlin, KSP, and any Android Gradle plugin support the selected JDK.

??? note "Unsafe warnings from the KSP runtime"

    A warning naming `ksp.com.intellij.util.containers.Unsafe` originates in KSP's embedded analysis runtime. Changing the application's `jvmTarget` does not remove that call. Check your KSP/JDK versions and upstream fixes separately from mapper behavior; distinguish warnings from the actual failure that stops the build.

## The build succeeds, but mapping throws

Open the generated function and identify the operation that failed:

- `!!`: nullable-to-required mapping needs a fallback or nullable-aware converter.
- `toInt()` or another parser: the input does not satisfy the parser's contract.
- An enum branch throwing `IllegalArgumentException`: an entry has no target counterpart.
- A custom converter or target constructor: its own validation or implementation failed.

Use [nullability](guides/nullability.md), [conversion semantics](reference/conversions.md), and [enum behavior](guides/enums-and-sealed.md#enum-entries) to choose the right policy rather than suppressing the exception.

## Still stuck?

Create a minimal reproducer with the smallest source/target models, the complete mapper declaration, converter registrations, dependency versions, and first diagnostic. Follow the [bug report checklist](contributing.md#report-a-bug); remove credentials and private application data before sharing a project.
