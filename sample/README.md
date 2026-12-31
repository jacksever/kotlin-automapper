# Kotlin Multiplatform mapping sample

Map a store order in `commonMain`, then call the same generated extension directly from platform code. To try it, use **JDK 21** for this checkout and run the following command from the repository root.

```shell
./gradlew :sample:jvmRun
```

Look for `Common and platform calls produced the same order.` The demo also prints payment, page and stock mappings. It uses fixed input and makes no network requests.

[Explore the shared code](#start-with-the-shared-code) · [Run on other platforms](#run-the-examples) · [Find a test case](#find-a-test-case) · [JDK requirements for published artifacts](../docs/setup.md#jvm-requirements)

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

Follow the data through the [orders package](src/commonMain/kotlin/io/github/jacksever/automapper/sample/orders/).

| File or package                | Purpose                                                                                    |
|--------------------------------|--------------------------------------------------------------------------------------------|
| `api/`                         | API responses: orders and line items, payment variants, generic pages, and warehouse stock |
| `domain/`                      | Application models with typed identifiers, timestamps, money, and editable stock           |
| `converter/OrderConverters.kt` | Identifier and timestamp conversion; currency supplied through a context parameter         |
| `mapper/OrderMapperModule.kt`  | Mapping declarations and property/variant renaming rules                                   |
| `OrderReader.kt`               | Calls to generated functions from shared application code                                  |
| `demo/`                        | Fixed API input (`OrderResponses.kt`) and the shared console scenario (`OrderDemo.kt`)     |

The order scenario combines property renaming, a fallback customer name, nullable fields, nested list mapping, and custom converters. The caller's currency reaches both the order total and nested item prices. Other mappings demonstrate renamed enum entries, renamed sealed variants and their properties, `ApiPage<OrderDto> → Page<Order>`, and `Map<String, List<Int?>> → MutableMap<Long, MutableList<Long?>>`.

The currency labels amounts in minor units. No exchange rate is applied.

## Run the examples

Each console demo compares the result from `OrderReader` in `commonMain` with a direct call from the platform source set. Run the JVM command above or try **JavaScript on Node.js** in a separate Gradle invocation after the build.

```shell
./gradlew :sample:jsNodeDevelopmentRun
```

For **macOS on Apple Silicon**, [configure Xcode](#xcode-for-apple-builds) first.

```shell
./gradlew :sample:runDebugExecutableMacosArm64
```

For **iOS**, [`mapOrderInIos(...)`](src/iosMain/kotlin/io/github/jacksever/automapper/sample/IosOrderMapping.kt) is internal to the sample. The simulator test exercises it alongside `OrderReader` without an iOS app host.

Compile for an iOS device and run the integration test on the simulator with the following command.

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

Run the full build and public API checks from the repository root.

```shell
./gradlew clean build checkKotlinAbi
```

- **Ubuntu CI** runs `build check` and ABI validation. The [workflow](../.github/workflows/build-and-test.yml) checks the processor, JVM, JS/Node.js and shared metadata on pushes and pull requests to `main`. Documentation builds in a separate job.
- **Apple Silicon with Xcode** also runs the iOS Simulator and macOS tests. Linux can cross-compile Apple `.klib` files without cinterop dependencies, but linking and running Apple executables requires a Mac.
- **Other targets** remain available for production builds. The portable suite runs on Node.js, so browser tests are disabled. The suite does not run on watchOS or tvOS. Only the iOS simulator runtime is needed.

### Run selected tests

For quick feedback, run a suite or filter by test class.

```shell
./gradlew :sample:jvmTest :automapper:processor:test
./gradlew :sample:jvmTest --tests '*Order*Test'
./gradlew :sample:jvmTest --tests '*NullableCollectionDefaultMappingTest'
./gradlew :automapper:processor:test --tests '*MapperDiagnosticTest'
./gradlew :sample:jsNodeTest
```

On an Apple Silicon Mac, you can also run the two Apple suites together.

```shell
./gradlew :sample:iosSimulatorArm64Test :sample:macosArm64Test
```

For each sample task, replace `<task>` with `jvmTest`, `jsNodeTest`, `iosSimulatorArm64Test` or `macosArm64Test`.

- **HTML report** — `sample/build/reports/tests/<task>/index.html`
- **XML results** — `sample/build/test-results/<task>/`

## Understand shared generation

1. [`build.gradle.kts`](build.gradle.kts) includes `src/testFixtures/kotlin` in the sample's `commonMain` compilation. The fixtures stay in the unpublished sample.
2. `kspCommonMainMetadata` configures the processor once for the demo and fixtures. The experimental `commonMain.generatedKotlin` API registers the output and identifies `kspCommonMainKotlinMetadata` as its producer.
3. Platform code and tests consume the same generated extensions. No per-test KSP configuration or custom KSP tasks are needed. `:sample:check` compiles common metadata to verify the extensions are visible in shared code.

Generated shared extensions are under:

```text
sample/build/generated/ksp/metadata/commonMain/kotlin/
```

To change the output, edit `OrderMapperModule` or the converters and rebuild. Gradle replaces the generated files.

`integrationTest` is a shared source set. Its `dependsOn` connections feed the same [behavior tests](#find-a-test-case) into the four platform test tasks. Each platform also compares shared and direct mapping calls. The Apple tests additionally call the mapper from `nativeMain`.

See the [Kotlin Multiplatform setup guide](https://jacksever.github.io/kotlin-automapper/platforms/kotlin-multiplatform/) for configuration in another project.

## Find a test case

Open the same feature package in [`integrationTest`](src/integrationTest/kotlin/io/github/jacksever/automapper/sample/cases/) for assertions and [`testFixtures`](src/testFixtures/kotlin/io/github/jacksever/automapper/sample/cases/) for models, mappers and converters.

| Package                   | Scenarios                                                                                                                           |
|---------------------------|-------------------------------------------------------------------------------------------------------------------------------------|
| `annotations`             | Import aliases, type aliases, and same-named foreign converter annotations                                                          |
| `dataclasses`             | Constructor and property access, renaming, extra source fields, and target body initializers                                        |
| `dataclasses/defaults`    | Inline/runtime fallbacks, source precedence, and Char escaping, controls, Unicode, and overrides                                    |
| `dataclasses/nested`      | Recursive models, defaults, nullable nodes and reuse of existing instances of abstract and inner classes                            |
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
| `generation`              | File naming, grouped targets, reverse calls and cross-package imports for properties, lists and map entries                         |
| `generation/overloads`    | Selecting overloads for properties and list elements with a converter, and for map keys and nullable values without one             |
| `generics`                | Concrete/open arguments, bounds, aliases, inherited members, converters, projections, defaults, and sealed leaves                   |
| `objects`                 | Compatible object assignment, subtype widening, converters, and reference preservation                                              |
| `identifiers`             | Keywords and names containing spaces in properties, parameters, enum entries, and defaults                                          |
| `contextparameters`       | Declared contexts, reverse and nested mapping, collections, generic inference, dependency resolution, and opt-ins                   |
| `optin`                   | Annotation ordering, aliases, multiple markers, model members, converter functions, and converter owners                            |

The generic suite is split into type, converter, default, nested, projection, and sealed tests within one package. Larger collection suites separate assignment, nested containers, defaults, and element conversion into focused test classes.

Only fixtures reused by several feature groups belong in `testFixtures/.../fixtures/`. Keep a model or converter used by one group in that group's `testFixtures/.../cases/` package. Put mappings for the same root source type in one module per package: they contribute to the same generated file.

The `maps` suite separates basic, mutable, nullable, nested, converter, and generic scenarios. Compatible assignment cases verify reference preservation, while entry conversion cases check independent key/value mapping and last-value-wins collisions. See the [order demo](#run-the-examples) for direct calls from platform code.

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

KSP runs on the JVM. Put sources that should fail processing or trigger a warning in the [processor test suite](../automapper/processor/src/test/kotlin/io/github/jacksever/automapper/processor/).

<details>
<summary>Find a processor test by topic</summary>

- `MappingSignatureDiagnosticTest` covers Kotlin signature collisions and JVM erasure.
- [`NestedMapperImportTest`](../automapper/processor/src/test/kotlin/io/github/jacksever/automapper/processor/NestedMapperImportTest.kt) covers cross-package imports, ambiguous registrations and competing overloads across KSP rounds.
- `RootMappingAccessTest` checks constructor and property access in both directions, including compiled dependencies and public inline mappings.
- `NestedConstructionDiagnosticTest` and `NestedConstructorVisibilityTest` cover recursion, depth limits, constructor visibility and attempts to instantiate abstract, sealed or inner classes.
- `EmptyDefaultDiagnosticTest` covers missing and blank fallback expressions.
- `ConverterCallabilityDiagnosticTest` checks whether generated code can invoke the registered method.
- `ModelPackageMappingTest` distinguishes Kotlin standard library packages from similarly named packages.
- `AnnotationIdentityTest` and `OptInUsageTest` cover annotation identity and opt-in requirements.

- `MapperDiagnosticTest`: mapper parameters, nullable roots, missing properties/leaves, unsupported conversions, and invalid fallback declarations.
- `MapperInheritanceDiagnosticTest`: inherited mappings, annotated and unannotated overrides, and empty modules.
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

</details>

These tests follow the same three phases. Declare a minimal Kotlin source and expected message in `Given`, call `processSource(...)` in `When`, then assert the processing error status and relevant diagnostic in `Then`. Each test receives its own temporary directory. `ProcessorTestSupport.kt` runs the real processor through KSP; it does not introduce another build system.
