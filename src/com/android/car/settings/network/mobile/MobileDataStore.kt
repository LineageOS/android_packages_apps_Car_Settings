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

package com.android.car.settings.network.mobile

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import com.android.car.settings.common.Logger
import com.android.car.settings.network.NetworkUtils
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * KeyValueStore implementation for Mobile Data toggle state.
 */
class MobileDataStore(private val context: Context) :
    AbstractKeyedDataObservable<String>(), KeyValueStore {

    private val handler = Handler(Looper.getMainLooper())
    private val contentObserver = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            super.onChange(selfChange, uri)
            logger.d("ContentObserver.onChange, uri=$uri")
            notifyChange(KEY, PreferenceChangeReason.VALUE)
        }
    }

    private var registeredSubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID
    private var isObserving = false

    var subId: Int = SubscriptionManager.INVALID_SUBSCRIPTION_ID
        set(value) {
            if (field != value) {
                field = value
                if (isObserving) {
                    updateContentObserver()
                }
            }
        }

    private val activeSubId: Int
        get() = if (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
            subId
        } else {
            SubscriptionManager.getDefaultDataSubscriptionId()
        }

    private val telephonyManager: TelephonyManager?
        get() {
            val sub = activeSubId
            return if (sub != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                context.getSystemService(TelephonyManager::class.java)?.createForSubscriptionId(sub)
            } else {
                context.getSystemService(TelephonyManager::class.java)
            }
        }

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (key != KEY) return null
        val tm = telephonyManager ?: return valueType.cast(false)
        return valueType.cast(tm.isDataEnabled)
    }

    override fun contains(key: String): Boolean = key == KEY

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        if (key != KEY) {
            logger.e("invalid key! key=$key")
            return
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
        setMobileDataEnabled(value, disableOtherSubscriptions = false)
    }

    /**
     * Sets mobile data enabled status.
     */
    fun setMobileDataEnabled(enabled: Boolean, disableOtherSubscriptions: Boolean) {
        val targetSubId = activeSubId
        if (targetSubId == SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
            logger.e("Invalid subscription ID, cannot set mobile data")
            return
        }
        if (context.getSystemService(TelephonyManager::class.java) == null) {
            logger.e("TelephonyManager is null, cannot set mobile data")
            return
        }
        logger.d(
            "setMobileDataEnabled enabled=$enabled, " +
                    "disableOthers=$disableOtherSubscriptions, subId=$targetSubId"
        )
        NetworkUtils.setMobileDataEnabled(context, targetSubId, enabled, disableOtherSubscriptions)
        notifyChange(KEY, PreferenceChangeReason.VALUE)
    }

    override fun onFirstObserverAdded() {
        isObserving = true
        updateContentObserver()
    }

    override fun onLastObserverRemoved() {
        isObserving = false
        context.contentResolver.unregisterContentObserver(contentObserver)
        registeredSubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID
    }

    private fun updateContentObserver() {
        val targetSubId = activeSubId
        if (targetSubId == registeredSubId) return

        if (registeredSubId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
            context.contentResolver.unregisterContentObserver(contentObserver)
        }

        if (targetSubId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
            val uri = getObservableUri(targetSubId)
            context.contentResolver.registerContentObserver(uri, false, contentObserver)
            registeredSubId = targetSubId
            logger.d("Registered ContentObserver for subId $targetSubId, uri $uri")
        } else {
            registeredSubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID
        }
    }

    private fun getObservableUri(subId: Int): Uri {
        var uri = Settings.Global.getUriFor(Settings.Global.MOBILE_DATA)
        val tm = context.getSystemService(TelephonyManager::class.java)
        if (tm != null && tm.simCount != 1) {
            uri = Settings.Global.getUriFor(Settings.Global.MOBILE_DATA + subId)
        }
        return uri
    }

    companion object {
        private val logger = Logger(MobileDataStore::class.java)
        const val KEY = "mobile_data_toggle"
    }
}
