---
title: Quick start with a Kotlin DTO mapper
description: Create your first Kotlin DTO mapper with a complete module, generated extension functions, imports, and a round-trip test. No mapper implementation is required.
---

# Your first Kotlin DTO mapper

This tutorial maps a domain `User` to a transport `UserDto` and back. Complete [installation](setup.md) first. For a JVM module, place the files below in `src/main/kotlin`.

## 1. Define the models

```kotlin title="example/model/User.kt"
package example.model

data class User(val id: Int, val name: String)
data class UserDto(val id: Long, val name: String)
```

Your models do not need mapping annotations or a shared superclass.

## 2. Declare a mapper module

```kotlin title="example/mapper/UserMapperModule.kt"
package example.mapper

import example.model.User
import example.model.UserDto
import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule

@AutoMapperModule
internal interface UserMapperModule {

    @AutoMapper
    fun userMapper(user: User): UserDto
}
```

The method describes the source and target types. **Do not implement or instantiate the interface.** KSP uses it to generate standalone extensions. `internal` on the module makes those extensions internal too.

## 3. Build the project

```shell
./gradlew build
```

Open the generated `example/mapper/UserMapper.kt` under `build/generated/ksp/`. Its functions include:

```kotlin title="Generated extensions (body excerpt)"
internal fun User.asUserDto(): UserDto = UserDto(
    id = id.toLong(),
    name = name,
)

internal fun UserDto.asUser(): User = User(
    id = id.toInt(),
    name = name,
)
```

The reverse extension is generated because `reversible` defaults to `true`. Conversion names come from the target model names, not from `userMapper`.

## 4. Call the extensions

```kotlin title="example/Main.kt"
package example

import example.mapper.asUser
import example.mapper.asUserDto
import example.model.User

fun main() {
    val original = User(id = 7, name = "Ada")
    val dto = original.asUserDto()

    check(dto.id == 7L)
    check(dto.asUser() == original)
}
```

This round trip is valid for the example value. It does not mean every mapping is lossless: a `Long` outside the `Int` range would lose information in the reverse conversion.

## 5. Test the behavior you depend on

Once your test source set has Kotlin test configured, test generated extensions as ordinary functions:

```kotlin title="src/test/kotlin/example/UserMappingTest.kt"
package example

import example.mapper.asUserDto
import example.model.User
import kotlin.test.Test
import kotlin.test.assertEquals

/** Verifies the generated User-to-DTO mapping */
class UserMappingTest {

    @Test
    fun `test user maps to dto`() {
        // Given
        val source = User(id = 7, name = "Ada")

        // When
        val result = source.asUserDto()

        // Then
        assertEquals(expected = 7L, actual = result.id)
        assertEquals(expected = "Ada", actual = result.name)
    }
}
```

Main-source mapper declarations do not need to be repeated in tests. If you declare a separate module inside a test source set, enable its [test KSP configuration](setup.md#generate-mappers-declared-in-tests).

## Adapt the example to your models

- Names differ: add [property mappings](advanced/property-mapping.md).
- A target field is missing or a source value can be null: choose [defaults](advanced/default-values.md).
- Values need domain logic: register a [custom converter](advanced/custom-type-conversion.md).
- A converter needs caller-owned services or settings: declare [context parameters](advanced/context-parameters.md).
- Only one direction makes sense: set [reversible = false](advanced/unidirectional-mapping.md).
- You are sharing declarations across platforms: read the [KMP guide](platforms/kotlin-multiplatform.md) before calling generated functions from shared code.
