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
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import com.android.car.settings.common.Logger
import com.android.car.settings.network.NetworkUtils
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * KeyValueStore implementation for Mobile Data toggle state.
 */
class MobileDataStore(context: Context) :
    BaseMobileDataKeyValueStore(context, KEY, Settings.Global.MOBILE_DATA) {

    override fun getStoreValue(tm: TelephonyManager): Boolean {
        return tm.isDataEnabled
    }

    override fun setStoreValue(enabled: Boolean) {
        setMobileDataEnabled(enabled, disableOtherSubscriptions = false)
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

    companion object {
        private val logger = Logger(MobileDataStore::class.java)
        const val KEY = "mobile_data_toggle"
    }
}
