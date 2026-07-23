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

package com.android.car.settings.wifi.details.togglestate

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import com.android.car.settings.common.Logger
import com.android.car.settings.preferenceservice.ItemizableStore
import com.android.car.settings.preferenceservice.compositekey.CommonKeyParameters
import com.android.car.settings.preferenceservice.compositekey.OpaqueKeyCoder
import com.android.car.settings.wifi.WifiUtil
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * KeyValueStore implementation that manages connection properties across multiple Wi-Fi networks.
 * Target networks are encoded directly within parameter keys, which consumers obtain via OpaqueKeyCoder.
 */
class WifiDetailsConnectionStore @JvmOverloads constructor(
    private val context: Context,
    private val baseKey: String = BASE_KEY
) : AbstractKeyedDataObservable<String>(), KeyValueStore, ItemizableStore {

    private val logger = Logger(WifiDetailsConnectionStore::class.java)
    private val wifiManager: WifiManager? by lazy {
        context.getSystemService(WifiManager::class.java)
    }
    private val connectivityManager: ConnectivityManager? by lazy {
        context.getSystemService(ConnectivityManager::class.java)
    }
    private val keyCoder =
        OpaqueKeyCoder(
            baseKey,
            CommonKeyParameters.WIFI_KEY_SCHEMA,
        )

    private var lastConnectedSsid: String? = getConnectedSsid()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action
            if (WifiManager.NETWORK_STATE_CHANGED_ACTION == action ||
                WifiManager.WIFI_STATE_CHANGED_ACTION == action) {
                logger.d("onReceive action=$action")
                val activeSsid = getConnectedSsid()
                if (activeSsid != null) {
                    if (activeSsid != lastConnectedSsid) {
                        lastConnectedSsid?.let {
                            notifyChange(getKeyForWifiEntry(it), PreferenceChangeReason.VALUE)
                        }
                        lastConnectedSsid = activeSsid
                    }
                    notifyChange(getKeyForWifiEntry(activeSsid), PreferenceChangeReason.VALUE)
                } else {
                    lastConnectedSsid?.let {
                        notifyChange(getKeyForWifiEntry(it), PreferenceChangeReason.VALUE)
                        lastConnectedSsid = null
                    }
                }
                // Also notify change for all observers just in case
                onWifiStateChanged()
            }
        }
    }

    override fun getKeyCoder(): OpaqueKeyCoder = keyCoder

    private fun onWifiStateChanged() {
        // Notify all active observers
        getSavedNetworks().forEach { config ->
            val ssid = config.SSID?.removePrefix("\"")?.removeSuffix("\"")
            if (ssid != null) {
                notifyChange(getKeyForWifiEntry(ssid), PreferenceChangeReason.VALUE)
            }
        }
    }

    // WifiManager.connectionInfo is deprecated for non-system apps, but privileged system apps
    // like CarSettings require it to access the unredacted connected SSID.
    @Suppress("DEPRECATION")
    private fun getConnectedSsid(): String? {
        val wm = wifiManager ?: return null
        val wifiInfo = wm.connectionInfo ?: return null
        val ssid = wifiInfo.ssid ?: return null
        if (ssid == WifiManager.UNKNOWN_SSID || ssid.isEmpty()) return null

        return ssid.removePrefix("\"").removeSuffix("\"")
    }

    @SuppressLint("MissingPermission")
    private fun getSavedNetworks(): List<WifiConfiguration> {
        return wifiManager?.privilegedConfiguredNetworks ?: emptyList()
    }

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (valueType != Boolean::class.java && valueType != Boolean::class.javaObjectType) {
            return null
        }
        val validatedParams = keyCoder.decode(key) ?: return null
        val wifiKey = validatedParams.getRequired(CommonKeyParameters.PARAM_WIFI_KEY)
        val targetSsid = wifiKey
        val connectedSsid = getConnectedSsid()
        val isConnected = connectedSsid != null && connectedSsid == targetSsid
        logger.d("getValue key=$key, targetSsid=$targetSsid, isConnected=$isConnected")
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
                "Invalid value type: ${valueType.name}. Expected Boolean.",
            )
        }
        val validatedParams = keyCoder.decode(key)
            ?: throw IllegalArgumentException("Invalid key or parameters in setValue: $key")
        val wifiKey = validatedParams.getRequired(CommonKeyParameters.PARAM_WIFI_KEY)
        val targetSsid = wifiKey
        val wm = wifiManager ?: throw IllegalStateException("WifiManager is null")

        logger.d("setValue key=$key, targetSsid=$targetSsid, value=$value")
        if (value) {
            val config = getSavedNetworks().find {
                it.SSID?.removePrefix("\"")?.removeSuffix("\"") == targetSsid
            }
            val listener = object : WifiManager.ActionListener {
                override fun onSuccess() {
                    // Do nothing, receiver handles it
                }

                override fun onFailure(reason: Int) {
                    logger.w("Failed to connect to SSID $targetSsid, reason: $reason")
                }
            }
            if (config != null) {
                wm.connect(config.networkId, listener)
            } else {
                // If not saved, try to find in scan results and connect if open
                val scanResult = wm.scanResults.find { it.getSsidString() == targetSsid }
                val isScanResultOpen =
                    scanResult != null &&
                        WifiUtil.isOpenNetwork(
                            WifiUtil.getWifiEntrySecurity(scanResult),
                        )
                if (isScanResultOpen) {
                    val newConfig = WifiConfiguration().apply {
                        SSID = "\"$targetSsid\""
                        setSecurityParams(WifiConfiguration.SECURITY_TYPE_OPEN)
                    }
                    wm.connect(newConfig, listener)
                } else {
                    throw IllegalArgumentException(
                        "Saved network or open scan result not found for SSID: $targetSsid",
                    )
                }
            }
        } else {
            val connectedSsid = getConnectedSsid()
            if (connectedSsid == targetSsid) {
                disconnectWifi(wm)
            }
        }
    }

    // WifiManager.disconnect() is deprecated for non-system apps, but privileged system apps
    // like CarSettings are permitted to disconnect Wi-Fi network connections.
    @Suppress("DEPRECATION")
    private fun disconnectWifi(wm: WifiManager) {
        wm.disconnect()
    }

    override fun onFirstObserverAdded() {
        val filter = IntentFilter().apply {
            addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
        }
        context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        logger.d("Receiver registered")
    }

    override fun onLastObserverRemoved() {
        context.unregisterReceiver(receiver)
        logger.d("Receiver unregistered")
    }

    override fun getItems(): Map<String, List<ItemizableStore.Item>> {
        val items = mutableListOf<ItemizableStore.Item>()

        // Add saved networks
        getSavedNetworks().forEach { config ->
            val ssid = config.SSID?.removePrefix("\"")?.removeSuffix("\"")
            if (!ssid.isNullOrEmpty()) {
                items.add(ItemizableStore.Item(ssid, ssid))
            }
        }

        // Add open networks from scan results
        wifiManager?.scanResults?.forEach { result ->
            val ssid = result.getSsidString()
            val isResultOpen = !ssid.isNullOrEmpty() &&
                WifiUtil.isOpenNetwork(WifiUtil.getWifiEntrySecurity(result))
            if (isResultOpen && ssid != null) {
                if (items.none { it.key == ssid }) {
                    items.add(ItemizableStore.Item(ssid, ssid))
                }
            }
        }

        return mapOf("wifi_network" to items)
    }

    private fun ScanResult.getSsidString(): String? {
        return wifiSsid?.toString()?.removePrefix("\"")?.removeSuffix("\"")
    }

    companion object {
        const val BASE_KEY = "wifi_details_action_buttons"

        @JvmStatic
        fun getKeyForWifiEntry(wifiKey: String): String {
            return OpaqueKeyCoder(BASE_KEY, CommonKeyParameters.WIFI_KEY_SCHEMA)
                .encode(listOf(wifiKey))
        }
    }
}
