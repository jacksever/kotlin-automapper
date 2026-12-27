---
title: Frequently asked questions
description: Answers about Kotlin AutoMapper context parameters, runtime defaults, generated extensions, reverse conversions, commonMain, nullability, and collection copying.
---

# Frequently asked questions

## Do I need to implement the mapper interface?

No. KSP reads the interface and generates [extensions](how-to-use.md) such as `user.asUserDto()`. Call them directly.

## Is this a runtime reflection mapper?

No. KSP generates Kotlin code that calls constructors and converters directly. Use the [KSP configuration for your module](setup.md#2-configure-the-module).

## Can I use Java 8 or 11 with Kotlin AutoMapper?

Yes. With AutoMapper 0.14.0, run KSP on **JDK 17+** and target Java 8 or 11 for your application. For older versions, check the [upgrade notes](setup.md#compatibility-and-upgrades).

??? example "Build on JDK 17 and run on Java 8"

    Run Gradle on JDK 17. Add these settings after the plugins block in your Kotlin/JVM module.

    ```kotlin title="build.gradle.kts"
    java.targetCompatibility = JavaVersion.VERSION_1_8
    kotlin.compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_1_8)
    ```

    Test the application on Java 8. The bytecode target alone cannot prevent your code or dependencies from calling newer JDK APIs.

## How does this relate to MapStruct-style mapping?

Both approaches generate code at build time. Kotlin AutoMapper uses KSP to generate Kotlin extensions and has its own [annotations](reference/annotations.md). Check the [supported model pairs](reference/limitations.md#root-mapping-strategies) before migrating.

## Can one declaration generate both directions?

Yes. The default is `reversible = true`. Reverse mapping flips renames but does not copy defaults or guarantee a lossless round trip. Use [two one-way declarations](advanced/unidirectional-mapping.md#different-rules-for-each-direction) for different rules.

## Can generated functions be called from commonMain?

Yes. [Connect the output of `kspCommonMainMetadata` to `commonMain`](platforms/kotlin-multiplatform.md#generate-shared-mappers-for-commonmain). Running KSP separately on every target only makes the functions available to those targets.

## Why does generated code contain `!!`?

A nullable value must reach a non-nullable parameter. If null is valid input, [supply a fallback](guides/nullability.md#supply-a-fallback) or use a converter that handles it.

## Does a target constructor default handle a null source property?

No. Kotlin uses the constructor default only when the argument is omitted. For a matching source property that can be null, add a [`DefaultValue` rule](advanced/default-values.md).

## Does mapping copy nested objects and collections?

Compatible properties can share references. See when AutoMapper allocates [new collections](guides/collections.md#allocation-and-shared-references) or [new maps](guides/maps.md#assignment-copying-and-mutability).

## Can I map `Map` and `MutableMap`?

Yes, as [model properties](guides/maps.md). Convert keys, values, or both. For a standalone map, use a Kotlin function or wrap the map in a data class.

## Can I pass extra context to a mapper?

Yes. Use [context parameters](advanced/context-parameters.md) for a service such as a formatter. Both directions keep the declared contexts.

For a missing value such as `tenantId`, use a [runtime parameter](advanced/default-values.md#required-runtime-values).

## Can I rename generated extension functions?

There is no annotation option for arbitrary extension names. Names follow the target class, including joined nested names. Declaration method names are used for provenance and JVM overload naming. See [generated names](reference/generated-code.md#extension-names-and-visibility).

## Why does a call use my model method instead of the generated mapper?

Kotlin prefers an applicable model method over an extension. Rename the method or [import the extension with an alias](reference/generated-code.md#model-members-shadowing-extensions). Use a converter for nested calls because your imports only affect the current file.

## Does every invalid mapping fail during KSP processing?

No. Kotlin can catch missing extensions during compilation. Invalid inputs and unmatched enum entries can fail at runtime. [Find the failing stage](troubleshooting.md).

## How should I test generated mappers?

Call the extensions in [ordinary unit tests](how-to-use.md#5-test-the-behavior-you-depend-on). Cover nulls, defaults, and any round trips you rely on. For processor diagnostics, see the [testing strategy](contributing.md#testing-strategy).
