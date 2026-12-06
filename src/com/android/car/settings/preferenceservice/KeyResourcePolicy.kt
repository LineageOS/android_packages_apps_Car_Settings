/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.car.settings.preferenceservice

import android.content.Context
import android.content.res.Resources
import androidx.annotation.IdRes
import androidx.annotation.StringRes

/**
 * Enforces resource naming and mapping policies for preference and screen keys.
 *
 * 1. Resource names must follow the namespace/prefix convention (starting with "pk_" or "psk_").
 * 2. Resource names between the ID resource and String resource must match.
 */
object KeyResourcePolicy {

    const val PREFIX_PSK = "psk_"

    /**
     * Checks whether a resource entry name conforms to the preference key naming convention.
     */
    @JvmStatic
    fun validatePrefix(name: String, prefix: String): Boolean {
        return name.startsWith(prefix)
    }

    /**
     * Validates that the provided ID and String resources follow key naming and matching policies.
     *
     * @param context the context used to resolve resource names
     * @param idRes the ID resource ID
     * @param stringRes the String resource ID
     * @throws IllegalArgumentException if the resource names do not follow the naming convention
     *                                  or if the entry names do not match.
     */
    @JvmStatic
    fun validate(context: Context, @IdRes idRes: Int, @StringRes stringRes: Int, prefix: String) {
        if (idRes == Resources.ID_NULL && stringRes == Resources.ID_NULL) {
            return
        }

        if (idRes == Resources.ID_NULL || stringRes == Resources.ID_NULL) {
            throw IllegalArgumentException(
                "Both idRes and stringRes must be provided, or both must be ID_NULL"
            )
        }

        val idName = try {
            context.resources.getResourceEntryName(idRes)
        } catch (e: Resources.NotFoundException) {
            throw IllegalArgumentException("ID resource $idRes not found", e)
        }

        val stringName = try {
            context.resources.getResourceEntryName(stringRes)
        } catch (e: Resources.NotFoundException) {
            throw IllegalArgumentException("String resource $stringRes not found", e)
        }

        if (!validatePrefix(idName, prefix)) {
            throw IllegalArgumentException(
                "ID resource '$idName' does not follow pattern (must start with '$prefix')"
            )
        }

        if (!validatePrefix(stringName, prefix)) {
            throw IllegalArgumentException(
                "String resource '$stringName' does not follow pattern (must start with '$prefix')"
            )
        }

        if (idName != stringName) {
            throw IllegalArgumentException(
                "Resource name mismatch: ID name is R.id.'$idName' does not match string " +
                        "resource R.string.'$stringName'"

            )
        }
    }
}
