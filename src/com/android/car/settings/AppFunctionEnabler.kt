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

package com.android.car.settings

import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.AppFunctionSearchSpec
import androidx.appfunctions.metadata.AppFunctionMetadata
import com.android.car.settings.CarSettingsApplication.CAR_SETTINGS_PACKAGE_NAME
import com.android.car.settings.common.Logger
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Utility object to handle enabling CarSettings AppFunctions when the feature flag is on.
 */
object AppFunctionEnabler {

    private val LOG = Logger(AppFunctionEnabler::class.java)

    private val lock = Any()
    private var isCompleted = false

    private var executor: ExecutorService = Executors.newSingleThreadExecutor()
    private var coroutineContext: CoroutineContext = executor.asCoroutineDispatcher()
    private var scopeJob = SupervisorJob()
    private var coroutineScope: CoroutineScope = CoroutineScope(coroutineContext + scopeJob)

    private var activeJob: Job? = null

    private var appFunctionManagerProvider: (Context) -> AppFunctionManager? = {
        AppFunctionManager.getInstance(it)
    }

    /**
     * Enables all AppFunctions associated with CarSettings.
     *
     * Note: Callers should check appropriate feature flags before invoking this method.
     */
    @JvmStatic
    fun enableAppFunctions(context: Context) {
        LOG.d("enableAppFunctions called")
        val appFunctionManager = appFunctionManagerProvider(context)
        if (appFunctionManager == null) {
            LOG.w("AppFunctionManager not found, cannot enable app functions")
            return
        }

        val searchSpec = AppFunctionSearchSpec(packageNames = setOf(CAR_SETTINGS_PACKAGE_NAME))

        synchronized(lock) {
            if (isCompleted || activeJob?.isActive == true) {
                LOG.d("Already enabling or completed. Skipping.")
                return
            }

            activeJob = coroutineScope.launch {
                try {
                    LOG.d("Observing CarSettings app functions...")
                    val functions = appFunctionManager.observeAppFunctions(searchSpec)
                        .map { packages -> packages.flatMap { it.appFunctions } }
                        .filter { it.isNotEmpty() }
                        .first()

                    LOG.d("Found ${functions.size} app functions to enable")
                    enableAppFunctionsSequential(functions, appFunctionManager)
                    synchronized(lock) {
                        isCompleted = true
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    LOG.e("Error enabling app functions: ${e.message}", e)
                }
            }
        }
    }

    private suspend fun enableAppFunctionsSequential(
        functions: List<AppFunctionMetadata>,
        manager: AppFunctionManager
    ) {
        for ((index, function) in functions.withIndex()) {
            val functionIdentifier = function.id
            LOG.d("Enabling sequentially: $functionIdentifier (${index + 1}/${functions.size})")
            try {
                manager.setAppFunctionEnabled(
                    functionIdentifier,
                    AppFunctionManager.APP_FUNCTION_STATE_ENABLED
                )
                LOG.d("Successfully enabled app function sequentially: $functionIdentifier")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LOG.e(
                    "Failed to enable app function: $functionIdentifier, " +
                        "error: ${e.message}",
                    e
                )
            }
        }
        LOG.d("Finished enabling all ${functions.size} functions sequentially.")
    }

    @VisibleForTesting
    fun isEnablingForTesting(): Boolean {
        return synchronized(lock) { activeJob?.isActive == true }
    }

    @VisibleForTesting
    fun isCompletedForTesting(): Boolean {
        return synchronized(lock) { isCompleted }
    }

    @VisibleForTesting
    fun resetForTesting() {
        synchronized(lock) {
            isCompleted = false
            activeJob = null
            scopeJob.cancel()
            executor.shutdown()

            executor = Executors.newSingleThreadExecutor()
            coroutineContext = executor.asCoroutineDispatcher()
            scopeJob = SupervisorJob()
            coroutineScope = CoroutineScope(coroutineContext + scopeJob)
            appFunctionManagerProvider = { AppFunctionManager.getInstance(it) }
        }
    }

    @VisibleForTesting
    fun setCoroutineContextForTesting(context: CoroutineContext) {
        synchronized(lock) {
            coroutineContext = context
            scopeJob = SupervisorJob()
            coroutineScope = CoroutineScope(coroutineContext + scopeJob)
        }
    }

    @VisibleForTesting
    fun setAppFunctionManagerProviderForTesting(provider: (Context) -> AppFunctionManager?) {
        appFunctionManagerProvider = provider
    }
}
