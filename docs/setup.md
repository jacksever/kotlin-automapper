---
title: Installation with Gradle and KSP
description: Install Kotlin AutoMapper with a Gradle version catalog and KSP. Configure JVM or Android dependencies, choose the build JDK, and enable generation for tests.
---

# Install Kotlin AutoMapper

Apply KSP to the **module containing your mapper declarations**. Add the annotation artifact as a normal dependency and the processor on the KSP configuration.

## 1. Add the version catalog entries

Merge these entries into `gradle/libs.versions.toml`. If Kotlin and KSP already have aliases, keep your existing aliases rather than defining them twice.

```toml title="gradle/libs.versions.toml"
[versions]
kotlin = "2.4.21"
ksp = "2.3.14"
kotlin-automapper = "0.11.0"

[libraries]
kotlin-automapper-annotation = { module = "io.github.jacksever.automapper:annotation", version.ref = "kotlin-automapper" }
kotlin-automapper-processor = { module = "io.github.jacksever.automapper:processor", version.ref = "kotlin-automapper" }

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

    Ensure `mavenCentral()` is available in your dependency repositories, often configured in `settings.gradle.kts`. Mapper modules can live alongside your models in `src/main/kotlin`; build the relevant variant, for example `./gradlew assembleDebug`.

=== "Kotlin Multiplatform"

    Share annotation dependencies in `commonMain` and add the processor to the required target configurations, such as `kspJvm` and `kspIosArm64`.

    **Use the [Multiplatform setup guide](platforms/kotlin-multiplatform.md)** for the full Gradle example, test configurations, and the distinction between shared declarations and target-generated functions.

!!! info "Build JVM and application bytecode are different settings"

    Use **JDK 21 for the Gradle process** with the published processor release shown above. Its processor artifact targets Java 21. Changing your application's `jvmTarget` does not change the JVM that loads KSP processors. The generated mapping code does not itself require you to target Java 21 in your application.

## 3. Build and use the generated extensions

Create a module following the [quick start](how-to-use.md), then run your normal build:

```shell
./gradlew build
```

KSP writes sources under the module's `build/generated/ksp/` directory. Import generated extensions from the **mapper module's package**, which may differ from your model package.

## Generate mappers declared in tests

Test declarations need test processing. For a JVM-only module:

```kotlin title="build.gradle.kts (test declarations only)"
dependencies {
    testImplementation(libs.kotlin.automapper.annotation)
    add("kspTest", libs.kotlin.automapper.processor)
}
```

For a Multiplatform JVM test compilation, use `kspJvmTest` instead. You only need the extra annotation dependency if it is not already available to that test source set.

## Compatibility and upgrades

The catalog above records the Kotlin and KSP versions used by the current project. It is not a compatibility matrix for every historical release. Check [release notes](https://github.com/jacksever/kotlin-automapper/releases) when upgrading, align the annotation and processor versions, and rerun your mapping tests.

The documentation in the `main` branch may describe changes awaiting the next release. The published site is updated by the documentation/release workflows; use the documentation and sources corresponding to your installed release when comparing generated behavior.

If generation does not run or an import stays unresolved, see [troubleshooting](troubleshooting.md).
