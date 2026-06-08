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

package com.android.car.settings.bluetooth.togglestate

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.android.car.settings.common.Logger
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * KeyValueStore implementation for Bluetooth State (on/off).
 */
class BluetoothStateStore(private val context: Context) :
    AbstractKeyedDataObservable<String>(), KeyValueStore {

    private val logger = Logger(BluetoothStateStore::class.java)
    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val manager = context.getSystemService(BluetoothManager::class.java)
        manager?.adapter
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action
            if (BluetoothAdapter.ACTION_STATE_CHANGED == action) {
                val state = intent.getIntExtra(
                    BluetoothAdapter.EXTRA_STATE,
                    BluetoothAdapter.ERROR
                )
                logger.d("ACTION_STATE_CHANGED state=$state")
                notifyChange(KEY, PreferenceChangeReason.VALUE)
            }
        }
    }

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (KEY != key) return null
        val ba = bluetoothAdapter ?: return java.lang.Boolean.FALSE as? T
        val state = ba.state
        val value = state == BluetoothAdapter.STATE_TURNING_ON ||
                state == BluetoothAdapter.STATE_ON
        return java.lang.Boolean.valueOf(value) as? T
    }

    override fun contains(key: String): Boolean = KEY == key

    @Suppress("DEPRECATION") // enable/disable are deprecated but required for system app toggle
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
        val ba = bluetoothAdapter ?: throw IllegalStateException(
            "BluetoothAdapter is null, cannot set value"
        )
        logger.d("BluetoothStateStore setValue: $value")
        if (value) {
            ba.enable()
        } else {
            ba.disable()
        }
    }

    override fun onFirstObserverAdded() {
        context.registerReceiver(
            receiver,
            IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
            Context.RECEIVER_EXPORTED
        )
    }

    override fun onLastObserverRemoved() {
        context.unregisterReceiver(receiver)
    }

    companion object {
        const val KEY = "bluetooth_state_switch"
    }
}
