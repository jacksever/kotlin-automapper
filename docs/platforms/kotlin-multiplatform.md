---
title: Kotlin Multiplatform commonMain and per-target KSP setup
description: Generate shared mappers callable from commonMain or configure per-target KSP processing for JVM, JavaScript, and iOS. Understand generated source wiring and test configurations.
---

# Kotlin Multiplatform setup

Where will you call `user.asUserDto()`? You can declare the models and mapper in `commonMain` in either setup.

- **From shared code** — [generate shared extensions](#generate-shared-mappers-for-commonmain) once. Both `commonMain` and platform code can call them.
- **Only from platform code** — [configure each target](#configure-the-targets-you-use) that needs the extensions.

Choose one setup per declaration to avoid duplicate functions.

Check the [build JDK](#build-tools-versus-target-runtime) even for non-JVM targets.

## Configure the targets you use

Use the [version catalog aliases](../setup.md#1-add-the-version-catalog-entries) and add the processor separately to each required target:

```kotlin title="build.gradle.kts"
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.ksp)
}

repositories {
    mavenCentral()
}

kotlin {
    jvm()
    js {
        nodejs()
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlin.automapper.annotation)
        }
    }
}

dependencies {
    add("kspJvm", libs.kotlin.automapper.processor)
    add("kspJs", libs.kotlin.automapper.processor)
    add("kspIosArm64", libs.kotlin.automapper.processor)
    add("kspIosSimulatorArm64", libs.kotlin.automapper.processor)
}
```

Keep only the targets you use. Match the KSP configuration names to your target names. The [KSP Multiplatform guide](https://kotlinlang.org/docs/ksp-multiplatform.html) explains why you need separate configurations instead of `ksp(...)`.

## Shared declarations are different from shared generated output

With `kspJvm` alone, you can call the generated functions from `jvmMain` and `jvmTest`. A call in `jsMain` needs `kspJs`.

Even if the models live in `commonMain`, per-target output stays platform-specific. For shared calls, use the setup below. Attaching every target’s output to `commonMain` can create duplicates.

## Generate shared mappers for commonMain

Keep the Kotlin targets and KSP plugin. Replace the per-target processor dependencies for these declarations with `kspCommonMainMetadata`. All models and converters used here must be available in `commonMain`.

```kotlin title="build.gradle.kts (shared-generation setup)"
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

kotlin {
    sourceSets {
        commonMain {
            @OptIn(ExperimentalKotlinGradlePluginApi::class)
            generatedKotlin.srcDir(
                files(layout.buildDirectory.dir("generated/ksp/metadata/commonMain/kotlin"))
                    .builtBy("kspCommonMainKotlinMetadata")
            )

            dependencies {
                implementation(libs.kotlin.automapper.annotation)
            }
        }
    }
}

dependencies {
    add("kspCommonMainMetadata", libs.kotlin.automapper.processor)
}
```

The experimental `generatedKotlin` API makes the generated files visible to shared code. `builtBy` runs KSP before compilation, including on a clean build. Platform-only declarations still need their own processor configuration.

### Run the repository sample

From the repository root, run the order mapper with **JDK 21**. Both shared and platform code call the same extensions.

```shell
./gradlew :sample:jvmRun
./gradlew :sample:jsNodeDevelopmentRun
```

The [sample guide](https://github.com/jacksever/kotlin-automapper/blob/main/sample/README.md#run-the-examples) covers the order models, Apple entry points, Xcode setup, and [platform tests](https://github.com/jacksever/kotlin-automapper/blob/main/sample/README.md#run-the-automated-checks).

## Test-only mapper declarations

Configure a separate test compilation when its source set contains mapper modules:

```kotlin title="build.gradle.kts (optional test processing)"
dependencies {
    add("kspJvmTest", libs.kotlin.automapper.processor)
}
```

Run `./gradlew jvmTest`. Tests that only call extensions from main sources need no additional processor dependency.

## Use converters from dependencies

Add the converter library to the source set that declares the mapper, such as `commonMain` or `iosMain`. Register the owner in `@AutoMapperModule` or `@AutoMapper`.

Compiled converters need `@AutoConverter` with `BINARY` retention. See the [two-module example and migration steps](../advanced/custom-type-conversion.md#reuse-a-converter-from-a-compiled-dependency).

## Build tools versus target runtime

KSP runs on the [build JVM](../setup.md#jvm-requirements) for every target. The Java bytecode level of `annotation-jvm` only affects JVM consumers. JavaScript, Wasm, and Native targets compile the generated Kotlin with their own toolchains.
