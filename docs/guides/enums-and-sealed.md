---
title: Enum and sealed hierarchy mapping
description: Complete Kotlin enum and sealed mapping examples, including renamed variants and leaf properties, generated when branches, reverse mappings, and missing-variant rules.
---

# Enums and sealed hierarchies

AutoMapper generates `when` expressions for enum-to-enum and sealed-to-sealed root mappings. Matching uses **simple member names**, with optional `PropertyMapping` rules to rename members.

## Choose an example

Each declaration and usage pair is independent. Put its declarations in one package, build with KSP, and call the generated extensions from a function or test in that package. Import extensions when calling from another package. Generated-code tabs show essential bodies without file headers, KDoc, or generated JVM names.

| Your task                                                 | Example                                                   |
|-----------------------------------------------------------|-----------------------------------------------------------|
| Map matching enum entries                                 | [Enum entries](#enum-entries)                             |
| Map object and data-class leaves                          | [Sealed variants](#sealed-variants)                       |
| Rename variants and their constructor properties together | [Combined renaming](#rename-a-variant-or-a-leaf-property) |

## Enum entries

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    enum class State { ACTIVE, ARCHIVED }
    enum class StateDto { ACTIVE, ARCHIVED }

    @AutoMapperModule
    internal interface StateMapperModule {

        @AutoMapper
        fun map(source: State): StateDto
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun State.asStateDto(): StateDto = when (this) {
        State.ACTIVE -> StateDto.ACTIVE
        State.ARCHIVED -> StateDto.ARCHIVED
    }
    ```

=== "Usage"

    ```kotlin
    val active = State.ACTIVE
    val archived = State.ARCHIVED

    val activeDto = active.asStateDto()
    val archivedDto = archived.asStateDto()
    val restored = activeDto.asState()

    check(value = activeDto == StateDto.ACTIVE)
    check(value = archivedDto == StateDto.ARCHIVED)
    check(value = restored == active)
    ```

Use `PropertyMapping(from = "ACTIVE", to = "Enabled")` when entry names differ. Rules are flipped for the generated reverse extension. See [enum entry renaming](../advanced/property-mapping.md#rename-enum-entries) for declarations with different names.

!!! warning "Missing enum entries fail when used"

    If a source entry has no target counterpart, KSP emits a **warning** and generates a branch throwing `IllegalArgumentException`. The build can succeed; mapping that entry fails at runtime. Check both directions when the sets of entries differ.

    For business-specific fallback behavior, use a hand-written enum mapping function or an `@AutoConverter` when the enum is a property. A `DefaultValue` property rule does not define a fallback branch for a root enum mapping.

## Sealed variants

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    sealed interface Outcome {
        data class Success(val value: String) : Outcome
        data object Pending : Outcome
    }

    sealed interface OutcomeDto {
        data class Success(val value: String) : OutcomeDto
        data object Pending : OutcomeDto
    }

    @AutoMapperModule
    internal interface OutcomeMapperModule {

        @AutoMapper
        fun map(source: Outcome): OutcomeDto
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun Outcome.asOutcomeDto(): OutcomeDto = when (this) {
        is Outcome.Success -> OutcomeDto.Success(value = value)
        Outcome.Pending -> OutcomeDto.Pending
    }
    ```

=== "Usage"

    ```kotlin
    val success: Outcome = Outcome.Success(value = "saved")
    val pending: Outcome = Outcome.Pending

    val successDto = success.asOutcomeDto()
    val pendingDto = pending.asOutcomeDto()
    val restored = successDto.asOutcome()

    check(value = successDto == OutcomeDto.Success(value = "saved"))
    check(value = pendingDto == OutcomeDto.Pending)
    check(value = restored == success)
    check(value = pendingDto.asOutcome() == pending)
    ```

Object leaves map directly to other objects. Class leaves map to classes through their constructors. The processor traverses nested sealed subclasses to their leaves. Leaf constructor arguments use data-property mapping rules, including supported conversions and inline defaults.

### Rename a variant or a leaf property

Put variant and property rules in the same array. Here `Loaded` becomes `Ready`, `Loading` becomes `Pending`, and the loaded leaf's `sourceLabel` becomes `label`. Its `itemId` also converts from `Int` to `Long`:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule
    import io.github.jacksever.automapper.annotation.PropertyMapping

    sealed interface LoadState {
        data class Loaded(val itemId: Int, val sourceLabel: String) : LoadState
        data object Loading : LoadState
    }

    sealed interface UiState {
        data class Ready(val itemId: Long, val label: String) : UiState
        data object Pending : UiState
    }

    @AutoMapperModule
    internal interface LoadStateMapperModule {

        @AutoMapper(
            propertyMappings = [
                PropertyMapping(from = "Loaded", to = "Ready"),
                PropertyMapping(from = "Loading", to = "Pending"),
                PropertyMapping(from = "sourceLabel", to = "label"),
            ],
        )
        fun map(source: LoadState): UiState
    }
    ```

=== "Generated extensions"

    ```kotlin
    internal fun LoadState.asUiState(): UiState = when (this) {
        is LoadState.Loaded -> UiState.Ready(
            itemId = itemId.toLong(),
            label = sourceLabel,
        )
        LoadState.Loading -> UiState.Pending
    }

    internal fun UiState.asLoadState(): LoadState = when (this) {
        is UiState.Ready -> LoadState.Loaded(
            itemId = itemId.toInt(),
            sourceLabel = label,
        )
        UiState.Pending -> LoadState.Loading
    }
    ```

=== "Usage"

    ```kotlin
    val loaded: LoadState = LoadState.Loaded(itemId = 7, sourceLabel = "Notebook")
    val loading: LoadState = LoadState.Loading

    val ready = loaded.asUiState()
    val pending = loading.asUiState()
    val restored = ready.asLoadState()

    check(value = ready == UiState.Ready(itemId = 7L, label = "Notebook"))
    check(value = pending == UiState.Pending)
    check(value = restored == loaded)
    check(value = pending.asLoadState() == loading)
    ```

The reverse extension flips both kinds of name rules and selects conversions for the reversed property types. That does not make every round trip lossless: the reverse `Long -> Int` conversion can narrow values outside the `Int` range.

!!! note "Variant rules and property rules share one namespace"

    A rule whose `from` is a source leaf's simple name is treated as a variant rule. Other rules apply to constructor properties across class leaves; they are not scoped to one named variant. Avoid collisions between leaf names and property names. Qualified paths such as `Loaded.sourceLabel` are not per-variant property selectors.

Explicit variant and property rules are [validated before generation](../advanced/property-mapping.md#validation-of-explicit-rules). A shared property rule must match at least one mapped leaf pair, but does not need to apply to every leaf. Each source variant may have one rename; each target constructor property may have one explicit source assignment.

### Shared property renames

Suppose you declare `PropertyMapping(from = "old", to = "name")` for a sealed hierarchy. The processor checks how the rule affects each matched pair in each generated direction.

| Source leaf             | Target constructor                       | Result                                                   |
|-------------------------|------------------------------------------|----------------------------------------------------------|
| `Legacy(old = "Ada")`   | `Legacy(name: String)`                   | Copies `"Ada"` from `old`.                               |
| `Current(name = "Bob")` | `Current(name: String? = null)`          | Processing fails because the rule would discard `"Bob"`. |
| `Pending(id = 7)`       | `Pending(id: Int, name: String? = null)` | Copies `id` and uses the constructor default for `name`. |

If you control the models, expose a consistent property name on both source variants and remove the shared rename. Otherwise, declare separate leaf mappers and dispatch with a Kotlin `when` expression. If the conflict occurs only in the reverse direction, use `reversible = false` when you only need the forward mapping.

### Incompatible leaf kinds

The processor checks the selected pair after applying variant renames. Both `object` and `data object` represent singletons, so they can map to each other.

| Source                             | Target                                 | Result                                                         |
|------------------------------------|----------------------------------------|----------------------------------------------------------------|
| `object Loading`                   | `data object Pending`                  | Rename `Loading` to `Pending` to return the target singleton.  |
| `data object Empty`                | `data class Empty(val count: Int = 0)` | KSP rejects the pair even though every argument has a default. |
| `data class Empty(val count: Int)` | `data object Empty`                    | KSP rejects the pair to avoid silently discarding `count`.     |

If the variants represent different states, use `PropertyMapping` to select a compatible target. If the conversion intentionally creates or drops data, write the corresponding branches in a Kotlin `when` expression.

### Target constructors

AutoMapper reads the source leaf and constructs the target leaf. A class can be valid in one direction and invalid in the other. The processor checks the actual pair after applying variant renames, including each automatically generated reverse mapping.

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    sealed interface Source {
        abstract class Status(val id: Int) : Source
    }

    class Active(id: Int) : Source.Status(id = id)

    sealed interface Target {
        data class Status(val id: Int) : Target
    }

    @AutoMapperModule
    internal interface StatusMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: Source): Target
    }
    ```

=== "Usage"

    ```kotlin
    val source: Source = Active(id = 7)
    val target = source.asTarget()

    check(value = target == Target.Status(id = 7))
    ```

=== "If reverse generation is enabled"

    With both roots in package `example`, changing the annotation to `@AutoMapper` requests a reverse function that would have to instantiate `Source.Status`.

    ```text
    Cannot map sealed leaf to 'example.Source.Status': an abstract class cannot be instantiated.
    Mapper: StatusMapperModule.map
    Mapping: Target -> Source
    Sealed leaf: example.Target.Status -> example.Source.Status
    Hint: Select a concrete target class or write an explicit mapping function.
    ```

The forward mapping reads `id` through the abstract type. To map back, select a concrete implementation such as `Active` in your own function. Keep `reversible = false` on the generated mapping in that case.

For a constructor call, the target must be a concrete class with an accessible primary constructor. An interface, an abstract class, an `inner` class requiring an outer instance, or a class with only secondary constructors cannot be used this way. An object uses its singleton reference instead.

- The generated file must be able to access the target, its enclosing types and its constructor. Kotlin `private` and `protected` constructors are inaccessible. An `internal` constructor works in the same module.
- A public inline extension also requires public API access. Use `@PublishedApi` on internal declarations only when you intend to expose them as binary API, or use an internal mapper module.

!!! note "Enum entries inside a sealed hierarchy"
    A target enum leaf requires a specific entry. AutoMapper reports a processing error even when both leaves are enums with identical entries. Use a handwritten `when` for the hierarchy and call a separate enum mapper in that branch. Standalone enum mappings are unaffected.

### Missing variants

A source leaf without a matching target leaf causes a **processing error**, unlike a missing enum entry. Extra target leaves are only a problem for a direction that needs to map them. Disable reverse generation if only the forward subset mapping is meaningful.

If a variant rename and an implicit name match merge two source leaves into one target leaf, automatic reverse generation reports an [ambiguous reverse mapping](../advanced/unidirectional-mapping.md#ambiguous-automatic-reverse-mappings). This differs from several target leaves sharing the same simple name: it concerns the inverse of an otherwise valid forward merge. Declare separate one-way directions when a canonical reverse is intentional.

### Ambiguous leaf names

Leaf matching uses simple class names, not the path through the hierarchy. For each source leaf, exactly one compatible target leaf must match its name or its `PropertyMapping` rename. Two different target leaves named `Item` are ambiguous even when their parent branches have matching names:

```kotlin
sealed interface Source {
    data class Item(val value: Int) : Source
}

sealed interface Target {
    sealed interface Left : Target {
        data class Item(val value: Int) : Left
    }

    sealed interface Right : Target {
        data class Item(val value: Int) : Right
    }
}
```

A mapper from `Source` to `Target` now reports `Ambiguous sealed leaf mapping`, identifies `Source.Item`, and lists both target candidates by their fully qualified names. No mapper file is written for that mapping group. The processor does not choose the first declaration, compare parent paths, or try constructors to guess the intended variant. A rename to `Item` does not disambiguate these targets, and qualified variant paths such as `Left.Item` are not supported.

Use distinct target leaf names and rename rules, or write an explicit mapping function when branch selection requires application logic.

!!! info "Uniqueness is checked for the requested direction and types"

    Incompatible generic leaves are excluded before checking names. The same declaration reached through several inheritance paths counts once. Duplicate names among unused target leaves do not invalidate a one-way mapping.

    Multiple source leaves may map to one uniquely named target with `reversible = false`. This loses source-variant identity: generating the reverse direction would have several target candidates and is rejected. Disable reverse generation only when that one-way behavior is intended.

### Generic sealed models

Generic root arguments are propagated to compatible leaves. Leaf parameters must be inferable from their relationship to the root. Fixed incompatible leaves can be excluded for a concrete root, with a defensive fallback branch where Kotlin requires exhaustiveness.

See [generic sealed hierarchies](../advanced/generic-mapping.md#generic-sealed-hierarchies) for full examples and diagnostics.

## Choose the right level of customization

Variant renaming handles structural differences. Validation, merging multiple variants, context-dependent fallbacks, and arbitrary leaf transformations are better expressed in explicit conversion functions. Runtime default parameters are currently supported for **data-class roots**, not sealed roots. Declared context parameters are retained on sealed mapping extensions too; see [context parameters](../advanced/context-parameters.md).
