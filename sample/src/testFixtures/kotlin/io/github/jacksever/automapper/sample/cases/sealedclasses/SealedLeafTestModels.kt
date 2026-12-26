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

package io.github.jacksever.automapper.sample.cases.sealedclasses

/**
 * Supplies distinct source leaves that share a simple name for one-way merging.
 */
internal sealed interface MergedLeafSource {

    /**
     * Contains the first source variant.
     */
    sealed interface Left : MergedLeafSource {

        /**
         * Carries a value from the left branch.
         */
        data class Item(val value: Int) : Left
    }

    /**
     * Contains the second source variant.
     */
    sealed interface Right : MergedLeafSource {

        /**
         * Carries a value from the right branch.
         */
        data class Item(val value: Int) : Right
    }
}

/**
 * Provides one unambiguous target for both source branches.
 */
internal sealed interface MergedLeafTarget {

    /**
     * Preserves the value independently of the source branch.
     */
    data class Item(val value: Int) : MergedLeafTarget
}

/**
 * Supplies only the leaf whose target name is unique.
 */
internal sealed interface UnusedLeafSource {

    /**
     * Maps without considering unrelated target variants.
     */
    data object Ready : UnusedLeafSource
}

/**
 * Contains duplicate names that no forward source leaf requests.
 */
internal sealed interface UnusedLeafTarget {

    /**
     * Represents the only mapped target variant.
     */
    data object Ready : UnusedLeafTarget

    /**
     * Contains an unused target variant.
     */
    sealed interface Left : UnusedLeafTarget {

        /**
         * Shares a name with an unused leaf in another branch.
         */
        data object Item : Left
    }

    /**
     * Contains another unused target variant.
     */
    sealed interface Right : UnusedLeafTarget {

        /**
         * Shares a name with an unused leaf in another branch.
         */
        data object Item : Right
    }
}

/**
 * Exposes each concrete source leaf through two sealed inheritance paths.
 */
internal sealed interface DiamondLeafSource {

    /**
     * Provides the first path from the source root to each leaf.
     */
    sealed interface Left : DiamondLeafSource

    /**
     * Provides the second path from the source root to each leaf.
     */
    sealed interface Right : DiamondLeafSource

    /**
     * Supplies one data leaf reachable through both source branches.
     */
    data class Value(val value: Int) : Left, Right

    /**
     * Supplies one object leaf reachable through both source branches.
     */
    data object Empty : Left, Right
}

/**
 * Exposes each concrete target leaf through two sealed inheritance paths.
 */
internal sealed interface DiamondLeafTarget {

    /**
     * Provides the first path from the target root to each leaf.
     */
    sealed interface Left : DiamondLeafTarget

    /**
     * Provides the second path from the target root to each leaf.
     */
    sealed interface Right : DiamondLeafTarget

    /**
     * Supplies one data leaf reachable through both target branches.
     */
    data class Value(val value: Int) : Left, Right

    /**
     * Supplies one object leaf reachable through both target branches.
     */
    data object Empty : Left, Right
}

/**
 * Selects same-named source leaves through invariant generic root arguments.
 */
internal sealed interface FilteredLeafSource<T> {

    /**
     * Restricts its source leaf to string mappings.
     */
    sealed interface Text : FilteredLeafSource<String> {

        /**
         * Carries text while sharing its name with the numeric leaf.
         */
        data class Value(val payload: String) : Text
    }

    /**
     * Restricts its source leaf to integer mappings.
     */
    sealed interface Number : FilteredLeafSource<Int> {

        /**
         * Carries an integer while sharing its name with the text leaf.
         */
        data class Value(val payload: Int) : Number
    }
}

/**
 * Selects same-named target leaves through invariant generic root arguments.
 */
internal sealed interface FilteredLeafTarget<T> {

    /**
     * Restricts its target leaf to string mappings.
     */
    sealed interface Text : FilteredLeafTarget<String> {

        /**
         * Preserves the text payload in the compatible target branch.
         */
        data class Value(val payload: String) : Text
    }

    /**
     * Restricts its target leaf to long mappings.
     */
    sealed interface Number : FilteredLeafTarget<Long> {

        /**
         * Receives the converted payload in the compatible numeric branch.
         */
        data class Value(val payload: Long) : Number
    }
}

/**
 * Represents a request before and after a response arrives.
 */
internal sealed interface RequestState {

    /**
     * Marks a request in progress.
     */
    object Loading : RequestState

    /**
     * Carries the response payload.
     */
    data class Loaded(val id: Int) : RequestState
}

/**
 * Uses different names for both request states.
 */
internal sealed interface ResponseState {

    /**
     * Represents the pending request as a singleton.
     */
    data object Pending : ResponseState

    /**
     * Keeps the response identifier in a wider numeric type.
     */
    data class Ready(val id: Long) : ResponseState
}
