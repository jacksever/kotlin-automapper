/*
 * Copyright (c) 2026 Alexander Gorodnikov
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.jacksever.automapper.sample

import io.github.jacksever.automapper.sample.mapper.asCollectionInlineDefaultTarget
import io.github.jacksever.automapper.sample.mapper.asCollectionOptionalDefaultTarget
import io.github.jacksever.automapper.sample.mapper.asCollectionRuntimeDefaultTarget
import io.github.jacksever.automapper.sample.mapper.asNullableCollectionSource
import io.github.jacksever.automapper.sample.mapper.asNullableCollectionTarget
import io.github.jacksever.automapper.sample.mapper.asNullableNestedCollectionSource
import io.github.jacksever.automapper.sample.mapper.asNullableNestedCollectionTarget
import io.github.jacksever.automapper.sample.mapper.asNullableUnconvertedCollectionTarget
import io.github.jacksever.automapper.sample.mapper.asRequiredCollectionTarget
import io.github.jacksever.automapper.sample.model.CollectionInlineDefaultTarget
import io.github.jacksever.automapper.sample.model.CollectionOptionalDefaultTarget
import io.github.jacksever.automapper.sample.model.CollectionRuntimeDefaultTarget
import io.github.jacksever.automapper.sample.model.NullableCollectionSource
import io.github.jacksever.automapper.sample.model.NullableCollectionTarget
import io.github.jacksever.automapper.sample.model.NullableNestedCollectionSource
import io.github.jacksever.automapper.sample.model.NullableNestedCollectionTarget
import io.github.jacksever.automapper.sample.model.NullableUnconvertedCollectionSource
import io.github.jacksever.automapper.sample.model.NullableUnconvertedCollectionTarget
import io.github.jacksever.automapper.sample.model.RequiredCollectionTarget
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class NullableCollectionMappingTest {

    @Test
    fun `test nullable list to set preserves null`() {
        val source = NullableCollectionSource(items = null)
        val target = source.asNullableCollectionTarget()

        assertNull(actual = target.items)
    }

    @Test
    fun `test nullable list to set converts elements and removes duplicates`() {
        val source = NullableCollectionSource(items = listOf(1, 1, 2))
        val target = source.asNullableCollectionTarget()

        assertEquals(expected = NullableCollectionTarget(items = setOf(1L, 2L)), actual = target)
    }

    @Test
    fun `test nullable list to set preserves an empty collection`() {
        val source = NullableCollectionSource(items = emptyList())
        val target = source.asNullableCollectionTarget()

        assertEquals(expected = NullableCollectionTarget(items = emptySet()), actual = target)
    }

    @Test
    fun `test nullable set to list preserves null`() {
        val source = NullableCollectionTarget(items = null)
        val target = source.asNullableCollectionSource()

        assertNull(actual = target.items)
    }

    @Test
    fun `test nullable set to list converts elements in iteration order`() {
        val source = NullableCollectionTarget(items = linkedSetOf(2L, 1L))
        val target = source.asNullableCollectionSource()

        assertEquals(expected = NullableCollectionSource(items = listOf(2, 1)), actual = target)
    }

    @Test
    fun `test required set without fallback converts non-null values`() {
        val source = NullableCollectionSource(items = listOf(1, 1, 2))
        val target = source.asRequiredCollectionTarget()

        assertEquals(expected = RequiredCollectionTarget(items = setOf(1L, 2L)), actual = target)
    }

    @Test
    fun `test required set without fallback throws for null`() {
        val source = NullableCollectionSource(items = null)

        assertFailsWith<NullPointerException> {
            source.asRequiredCollectionTarget()
        }
    }

    @Test
    fun `test inline set fallback replaces null`() {
        val source = NullableCollectionSource(items = null)
        val target = source.asCollectionInlineDefaultTarget()

        assertEquals(expected = CollectionInlineDefaultTarget(items = emptySet()), actual = target)
    }

    @Test
    fun `test inline set fallback preserves non-null values`() {
        val source = NullableCollectionSource(items = listOf(1, 1, 2))
        val target = source.asCollectionInlineDefaultTarget()

        assertEquals(expected = CollectionInlineDefaultTarget(items = setOf(1L, 2L)), actual = target)
    }

    @Test
    fun `test runtime set fallback replaces null without copying`() {
        val source = NullableCollectionSource(items = null)
        val fallback = setOf(7L)
        val target = source.asCollectionRuntimeDefaultTarget(items = fallback)

        assertSame(expected = fallback, actual = target.items)
    }

    @Test
    fun `test runtime set fallback preserves non-null values`() {
        val source = NullableCollectionSource(items = listOf(1, 1, 2))
        val target = source.asCollectionRuntimeDefaultTarget(items = setOf(7L))

        assertEquals(expected = CollectionRuntimeDefaultTarget(items = setOf(1L, 2L)), actual = target)
    }

    @Test
    fun `test optional set fallback replaces null with its default`() {
        val source = NullableCollectionSource(items = null)
        val target = source.asCollectionOptionalDefaultTarget()

        assertEquals(expected = CollectionOptionalDefaultTarget(items = emptySet()), actual = target)
    }

    @Test
    fun `test explicit optional set fallback replaces null`() {
        val source = NullableCollectionSource(items = null)
        val target = source.asCollectionOptionalDefaultTarget(items = setOf(7L))

        assertEquals(expected = CollectionOptionalDefaultTarget(items = setOf(7L)), actual = target)
    }

    @Test
    fun `test explicit optional set fallback preserves non-null values`() {
        val source = NullableCollectionSource(items = listOf(1, 1, 2))
        val target = source.asCollectionOptionalDefaultTarget(items = setOf(7L))

        assertEquals(expected = CollectionOptionalDefaultTarget(items = setOf(1L, 2L)), actual = target)
    }

    @Test
    fun `test nested nullable collections preserve a null outer collection`() {
        val source = NullableNestedCollectionSource(items = null)
        val target = source.asNullableNestedCollectionTarget()

        assertNull(actual = target.items)
    }

    @Test
    fun `test nested nullable collections preserve null and empty inner collections`() {
        val source = NullableNestedCollectionSource(
            items = listOf(listOf(1, 1, 2), null, emptyList(), listOf(1, 2)),
        )
        val target = source.asNullableNestedCollectionTarget()

        assertEquals(
            expected = NullableNestedCollectionTarget(items = setOf(setOf(1L, 2L), null, emptySet())),
            actual = target,
        )
    }

    @Test
    fun `test nested nullable set to list preserves null inner collections`() {
        val source = NullableNestedCollectionTarget(items = linkedSetOf(null, emptySet(), setOf(1L, 2L)))
        val target = source.asNullableNestedCollectionSource()

        assertEquals(
            expected = NullableNestedCollectionSource(items = listOf(null, emptyList(), listOf(1, 2))),
            actual = target,
        )
    }

    @Test
    fun `test nullable container conversion without element conversion preserves null`() {
        val source = NullableUnconvertedCollectionSource(items = null)
        val target = source.asNullableUnconvertedCollectionTarget()

        assertNull(actual = target.items)
    }

    @Test
    fun `test nullable container conversion without element conversion removes duplicates`() {
        val source = NullableUnconvertedCollectionSource(items = listOf(1, 1, 2))
        val target = source.asNullableUnconvertedCollectionTarget()

        assertEquals(expected = NullableUnconvertedCollectionTarget(items = setOf(1, 2)), actual = target)
    }
}
