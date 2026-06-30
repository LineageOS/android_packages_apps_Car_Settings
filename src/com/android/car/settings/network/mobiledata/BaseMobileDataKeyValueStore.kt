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

package com.android.car.settings.network.mobiledata

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import com.android.car.settings.common.Logger
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * Base KeyValueStore implementation for mobile data related settings.
 */
abstract class BaseMobileDataKeyValueStore(
    protected val context: Context,
    protected val key: String,
    private val settingUriKey: String
) : AbstractKeyedDataObservable<String>(), KeyValueStore {

    private val handler = Handler(Looper.getMainLooper())
    private val contentObserver = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            super.onChange(selfChange, uri)
            logger.d("ContentObserver.onChange, uri=$uri")
            notifyChange(key, PreferenceChangeReason.VALUE)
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

    protected val activeSubId: Int
        get() = if (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
            subId
        } else {
            SubscriptionManager.getDefaultDataSubscriptionId()
        }

    protected val telephonyManager: TelephonyManager?
        get() {
            val sub = activeSubId
            return if (sub != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                context.getSystemService(TelephonyManager::class.java)?.createForSubscriptionId(sub)
            } else {
                context.getSystemService(TelephonyManager::class.java)
            }
        }

    override fun contains(key: String): Boolean = key == this.key

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (key != this.key) return null
        val tm = telephonyManager ?: return valueType.cast(false)
        return valueType.cast(getStoreValue(tm))
    }

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        if (key != this.key) {
            logger.e("invalid key! key=$key")
            return
        }
        if (value == null) {
            throw IllegalArgumentException("Value cannot be null")
        }
        if (value !is Boolean) {
            throw IllegalArgumentException(
                "Invalid value type: ${valueType.name}. Expected Boolean."
            )
        }
        setStoreValue(value)
    }

    abstract fun getStoreValue(tm: TelephonyManager): Boolean

    abstract fun setStoreValue(enabled: Boolean)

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
        var uri = Settings.Global.getUriFor(settingUriKey)
        val tm = context.getSystemService(TelephonyManager::class.java)
        if (tm != null && tm.simCount != 1) {
            uri = Settings.Global.getUriFor(settingUriKey + subId)
        }
        return uri
    }

    companion object {
        private val logger = Logger(BaseMobileDataKeyValueStore::class.java)
    }
}
