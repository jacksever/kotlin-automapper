---
title: Supported behavior and current limitations
description: Check Kotlin AutoMapper boundaries before adoption, including supported roots, runtime failures, deep copying, generic projections, nested mapping, and KMP source sets.
---

# Supported behavior and limitations

Check the outer pair first, then the properties inside it. AutoMapper can convert a `String` property to an `Int` inside a data class. A standalone `String` → `Int` declaration needs an ordinary Kotlin function.

Before enabling both directions, check [possible data loss](#runtime-behavior-still-matters), [shared mutable references](#copying-and-mutation), and [constructor visibility](#constructor-and-property-scope).

## Root mapping strategies

| Pair                                                                        | Support                                                                   |
|-----------------------------------------------------------------------------|---------------------------------------------------------------------------|
| Data class → data class                                                     | Primary-constructor mapping                                               |
| Enum → enum                                                                 | Name/rule-based branches                                                  |
| Sealed class/interface → sealed class/interface                             | Matching leaf variants and their constructors                             |
| Plain classes, arbitrary interfaces, mixed root strategies, or scalar roots | No general root strategy; use explicit conversion functions               |
| Nullable root models                                                        | Not accepted; use a non-null declaration and a safe call at the call site |

Generic arguments are supported within these strategies. See [generic mapping](../advanced/generic-mapping.md) for bounds, aliases, projections, inferred sealed leaves, and reified constraints.

## Sealed leaf names

Sealed mapping selects leaves by simple name or an explicit variant rename, after filtering by the requested generic root arguments. Each source leaf must resolve to one distinct compatible target declaration. Multiple matches are a processing error; qualified variant paths and automatic matching by parent hierarchy are not supported. The same declaration reached through diamond inheritance counts once. See [ambiguous leaf names](../guides/enums-and-sealed.md#ambiguous-leaf-names).

[Object and class leaves](../guides/enums-and-sealed.md#incompatible-leaf-kinds) cannot map to each other, even when the class has defaults for every constructor parameter.

A class used as a [sealed target leaf](../guides/enums-and-sealed.md#target-constructors) needs an accessible primary constructor and must be instantiable without an enclosing instance. This is checked separately in each direction. Enum targets inside a sealed hierarchy require explicit entry selection.

## Explicit mapping rules

- [PropertyMapping](../advanced/property-mapping.md#validation-of-explicit-rules) checks names in each generated direction. Assign each target property at most once and rename each source variant at most once.
- [DefaultValue](../advanced/default-values.md#validation-of-default-rules) is optional. Each forward target constructor parameter can have at most one fallback, including inline values. A Kotlin constructor default cannot hide a typo or duplicate rule.
- In sealed hierarchies, a property or default rule must apply to at least one compatible mapped leaf pair. Other leaves can have different fields.
- [Automatic reverse mapping](../advanced/unidirectional-mapping.md#ambiguous-automatic-reverse-mappings) rejects conflicts between explicit renames and implicit name matches. Even when the names work in both directions, a conversion can still lose data.

## Runtime behavior still matters

Generated Kotlin can compile and still fail or lose information for particular data:

- Nullable-to-required mapping without a fallback can throw on null.
- Parsing strings can throw, narrowing numbers can lose information, and Boolean parsing is not strict validation.
- Missing enum entries generate throwing branches with KSP warnings.
- Converters and constructors can throw their own exceptions.
- List-to-set conversion removes duplicates.

Test these cases at your application's data boundaries. Compile-time processing validates structure and generated types; it does not validate all runtime values.

## Copying and mutation

Mapping to a data class creates a new instance. Enum entries and `object` variants are singletons. Compatible properties can still refer to the original objects or mutable collections, so changing a mapped list can also affect the source.

Use a converter when you need a deep copy or immutable result. Handle cyclic graphs and updates to existing objects explicitly.

## Constructor and property scope

AutoMapper fills primary-constructor parameters only. In [each direction](../guides/data-classes.md#constructor-and-property-access), the generated extension needs access to the model types, their enclosing types, the target constructor and the source properties it reads. It does not populate body properties through setters, call builders or interpret property paths.

An `internal` constructor or property is accessible within the same module. A public inline mapper also needs public API access. Use `@PublishedApi` on internal declarations only if you intend to expose them to inline callers. It does not grant access to another module’s internal declarations.

[Construction from flat properties](../advanced/nested-object-mapping.md#which-nested-types-can-automapper-construct) requires a concrete class that can be created without an enclosing instance. A compatible source value, a constructor default or a nullable fallback avoids that call. Outer rename and default rules do not propagate to the nested constructor. The reverse mapping cannot automatically flatten nested properties.

## Collections and generic constraints

Automatic container transformations support list/set elements and map keys/values, including mutable targets. Map key collisions retain the last value in source iteration order; see [map semantics](../guides/maps.md#collisions-and-iteration-order). Other containers and arbitrary implementations require direct assignability or a converter. Generic declarations do not supply a conversion between unrelated type variables; projected targets must have constructible arguments, and sealed leaf parameters must be inferable from the root.

## Model methods can take precedence

An applicable model method has priority over a same-named generated extension, including inside generated nested mapping calls. The processor warns about potential shadowing but preserves the existing extension names and Kotlin dispatch behavior. Use a distinct model method name or an import alias for explicit calls; use a registered converter with that alias for nested mapping. See [member-shadowing examples](generated-code.md#model-members-shadowing-extensions).

## Defaults and converters

[Character defaults](../advanced/default-values.md#character-defaults) accept one UTF-16 code unit, optionally enclosed in one pair of single quotes. Kotlin string escapes are decoded once by Kotlin, and the processor emits an escaped character literal. A supplementary character requiring two code units needs a String target.

Runtime default parameters currently require data-class target roots. Defaults describe the forward target and are not copied into reverse mappings. A null fallback is not an exception handler or an unconditional property override.

### Can the generated code call my converter?

- **Visibility.** The generated file must be able to call the method without creating an instance or starting a coroutine. [Public inline mappings](../advanced/custom-type-conversion.md#public-inline-mappings) also need public API access to the method and its owners.
- **Dependencies.** Declare [context parameters](../advanced/context-parameters.md) on the mapper method. The caller supplies them. Registration neither creates services nor turns dependencies into model fields.
- **Compiled libraries.** KSP needs `@AutoConverter` markers in the dependency. For libraries built with `SOURCE` retention, [rebuild or add a local wrapper](../advanced/custom-type-conversion.md#migrate-a-dependency-compiled-with-source-retention).

### What if several methods match?

**Converter selection.** If several registered converters tie for the best match, KSP warns and uses the first of them. Narrow the signatures or registrations to make the choice explicit.

**Kotlin overload resolution.** Even after selection, Kotlin considers inherited and unannotated overloads on the same owner. AutoMapper can specify the input type and generic arguments to [preserve the chosen overload](../advanced/custom-type-conversion.md#preserve-the-selected-overload). If that still cannot guarantee the intended call, generation fails. There is no fallback to another overload or a built-in conversion.

## Integration boundaries

- Per-target KSP generation does not automatically expose extensions to `commonMain`. For common models and converters, use the [shared-generation setup](../platforms/kotlin-multiplatform.md#generate-shared-mappers-for-commonmain).
- To [call a nested mapper in another package](../advanced/nested-object-mapping.md#mappers-in-different-packages), list its module in `mappers`. Both modules must compile together. For a compiled dependency, call its extension from a converter.
- AutoMapper checks [registered nested calls](../advanced/nested-object-mapping.md#select-an-overload-explicitly) against other extensions it generates in the same compilation, even in later KSP rounds. Kotlin handles local calls without a matching registration, handwritten extensions and extensions from compiled dependencies.
- Source-derived generated file names can collide across modules or source declarations in the same package. These are processing errors with [file ownership diagnostics](generated-code.md#generated-file-collisions); names are not automatically changed.
- The sample verifies shared mapper behavior on JVM, JS/Node.js, iOS Simulator, and macOS. This does not cover every Gradle/plugin/target combination.

For a concrete failure, start with [troubleshooting](../troubleshooting.md). For unsupported behavior you need, [open an issue](../contributing.md#propose-a-feature) with the desired source, target, and generated API.
