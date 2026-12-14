---
title: List, set, and mutable collection mapping
description: Complete Kotlin list and set mapping examples with model elements, mutable copies, shared references, custom converters, and nested nullable collections.
---

# Collection mapping

AutoMapper supports property conversions between Kotlin `List`, `Set`, `MutableList`, and `MutableSet`. Element conversions use the same primitive, object-mapper, and custom-converter rules as other properties. For key/value containers, see [Map and MutableMap mapping](maps.md).

## Choose an example

Each declaration and usage pair is independent. Put its declarations in one package, build with KSP, and call the generated extensions from a function or test in that package. Import extensions when calling from another package. Generated-code tabs show essential bodies without file headers, KDoc, or generated JVM names.

| Your task                                  | Example                                                               |
|--------------------------------------------|-----------------------------------------------------------------------|
| Convert numbers and remove duplicates      | [Choose a target container](#convert-elements-and-choose-a-container) |
| Map a list of domain models to DTOs        | [Model elements](#map-model-elements-with-generated-extensions)       |
| Request an independent mutable container   | [Mutable copying](#copy-a-read-only-property-to-a-mutable-target)     |
| Understand when changes are shared         | [Compatible assignment](#observe-compatible-reference-sharing)        |
| Apply a representation rule per element    | [Custom element converters](#custom-element-converters)               |
| Preserve null at several collection levels | [Nested nullable containers](#nested-and-nullable-elements)           |

## Convert elements and choose a container

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Batch(val ids: List<Int>)
    data class BatchDto(val ids: MutableSet<Long>)

    @AutoMapperModule
    internal interface BatchMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: Batch): BatchDto
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun Batch.asBatchDto(): BatchDto = BatchDto(
        ids = ids.mapTo(mutableSetOf()) { value -> value.toLong() },
    )
    ```

=== "Usage"

    ```kotlin
    val source = Batch(ids = listOf(1, 1, 2))
    val target = source.asBatchDto()

    check(value = target.ids == mutableSetOf(1L, 2L))
    target.ids.add(element = 3L)
    check(value = target.ids == mutableSetOf(1L, 2L, 3L))
    check(value = source.ids == listOf(1, 1, 2))
    ```

Mapping to a set removes duplicates according to equality **after conversion**. Do not expect a list-to-set-to-list round trip to restore duplicate elements. A mutable target can be changed through its declared API; this does not imply deep copying of its elements.

### Map model elements with generated extensions

Declare the element mapping as well as the containing model mapping. The collection conversion calls the generated extension for each element:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Catalog(val products: List<Product>)
    data class CatalogDto(val products: List<ProductDto>)

    data class Product(val id: Int, val name: String)
    data class ProductDto(val id: Long, val name: String)

    @AutoMapperModule
    internal interface CatalogMapperModule {

        @AutoMapper
        fun catalogMapper(source: Catalog): CatalogDto

        @AutoMapper
        fun productMapper(source: Product): ProductDto
    }
    ```

=== "Generated extensions"

    ```kotlin
    internal fun Catalog.asCatalogDto(): CatalogDto = CatalogDto(
        products = products.map { value -> value.asProductDto() },
    )

    internal fun CatalogDto.asCatalog(): Catalog = Catalog(
        products = products.map { value -> value.asProduct() },
    )
    ```

=== "Usage"

    ```kotlin
    val source = Catalog(
        products = listOf(
            Product(id = 7, name = "Notebook"),
            Product(id = 8, name = "Pencil"),
        ),
    )

    val target = source.asCatalogDto()
    val restored = target.asCatalog()
    val emptyTarget = Catalog(products = emptyList()).asCatalogDto()

    check(value = target.products == listOf(
        ProductDto(id = 7L, name = "Notebook"),
        ProductDto(id = 8L, name = "Pencil"),
    ))
    check(value = restored == source)
    check(value = emptyTarget.products.isEmpty())
    ```

The element extensions must be accessible from the generated collection mapper. Declaring both mappings in the same package is the simplest arrangement. Otherwise, use a registered converter that can call the desired extension. AutoMapper does not invent an undeclared mapper for each pair of model elements.

Both directions preserve list order. This particular round trip is lossless for the values shown; narrowing numeric conversions can lose information for other values. Compatible properties inside newly constructed DTO elements may still share references.

## Allocation and shared references

| Situation                                                        | Current behavior                                            |
|------------------------------------------------------------------|-------------------------------------------------------------|
| Compatible property assignment with no needed element conversion | May reuse the original container reference                  |
| Read-only source to a requested mutable target                   | Creates a mutable copy                                      |
| Element conversion to a mutable target                           | Uses `mapTo(mutableListOf())` or `mapTo(mutableSetOf())`    |
| Element conversion to a read-only list target                    | Uses `map`                                                  |
| Conversion to a read-only set requiring transformation           | Uses `map` followed by `toSet`                              |
| Registered converter for the whole property                      | Uses that converter; its implementation controls allocation |

The mutable `mapTo` path fills the destination directly without first constructing an intermediate mapped list. Read-only set transformations currently can use an intermediate list. These details help you inspect generated code; they do not provide a zero-allocation guarantee.

### Copy a read-only property to a mutable target

The declared source type is `List<Tag>`. Requesting `MutableList<Tag>` creates a new container even when the source's runtime instance is mutable. Its compatible element objects can still be shared:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Tag(val label: String)
    data class Shelf(val tags: List<Tag>)
    data class ShelfDto(val tags: MutableList<Tag>)

    @AutoMapperModule
    internal interface ShelfMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: Shelf): ShelfDto
    }
    ```

=== "Generated extension"

    ```kotlin
    internal fun Shelf.asShelfDto(): ShelfDto = ShelfDto(
        tags = tags.toMutableList(),
    )
    ```

=== "Usage"

    ```kotlin
    val shared = Tag(label = "featured")
    val backing = mutableListOf(shared)
    val source = Shelf(tags = backing)

    val target = source.asShelfDto()
    target.tags.add(element = Tag(label = "target-only"))
    backing.add(element = Tag(label = "source-only"))

    check(value = target.tags !== source.tags)
    check(value = target.tags.first() === shared)
    check(value = source.tags == listOf(shared, Tag(label = "source-only")))
    check(value = target.tags == listOf(shared, Tag(label = "target-only")))
    ```

The same principle applies to `Set<T> -> MutableSet<T>`. Copying the container does not clone each `Tag`. Register an element converter when element copying is part of the contract.

### Observe compatible reference sharing

Kotlin read-only collections do not imply immutable instances. A compatible mutable source can be exposed through a read-only target reference:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Queue(val labels: MutableList<String>)
    data class QueueDto(val labels: List<String>)

    @AutoMapperModule
    internal interface QueueMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: Queue): QueueDto
    }
    ```

=== "Usage"

    ```kotlin
    val source = Queue(labels = mutableListOf("first"))
    val target = source.asQueueDto()

    source.labels.add(element = "second")

    check(value = target.labels === source.labels)
    check(value = target.labels == listOf("first", "second"))
    ```

No element or container conversion is required in this example. Use a whole-property converter that copies the collection when a defensive snapshot is required. See [object identity and copying](data-classes.md#object-identity-and-copying) for the corresponding object-property behavior.

## Custom element converters

Register an ordinary converter for the element type pair. It will be considered for each element inside supported collections:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoConverter
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class IdentifierBatch(val ids: List<Int>)
    data class IdentifierBatchDto(val ids: List<String>)

    object IdentifierConverter {

        @AutoConverter
        fun encode(value: Int): String = "id:$value"
    }

    @AutoMapperModule(converters = [IdentifierConverter::class])
    internal interface IdentifierMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: IdentifierBatch): IdentifierBatchDto
    }
    ```

=== "Usage"

    ```kotlin
    val source = IdentifierBatch(ids = listOf(7, 7, 8))
    val target = source.asIdentifierBatchDto()

    check(value = target.ids == listOf("id:7", "id:7", "id:8"))
    ```

The custom representation takes precedence over built-in `Int -> String` conversion, and the list keeps duplicates. Converters can also transform elements whose source and target types are equal, for example to normalize strings.

A matching whole-property converter is selected before built-in collection mapping. Use one for batch logic such as filtering, sorting, or validation. See [elements versus whole-collection converters](../advanced/custom-type-conversion.md#collection-elements-and-whole-collections) for a complete example that registers both kinds.

## Nested and nullable elements

Supported collection conversions resolve recursively, including substituted [generic arguments](../advanced/generic-mapping.md#collection-element-types). Each container and each element keeps its own nullability contract. In this example, the outer list, inner lists, and individual numbers may all be null:

=== "Declaration"

    ```kotlin
    import io.github.jacksever.automapper.annotation.AutoMapper
    import io.github.jacksever.automapper.annotation.AutoMapperModule

    data class Matrix(val rows: List<List<Int?>?>?)
    data class MatrixDto(val rows: MutableList<MutableList<Long?>?>?)

    @AutoMapperModule
    internal interface MatrixMapperModule {

        @AutoMapper(reversible = false)
        fun map(source: Matrix): MatrixDto
    }
    ```

=== "Usage"

    ```kotlin
    val source = Matrix(rows = listOf(listOf(1, null), null, emptyList()))
    val absent = Matrix(rows = null)
    val empty = Matrix(rows = emptyList())

    val target = source.asMatrixDto()
    val absentTarget = absent.asMatrixDto()
    val emptyTarget = empty.asMatrixDto()

    val targetRows = checkNotNull(value = target.rows)

    check(value = targetRows == listOf(listOf(1L, null), null, emptyList()))
    check(value = absentTarget.rows == null)
    check(value = emptyTarget.rows?.isEmpty() == true)

    targetRows.get(index = 0)?.add(element = 2L)

    check(value = targetRows.get(index = 0) == listOf(1L, null, 2L))
    check(value = source.rows?.get(index = 0) == listOf(1, null))
    ```

Present containers are constructed as mutable lists at both levels, and present numbers become `Long`. A null inner list remains null, a null number remains null, and an empty list remains empty. Mutating the converted inner list does not change the original.

A required target element can still introduce a non-null assertion. A default for the outer property is not forwarded as a fallback for an inner list or an individual element. Use a nullable-input element converter or a whole-property converter for replacements or filtering. See [null containers and null elements](nullability.md#containers-and-elements-have-separate-nullability) for explicit fallback and failure examples.

## Other collection types

Map key/value transformations are covered separately in [map mapping](maps.md). Do not assume automatic element mapping for `Sequence`, `Array`, primitive arrays, arbitrary collection implementations, or every subtype of `Collection`. Compatible values may be assigned directly; unsupported transformations require a custom converter.

These are model-property mappings. For a standalone collection transformation, use ordinary Kotlin collection operations or a hand-written helper; `@AutoMapper` root strategies use data-class, enum, or sealed pairs. For large collections, inspect generated code and measure with your workload.
