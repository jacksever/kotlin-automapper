---
title: Object mapping capabilities
description: Choose the right Kotlin AutoMapper feature for DTO mapping, property names, nullability, collections, custom converters, generic models, and sealed hierarchies.
---

# Object mapping capabilities

Start with name-based constructor mapping, then add rules only where your models differ. This page links each capability to a working example and its important constraints.

## Choose a mapping feature

| Your models need…                       | Use                                                                             | What to expect                                                                      |
|-----------------------------------------|---------------------------------------------------------------------------------|-------------------------------------------------------------------------------------|
| Matching properties on two data classes | [Data class mapping](guides/data-classes.md)                                    | A target primary-constructor call, with matching source properties as arguments     |
| Different property names                | [Property mappings](advanced/property-mapping.md)                               | Explicit `from` → `to` rules, reversed for the reverse direction                    |
| Only one conversion direction           | [Mapping directions](advanced/unidirectional-mapping.md)                        | `reversible = false` generates only the declared direction                          |
| Missing fields or nullable inputs       | [Defaults](advanced/default-values.md) and [nullability](guides/nullability.md) | Constructor defaults, nullable values, inline fallbacks, or runtime parameters      |
| A domain-specific representation        | [Custom converters](advanced/custom-type-conversion.md)                         | Registered `@AutoConverter` functions used for properties or collection elements    |
| Caller-supplied conversion dependencies | [Context parameters](advanced/context-parameters.md)                            | Explicit contexts retained on extensions and available to registered converters     |
| Lists, sets, or mutable containers      | [Collections](guides/collections.md)                                            | Element conversion and supported container transformations                          |
| Dictionary keys and values              | [Map mapping](guides/maps.md)                                                   | Independent entry conversion, mutable copies, and explicit collision behavior       |
| Generic models and converters           | [Generic mapping](advanced/generic-mapping.md)                                  | Resolved arguments, preserved type parameters, bounds, and supported projections    |
| Enum or sealed variants                 | [Enums and sealed hierarchies](guides/enums-and-sealed.md)                      | Generated `when` branches matched by member names or explicit rules                 |
| A flat source and a nested target       | [Nested object mapping](advanced/nested-object-mapping.md)                      | Construction of a missing required nested object from flat source properties        |
| Traceable generated code                | [Generated code reference](reference/generated-code.md)                         | Source file headers, KDoc links, module visibility, and predictable extension names |

## What happens at build time

KSP reads annotated module interfaces and produces Kotlin source. Kotlin then compiles those extensions along with your application. You can open the generated files and test them like hand-written functions.

The generated mapping calls constructors, conversion functions, or your converters directly. There is no runtime mapper registry or reflective property lookup. Allocations and exceptions still depend on that generated code: new objects and transformed collections allocate, converters can throw, and nullable-to-required assignments can fail if no fallback is provided.

## What to check before adopting it

<div class="grid cards" markdown>

-   **Build and platform setup**

    Keep annotations and processor versions aligned. Configure KSP for the module and compilation that owns your declarations.

    [Installation](setup.md) · [Kotlin Multiplatform](platforms/kotlin-multiplatform.md)

-   **Data semantics**

    Decide whether a reverse conversion is meaningful, whether null is allowed, and whether collections can share references.

    [Mapping directions](advanced/unidirectional-mapping.md) · [Limitations](reference/limitations.md)

</div>
