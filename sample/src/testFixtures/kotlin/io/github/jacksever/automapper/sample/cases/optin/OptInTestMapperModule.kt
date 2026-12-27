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

package io.github.jacksever.automapper.sample.cases.optin

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule

@AutoMapperModule(
    converters = [
        ExperimentalPropertyConverter::class,
        ExperimentalFunctionConverter::class,
        ExperimentalOwnerConverter::class,
    ]
)
internal interface OptInTestMapperModule {

    @AutoMapper(reversible = false)
    fun constructorMapper(from: ConstructorOptInSource): ConstructorOptInTarget

    @AutoMapper
    fun annotationOrderMapper(from: AnnotationOrderSource): AnnotationOrderTarget

    @AutoMapper(reversible = false)
    fun optInFirstMapper(from: OptInFirstSource): OptInFirstTarget

    @AutoMapper(reversible = false)
    fun propertyMapper(from: PropertyOptInSource): PropertyOptInTarget

    @AutoMapper(reversible = false)
    fun sealedMapper(from: AnnotationOrderSealedSource): AnnotationOrderSealedTarget

    @AutoMapper(reversible = false)
    fun multipleMarkersMapper(from: MultipleOptInSource): MultipleOptInTarget

    @AutoMapper(reversible = false)
    fun aliasedMapper(from: AliasedOptInSource): AliasedOptInTarget

    @AutoMapper(reversible = false)
    fun converterMapper(from: ConverterOptInSource): ConverterOptInTarget
}
