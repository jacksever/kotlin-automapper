# Kotlin Multiplatform mapping sample

A small store-order example with models, mapper declarations, converters, and mapping calls in `commonMain`. KSP generates the shared extensions once. JVM, JavaScript, iOS, and macOS code imports and calls those same extensions directly.

## Source layout

| Source root                    | Responsibility                                                                     |
|--------------------------------|------------------------------------------------------------------------------------|
| `src/commonMain/kotlin`        | Order demo models, converters, and mapper declarations                             |
| `src/*Main/kotlin`             | Direct platform calls and console entry points                                     |
| `src/testFixtures/kotlin`      | Portable models, mapper declarations, and converters used by the behavior suites   |
| `src/integrationTest/kotlin`   | Shared assertions executed by all four configured test runtimes                    |
| `src/jvmTest/kotlin`           | Direct calls from `jvmMain`                                                        |
| `src/jsTest/kotlin`            | Direct calls from `jsMain`                                                         |
| `src/iosTest/kotlin`           | Direct calls from `iosMain` and `nativeMain`                                       |
| `src/macosArm64Test/kotlin`    | Direct calls from `macosArm64Main` and `nativeMain`                                |

## Start with the shared code

Read these files in order, under `src/commonMain/kotlin/io/github/jacksever/automapper/sample/orders/`:

| File or package                | Purpose                                                                                    |
|--------------------------------|--------------------------------------------------------------------------------------------|
| `api/`                         | API responses: orders and line items, payment variants, generic pages, and warehouse stock |
| `domain/`                      | Application models with typed identifiers, timestamps, money, and editable stock           |
| `converter/OrderConverters.kt` | Identifier and timestamp conversion; currency supplied through a context parameter         |
| `mapper/OrderMapperModule.kt`  | Mapping declarations and property/variant renaming rules                                   |
| `OrderReader.kt`               | Calls to generated functions from shared application code                                  |
| `demo/`                        | Fixed API input (`OrderResponses.kt`) and the shared console scenario (`OrderDemo.kt`)     |

The order scenario combines property renaming, a fallback customer name, nullable fields, nested list mapping, and custom converters. The caller's currency reaches both the order total and nested item prices. Other mappings demonstrate renamed enum entries, renamed sealed variants and their properties, `ApiPage<OrderDto> → Page<Order>`, and `Map<String, List<Int?>> → MutableMap<Long, MutableList<Long?>>`.

The examples do not perform network requests. Currency is attached to API amounts in minor units; this is not exchange-rate conversion.

## Run the examples

From the repository root:

```shell
./gradlew :sample:jvmRun
./gradlew :sample:jsNodeDevelopmentRun
./gradlew :sample:runDebugExecutableMacosArm64
```

Each entry point prints an order obtained through `OrderReader` in `commonMain`, calls the generated extension directly from its own platform source set, and checks that both results match. It also prints page, payment, and stock mappings.

The iOS entry point is `iosMain/IosOrderMapping.kt`. Call `mapOrderInIos(...)` from an iOS application to exercise the generated mapper directly. The shared `OrderReader` can be used by that application at the same time. This sample does not include an iOS application host.

To verify device/simulator compilation and execute the iOS integration check:

```shell
./gradlew :sample:compileKotlinIosArm64 :sample:iosSimulatorArm64Test
```

The simulator test calls the generated mapper from `commonMain`, `nativeMain`, and `iosMain` in one execution; it does not require an iOS application project.

### Xcode for Apple builds

Apple linking requires the full Xcode installation and an accepted license. Command Line Tools alone do not provide `xcodebuild`. Select Xcode once:

```shell
sudo xcode-select --switch /Applications/Xcode.app/Contents/Developer
xcrun xcodebuild -version
```

Alternatively, set `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer` for the terminal session running Gradle. The macOS executable is linked by `build`, so this requirement applies to the full build on a Mac. Install the iOS simulator runtime through Xcode Settings → Components if it is missing; the Apple integration checks do not require watchOS or tvOS runtimes.

## Run the automated checks

