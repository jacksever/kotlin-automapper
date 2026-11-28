---
title: Enum and sealed hierarchy mapping
description: Map Kotlin enum entries and sealed class variants by name. Rename members, understand missing-variant diagnostics, and handle generic sealed hierarchies.
---

# Enums and sealed hierarchies

AutoMapper generates `when` expressions for enum-to-enum and sealed-to-sealed root mappings. Matching is based on **simple member names**, with optional `PropertyMapping` rules to rename members.

## Enum entries

```kotlin
enum class State { ACTIVE, ARCHIVED }
enum class StateDto { ACTIVE, ARCHIVED }

@AutoMapperModule
internal interface StateMapperModule {

    @AutoMapper
    fun stateMapper(source: State): StateDto
}
```

The forward extension is equivalent to:

```kotlin
internal fun State.asStateDto(): StateDto = when (this) {
    State.ACTIVE -> StateDto.ACTIVE
    State.ARCHIVED -> StateDto.ARCHIVED
}
```

Use `PropertyMapping(from = "ACTIVE", to = "Enabled")` when names differ. Rules are reversed when the reverse extension is generated.

!!! warning "Missing enum entries fail when used"

    If a source entry has no target counterpart, KSP emits a **warning** and generates a branch throwing `IllegalArgumentException`. The build can succeed; mapping that entry fails at runtime. Check both directions when the sets of entries differ.

    To supply business-specific fallback behavior, use a hand-written enum mapping function or an `@AutoConverter` when the enum is a property. A `DefaultValue` property rule does not define a fallback branch for a root enum mapping.

## Sealed variants

```kotlin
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
    fun outcomeMapper(source: Outcome): OutcomeDto
}
```

The generated function maps object leaves directly and constructs class leaves:

```kotlin
internal fun Outcome.asOutcomeDto(): OutcomeDto = when (this) {
    is Outcome.Success -> OutcomeDto.Success(value = value)
    Outcome.Pending -> OutcomeDto.Pending
}
```

The processor traverses sealed subclasses to their leaves. Constructor arguments on class leaves use the data-property mapping rules, including supported conversions and inline defaults.

### Rename a variant or a leaf property

`PropertyMapping(from = "Success", to = "Ready")` renames a leaf. A rule whose `from` is a source leaf name is treated as a variant rule; other rules are used for leaf constructor properties. Avoid ambiguous naming between leaf names and property names, and use distinct leaf simple names within each hierarchy.

### Missing variants

A source leaf without a matching target leaf causes a **processing error**, unlike a missing enum entry. Extra target leaves are only a problem for a direction that needs to map them. Disable reverse generation if only the forward subset mapping is meaningful.

### Generic sealed models

Generic root arguments are propagated to compatible leaves. Leaf parameters must be inferable from their relationship to the root. Fixed incompatible leaves can be excluded for a concrete root, with a defensive fallback branch where Kotlin requires exhaustiveness.

See [generic sealed hierarchies](../advanced/generic-mapping.md#generic-sealed-hierarchies) for full examples and diagnostics.

## Choose the right level of customization

Variant renaming handles structural differences. Validation, merging multiple variants, context-dependent fallbacks, and arbitrary leaf transformations are better expressed in explicit conversion functions. Runtime default parameters are currently supported for **data-class roots**, not sealed roots.
