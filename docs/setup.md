---
title: Installation with Gradle and KSP
description: Install Kotlin AutoMapper with a Gradle version catalog and KSP. Configure JVM or Android dependencies, choose the build JDK, and enable generation for tests.
---

# Install Kotlin AutoMapper

Apply KSP in the **module that declares your mappers**.

## JVM requirements

The KSP processor requires **JDK 17+** starting with **0.14.0**. [Version 0.13.0 requires JDK 21](#compatibility-and-upgrades). JVM annotations target **Java 8**. Generated functions use your project’s `jvmTarget`.

## 1. Add the version catalog entries

Add these entries to `gradle/libs.versions.toml`. Reuse existing Kotlin and KSP aliases.

```toml title="gradle/libs.versions.toml"
[versions]
kotlin = "2.4.21"
ksp = "2.3.16"
kotlin-automapper = "0.13.0"

[libraries]
kotlin-automapper-processor = { module = "io.github.jacksever.automapper:processor", version.ref = "kotlin-automapper" }
kotlin-automapper-annotation = { module = "io.github.jacksever.automapper:annotation", version.ref = "kotlin-automapper" }

[plugins]
kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
kotlin-multiplatform = { id = "org.jetbrains.kotlin.multiplatform", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
```

The shared `kotlin-automapper` version keeps the two artifacts aligned. You do not need to add KSP's processor API or KotlinPoet to your application.

## 2. Configure the module

=== "Kotlin/JVM"

    ```kotlin title="build.gradle.kts"
    plugins {
        alias(libs.plugins.kotlin.jvm)
        alias(libs.plugins.ksp)
    }

    repositories {
        mavenCentral()
    }

    dependencies {
        implementation(libs.kotlin.automapper.annotation)
        ksp(libs.kotlin.automapper.processor)
    }
    ```

    Put models and mapper modules in `src/main/kotlin`. The [quick start](how-to-use.md) uses this layout.

=== "Android"

    Keep your existing Android and Kotlin plugin setup. Add the KSP plugin and these dependencies to the Android module:

    ```kotlin title="build.gradle.kts (additions)"
    plugins {
        alias(libs.plugins.ksp)
    }

    dependencies {
        implementation(libs.kotlin.automapper.annotation)
        ksp(libs.kotlin.automapper.processor)
    }
    ```

    Enable `mavenCentral()` and build your variant with `./gradlew assembleDebug`. The JVM bytecode target does not set Android’s `minSdk`.

=== "Kotlin Multiplatform"

    Add the annotations to `commonMain`. Choose [shared generation](platforms/kotlin-multiplatform.md#generate-shared-mappers-for-commonmain) for calls in `commonMain` or [per-target generation](platforms/kotlin-multiplatform.md#configure-the-targets-you-use) for platform-only calls.

## 3. Build and use the generated extensions

Declare [your first mapper](how-to-use.md) and build the project.

```shell
./gradlew build
```

Find the generated files under `build/generated/ksp/`. Import extensions from the **mapper module’s package**.

If generation fails, check [processor loading errors](troubleshooting.md#jvm-version-or-processor-loading-errors) or [missing extensions](troubleshooting.md#no-generated-file-or-unresolved-extension).

## Generate mappers declared in tests

Only add test processing if you declare mappers in test sources. For Kotlin/JVM, use the following configuration.

```kotlin title="build.gradle.kts (test declarations only)"
dependencies {
    testImplementation(libs.kotlin.automapper.annotation)
    add("kspTest", libs.kotlin.automapper.processor)
}
```

For a Multiplatform JVM test compilation, use `kspJvmTest` instead. You only need the extra annotation dependency if it is not already available to that test source set.

## Compatibility and upgrades

**0.13.0 requires JDK 21** for both the processor and JVM annotations. To build on JDK 17, upgrade both artifacts to 0.14.0. You can keep JDK 21.

When upgrading from 0.13.0, check two things before relying on the new mappings.

- **Converters in dependencies.** Version 0.14.0 retains `@AutoConverter` in binaries. [Rebuild older converter libraries or wrap their methods locally](advanced/custom-type-conversion.md#migrate-a-dependency-compiled-with-source-retention). Newly visible converters can change which conversion runs.
- **Explicit rules.** Check [KSP diagnostics](troubleshooting.md#diagnostic-lookup) for misspelled names, duplicate assignments and conflicts in automatic reverse mappings.

Check the [release notes](https://github.com/jacksever/kotlin-automapper/releases) for your version and rerun your mapping tests. The `main` branch can include unreleased changes.
