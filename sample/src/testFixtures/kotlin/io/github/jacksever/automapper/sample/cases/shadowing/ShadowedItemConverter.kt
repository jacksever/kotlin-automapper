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

package io.github.jacksever.automapper.sample.cases.shadowing

import io.github.jacksever.automapper.annotation.AutoConverter
import io.github.jacksever.automapper.sample.cases.shadowing.asShadowedTarget as generatedAsShadowedTarget

/**
 * Explicitly chooses the generated nested mapping through an import alias.
 */
internal object ShadowedItemConverter {

    /**
     * Bypasses the model member without renaming the generated extension.
     */
    @AutoConverter
    fun toTarget(source: ShadowedSource): ShadowedTarget = source.generatedAsShadowedTarget()
}
