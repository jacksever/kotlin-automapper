---
title: Frequently asked questions
description: Answers about Kotlin AutoMapper context parameters, runtime defaults, generated extensions, reverse conversions, commonMain, nullability, and collection copying.
---

# Frequently asked questions

## Do I need to implement the mapper interface?

No. It describes the conversions for KSP. Call generated top-level extension functions such as `user.asUserDto()`; no mapper instance or factory is needed. See the [quick start](how-to-use.md).

## Is this a runtime reflection mapper?

No. KSP generates Kotlin source during the build. Generated functions call constructors and conversion functions directly. Your annotation dependency stays a normal project dependency; the processor belongs on a KSP configuration, not the application's runtime classpath.

## How does this relate to MapStruct-style mapping?

The shared idea is build-time generation from mapping declarations. Kotlin AutoMapper uses KSP and generates Kotlin extensions around supported data, enum, and sealed model pairs. It is not a drop-in replacement for another mapper's annotations, configuration, or complete feature set. Evaluate your actual models against the [capability guide](features.md) and [limitations](reference/limitations.md).

## Can one declaration generate both directions?

Yes; `reversible` defaults to `true`. Reverse rules flip property names and reuse available converters, but do not copy target defaults or guarantee an information-preserving inverse. Use two [one-way declarations](advanced/unidirectional-mapping.md#different-rules-for-each-direction) for different policies.

## Can generated functions be called from commonMain?

Yes, with the [shared-generation setup](platforms/kotlin-multiplatform.md#generate-shared-mappers-for-commonmain): generate through `kspCommonMainMetadata` and connect its output to `commonMain` with the producer task dependency. The sample demonstrates this for shared models and converters. Enabling KSP on every target alone does not provide common declarations; target-generated output belongs to its target compilation.

## Why does generated code contain `!!`?

A nullable mapped value is going to a required target without a fallback. Supply a default or converter if null is valid input; see [nullability](guides/nullability.md). A successful build does not prove that runtime values will be non-null.

## Does a target constructor default handle a null source property?

Only if the constructor argument is omitted. A matching source property is mapped first, so null is not automatically replaced by the constructor's default expression. Add an explicit [DefaultValue](advanced/default-values.md) rule for that null policy.

## Does mapping copy nested objects and collections?

Not necessarily. Compatible properties can be assigned directly, preserving references. Transforming elements or requesting a different/mutable container can allocate new collections. See [collection allocation and sharing](guides/collections.md#allocation-and-shared-references) and [map copying rules](guides/maps.md#assignment-copying-and-mutability).

## Can I map `Map` and `MutableMap`?

Yes, as model properties. AutoMapper can convert keys, values, or both, and create mutable copies when required. See [map mapping](guides/maps.md) for examples, nullability, and collision rules.

A root declaration such as `fun map(source: Map<Int, Int>): Map<Long, Long>` is not a supported root mapping strategy. Use data-class properties containing the maps, or write an ordinary function for a standalone map conversion. A registered whole-map converter can also handle a map-valued property.

## Can I pass extra context to a mapper?

Yes. Declare [Kotlin context parameters](advanced/context-parameters.md) on the `@AutoMapper` method to supply caller-owned dependencies to registered converters. Both generated mapping directions retain the declared contexts. The mapper still has exactly one ordinary source parameter.

Use a [runtime default parameter](advanced/default-values.md#required-runtime-values) to supply a missing target value or required fallback. Context values do not automatically populate target properties, instantiate services, or integrate with a DI container.

## Can I rename generated extension functions?

There is no annotation option for arbitrary extension names. Names follow the target class, including joined nested names. Declaration method names are used for provenance and JVM overload naming. See [generated names](reference/generated-code.md#extension-names-and-visibility).

## Why does a call use my model method instead of the generated mapper?

Kotlin selects an accessible applicable member before a same-named extension. The processor warns about potential shadowing and keeps generation unchanged. Rename the model method or import the generated extension with an alias. For nested mapping, select that alias from a registered converter; an alias in your calling file does not affect generated files. See [member priority and complete examples](reference/generated-code.md#model-members-shadowing-extensions).

## Does every invalid mapping fail during KSP processing?

No. Some problems receive KSP errors, missing enum counterparts receive warnings with throwing runtime branches, and missing nested extensions can be detected by Kotlin compilation. Runtime data can also fail conversion or validation. Use [troubleshooting](troubleshooting.md) to identify the stage that failed.

## How should I test generated mappers?

Use ordinary tests for values, defaults, converter behavior, collection semantics, and meaningful round trips. Isolated compilation is useful for testing expected processor diagnostics when contributing to the library, not required for every consumer mapping. See the [testing strategy](contributing.md#testing-strategy).