The full behavior suite lives in `integrationTest`: data classes, defaults and nullability, primitives, collections/maps, enums and sealed classes, converters, generics, context parameters, opt-ins, escaped identifiers, and the order scenario. The same assertions execute on JVM, JS/Node.js, iOS Simulator, and macOS.

The annotated models, mapper modules, and converters live separately in `src/testFixtures/kotlin`. This directory is included in the non-published sample's `commonMain` compilation. KSP generates their extensions once through `kspCommonMainMetadata`, and every test target uses that shared main output. The annotation and processor publication contents are unchanged.

`integrationTest` is a shared source set, not an additional test task. The explicit `dependsOn` connections attach its test methods to the four usual target test tasks. No KSP test-compilation dependencies or custom KSP tasks are needed.

Each target also has one integration test comparing the common and direct platform calls. iOS and macOS additionally check the intermediate `nativeMain` call. JavaScript tests run on Node.js; the browser target remains available for production builds, while its browser test task is disabled because these checks have no browser-specific behavior.

The shared test source set is not attached to watchOS or tvOS. Those production targets remain configured without runnable tests, so their simulator runtimes are not required. The iOS simulator runtime is the only simulator download needed.

Run all checks and public API validation locally:

```shell
./gradlew clean build checkKotlinAbi
```

On a Mac with Xcode configured, this executes processor/JVM, JS/Node.js, iOS Simulator, and macOS tests. The [Build and Test workflow](../.github/workflows/build-and-test.yml) runs `build check` and ABI validation on `ubuntu-latest`; its documentation job also runs on Ubuntu. CI executes the processor, JVM, and JS/Node.js suites and compiles shared metadata on every push/PR to `main`.

Apple `.klib` compilation without cinterop dependencies can also run on Linux through Kotlin/Native cross-compilation. Linking Apple executables and running iOS Simulator or macOS tests require a Mac and are checked locally. A successful Linux workflow does not confirm that Apple runtime tests passed.

For a focused run during development:

```shell
./gradlew :sample:jvmTest :automapper:processor:test
./gradlew :sample:jvmTest --tests '*Order*Test'
./gradlew :sample:jvmTest --tests '*NullableCollectionDefaultMappingTest'
./gradlew :automapper:processor:test --tests '*MapperDiagnosticTest'
./gradlew :sample:jsNodeTest :sample:iosSimulatorArm64Test :sample:macosArm64Test
```

Run the JavaScript console demo in a separate Gradle invocation after the build:

```shell
./gradlew :sample:jsNodeDevelopmentRun
```

