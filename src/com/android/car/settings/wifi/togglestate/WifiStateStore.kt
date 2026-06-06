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

package com.android.car.settings.wifi.togglestate

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.WifiManager
import com.android.car.settings.common.Logger
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * KeyValueStore implementation for Wi-Fi State (on/off).
 */
class WifiStateStore(private val context: Context) :
    AbstractKeyedDataObservable<String>(), KeyValueStore {

    private val logger = Logger(WifiStateStore::class.java)
    private val wifiManager: WifiManager? by lazy {
        context.getSystemService(WifiManager::class.java)
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action
            if (WifiManager.WIFI_STATE_CHANGED_ACTION == action) {
                val state = intent.getIntExtra(
                    WifiManager.EXTRA_WIFI_STATE,
                    WifiManager.WIFI_STATE_UNKNOWN
                )
                logger.d("WIFI_STATE_CHANGED_ACTION state=$state")
                notifyChange(KEY, PreferenceChangeReason.VALUE)
            }
        }
    }

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (KEY != key) return null
        val wm = wifiManager ?: return java.lang.Boolean.FALSE as? T
        val state = wm.wifiState
        val value = state == WifiManager.WIFI_STATE_ENABLING ||
                state == WifiManager.WIFI_STATE_ENABLED
        return java.lang.Boolean.valueOf(value) as? T
    }

    override fun contains(key: String): Boolean = KEY == key

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        if (KEY != key) {
            throw IllegalArgumentException("Invalid key: $key. Expected: $KEY")
        }
        if (value == null) {
            throw IllegalArgumentException("Value cannot be null")
        }
        // TODO(b/513009288): Investigate using BaseKeyValueStoreTest for generic type matching.
        if (value !is Boolean) {
            throw IllegalArgumentException(
                "Invalid value type: ${valueType.name}. Expected Boolean."
            )
        }
        val wm = wifiManager ?: throw IllegalStateException("WifiManager is null, cannot set value")
        logger.d("WifiStateStore setValue: $value")
        wm.isWifiEnabled = value
    }

    override fun onFirstObserverAdded() {
        context.registerReceiver(
            receiver,
            IntentFilter(WifiManager.WIFI_STATE_CHANGED_ACTION),
            Context.RECEIVER_EXPORTED
        )
    }

    override fun onLastObserverRemoved() {
        context.unregisterReceiver(receiver)
    }

    companion object {
        const val KEY = "wifi_state_switch"
    }
}
