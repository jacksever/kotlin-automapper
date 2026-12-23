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

package io.github.jacksever.automapper.sample.cases.dataclasses.defaults

import io.github.jacksever.automapper.annotation.AutoMapper
import io.github.jacksever.automapper.annotation.AutoMapperModule
import io.github.jacksever.automapper.annotation.DefaultValue
import io.github.jacksever.automapper.annotation.DefaultValueSource

@AutoMapperModule
internal interface CharDefaultTestMapperModule {

    @AutoMapper(
        reversible = false,
        defaultValues = [
            DefaultValue(property = "nul", value = "\u0000"),
            DefaultValue(property = "tab", value = "\t"),
            DefaultValue(property = "alias", value = "Z"),
            DefaultValue(property = "plain", value = "A"),
            DefaultValue(property = "quote", value = "'"),
            DefaultValue(property = "slash", value = "\\"),
            DefaultValue(property = "space", value = " "),
            DefaultValue(property = "dollar", value = "$"),
            DefaultValue(property = "delete", value = "\u007f"),
            DefaultValue(property = "quoted", value = "'Q'"),
            DefaultValue(property = "unicode", value = "\u0416"),
            DefaultValue(property = "lineFeed", value = "\n"),
            DefaultValue(property = "formFeed", value = "\u000c"),
            DefaultValue(property = "nullable", value = "\t"),
            DefaultValue(property = "backspace", value = "\b"),
            DefaultValue(property = "c1Control", value = "\u0085"),
            DefaultValue(property = "separator", value = "\u2028"),
            DefaultValue(property = "doubleQuote", value = "\""),
            DefaultValue(property = "quotedQuote", value = "'''"),
            DefaultValue(property = "lowSurrogate", value = "\udfff"),
            DefaultValue(property = "highSurrogate", value = "\ud800"),
            DefaultValue(property = "carriageReturn", value = "\r"),
            DefaultValue(property = "paragraphSeparator", value = "\u2029"),
        ],
    )
    fun inlineMapper(from: CharDefaultSource): CharDefaultTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [
            DefaultValue(
                property = "nul",
                value = "\u0000",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "tab",
                value = "\t",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "alias",
                value = "Z",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "plain",
                value = "A",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "quote",
                value = "'",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "slash",
                value = "\\",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "space",
                value = " ",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "dollar",
                value = "$",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "delete",
                value = "\u007f",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "quoted",
                value = "'Q'",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "unicode",
                value = "\u0416",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "lineFeed",
                value = "\n",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "formFeed",
                value = "\u000c",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "nullable",
                value = "\t",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "backspace",
                value = "\b",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "c1Control",
                value = "\u0085",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "separator",
                value = "\u2028",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "doubleQuote",
                value = "\"",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "quotedQuote",
                value = "'''",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "lowSurrogate",
                value = "\udfff",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "highSurrogate",
                value = "\ud800",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "carriageReturn",
                value = "\r",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
            DefaultValue(
                property = "paragraphSeparator",
                value = "\u2029",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
        ],
    )
    fun optionalMapper(from: CharDefaultSource): RuntimeCharDefaultTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [DefaultValue(property = "marker", value = "'")],
    )
    fun inlineFallbackMapper(from: NullableCharDefaultSource): InlineCharFallbackTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [
            DefaultValue(
                property = "marker",
                value = "\\",
                source = DefaultValueSource.PARAMETER_WITH_DEFAULT
            ),
        ],
    )
    fun optionalFallbackMapper(from: NullableCharDefaultSource): OptionalCharFallbackTarget

    @AutoMapper(
        reversible = false,
        defaultValues = [
            DefaultValue(
                property = "marker",
                value = "unused text",
                source = DefaultValueSource.PARAMETER
            ),
        ],
    )
    fun requiredFallbackMapper(from: NullableCharDefaultSource): RequiredCharFallbackTarget
}
