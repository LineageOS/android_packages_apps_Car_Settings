/*
 * Copyright (C) 2025 The Android Open Source Project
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
package com.android.car.settings.applications.appinfo

import android.app.AppInteractionManager
import android.car.drivingstate.CarUxRestrictions
import android.content.Context
import com.android.car.settings.common.FragmentController

/**
 * Manages a preference that links to the app interaction access screen for a specific agent app.
 *
 * The preference's visibility is conditional. It will only be shown if the necessary feature
 * flags are enabled and the target application is recognized as a valid agent by the
 * [AppInteractionManager].
 *
 * @param context The context to use for system services and launching activities.
 * @param preferenceKey The key of the preference this controller manages.
 * @param fragmentController The controller for the parent fragment.
 * @param uxRestrictions Determines if the preference is actionable based on driving state.
 * @param appInteractionManager The system service used to validate agent applications.
 */
class AgentAppFunctionAccessPreferenceController @JvmOverloads constructor(
    context: Context,
    preferenceKey: String,
    fragmentController: FragmentController,
    uxRestrictions: CarUxRestrictions,
    appInteractionManager: AppInteractionManager? =
        context.getSystemService(AppInteractionManager::class.java)
) : BaseAppFunctionAccessPreferenceController(
    context,
    preferenceKey,
    fragmentController,
    uxRestrictions,
    appInteractionManager
) {
    override val action: String = AppInteractionManager.ACTION_MANAGE_AGENT_APP_INTERACTION_ACCESS

    override fun isValidPackage(packageName: String): Boolean {
        return appInteractionManager?.agentPackageNames?.contains(packageName) ?: false
    }
}
