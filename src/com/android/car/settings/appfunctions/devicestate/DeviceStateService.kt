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

import android.app.appfunctions.AppFunction
import android.app.appfunctions.AppFunctionException
import android.app.appfunctions.AppFunctionException.ERROR_FUNCTION_NOT_FOUND
import android.app.appfunctions.AppFunctionService
import android.app.appfunctions.ExecuteAppFunctionRequest
import android.app.appfunctions.ExecuteAppFunctionResponse
import android.car.drivingstate.CarUxRestrictions
import android.content.Context
import android.content.Intent
import android.content.pm.SigningInfo
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.OutcomeReceiver
import android.view.LayoutInflater
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentController
import androidx.fragment.app.FragmentHostCallback
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import com.android.car.settings.R
import com.android.car.settings.common.FragmentHost
import com.android.car.settings.common.Logger
import com.android.car.settings.common.PreferenceController
import com.android.car.settings.common.SettingsFragment
import com.android.car.settings.common.TopLevelPreference
import com.android.car.settings.common.UxRestrictionsProvider
import com.android.car.ui.toolbar.ToolbarController
import kotlin.collections.iterator
import kotlinx.coroutines.runBlocking

interface IdentifiableAppFunction : AppFunction {
    fun getId(): String
}

/** Service that handles all AppFunction execution in CarSettings. */
// TODO(b/500797497) Revisit whether DeviceStateService should instantiate fragments.
open class DeviceStateService :
    AppFunctionService(), Delegate, FragmentHost, UxRestrictionsProvider {

    private companion object {
        val LOG = Logger(DeviceStateService::class.java)
        var topLevelPreferences: List<TopLevelPreference>? = null
        val loadedControllersByKey: HashMap<String, PreferenceController<out Preference>> =
            HashMap()
    }

    private val appFunctionsMap: Map<String, IdentifiableAppFunction> by lazy {
        getAppFunctions().associateBy { it.getId() }
    }

    private val uxRestrictions: CarUxRestrictions =
        CarUxRestrictions.Builder(
                true, // reqOpt
                CarUxRestrictions.UX_RESTRICTIONS_BASELINE,
                0L, // time
            )
            .build()

    private val handler = Handler()
    private val host = ServiceFragmentHost(handler, 0)
    private val fragmentController = FragmentController.createController(host)

    override fun getContext(): Context {
        return this
    }

    override fun onCreate() {
        super.onCreate()
        setTheme(R.style.CarSettingTheme)
        fragmentController.attachHost(null)
        fragmentController.dispatchCreate()
    }

    override fun onDestroy() {
        super.onDestroy()
        fragmentController.dispatchDestroy()
    }

    override fun getTopLevelPreferences(): List<TopLevelPreference> {
        if (topLevelPreferences == null) {
            val manager = PreferenceManager(this)
            val prefScreen = manager.inflateFromResource(this, R.xml.homepage_fragment, null)
            val preferences = mutableListOf<TopLevelPreference>()
            for (i in 0 until prefScreen.preferenceCount) {
                val pref = prefScreen.getPreference(i)
                if (pref is TopLevelPreference) {
                    preferences.add(pref)
                }
            }

            topLevelPreferences = preferences
        }
        return topLevelPreferences!!
    }

    open fun getAppFunctions(): List<IdentifiableAppFunction> {
        return listOf(
            GetUncategorizedDeviceState(this),
            GetDeviceStateMetadata(this),
            SetDeviceState(SetDeviceStateAfType.SET_ITEM, this),
            SetDeviceState(SetDeviceStateAfType.ADJUST_BY_PERCENTAGE, this),
            SetDeviceState(SetDeviceStateAfType.OFFSET_BY_VALUE, this),
        )
    }

    override fun onExecuteFunction(
        request: ExecuteAppFunctionRequest,
        callingPackage: String,
        callingPackageSigningInfo: SigningInfo,
        cancellationSignal: CancellationSignal,
        callback: OutcomeReceiver<ExecuteAppFunctionResponse, AppFunctionException>,
    ) {
        LOG.d("onExecuteFunction: " + request.functionIdentifier)

        val supportedFun = appFunctionsMap[request.functionIdentifier]
        if (supportedFun == null) {
            callback.onError(
                AppFunctionException(
                    ERROR_FUNCTION_NOT_FOUND,
                    "${request.functionIdentifier} not supported.",
                )
            )
            return
        }
        runBlocking { supportedFun.onExecuteAppFunction(request, cancellationSignal, callback) }
    }

    override fun getDeviceStateScreenDataProvider(
        className: String?
    ): DeviceStateScreenDataProvider? {
        val fragManager = host.fragmentManager
        var fragment = fragManager.findFragmentByTag(className)
        if ((fragment == null) && (className != null)) {
            try {
                LOG.d("Creating new fragment instance for: $className")
                fragment = fragManager.fragmentFactory.instantiate(classLoader, className)
                if (fragment is SettingsFragment && fragment is DeviceStateScreenDataProvider) {
                    fragManager.beginTransaction().add(fragment, className).commitNow()
                } else {
                    LOG.e("Not a SettingsFragment and DeviceStateScreenDataProvider: $className")
                    fragment = null
                }
            } catch (e: Exception) {
                LOG.e("Exception instantiating fragment: $className", e)
                return null
            }

            if (fragment != null) {
                val map: Map<String, PreferenceController<out Preference?>> =
                    fragment.preferenceControllersLookup
                for ((key, value) in map) {
                    loadedControllersByKey[key] = value
                }
            }
        }
        return fragment as DeviceStateScreenDataProvider?
    }

    override fun getDeviceStatePreferenceManager(key: String): DeviceStatePreferenceManager? {
        val controller = loadedControllersByKey[key]
        if (
            controller is DeviceStatePreferenceManager &&
                (controller.isReadWrite() or controller.isReadOnly())
        ) {
            return controller
        }
        return null
    }

    override fun launchFragment(fragment: Fragment?) {
        TODO("Not supported")
    }

    override fun goBack() {
        TODO("Not supported")
    }

    override fun showBlockingMessage() {
        TODO("Not supported")
    }

    override fun getToolbar(): ToolbarController? {
        TODO("Not supported")
    }

    override fun getCarUxRestrictions(): CarUxRestrictions {
        return uxRestrictions
    }

    inner class ServiceFragmentHost(handler: Handler, windowAnimations: Int) :
        FragmentHostCallback<DeviceStateService>(
            this@DeviceStateService,
            handler,
            windowAnimations,
        ) {

        override fun onGetHost(): DeviceStateService {
            return this@DeviceStateService
        }

        override fun onGetLayoutInflater(): LayoutInflater {
            val context = this@DeviceStateService
            return LayoutInflater.from(context).cloneInContext(context)
        }

        override fun onShouldSaveFragmentState(fragment: Fragment): Boolean {
            return false
        }

        override fun onStartActivityFromFragment(
            fragment: Fragment,
            intent: Intent,
            requestCode: Int,
            options: Bundle?,
        ) {
            LOG.w("FragmentHost: onStartActivityFromFragment not supported from Service")
        }

        override fun onStartIntentSenderFromFragment(
            fragment: Fragment,
            intent: android.content.IntentSender,
            requestCode: Int,
            fillInIntent: Intent?,
            flagsMask: Int,
            flagsValues: Int,
            extraFlags: Int,
            options: Bundle?,
        ) {
            LOG.w("FragmentHost: onStartIntentSenderFromFragment not supported from Service")
        }

        override fun onRequestPermissionsFromFragment(
            fragment: Fragment,
            permissions: Array<String>,
            requestCode: Int,
        ) {
            LOG.w("FragmentHost: onRequestPermissionsFromFragment not supported from Service")
        }

        override fun onShouldShowRequestPermissionRationale(permission: String): Boolean {
            return false
        }

        override fun onHasWindowAnimations(): Boolean {
            return false
        }

        override fun onGetWindowAnimations(): Int {
            return 0
        }

        override fun onFindViewById(id: Int): View? {
            return null // No View hierarchy in the Service
        }

        override fun onHasView(): Boolean {
            return false
        }
    }
}