HTML reports are under `sample/build/reports/tests/<task>/index.html`; XML results are under `sample/build/test-results/<task>/`. Test task names include `jvmTest`, `jsNodeTest`, `iosSimulatorArm64Test`, and `macosArm64Test`. See [test cases](#find-a-test-case) and [test conventions](#write-a-behavior-test) for coverage and contribution guidance.

CodeQL remains on Linux and compiles the JVM sources for analysis. Documentation, Wrapper validation, release preparation, and the current library publication jobs also retain their Linux hosts. Apple runtime checks are run locally on a Mac.

## Understand shared generation

[`build.gradle.kts`](build.gradle.kts) registers the metadata output through `commonMain.generatedKotlin` and records `kspCommonMainKotlinMetadata` as its producer. This API is experimental in the current Kotlin Gradle Plugin. The demo and behavior fixture declarations use `kspCommonMainMetadata`; all test targets consume the resulting shared main output.

Generated shared extensions are under:

```text
sample/build/generated/ksp/metadata/commonMain/kotlin/
```

Do not edit those files. Edit `OrderMapperModule` or the converters and rebuild. Platform main compilations consume the shared output instead of generating duplicate implementations. `:sample:check` also compiles common metadata to verify shared generated-source visibility.

The sample retains all targets from the project's shared Multiplatform convention. Source-set examples focus on JVM, Node.js, iOS, and macOS, with an additional direct call in `nativeMain`. The same portable order checks execute on JVM, JS/Node.js, iOS, and macOS; each also verifies its platform entry point. Other production targets can be verified manually through their main source sets.

See the [Kotlin Multiplatform setup guide](https://jacksever.github.io/kotlin-automapper/platforms/kotlin-multiplatform/) for configuration in another project.

## Find a test case

Under `kotlin/io/github/jacksever/automapper/sample/`, the `cases/` feature packages are mirrored between the two shared source roots: assertions in `integrationTest`, declarations and conversion fixtures in `testFixtures`:

| Package                   | Scenarios                                                                                                                           |
|---------------------------|-------------------------------------------------------------------------------------------------------------------------------------|
| `annotations`             | Import aliases, type aliases, and same-named foreign converter annotations                                                          |
| `dataclasses`             | Constructor arguments, property renaming, extra source fields, and target body initializers                                         |
| `dataclasses/defaults`    | Inline/runtime fallbacks, source precedence, and Char escaping, controls, Unicode, and overrides                                    |
| `dataclasses/nullability` | Nullable assignment and required target values                                                                                      |
| `primitives`              | Built-in type conversion and invalid numeric input                                                                                  |
| `primitives/nullable`     | Primitive conversion under each fallback policy                                                                                     |
| `converters`              | Module and local converter selection, reverse conversion, nullable signatures, and exceptions                                       |
| `converters/overloads`    | Annotated versus unannotated overloads, nullable values, containers, inherited/generic/contextual functions, and optional arguments |
| `collections/basic`       | List/set shapes, nested object elements, empty collections, and compatible map assignment                                           |
| `collections/mutable`     | Mutable copies, element conversion, type widening, fallbacks, and instance preservation                                             |
| `collections/nullable`    | Null/empty/present containers, mutable variants, nested nullability, and fallback precedence                                        |
| `collections/converters`  | Element versus whole-collection conversion, converter precedence, null inputs/results, and fallbacks                                |
| `maps`                    | Key/value conversion, mutable copies, collisions, nullable entries, fallbacks, generics, nested maps, and converters                |
| `rules`                   | Rule validation, one-way copies/merges, explicit inverses, name swaps, inherited properties, aliases, generics, and sealed scopes   |
| `enums`                   | Matching and renamed entries, both directions, defaults, and unmatched entries                                                      |
| `sealedclasses`           | Object/data branches, nesting, renaming, defaults, delegation, generic leaf filtering, one-way merging, and diamond inheritance     |
| `shadowing`               | Model member priority, explicit import aliases, nested converter adapters, optional/runtime arguments, and generic member inference |
| `generation`              | File names shared by different mapper packages, several targets in one source group, and automatic reverse functions                |
| `generics`                | Concrete/open arguments, bounds, aliases, inherited members, converters, projections, defaults, and sealed leaves                   |
| `objects`                 | Compatible object assignment, subtype widening, converters, and reference preservation                                              |
| `identifiers`             | Keywords and names containing spaces in properties, parameters, enum entries, and defaults                                          |
| `contextparameters`       | Declared contexts, reverse and nested mapping, collections, generic inference, dependency resolution, and opt-ins                   |
| `optin`                   | Annotation ordering, aliases, multiple markers, model members, converter functions, and converter owners                            |

The generic suite is split into type, converter, default, nested, projection, and sealed tests within one package. Larger collection suites separate assignment, nested containers, defaults, and element conversion into focused test classes.

Only fixtures reused by several feature groups belong in `testFixtures/.../fixtures/`. Keep a model or converter used by one group in that group's `testFixtures/.../cases/` package. Put mappings for the same root source type in one module per package: they contribute to the same generated file.

The `maps` suite separates basic, mutable, nullable, nested, converter, and generic scenarios. Compatible assignment cases verify reference preservation, while entry conversion cases check independent key/value mapping and last-value-wins collisions. The same behavior tests execute on all four runtimes. The [order demo](#run-the-examples) also has per-target integration checks for direct `*Main` calls.

## Write a behavior test

Use a descriptive backtick name starting with `test`, then exactly one `Given / When / Then` sequence:

```kotlin
@Test
fun `test simple enum mapping`() {
    // Given
    val sourceA = SimpleEnumSource.A
    val sourceB = SimpleEnumSource.B

    // When
    val targetA = sourceA.asSimpleEnumTarget()
    val targetB = sourceB.asSimpleEnumTarget()

    // Then
    assertEquals(expected = SimpleEnumTarget.A, actual = targetA)
    assertEquals(expected = SimpleEnumTarget.B, actual = targetB)
}
```

- Give each test one rule or closely related contract. Separate null, empty, present, and fallback scenarios when they exercise different branches.
- Use named arguments for model constructors, assertions, and ordinary Kotlin calls. Vararg factories such as `listOf(...)` keep their element lists.
- Use descriptive lambda parameter names.
- Use fixed UUIDs, timestamps, and values so failures are reproducible.
- Write expected results explicitly. Do not calculate them by calling the mapper being tested.
- Assert values with `assertEquals` and reference contracts with `assertSame`. Mutate mutable targets when mutability or copying is the behavior under test, and verify the source is unchanged when isolation matters.
- Add KDoc to model declarations and above test classes. Mapper modules, converter helpers, and test methods need no repeated KDoc.
- Keep generated Kotlin files in build output. Tests should focus on compilation and observable behavior rather than snapshots of formatting.

For an expected runtime failure, invoke the mapper in `When` and check the exception in `Then`:

```kotlin
@Test
fun `test required set without fallback throws for null`() {
    // Given
    val source = NullableCollectionSource(items = null)

    // When
    val result = runCatching {
        source.asRequiredCollectionTarget()
    }

    // Then
    assertIs<NullPointerException>(value = result.exceptionOrNull())
}
```

## Test processor diagnostics

Diagnostic tests execute on the JVM, where KSP itself runs. Sources expected to fail processing or emit specific warnings belong in [`automapper/processor/src/test`](../automapper/processor/src/test/kotlin/io/github/jacksever/automapper/processor/):

- `MapperDiagnosticTest`: mapper parameters, nullable roots, missing properties/leaves, unsupported conversions, and invalid fallback declarations.
- `MappingShadowingDiagnosticTest`: member-priority warnings, inherited/default/generic methods, runtime and named arguments, varargs, and compatible overloads that must remain warning-free.
- `MapperFileDiagnosticTest`: output ownership collisions, same-named sources in different packages, nested names, generic/alias groups, deferred modules, and later processing rounds.
- `CharDefaultDiagnosticTest`: raw/quoted apostrophes and invalid character lengths, outer quotes, textual escapes, and supplementary Unicode values.
- `MappingRuleDiagnosticTest`: misspelled names, duplicate renames/defaults, constructor-only targets, shared sealed scopes, and conflicting reverse assignments.
- `AutomaticReverseDiagnosticTest`: explicit/implicit name collisions in automatic inverses for properties, enum/sealed variants, generic models, inherited properties, and fallbacks.
- `SealedDiagnosticTest`: ambiguous target leaf names, variant renaming, reverse directions, and concrete/open generic hierarchies.
- `ConverterDiagnosticTest`: invalid or unresolved converter signatures.
- `ConverterOverloadDiagnosticTest`: overlapping generic/contextual methods that cannot preserve the selected call, including an unavailable context.
- `ConverterRegistrationDiagnosticTest`: empty registrations, compiled converter discovery, binary overloads, and local wrappers for dependencies without a retained marker.
- `GenericDiagnosticTest`: inference failures, conflicting signatures, projections, and reified converter restrictions.
- `ContextParameterDiagnosticTest`: missing or ambiguous dependencies, context-only generic inference, signature conflicts, and runtime parameter name collisions.
- `MapDiagnosticTest`: unsupported key/value or container conversions and unavailable contextual entry converters.

These tests follow the same three phases. Declare a minimal Kotlin source and expected message in `Given`, call `processSource(...)` in `When`, then assert the processing error status and relevant diagnostic in `Then`. Each test receives its own temporary directory. `ProcessorTestSupport.kt` runs the real processor through KSP; it does not introduce another build system.
