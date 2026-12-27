---
title: Supported behavior and current limitations
description: Check Kotlin AutoMapper boundaries before adoption, including supported roots, runtime failures, deep copying, generic projections, nested mapping, and KMP source sets.
---

# Supported behavior and limitations

Use this checklist to decide whether a transformation is structural enough for a generated mapper or needs an explicit converter.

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

[PropertyMapping rules](../advanced/property-mapping.md#validation-of-explicit-rules) reject unknown names and duplicate assignments in each generated direction. [DefaultValue rules](../advanced/default-values.md#validation-of-default-rules) require one declaration per target constructor property, including inline defaults. Kotlin constructor defaults do not hide invalid explicit rules. Sealed property/default rules are checked across mapped compatible leaves, rather than required on every leaf. Automatic reverse generation also rejects [conflicts between explicit assignments and effective name matches](../advanced/unidirectional-mapping.md#ambiguous-automatic-reverse-mappings). These checks validate name assignments, not lossless reversibility of value transformations.

## Runtime behavior still matters

Generated Kotlin can compile and still fail or lose information for particular data:

- Nullable-to-required mapping without a fallback can throw on null.
- Parsing strings can throw, narrowing numbers can lose information, and Boolean parsing is not strict validation.
- Missing enum entries generate throwing branches with KSP warnings.
- Converters and constructors can throw their own exceptions.
- List-to-set conversion removes duplicates.

Test these cases at your application's data boundaries. Compile-time processing validates structure and generated types; it does not validate all runtime values.

## Copying and mutation

The processor creates new target root objects. It does not guarantee deep copying, immutable results, independent mutable collections, cyclic graph handling, or updates to existing objects. Compatible property values may share references. Use explicit converters for copying contracts or graph transformations.

## Constructor and property scope

Only primary-constructor parameters are populated. Source properties must be accessible from generated code. Private/protected members, setters, body-property population, builder APIs, and arbitrary nested property paths are not handled as general strategies.

Missing required nested targets can be constructed from flat source properties. This is not arbitrary flattening, and outer rename/default rules are not automatically inherited by that nested step. Missing nullable targets and target constructor defaults take precedence over recursive construction.

## Collections and generic constraints

Automatic container transformations support list/set elements and map keys/values, including mutable targets. Map key collisions retain the last value in source iteration order; see [map semantics](../guides/maps.md#collisions-and-iteration-order). Other containers and arbitrary implementations require direct assignability or a converter. Generic declarations do not supply a conversion between unrelated type variables; projected targets must have constructible arguments, and sealed leaf parameters must be inferable from the root.

## Model methods can take precedence

An applicable model method has priority over a same-named generated extension, including inside generated nested mapping calls. The processor warns about potential shadowing but preserves the existing extension names and Kotlin dispatch behavior. Use a distinct model method name or an import alias for explicit calls; use a registered converter with that alias for nested mapping. See [member-shadowing examples](generated-code.md#model-members-shadowing-extensions).

## Defaults and converters

[Character defaults](../advanced/default-values.md#character-defaults) accept one UTF-16 code unit, optionally enclosed in one pair of single quotes. Kotlin string escapes are decoded once by Kotlin, and the processor emits an escaped character literal. A supplementary character requiring two code units needs a String target.

Runtime default parameters currently require data-class target roots. Defaults describe the forward target and are not copied into reverse mappings. A null fallback is not an exception handler or an unconditional property override.

Converter owners must be callable from generated code. [Context parameters](../advanced/context-parameters.md) pass caller-owned dependencies to converters; they must be declared explicitly on mapper methods and are not inferred into the generated API or used as model fields. Registration does not instantiate services or inject dependencies. Ambiguous applicable converters currently produce a warning and use the first candidate, so avoid relying on that order.

This warning concerns selection among registered converters. It is separate from [Kotlin overload dispatch](../advanced/custom-type-conversion.md#preserve-the-selected-overload) on the selected owner: unannotated and inherited methods can still be considered by the compiler. If AutoMapper cannot guarantee the selected call with explicit input and generic arguments, generation stops with a diagnostic instead of selecting another overload or using a built-in conversion.

A converter must be callable from the generated file without creating an instance or starting a coroutine. [Public inline mappings](../advanced/custom-type-conversion.md#public-inline-mappings) also require public API visibility for the selected method and its owners.

A registered converter owner in a binary dependency must retain the `@AutoConverter` markers. Dependencies compiled with `SOURCE` retention need a [rebuild or a local wrapper](../advanced/custom-type-conversion.md#migrate-a-dependency-compiled-with-source-retention).

## Integration boundaries

- Per-target KSP generation does not automatically expose extensions to `commonMain`. For common models and converters, use the [shared-generation setup](../platforms/kotlin-multiplatform.md#generate-shared-mappers-for-commonmain).
- A generated nested `asTarget()` call requires an accessible corresponding extension; some errors surface during Kotlin compilation rather than as an earlier KSP diagnostic.
- Source-derived generated file names can collide across modules or source declarations in the same package. These are processing errors with [file ownership diagnostics](generated-code.md#generated-file-collisions); names are not automatically changed.
- The sample verifies shared mapper behavior on JVM, JS/Node.js, iOS Simulator, and macOS. This does not cover every Gradle/plugin/target combination.

For a concrete failure, start with [troubleshooting](../troubleshooting.md). For unsupported behavior you need, [open an issue](../contributing.md#propose-a-feature) with the desired source, target, and generated API.
