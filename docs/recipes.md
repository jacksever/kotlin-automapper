---
title: DTO and domain mapping recipes
description: Build a Kotlin API-to-domain mapper using property renames, a custom value converter, a null fallback, runtime context, and focused tests for real data boundaries.
---

# DTO and domain mapping recipes

Combine small structural rules rather than putting all transformation logic into annotations. This example maps an incoming API model to a domain model while keeping validation explicit.

## Map an API response into a domain model

The API has a numeric identifier, a nullable display name, and no tenant context. The domain uses a typed identifier, a required name, and a tenant supplied by the caller.

```kotlin title="Models"
data class UserId(val raw: Long)
data class UserResponse(val userId: Long, val displayName: String?)
data class DomainUser(val id: UserId, val name: String, val tenantId: String)
```

Validate the identifier in an ordinary converter:

```kotlin title="Converter"
object UserIdConverter {

    @AutoConverter
    fun decode(value: Long): UserId {
        require(value > 0) { "User identifier must be positive" }

        return UserId(raw = value)
    }
}
```

Configure the structural rules in one place:

```kotlin title="Mapper module"
@AutoMapperModule(converters = [UserIdConverter::class])
internal interface ApiMapperModule {

    @AutoMapper(
        reversible = false,
        propertyMappings = [
            PropertyMapping(from = "userId", to = "id"),
            PropertyMapping(from = "displayName", to = "name"),
        ],
        defaultValues = [
            DefaultValue(property = "name", value = "Anonymous"),
            DefaultValue(property = "tenantId", source = DefaultValueSource.PARAMETER),
        ],
    )
    fun userMapper(source: UserResponse): DomainUser
}
```

Import the annotations and `DefaultValueSource` from `io.github.jacksever.automapper.annotation`, as in the [API reference](reference/annotations.md). Keep this example's declarations in the same package or import your models/converter into the module file.

At the boundary, supply the target's tenant ID explicitly:

```kotlin title="Usage"
val response = UserResponse(userId = 7L, displayName = null)
val user = response.asDomainUser(tenantId = "tenant-7")

check(user.id == UserId(raw = 7L))
check(user.name == "Anonymous")
check(user.tenantId == "tenant-7")
```

The fallback handles a null display name. An invalid identifier still throws from the converter; defaults do not suppress validation failures. Reverse generation is disabled because the API-to-domain policy is intentionally one-way.

## Map a batch with caller-provided context

Here, `tenantId` is a target property value supplied through a runtime default parameter. When each result needs the same value, call the generated function explicitly:

```kotlin
val tenantId = "tenant-7"
val responses = listOf(
    UserResponse(userId = 7L, displayName = null),
    UserResponse(userId = 8L, displayName = "Ada"),
)
val users = responses.map { response ->
    response.asDomainUser(tenantId = tenantId)
}
```

An automatically generated nested or element mapper call does not forward the runtime `tenantId` argument. Pass this target value explicitly as above, or supply a whole-property converter that provides it.

[Kotlin context parameters](advanced/context-parameters.md) serve a different purpose: they supply dependencies to converters and remain available to calls within the generated function. They do not automatically fill the target's `tenantId` property or supply its runtime fallback argument.

## Protect the contract with focused tests

For this mapper, verify a valid response, a non-null name, a null name, a rejected identifier, and the supplied tenant. If you later introduce mutable containers, also test whether sharing or copying is intended.

| Requirement                   | Useful assertion                                |
|-------------------------------|-------------------------------------------------|
| Rename is applied             | `displayName` becomes `name`                    |
| Fallback only applies to null | A present name is retained                      |
| Tenant value is explicit      | The supplied tenant reaches the result          |
| Validation remains visible    | A non-positive ID throws the expected exception |
| Direction is deliberate       | Only the API-to-domain extension is generated   |

Use ordinary behavior tests in your application's test source set. See [contributing](contributing.md#testing-strategy) for how the library separates behavior tests from processor diagnostic tests.
