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

/**
 * A central registry for all DeviceState delegates.
 */
class DeviceStateRegistry(val context: Context) {

    private val delegates: List<DeviceStateDelegateBase> by lazy {
        listOf(
            DisplayDeviceState(context),
            NetworkDeviceState(context),
            NotificationDeviceState(context),
            SoundDeviceState(context),
            PrivacyDeviceState(context),
            AccessibilityDeviceState(context),
            ProfileDeviceState(context),
            UncategorizedDeviceState(context)
        )
    }

    /** Returns all registered delegates. */
    fun getAllDelegates(): Collection<DeviceStateDelegateBase> = delegates

    /** Returns a delegate for a specific category (e.g., "BATTERY"). */
    fun getDelegateForCategory(category: String): ReadableDeviceState? {
        return delegates.filterIsInstance<ReadableDeviceState>()
            .firstOrNull { it.category.name.equals(category, ignoreCase = true) }
    }

    /**
     * Returns a delegate that supports writing (WritableDeviceState)
     * based on its category or other identifier.
     */
    fun getWritableDelegates(): List<WritableDeviceState> {
        return delegates.filterIsInstance<WritableDeviceState>()
    }
}
