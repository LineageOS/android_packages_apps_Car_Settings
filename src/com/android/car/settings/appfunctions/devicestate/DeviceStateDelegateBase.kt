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
import com.android.car.settings.common.DeviceStateMetadataProvider
import com.android.car.settings.common.PreferenceValueModifier
import com.android.car.settings.common.TopLevelPreference
import java.util.Locale

/**
 * Interface that provides the context for executing device state logic.
 * This is primarily implemented by the top-level AppFunction adapter to supply
 * the application context to the child delegates.
 */
interface AppFunctionHost {
    /** Returns the application context. */
    fun getContext(): Context

    /** Returns a [DeviceStateMetadataProvider] for the given fragment class name. */
    fun getDeviceStateMetadataProvider(className: String?): DeviceStateMetadataProvider?

    /** Returns the list of top-level preferences from the homepage. */
    fun getTopLevelPreferences(): List<TopLevelPreference>

    /** Returns a [PreferenceValueModifier] for the given preference key. */
    fun getPreferenceValueModifier(key: String): PreferenceValueModifier?
}

/**
 * Base class for all internal device state logic delegates.
 *
 * This class provides common utilities and context access to simplify the creation
 * of specific logic handlers.

 * @param host An interface to fetch Android Context and other services.
 */
abstract class DeviceStateDelegateBase(val host: AppFunctionHost) {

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
    abstract suspend fun provideMetadata(): List<PerScreenMetadata>

    /**
     * A lazily initialized Context explicitly configured to the English locale.
     * Useful when logging or when a fallback English string is specifically required.
     */
    protected val englishContext: Context by lazy {
        val context = host.getContext()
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
            localized = host.getContext().resources.getString(resId)
        )
    }

    /**
     * Convenience method to fetch a string from resources.
     * @param resId The string resource ID.
     */
    protected fun getString(resId: Int): String {
        return host.getContext().resources.getString(resId)
    }
}
