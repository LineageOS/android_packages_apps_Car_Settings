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
import com.android.car.settings.R
import com.android.car.settings.network.MobileNetworkFragment
import com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreen
import com.android.car.settings.preferenceservice.preferencescreen.ScreenCategory

/**
 * PreferenceScreen implementation for Mobile Network.
 */
class MobileNetworkScreen(context: Context) : PreferenceScreen(context) {

    init {
        registerPreference(MobileDataTogglePreference(context))
        registerPreference(RoamingTogglePreference(context))
    }

    override fun getFragmentClass(): Class<*> = MobileNetworkFragment::class.java

    override fun getScreenKeyIdRes(): Int = R.id.psk_mobile_network

    override fun getScreenKeyStringRes(): Int = R.string.psk_mobile_network

    override fun getTitleStringRes(): Int = R.string.mobile_network_settings

    override fun getScreenCategory(): ScreenCategory = ScreenCategory.NETWORK
}
