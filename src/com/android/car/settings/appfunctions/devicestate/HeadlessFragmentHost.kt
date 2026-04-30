/*
 * Copyright 2026 The Android Open Source Project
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

package com.android.car.settings.appfunctions.devicestate

import android.car.drivingstate.CarUxRestrictions
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentController
import androidx.fragment.app.FragmentHostCallback
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import com.android.car.settings.R
import com.android.car.settings.common.DeviceStateMetadataProvider
import com.android.car.settings.common.FragmentHost
import com.android.car.settings.common.Logger
import com.android.car.settings.common.PreferenceController
import com.android.car.settings.common.PreferenceValueModifier
import com.android.car.settings.common.SettingsFragment
import com.android.car.settings.common.TopLevelPreference
import com.android.car.settings.common.UxRestrictionsProvider
import com.android.car.ui.toolbar.ToolbarController

/**
 * Encapsulates the infrastructure for hosting CarSettings fragments headlessly.
 * This class handles fragment lifecycles, UI restriction providers, and controller discovery.
 */
class HeadlessFragmentHost(
    private val context: Context
) : ContextWrapper(context), AppFunctionHost, FragmentHost, UxRestrictionsProvider {

    private companion object {
        val LOG = Logger(HeadlessFragmentHost::class.java)
    }

    private val uxRestrictions: CarUxRestrictions =
        CarUxRestrictions.Builder(true, CarUxRestrictions.UX_RESTRICTIONS_BASELINE, 0L).build()

    private val handler = Handler(Looper.getMainLooper())
    private val hostCallback = ServiceFragmentHost(this, handler)
    private val fragmentController = FragmentController.createController(hostCallback).apply {
        attachHost(null)
        dispatchCreate()
    }

    private val loadedControllersByKey = HashMap<String, PreferenceController<out Preference>>()
    private var topLevelPreferences: List<TopLevelPreference>? = null

    init {
        context.setTheme(R.style.CarSettingTheme)
    }

    override fun getContext(): Context = context

    override fun getDeviceStateMetadataProvider(
        className: String?
    ): DeviceStateMetadataProvider? {
        val fragManager = hostCallback.fragmentManager
        var fragment = fragManager.findFragmentByTag(className)

        if (fragment == null && className != null) {
            try {
                fragment = fragManager.fragmentFactory.instantiate(context.classLoader, className)
                if (fragment is SettingsFragment && fragment is DeviceStateMetadataProvider) {
                    fragManager.beginTransaction().add(fragment, className).commitNow()
                } else {
                    LOG.e("Not a compatible fragment: $className")
                    fragment = null
                }
            } catch (e: Exception) {
                LOG.e("Failed to instantiate fragment: $className", e)
                return null
            }

            fragment?.let {
                val controllers = (it as SettingsFragment).preferenceControllersLookup
                for ((key, controller) in controllers) {
                    loadedControllersByKey[key] = controller
                }
            }
        }
        return fragment as? DeviceStateMetadataProvider
    }

    override fun getTopLevelPreferences(): List<TopLevelPreference> {
        if (topLevelPreferences == null) {
            val manager = PreferenceManager(context)
            val prefScreen = manager.inflateFromResource(context, R.xml.homepage_fragment, null)
            val preferences = mutableListOf<TopLevelPreference>()
            for (i in 0 until prefScreen.preferenceCount) {
                val pref = prefScreen.getPreference(i)
                if (pref is TopLevelPreference) preferences.add(pref)
            }
            topLevelPreferences = preferences
        }
        return topLevelPreferences!!
    }

    override fun getPreferenceValueModifier(key: String): PreferenceValueModifier? {
        return loadedControllersByKey[key] as? PreferenceValueModifier
    }

    // FragmentHost & UxRestrictionsProvider Implementations

    override fun launchFragment(fragment: Fragment?) {}
    override fun goBack() {}
    override fun showBlockingMessage() {}
    override fun getToolbar(): ToolbarController? = null
    override fun getCarUxRestrictions(): CarUxRestrictions = uxRestrictions

    private inner class ServiceFragmentHost(context: Context, handler: Handler) :
        FragmentHostCallback<HeadlessFragmentHost>(context, handler, 0) {
        override fun onGetHost() = this@HeadlessFragmentHost
        override fun onGetLayoutInflater() = LayoutInflater.from(context).cloneInContext(context)
        override fun onShouldSaveFragmentState(fragment: Fragment) = false
        override fun onFindViewById(id: Int): View? = null
        override fun onHasView() = false
        override fun onStartActivityFromFragment(f: Fragment, i: Intent, r: Int, b: Bundle?) {}
    }
}
