/*
 * Copyright 2026 The Android Open Source Project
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
package com.android.car.settings.appfunctions.devicestate

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Base class for all internal device state logic delegates.
 *
 * This class provides common utilities and context access to simplify the creation
 * of specific logic handlers.

 * @param context The Android Context.
 */
abstract class DeviceStateDelegateBase(val context: Context) {

    /**
     * The high-level category this delegate belongs to (e.g., "BATTERY", "NETWORK").
     * Used to populate metadata for the AI agent.
     */
    open val appFunctionCategory: String? = null

    /**
     * Whether items created by this delegate are writable by default.
     */
    open val isWritableByDefault: Boolean = false

    /**
     * Internal method to be implemented by subclasses to retrieve the list of metadata.
     */
    abstract suspend fun provideMetadata(): List<InternalPerScreenMetadata>

    /**
     * Retrieves top-level itemization metadata (e.g., available Bluetooth device MAC addresses)
     * during multivalent discovery passes. Meant to be invoked by metadata AppFunctions.
     */
    open fun getGlobalItemizations(): List<ItemizationType> = emptyList()

    /**
     * Resolves the granular itemization type identifier for a specific target screen.
     * Used during per-screen AppFunction execution passes to validate item keys.
     *
     * @param screenKey The target screen identifier.
     */
    open fun getScreenItemizationType(screenKey: String): String? = null

    /**
     * A lazily initialized Context explicitly configured to the English locale.
     * Useful when logging or when a fallback English string is specifically required.
     */
    protected val englishContext: Context by lazy {
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(Locale.ENGLISH)
        return@lazy context.createConfigurationContext(configuration)
    }

    /**
     * Constructs a `LocalizedString` object for exposing translatable names to the AI agent.
     * @param resId The string resource ID pointing to the localized value.
     */
    protected fun localizedString(resId: Int): LocalizedString {
        return LocalizedString(
            english = englishContext.resources.getString(resId),
            localized = context.resources.getString(resId)
        )
    }

    /**
     * Convenience method to fetch a string from resources.
     * @param resId The string resource ID.
     */
    protected fun getString(resId: Int): String {
        return context.resources.getString(resId)
    }
}
