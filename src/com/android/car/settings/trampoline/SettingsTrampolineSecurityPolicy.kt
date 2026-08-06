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

package com.android.car.settings.trampoline

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import androidx.annotation.VisibleForTesting
import com.android.car.settings.common.Logger

/**
 * The main security policy handler for any class that needs to process external
 * Intent trampolines such as  [SettingsLaunchpadActivity].
 * The class should remain lifecycle-independent to allow for testings in different device
 * configurations, including deviceless or host side scenarios.
 */
open class SettingsTrampolineSecurityPolicy {

    private val logger = Logger(SettingsTrampolineSecurityPolicy::class.java)

    /**
     * Verifies that the caller is either internal, adb shell, or holds the
     * required trusted system permission.
     */
    open fun checkCallerPermission(context: Context, uid: Int): Boolean {
        // Always allow access if caller is the Settings app itself
        if (uid == Process.myUid()) {
            return true
        }

        // Allow root or shell access ONLY on builds that are in development.
        if (isDebuggableBuild() && (uid == 0 || uid == Process.SHELL_UID)) {
            logger.d("Allowing invocation from adb shell (UID: $uid) on debuggable build")
            return true
        }

        return TRUSTED_SCREEN_BYPASS_PERMISSIONS.any { permission ->
            // pid is passed as -1 because it is ignored for system permission checks
            val permissionStatus = context.checkPermission(permission, -1, uid)
            permissionStatus == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Checks if the current OS build is debuggable (e.g. eng or userdebug). Moved to
     * method because build flags are static OS platform properties.
     */
    @VisibleForTesting
    open fun isDebuggableBuild(): Boolean {
        return Build.IS_DEBUGGABLE
    }

    companion object {
        /**
         * The caller must hold at least one of these system permissions to trampoline via the
         * entry point.
         */
        private val TRUSTED_SCREEN_BYPASS_PERMISSIONS = listOf(
            Manifest.permission.EXECUTE_APP_FUNCTIONS
        )
    }
}
