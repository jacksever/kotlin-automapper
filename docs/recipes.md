---
title: DTO and domain mapping recipes
description: Build a Kotlin API-to-domain mapper using property renames, a custom value converter, a null fallback, runtime values, and focused tests for real data boundaries.
---

# DTO and domain mapping recipes

An API returns `UserResponse(userId = 7L, displayName = null)`. Your application needs a validated `UserId`, a name to show, and the tenant that made the request. Here is what the mapper should produce.

```kotlin title="Expected result"
DomainUser(id = UserId(raw = 7L), name = "Anonymous", tenantId = "tenant-7")
```

## Map an API response into a domain model

| Target field   | Where the value comes from                                                                         |
|----------------|----------------------------------------------------------------------------------------------------|
| `id`           | Rename `userId` and validate it in a [converter](advanced/custom-type-conversion.md).              |
| `name`         | Read `displayName` and [replace null](guides/nullability.md#supply-a-fallback) with `"Anonymous"`. |
| `tenantId`     | Require a [runtime argument](advanced/default-values.md#required-runtime-values) on every call.    |

```kotlin title="Models.kt"
data class UserId(val raw: Long)
data class UserResponse(val userId: Long, val displayName: String?)
data class DomainUser(val id: UserId, val name: String, val tenantId: String)
```

Validate the identifier in an ordinary converter:

```kotlin title="UserIdConverter.kt"
import io.github.jacksever.automapper.annotation.AutoConverter

object UserIdConverter {

    @AutoConverter
    fun decode(value: Long): UserId {
        require(value = value > 0) { "User identifier must be positive" }

        return UserId(raw = value)
    }
}
```

Configure the structural rules in one place:

```kotlin title="ApiMapperModule.kt"
import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.DefaultValueSource
import io.github.jacksever.automapper.annotation.PropertyMapping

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

Keep these three files in the same package, or add the appropriate model and converter imports when separating packages. Import generated extensions from the mapper module's package at other call sites. See the [API reference](reference/annotations.md) for annotation arguments.

At the boundary, supply the target's tenant ID explicitly:

```kotlin title="Usage"
val response = UserResponse(userId = 7L, displayName = null)
val user = response.asDomainUser(tenantId = "tenant-7")

check(value = user.id == UserId(raw = 7L))
check(value = user.name == "Anonymous")
check(value = user.tenantId == "tenant-7")
```

The fallback handles a null display name. An invalid identifier still throws from the converter; defaults do not suppress validation failures. Reverse generation is disabled because the API-to-domain policy is intentionally one-way.

<span id="map-a-batch-with-caller-provided-context"></span>

## Map a batch with a caller-provided value

Here, `tenantId` is a target property value supplied through a runtime default parameter. When each result needs the same value, call the generated function explicitly:

```kotlin title="Batch usage"
val tenantId = "tenant-7"
val responses = listOf(
    UserResponse(userId = 7L, displayName = null),
    UserResponse(userId = 8L, displayName = "Ada"),
)
val users = responses.map { response ->
    response.asDomainUser(tenantId = tenantId)
}

check(value = users == listOf(
    DomainUser(id = UserId(raw = 7L), name = "Anonymous", tenantId = "tenant-7"),
    DomainUser(id = UserId(raw = 8L), name = "Ada", tenantId = "tenant-7"),
))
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

Keep this test in the same package as the recipe's declarations and generated extensions. The declaration files above are shared by all three tests:

```kotlin title="UserMappingTest.kt"
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Verifies API-to-domain mapping, null fallbacks, and identifier validation */
class UserMappingTest {

    @Test
    fun `test user response maps to domain user`() {
        // Given
        val source = UserResponse(userId = 7L, displayName = "Ada")
        val tenantId = "tenant-7"

        // When
        val target = source.asDomainUser(tenantId = tenantId)

        // Then
        assertEquals(
            expected = DomainUser(id = UserId(raw = 7L), name = "Ada", tenantId = tenantId),
            actual = target,
        )
    }

    @Test
    fun `test null display name uses fallback`() {
        // Given
        val source = UserResponse(userId = 8L, displayName = null)
        val tenantId = "tenant-8"

        // When
        val target = source.asDomainUser(tenantId = tenantId)

        // Then
        assertEquals(
            expected = DomainUser(id = UserId(raw = 8L), name = "Anonymous", tenantId = tenantId),
            actual = target,
        )
    }

    @Test
    fun `test non-positive user identifier is rejected`() {
        // Given
        val zero = UserResponse(userId = 0L, displayName = null)
        val negative = UserResponse(userId = -1L, displayName = "Ada")

        // When
        val zeroFailure = runCatching { zero.asDomainUser(tenantId = "tenant-7") }.exceptionOrNull()
        val negativeFailure = runCatching { negative.asDomainUser(tenantId = "tenant-7") }.exceptionOrNull()

        // Then
        assertIs<IllegalArgumentException>(value = zeroFailure)
        assertIs<IllegalArgumentException>(value = negativeFailure)
    }
}
```

Use ordinary behavior tests in your application's test source set. See [contributing](contributing.md#testing-strategy) for how the library separates behavior tests from processor diagnostic tests.
