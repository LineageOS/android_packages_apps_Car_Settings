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
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.IntentCompat
import com.android.car.settings.bluetooth.BluetoothUtils
import com.android.car.settings.common.Logger
import com.android.car.settings.preferenceservice.ItemizableStore
import com.android.car.settings.preferenceservice.compositekey.OpaqueKeyCoder
import com.android.settingslib.bluetooth.CachedBluetoothDevice
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * KeyValueStore implementation that manages connection properties across multiple remote Bluetooth devices.
 * Target devices are encoded directly within parameter keys, which consumers obtain via OpaqueKeyCoder.
 */
class BluetoothConnectionStore @JvmOverloads constructor(
    private val context: Context,
    private val baseKey: String = BASE_KEY
) :
    AbstractKeyedDataObservable<String>(), KeyValueStore, ItemizableStore {

    private val logger = Logger(BluetoothConnectionStore::class.java)
    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        context.getSystemService(BluetoothManager::class.java)?.adapter
    }

    private val keyCoder =
        OpaqueKeyCoder(baseKey, BluetoothConnectionMetadata.KEY_PARAMETERS_SCHEMA)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action
            val device = IntentCompat.getParcelableExtra(
                intent,
                BluetoothDevice.EXTRA_DEVICE,
                BluetoothDevice::class.java
            )
            if (device != null && (BluetoothDevice.ACTION_ACL_CONNECTED == action ||
                        BluetoothDevice.ACTION_ACL_DISCONNECTED == action)) {
                logger.d("onReceive action=$action, device=${device.address}")
                notifyChange(getKeyForDevice(device.address), PreferenceChangeReason.VALUE)
            }
        }
    }

    override fun getKeyCoder(): OpaqueKeyCoder = keyCoder

    private fun getDeviceForAddress(address: String): CachedBluetoothDevice? {
        if (!BluetoothAdapter.checkBluetoothAddress(address)) {
            return null
        }
        val ba = bluetoothAdapter ?: return null
        val remoteDevice = ba.getRemoteDevice(address) ?: return null
        val manager = BluetoothUtils.getLocalBtManager(context) ?: return null
        return manager.cachedDeviceManager.findDevice(remoteDevice)
    }

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (valueType != Boolean::class.java && valueType != Boolean::class.javaObjectType) {
            return null
        }
        val validatedParams = keyCoder.decode(key) ?: return null
        val address = validatedParams.getRequired("device_address")
        // Safe cast as we've validated that T is Boolean above.
        @Suppress("UNCHECKED_CAST")
        val device = getDeviceForAddress(address) ?: return false as T
        val isConnected = device.isConnected
        logger.d("getValue key=$key, address=$address, isConnected=$isConnected")
        // Safe cast as we've validated that T is Boolean above.
        @Suppress("UNCHECKED_CAST")
        return isConnected as T
    }

    override fun contains(key: String): Boolean {
        return keyCoder.decode(key) != null
    }

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        if (value == null) {
            throw IllegalArgumentException("Value cannot be null")
        }
        if (value !is Boolean) {
            throw IllegalArgumentException(
                "Invalid value type: ${valueType.name}. Expected Boolean."
            )
        }
        val validatedParams = keyCoder.decode(key)
            ?: throw IllegalArgumentException("Invalid key or parameters in setValue: $key")
        val address = validatedParams.getRequired("device_address")
        val device = getDeviceForAddress(address)
            ?: throw IllegalStateException("Device not found for address: $address")
        logger.d("setValue key=$key, address=$address, value=$value")
        if (value) {
            device.connect()
        } else {
            device.disconnect()
        }
    }

    override fun onFirstObserverAdded() {
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        logger.d("Receiver registered")
    }

    override fun onLastObserverRemoved() {
        context.unregisterReceiver(receiver)
        logger.d("Receiver unregistered")
    }

    override fun getItems(): Map<String, List<ItemizableStore.Item>> {
        val manager = BluetoothUtils.getLocalBtManager(context) ?: return emptyMap()
        val cachedDevices = manager.cachedDeviceManager.cachedDevicesCopy
        val devices = cachedDevices
            .filter { it.device.bondState == BluetoothDevice.BOND_BONDED }
            .map { ItemizableStore.Item(it.device.address, it.name ?: it.device.address) }
        return mapOf("bluetooth_device" to devices)
    }

    companion object {
        const val BASE_KEY = "bluetooth_device_connection_state"

        @JvmStatic
        fun getKeyForDevice(address: String): String {
            return OpaqueKeyCoder(BASE_KEY, BluetoothConnectionMetadata.KEY_PARAMETERS_SCHEMA)
                .encode(listOf(address))
        }
    }
}
