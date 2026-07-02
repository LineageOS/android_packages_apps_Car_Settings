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
import android.bluetooth.BluetoothProfile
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
import com.android.settingslib.bluetooth.LocalBluetoothProfile
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

class BluetoothProfileStore @JvmOverloads constructor(
    private val context: Context,
    private val baseKey: String = KEY_PHONE_CALLS
) : AbstractKeyedDataObservable<String>(), KeyValueStore, ItemizableStore {

    private val logger = Logger(BluetoothProfileStore::class.java)
    private val keyCoder =
        OpaqueKeyCoder(baseKey, BluetoothConnectionMetadata.KEY_PARAMETERS_SCHEMA)

    override fun getKeyCoder(): OpaqueKeyCoder = keyCoder

    override fun getItems(): Map<String, List<ItemizableStore.Item>> {
        val manager = BluetoothUtils.getLocalBtManager(context) ?: return emptyMap()
        val pairedDevices = manager.cachedDeviceManager.cachedDevicesCopy
        val profileId = getProfileIdForBaseKey(baseKey)
        val items = pairedDevices
            .filter { it.device.bondState == BluetoothDevice.BOND_BONDED }
            .filter { profileId != -1 && getProfile(it, profileId) != null }
            .map { device ->
                ItemizableStore.Item(
                    key = device.address,
                    name = device.name ?: device.address
                )
            }
        return mapOf("bluetooth_device" to items)
    }
    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        context.getSystemService(BluetoothManager::class.java)?.adapter
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val device = IntentCompat.getParcelableExtra(
                intent,
                BluetoothDevice.EXTRA_DEVICE,
                BluetoothDevice::class.java
            )
            if (device != null) {
                val key = getKeyForDevice(this@BluetoothProfileStore.baseKey, device.address)
                logger.d("onReceive action=${intent.action}, device=${device.address}, key=$key")
                notifyChange(key, PreferenceChangeReason.VALUE)
            }
        }
    }

    private fun getDevice(address: String): CachedBluetoothDevice? {
        if (!BluetoothAdapter.checkBluetoothAddress(address)) {
            return null
        }
        val ba = bluetoothAdapter ?: return null
        val remoteDevice = ba.getRemoteDevice(address) ?: return null
        val manager = BluetoothUtils.getLocalBtManager(context) ?: return null
        return manager.cachedDeviceManager.findDevice(remoteDevice)
    }

    private fun getProfile(device: CachedBluetoothDevice, profileId: Int): LocalBluetoothProfile? {
        for (profile in device.profiles) {
            if (profile.profileId == profileId) {
                return profile
            }
        }
        return null
    }

    private fun parseKey(key: String): ParsedKey? {
        val validatedParams = keyCoder.decode(key) ?: return null
        val address = validatedParams.getRequired("device_address")
        val profileId = getProfileIdForBaseKey(baseKey)
        if (profileId == -1) return null
        return ParsedKey(baseKey, address, profileId)
    }

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (valueType != Boolean::class.java && valueType != Boolean::class.javaObjectType) {
            return null
        }
        val parsed = parseKey(key) ?: return null
        // Safe cast as we've validated that T is Boolean above.
        @Suppress("UNCHECKED_CAST")
        val device = getDevice(parsed.address) ?: return false as T
        // Safe cast as we've validated that T is Boolean above.
        @Suppress("UNCHECKED_CAST")
        val profile = getProfile(device, parsed.profileId) ?: return false as T
        val isEnabled = if (parsed.profileId == BluetoothProfile.PAN) {
            profile.getConnectionStatus(device.device) == BluetoothProfile.STATE_CONNECTED
        } else {
            profile.isEnabled(device.device)
        }
        logger.d("getValue key=$key, address=${parsed.address}, isEnabled=$isEnabled")
        // Safe cast as we've validated that T is Boolean above.
        @Suppress("UNCHECKED_CAST")
        return isEnabled as T
    }

    override fun contains(key: String): Boolean {
        return parseKey(key) != null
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
        val parsed = parseKey(key) ?: throw IllegalArgumentException("Invalid key: $key")
        val device = getDevice(parsed.address)
            ?: throw IllegalStateException("Device not found: ${parsed.address}")
        val profile = getProfile(device, parsed.profileId)
            ?: throw IllegalStateException("Profile not supported: ${parsed.profileId}")
        logger.d("setValue key=$key, address=${parsed.address}, value=$value")
        profile.setEnabled(device.device, value)
    }

    private fun getActionForBaseKey(baseKey: String): String? {
        return when (baseKey) {
            KEY_PHONE_CALLS ->
                "android.bluetooth.headsetclient.profile.action.CONNECTION_STATE_CHANGED"
            KEY_MEDIA_AUDIO ->
                "android.bluetooth.a2dp-sink.profile.action.CONNECTION_STATE_CHANGED"
            KEY_INTERNET_ACCESS ->
                "android.bluetooth.pan.profile.action.CONNECTION_STATE_CHANGED"
            else -> null
        }
    }

    override fun onFirstObserverAdded() {
        val action = getActionForBaseKey(baseKey) ?: return
        val filter = IntentFilter(action)
        context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        logger.d("Receiver registered for action=$action")
    }

    override fun onLastObserverRemoved() {
        context.unregisterReceiver(receiver)
        logger.d("Receiver unregistered")
    }

    private data class ParsedKey(val baseKey: String, val address: String, val profileId: Int)

    companion object {
        const val KEY_PHONE_CALLS = "bluetooth_profile_phone_calls"
        const val KEY_MEDIA_AUDIO = "bluetooth_profile_media_audio"
        const val KEY_INTERNET_ACCESS = "bluetooth_profile_internet_access"

        @JvmStatic
        fun getProfileIdForBaseKey(baseKey: String): Int {
            return when (baseKey) {
                KEY_PHONE_CALLS -> BluetoothProfile.HEADSET_CLIENT
                KEY_MEDIA_AUDIO -> BluetoothProfile.A2DP_SINK
                KEY_INTERNET_ACCESS -> BluetoothProfile.PAN
                else -> -1
            }
        }

        @JvmStatic
        fun getBaseKeyForProfileId(profileId: Int): String? {
            return when (profileId) {
                BluetoothProfile.HEADSET_CLIENT -> KEY_PHONE_CALLS
                BluetoothProfile.A2DP_SINK -> KEY_MEDIA_AUDIO
                BluetoothProfile.PAN -> KEY_INTERNET_ACCESS
                else -> null
            }
        }

        @JvmStatic
        fun getKeyForDevice(baseKey: String, address: String): String {
            return OpaqueKeyCoder(baseKey, BluetoothConnectionMetadata.KEY_PARAMETERS_SCHEMA)
                .encode(listOf(address))
        }
    }
}
