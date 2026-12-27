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

@file:OptIn(
    ExperimentalMappingApi::class,
    ExperimentalFirstMappingApi::class,
    ExperimentalSecondMappingApi::class,
)

package io.github.jacksever.automapper.sample.cases.optin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

/**
 * Verifies opt-in propagation from model types, constructors, properties, and converters.
 */
class OptInMappingTest {

    @Test
    fun `test mapper calls an experimental primary constructor`() {
        // Given
        val source = ConstructorOptInSource(id = 42)

        // When
        val target = source.asConstructorOptInTarget()

        // Then
        assertEquals(expected = source.id, actual = target.id)
    }

    @Test
    fun `test unrelated class annotation before opt-in does not prevent mapping`() {
        // Given
        val content = ExperimentalMappingValue(text = "source")
        val source = AnnotationOrderSource(content = content)

        // When
        val target = source.asAnnotationOrderTarget()

        // Then
        assertSame(expected = content, actual = target.content)
    }

    @Test
    fun `test reverse mapping also receives opt-in after unrelated annotation`() {
        // Given
        val content = ExperimentalMappingValue(text = "target")
        val input = AnnotationOrderTarget(content = content)

        // When
        val source = input.asAnnotationOrderSource()

        // Then
        assertSame(expected = content, actual = source.content)
    }

    @Test
    fun `test opt-in before unrelated annotation continues to work`() {
        // Given
        val content = ExperimentalMappingValue(text = "first")
        val source = OptInFirstSource(content = content)

        // When
        val target = source.asOptInFirstTarget()

        // Then
        assertSame(expected = content, actual = target.content)
    }

    @Test
    fun `test property opt-in is found after unrelated annotation`() {
        // Given
        val source = PropertyOptInSource(id = 7)

        // When
        val target = source.asPropertyOptInTarget()

        // Then
        assertEquals(expected = "property:7", actual = target.content)
    }

    @Test
    fun `test opt-in is propagated from sealed subclasses`() {
        // Given
        val content = ExperimentalMappingValue(text = "sealed")

        // When
        val target =
            AnnotationOrderSealedSource.Value(content = content).asAnnotationOrderSealedTarget()

        // Then
        assertIs<AnnotationOrderSealedTarget.Value>(value = target)
        assertSame(expected = content, actual = target.content)
    }

    @Test
    fun `test all opt-in markers are propagated`() {
        // Given
        val first = ExperimentalFirstMappingValue(text = "first")
        val second = ExperimentalSecondMappingValue(text = "second")
        val source = MultipleOptInSource(first = first, second = second)

        // When
        val target = source.asMultipleOptInTarget()

        // Then
        assertSame(expected = first, actual = target.first)
        assertSame(expected = second, actual = target.second)
    }

    @Test
    fun `test aliased kotlin opt-in is found after unrelated opt-in annotation`() {
        // Given
        val content = ExperimentalMappingValue(text = "alias")
        val source = AliasedOptInSource(content = content)

        // When
        val target = source.asAliasedOptInTarget()

        // Then
        assertSame(expected = content, actual = target.content)
    }

    @Test
    fun `test opt-in is propagated from converter function and owner`() {
        // Given
        val source = ConverterOptInSource.Value(id = 7, flag = true)

        // When
        val target = source.asConverterOptInTarget()

        // Then
        assertEquals(
            expected = ConverterOptInTarget.Value(id = "id:7", flag = "true"),
            actual = target
        )
    }
}
