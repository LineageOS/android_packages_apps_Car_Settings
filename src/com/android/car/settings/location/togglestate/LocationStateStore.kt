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
import com.android.car.settings.common.Logger
import com.android.car.settings.enterprise.EnterpriseUtils.hasUserRestrictionByDpm
import com.android.settingslib.Utils
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * KeyValueStore implementation for Location State (on/off).
 */
class LocationStateStore(private val context: Context) :
    AbstractKeyedDataObservable<String>(), KeyValueStore {

    private val logger = Logger(LocationStateStore::class.java)
    private val locationManager: LocationManager? by lazy {
        context.getSystemService(LocationManager::class.java)
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action
            if (LocationManager.MODE_CHANGED_ACTION == action) {
                logger.d("MODE_CHANGED_ACTION: $intent")
                notifyChange(KEY, PreferenceChangeReason.VALUE)
            }
        }
    }

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (KEY != key) return null
        val lm = locationManager ?: return java.lang.Boolean.FALSE as? T
        val isEnabled = lm.isLocationEnabled &&
                !hasUserRestrictionByDpm(context, DISALLOW_SHARE_LOCATION)
        return java.lang.Boolean.valueOf(isEnabled) as? T
    }

    override fun contains(key: String): Boolean = KEY == key

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        if (KEY != key) {
            throw IllegalArgumentException("Invalid key: $key. Expected: $KEY")
        }
        if (value == null) {
            throw IllegalArgumentException("Value cannot be null")
        }
        if (value !is Boolean) {
            throw IllegalArgumentException(
                "Invalid value type: ${valueType.name}. Expected Boolean."
            )
        }
        logger.d("LocationStateStore setValue: $value")
        Utils.updateLocationEnabled(
            context,
            value,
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

    companion object {
        const val KEY = "location_state_switch"
    }
}
