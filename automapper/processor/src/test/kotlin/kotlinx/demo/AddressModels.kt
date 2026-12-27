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

package kotlinx.demo

/**
 * Allows construction only from the class itself.
 */
class PrivateAddress private constructor(val city: String)

/**
 * Limits construction to the module that compiled this model.
 */
class InternalAddress internal constructor(val city: String)

/**
 * Exposes a constructor that any consuming module can call.
 */
class PublicAddress(val city: String)
