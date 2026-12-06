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

import android.app.Activity
import android.content.Intent
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.os.Bundle
import com.android.car.settings.activityembedding.ActivityEmbeddingUtils
import com.android.car.settings.common.Logger
import com.android.car.settings.common.SubSettingsActivity
import com.android.car.settings.deeplink.DeepLinkHomepageActivity
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry

/**
 * A generic entry point into the Car Settings app that launches a settings screen
 * via Intent trampolining.
 *
 * For now, it only supports launching settings screens via screen_key extra. In the
 * future it will also support other types of Intents.
 */
open class SettingsLaunchpadActivity : Activity() {
    private val logger = Logger(SettingsLaunchpadActivity::class.java)
    private val securityPolicy = SettingsTrampolineSecurityPolicy()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (isFinishing) return

        try {
            val launchedUid = getLaunchedFromUid()
            logger.d("onCreate: launchedUid=$launchedUid")

            if (!securityPolicy.checkCallerPermission(this, launchedUid)) {
                logger.w("Permission check failed for caller UID: $launchedUid")
                return
            }

            processIntentAndLaunch()
        } catch (e: Exception) {
            logger.e("Error in SettingsLaunchpadActivity#onCreate", e)
        } finally {
            finish()
        }
    }

    private fun processIntentAndLaunch() {
        val screenKey = intent.getStringExtra(EXTRA_SCREEN_KEY)
        if (screenKey.isNullOrEmpty()) {
            logger.e("Required extra '$EXTRA_SCREEN_KEY' is missing or empty.")
            return
        }

        val registry = PreferenceScreenRegistry.getInstance(applicationContext)
        val exportedScreen = registry.getExportedScreen(screenKey)

        if (exportedScreen == null) {
            logger.e("Cannot find exported PreferenceScreen for key: $screenKey")
            return
        }

        val fragmentClass = exportedScreen.getFragmentClass()
        if (fragmentClass == null) {
            logger.e("Fragment class is null for screen key: $screenKey")
            return
        }

        logger.d("Launching Fragment: ${fragmentClass.name} for key: $screenKey")

        val fragmentArgs = Bundle()
        intent.extras?.let { extras ->
            if (extras.containsKey(Intent.EXTRA_USER_ID)) {
                fragmentArgs.putInt(Intent.EXTRA_USER_ID, extras.getInt(Intent.EXTRA_USER_ID))
            }
        }

        val targetIntent = Intent(this, SubSettingsActivity::class.java).apply {
            putExtra(SubSettingsActivity.KEY_SUB_SETTINGS_FRAGMENT, fragmentClass.name)
            if (!fragmentArgs.isEmpty) {
                putExtra(SubSettingsActivity.KEY_SUB_SETTINGS_FRAGMENT_ARGS, fragmentArgs)
            }
        }

        try {
            if (ActivityEmbeddingUtils.isEmbeddingActivityEnabled(this)) {
                logger.d(
                    "Activity Embedding is enabled. Trampolining via " +
                        "DeepLinkHomepageActivity for dual pane."
                )
                val deepLinkIntent = DeepLinkHomepageActivity
                    .convertToDeepLinkHomepageIntent(targetIntent)
                startActivity(deepLinkIntent)
            } else {
                targetIntent.addFlags(FLAG_ACTIVITY_NEW_TASK)
                startActivity(targetIntent)
            }
        } catch (e: Exception) {
            logger.e("Failed to launch target for Fragment: ${fragmentClass.name}", e)
        }
    }

    companion object {
        /** The unique identifier for the target screen (Required). */
        const val EXTRA_SCREEN_KEY = "screen_key"

        /** The Intent action handled by this Activity. */
        const val ACTION_LAUNCH_SETTINGS_PAGES =
            "com.android.car.settings.action.LAUNCH_SETTINGS_PAGES"

        /**
         * Helper utility to construct a properly formatted Intent URI for a given screen key
         * to use for SettingsLaunchpadActivity.
         */
        @JvmStatic
        fun createIntentUri(screenKey: String): String {
            return "intent:#Intent;action=$ACTION_LAUNCH_SETTINGS_PAGES;" +
                "S.screen_key=$screenKey;end"
        }
    }
}
