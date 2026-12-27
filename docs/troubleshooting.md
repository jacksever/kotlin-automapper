---
title: Troubleshooting KSP generation and mapping errors
description: "Resolve Kotlin AutoMapper generation failures: missing extensions, invalid Unit converters, context dependencies, generic signatures, and runtime errors."
---

# Troubleshooting

Start with the **first relevant diagnostic** in the build output. Later unresolved imports can be consequences of a mapper file that could not be generated.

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

| Message or symptom                                                                  | Likely cause                                                                               | What to change                                                                                                                                                                          |
|-------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `returns Unit`                                                                      | The mapper omits its target or declares `Unit`                                             | Declare the target explicitly, for example `fun map(source: Source): Target`                                                                                                            |
| `Unsupported mapping from`                                                          | The two roots have incompatible model kinds                                                | Use two data classes, two enums or two sealed hierarchies                                                                                                                               |
| `Runtime default values are only supported for data classes`                        | A sealed mapper requests a runtime parameter for a leaf                                    | Use an inline default or map the data class separately                                                                                                                                  |
| `Found multiple converters`                                                         | Different converters share input, output and context requirements                          | Check [registration priority](advanced/custom-type-conversion.md#reading-registration-warnings) and keep one converter per signature in each scope                                      |
| `Repeated converter registration`                                                   | The same converter method is registered more than once                                     | Remove the extra registration shown under `Repeated`. Keep the method on the module if other mappings need it.                                                                          |
| `must have exactly one parameter`                                                   | Mapper or converter signature has the wrong arity                                          | Use one ordinary source parameter; use contexts for dependencies and `DefaultValue` for target fallbacks                                                                                |
| `must have a non-Unit return type`                                                  | Converter result is `Unit`, `Unit?`, or an alias of either                                 | Return a converted value; see [converter return types](#invalid-converter-return-types)                                                                                                 |
| `must use non-nullable source and target types`                                     | A root mapper type is nullable                                                             | Declare non-null roots; use `?.asTarget()` at the call site                                                                                                                             |
| `Unsupported mapping`                                                               | Root pair is not data/data, enum/enum, or sealed/sealed                                    | Use supported roots or write a conversion function                                                                                                                                      |
| `Unknown source name` / `Unknown target name` in `PropertyMapping`                  | An explicit rule names a member that does not exist in that mapping direction              | Correct the property or variant name; see [rule validation](advanced/property-mapping.md#validation-of-explicit-rules)                                                                  |
| `Duplicate PropertyMapping rules`                                                   | Several rules assign one target property or rename one source variant                      | Keep one assignment, or use separate one-way mappings when the reverse direction needs different rules                                                                                  |
| `Ambiguous automatic reverse mapping`                                               | An explicit assignment and an implicit name match compete in the automatic inverse         | Use `reversible = false` or declare a separate reverse with explicit rules; see [automatic reverse conflicts](advanced/unidirectional-mapping.md#ambiguous-automatic-reverse-mappings)  |
| `DefaultValue specified for non-existent property` / `Duplicate DefaultValue rules` | A fallback has an unknown target constructor property or repeats another declaration       | Correct the target name and choose one fallback mode; see [default validation](advanced/default-values.md#validation-of-default-rules)                                                  |
| `Empty default value for type`                                                      | A required Kotlin expression is empty or contains only whitespace                          | Supply an expression such as `"0"` for `Int`, or [require a runtime argument](advanced/default-values.md#empty-and-blank-defaults).                                                     |
| `Missing enum entry name` / `Missing sealed object name`                            | The member name is blank or missing after the final dot                                    | Use a [member name](advanced/default-values.md#how-value-strings-become-kotlin-code) such as `"GUEST"` or `"Role.GUEST"` instead of `"Role."`.                                          |
| `Invalid Char default value`                                                        | A character default contains zero or multiple UTF-16 code units, or malformed outer quotes | Use one character with Kotlin string escaping; see [character defaults](advanced/default-values.md#character-defaults)                                                                  |
| `does not apply to any mapped leaf pair`                                            | A sealed property rule combines names found only in different leaf pairs                   | Use names from one actual mapped source/target pair; property rules are not per-variant paths                                                                                           |
| `would ignore source property`                                                      | A shared sealed rename hides a matching property on another leaf                           | Check the leaf pair in the diagnostic. [Align property names or map the variants separately](guides/enums-and-sealed.md#shared-property-renames).                                       |
| `Cannot map property` / `No matching property`                                      | Required target property has no source or usable default                                   | Map an existing source property or supply a constructor default                                                                                                                         |
| `Cannot construct`                                                                  | A nested class, enclosing type or primary constructor is inaccessible                      | Check [constructor visibility](advanced/nested-object-mapping.md#constructor-visibility) or supply the nested value through a converter                                                 |
| `Recursive nested construction`                                                     | The same target type appears twice on an active constructor path                           | Supply a terminating value for the [recursive property](advanced/nested-object-mapping.md#recursive-constructor-paths)                                                                  |
| `Nested construction depth limit`                                                   | Automatic construction needs more than 32 nested constructors on one path                  | Split the mapping or supply a prebuilt nested object                                                                                                                                    |
| `No conversion available`                                                           | Property types have no supported conversion                                                | Register an applicable converter or change the representation                                                                                                                           |
| `Target hierarchy is missing implementations`                                       | A sealed source leaf has no corresponding target leaf                                      | Add a target leaf, rename it, or disable an unnecessary reverse direction                                                                                                               |
| `Ambiguous sealed leaf mapping`                                                     | Several compatible target leaves have the requested simple name                            | Use distinct leaf names and rename rules, or write an explicit mapping; see [sealed ambiguity](guides/enums-and-sealed.md#ambiguous-leaf-names)                                         |
| `Incompatible sealed leaf mapping`                                                  | A selected pair contains one object and one class                                          | [Match objects to objects and classes to classes](guides/enums-and-sealed.md#incompatible-leaf-kinds), or write an explicit mapping.                                                    |
| `Cannot map sealed leaf to`                                                         | The selected target cannot be constructed or accessed in this direction                    | Check the reported leaf pair and [target constructor](guides/enums-and-sealed.md#target-constructors). Disable reverse generation if only the forward mapping is needed.                |
| `Enum constant ... has no matching constant`                                        | Enum entries differ in a generated direction                                               | Rename entries or provide explicit enum conversion logic                                                                                                                                |
| `No @AutoConverter functions found`                                                 | The registered owner has no visible marker annotations                                     | Annotate a function, rebuild the dependency, or [register a local wrapper](advanced/custom-type-conversion.md#reuse-a-converter-from-a-compiled-dependency)                             |
| `Ambiguous converters`                                                              | Several candidates remain equally applicable                                               | Narrow registration/signatures; avoid relying on first-found order                                                                                                                      |
| `Cannot call registered converter`                                                  | The method needs an instance, extension receiver or coroutine, or is inaccessible          | Check the registration and [callable converter owners](advanced/custom-type-conversion.md#callable-converter-owners).                                                                   |
| `from a public inline mapping`                                                      | A selected method or owner is outside the public API                                       | Check the reported property and [inline visibility](advanced/custom-type-conversion.md#public-inline-mappings).                                                                         |
| `Cannot safely invoke selected converter`                                           | Another overload could replace the selected converter during Kotlin compilation            | Give the overlapping converter functions distinct names; see [converter overloads](advanced/custom-type-conversion.md#preserve-the-selected-overload)                                   |
| `Generated mapping extension ... may be shadowed`                                   | A visible model method can accept a call intended for the generated extension              | Rename the model method or use an import alias; for nested calls, register an explicit converter. See [member priority](reference/generated-code.md#model-members-shadowing-extensions) |
| `Conflicting generated mapping signature`                                           | Methods in the same package generate the same Kotlin extension                             | Remove the [duplicate direction](reference/generated-code.md#duplicate-directions-across-files) or set `reversible = false` on both explicit mappings                                   |
| `Conflicting generated mapper file`                                                 | Several module/source groups claim the same generated package and file name                | Keep one module per source group or use separate mapper packages; inspect the owners in the error and [file collision examples](reference/generated-code.md#generated-file-collisions)  |
| Unresolved `asNestedTarget()` in generated code                                     | A nested object conversion assumes an extension that is absent/inaccessible                | Declare the nested mapper in scope or register a converter                                                                                                                              |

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

If Gradle reports an incompatible JVM variant or `UnsupportedClassVersionError`, check the **Gradle runtime JDK**, not only `jvmTarget`:

```shell
./gradlew --version
```

Use the build JDK described in [installation](setup.md#2-configure-the-module). The IDE's Gradle JDK can differ from your terminal's `JAVA_HOME`.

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
