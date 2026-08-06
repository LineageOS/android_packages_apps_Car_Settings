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

package com.android.car.settings.location.togglestate

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import android.os.UserHandle
import android.os.UserManager.DISALLOW_SHARE_LOCATION
import android.provider.Settings
import androidx.annotation.StringRes
import com.android.car.settings.R
import com.android.car.settings.enterprise.EnterpriseUtils.hasUserRestrictionByDpm
import com.android.car.settings.preferenceservice.preference.storage.BaseKeyValueStore
import com.android.settingslib.Utils
import com.android.settingslib.metadata.PreferenceChangeReason
import java.lang.Boolean.FALSE

/**
 * KeyValueStore implementation for Location State (on/off).
 */
class LocationStateStore @JvmOverloads constructor(
    context: Context,
    @StringRes preferenceKey: Int = R.string.pk_location_state_switch
) : BaseKeyValueStore<Boolean>(context, preferenceKey, Boolean::class.javaObjectType) {

    override val supportedPreferenceKeys: List<Int> get() = listOf(
        R.string.pk_location_state_switch
    )

    private val locationManager: LocationManager? by lazy {
        context.getSystemService(LocationManager::class.java)
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action
            if (LocationManager.MODE_CHANGED_ACTION == action) {
                logger.d("MODE_CHANGED_ACTION: $intent")
                notifyChange(key, PreferenceChangeReason.VALUE)
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> getValueInternal(key: String, valueType: Class<T>): T? {
        val lm = locationManager ?: return FALSE as? T
        val isEnabled = lm.isLocationEnabled &&
                !hasUserRestrictionByDpm(context, DISALLOW_SHARE_LOCATION)
        return isEnabled as? T
    }

    override fun <T : Any> setValueInternal(key: String, valueType: Class<T>, value: T?) {
        val enabled = value as? Boolean ?: return
        logger.d("LocationStateStore setValue: $enabled")
        Utils.updateLocationEnabled(
            context,
            enabled,
            UserHandle.myUserId(),
            Settings.Secure.LOCATION_CHANGER_SYSTEM_SETTINGS
        )
    }

    override fun onFirstObserverAdded() {
        context.registerReceiver(
            receiver,
            IntentFilter(LocationManager.MODE_CHANGED_ACTION),
            Context.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onLastObserverRemoved() {
        context.unregisterReceiver(receiver)
    }
}
