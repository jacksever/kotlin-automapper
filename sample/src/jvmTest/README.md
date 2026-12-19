# Mapping tests

Behavior tests compile mapper declarations with KSP and call the generated extension functions on the JVM. Keep new cases in the existing `jvmTest` source set.

## Find a test case

Under `kotlin/io/github/jacksever/automapper/sample/`, each package in `cases/` owns its tests, models, mapper modules, and any converters specific to those scenarios:

| Package                   | Scenarios                                                                                                         |
|---------------------------|-------------------------------------------------------------------------------------------------------------------|
| `dataclasses`             | Constructor arguments, property renaming, extra source fields, and target body initializers                       |
| `dataclasses/defaults`    | Inline, required runtime, and optional runtime fallbacks; source value precedence                                 |
| `dataclasses/nullability` | Nullable assignment and required target values                                                                    |
| `primitives`              | Built-in type conversion and invalid numeric input                                                                |
| `primitives/nullable`     | Primitive conversion under each fallback policy                                                                   |
| `converters`              | Module and local converter selection, reverse conversion, nullable signatures, and exceptions                     |
| `collections/basic`       | List/set shapes, nested object elements, empty collections, and compatible map assignment                         |
| `collections/mutable`     | Mutable copies, element conversion, type widening, fallbacks, and instance preservation                           |
| `collections/nullable`    | Null/empty/present containers, mutable variants, nested nullability, and fallback precedence                      |
| `collections/converters`  | Element versus whole-collection conversion, converter precedence, null inputs/results, and fallbacks              |
| `maps` | Key/value conversion, mutable copies, collisions, nullable entries, fallbacks, generics, nested maps, and converters |
| `enums`                   | Matching and renamed entries, both directions, defaults, and unmatched entries                                    |
| `sealedclasses`           | Object/data-class branches, nested hierarchies, renaming, defaults, and delegation                                |
| `generics`                | Concrete/open arguments, bounds, aliases, inherited members, converters, projections, defaults, and sealed leaves |
| `objects`                 | Compatible object assignment, subtype widening, converters, and reference preservation                            |
| `identifiers`             | Keywords and names containing spaces in properties, parameters, enum entries, and defaults                        |
| `contextparameters`       | Declared contexts, reverse and nested mapping, collections, generic inference, dependency resolution, and opt-ins |
| `optin`                   | Annotation ordering, aliases, multiple markers, model members, converter functions, and converter owners          |

The generic suite is split into type, converter, default, nested, projection, and sealed tests within one package. Larger collection suites separate assignment, nested containers, defaults, and element conversion into focused test classes.

Only genuinely shared fixtures belong in `fixtures/`. Keep a model or converter used by one group alongside that group's tests. Put mappings for the same root source type in one module per package: they contribute to the same generated file.

The `maps` suite separates basic, mutable, nullable, nested, converter, and generic scenarios. Compatible assignment cases verify reference preservation, while entry conversion cases check independent key/value mapping and last-value-wins collisions. The tests above verify JVM behavior; platform/source-set integration needs a reproducer for the affected configuration.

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

## Test invalid declarations

Sources that must fail processing belong in [`automapper/processor/src/test`](../../../automapper/processor/src/test/kotlin/io/github/jacksever/automapper/processor/):

- `MapperDiagnosticTest`: mapper parameters, nullable roots, missing properties/leaves, unsupported conversions, and invalid fallback declarations.
- `ConverterDiagnosticTest`: invalid or unresolved converter signatures.
- `GenericDiagnosticTest`: inference failures, conflicting signatures, projections, and reified converter restrictions.
- `ContextParameterDiagnosticTest`: missing or ambiguous dependencies, context-only generic inference, signature conflicts, and runtime parameter name collisions.
- `MapDiagnosticTest`: unsupported key/value or container conversions and unavailable contextual entry converters.

These tests follow the same three phases. Declare a minimal Kotlin source and expected message in `Given`, call `processSource(...)` in `When`, then assert the processing error status and relevant diagnostic in `Then`. Each test receives its own temporary directory. `ProcessorTestSupport.kt` runs the real processor through KSP; it does not introduce another build system.

## Run checks

From the repository root:

```shell
./gradlew :sample:jvmTest :automapper:processor:test
```

For broader project checks and API compatibility:

```shell
./gradlew check checkKotlinAbi
```

Use a focused test filter during development, for example:

```shell
./gradlew :sample:jvmTest --tests '*NullableCollectionDefaultMappingTest'
./gradlew :automapper:processor:test --tests '*MapperDiagnosticTest'
```
