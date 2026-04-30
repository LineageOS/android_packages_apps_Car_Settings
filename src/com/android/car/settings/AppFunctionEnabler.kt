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

import android.app.appfunctions.AppFunctionManager
import android.app.appfunctions.AppFunctionMetadata
import android.app.appfunctions.AppFunctionName
import android.app.appfunctions.AppFunctionObservation
import android.app.appfunctions.AppFunctionObserver
import android.app.appfunctions.AppFunctionSearchSpec
import android.content.Context
import android.os.OutcomeReceiver
import androidx.annotation.GuardedBy
import androidx.annotation.VisibleForTesting
import com.android.car.settings.CarSettingsApplication.CAR_SETTINGS_PACKAGE_NAME
import com.android.car.settings.common.Logger
import java.util.concurrent.Executor
import java.util.concurrent.Executors

/**
 * Utility object to handle enabling CarSettings AppFunctions when the feature flag is on.
 *
 * Threading Model:
 * - AppFunctionManager system APIs are asynchronous and operate via remote Binder IPC.
 * - We pass a single-threaded background executor to receive and serialize
 *   all asynchronous system callbacks.
 * - Most enabler state mutations and loop submissions are thread-confined
 *   to this single background worker.
 * - A private synchronization lock fortifies all shared variable state transitions, safeguarding
 *   atomicity against potential future executor pool modifications.
 *
 * Search Finite State Machine (FSM) Transitions:
 * [IDLE]           -- (external/hook trigger) -> [SEARCHING] (triggers IPC query)
 * [SEARCHING]      -- (concurrent trigger) ----> [SEARCH_PENDING] (marks follow-up required)
 * [SEARCHING]      -- (search returns empty) --> [IDLE] (resets to idle, loops end)
 * [SEARCHING]      -- (search returns non-empty) -> [COMPLETED] (immediate bootstrap completion)
 * [SEARCH_PENDING] -- (search returns empty) --> [SEARCHING] (direct follow-up query bypass)
 * [COMPLETED]      -- (terminal state) --------> Short-circuits all future queries as no-ops.
 */
object AppFunctionEnabler {

    private val LOG = Logger(AppFunctionEnabler::class.java)

    private val BACKGROUND_EXECUTOR: Executor = Executors.newSingleThreadExecutor()

    private val lock = Any()

    private enum class SearchState {
        IDLE, // No active search query.
        SEARCHING, // Search Binder IPC query in flight.
        SEARCH_PENDING, // Search query in flight, but an immediate follow-up is required next.
        COMPLETED // Terminal state: Bootstrapping successful, observer torn down.
    }

    @GuardedBy("lock")
    private var searchState = SearchState.IDLE

    @GuardedBy("lock")
    private var observation: AppFunctionObservation? = null

    /**
     * Enables all AppFunctions associated with CarSettings.
     *
     * Note: Callers should check appropriate feature flags before invoking this method.
     */
    @JvmStatic
    fun enableAppFunctions(context: Context) {
        LOG.d("enableAppFunctions called")
        BACKGROUND_EXECUTOR.execute {
            val appFunctionManager = context.getSystemService(AppFunctionManager::class.java)
            if (appFunctionManager == null) {
                LOG.w("AppFunctionManager not found, cannot enable app functions")
                return@execute
            }

            registerObserver(appFunctionManager)

            try {
                enableAllAppFunctions(appFunctionManager)
            } catch (e: Exception) {
                LOG.e("Error enabling app functions initially: ${e.message}", e)
            }
        }
    }

    private fun registerObserver(appFunctionManager: AppFunctionManager) {
        synchronized(lock) {
            if (searchState == SearchState.COMPLETED || observation != null) {
                return
            }

            try {
                val observer = object : AppFunctionObserver {
                    /** Triggers search and enabling when AppFunction metadata changes. */
                    override fun onAppFunctionMetadataChanged(packageNames: Set<String>) {
                        if (packageNames.contains(CAR_SETTINGS_PACKAGE_NAME)) {
                            LOG.d("onAppFunctionMetadataChanged received for CarSettings")
                            BACKGROUND_EXECUTOR.execute {
                                enableAllAppFunctions(appFunctionManager)
                            }
                        }
                    }

                    /** Ignored as runtime state changes do not require re-enabling. */
                    override fun onAppFunctionStatesChanged(
                        changedFunctions: Set<AppFunctionName>
                    ) {}
                }

                observation = appFunctionManager.observeAppFunctions(BACKGROUND_EXECUTOR, observer)
                LOG.d("AppFunctionObserver successfully registered")
            } catch (e: Exception) {
                LOG.e("Error observing app functions to enable: ${e.message}", e)
            }
        }
    }

    /**
     * Public/Observer entry point. Evaluates finite state checks under lock to throttle
     * concurrent calls.
     */
    private fun enableAllAppFunctions(appFunctionManager: AppFunctionManager) {
        synchronized(lock) {
            when (searchState) {
                SearchState.COMPLETED -> {
                    LOG.d("AppFunctionEnabler is in COMPLETED terminal state. Skipping search.")
                    return
                }
                SearchState.IDLE -> searchState = SearchState.SEARCHING
                SearchState.SEARCHING -> {
                    searchState = SearchState.SEARCH_PENDING
                    LOG.d("Search in flight. Marked follow-up search as pending.")
                    return
                }
                SearchState.SEARCH_PENDING -> return
            }
        }

        performSearch(appFunctionManager)
    }

    /**
     * Core internal worker method. Encapsulates the actual asynchronous
     * search Binder IPC invocation.
     * Precondition: Executed exclusively while [searchState] is [SearchState.SEARCHING].
     */
    private fun performSearch(appFunctionManager: AppFunctionManager) {
        try {
            val searchSpec = AppFunctionSearchSpec.Builder()
                .setPackageNames(setOf(CAR_SETTINGS_PACKAGE_NAME))
                .build()

            LOG.d("Searching for CarSettings app functions...")
            appFunctionManager.searchAppFunctions(
                searchSpec,
                BACKGROUND_EXECUTOR,
                createSearchReceiver(appFunctionManager)
            )
        } catch (e: Exception) {
            LOG.e("Error searching for app functions to enable: ${e.message}", e)
            synchronized(lock) {
                if (searchState != SearchState.COMPLETED) {
                    searchState = SearchState.IDLE
                }
            }
        }
    }

    /**
     * Named factory for the search OutcomeReceiver. Implements the immediate finalization policy.
     */
    private fun createSearchReceiver(
        appFunctionManager: AppFunctionManager
    ): OutcomeReceiver<List<AppFunctionMetadata>, Exception> =
        object : OutcomeReceiver<List<AppFunctionMetadata>, Exception> {
            override fun onResult(functions: List<AppFunctionMetadata>) {
                LOG.d("Found ${functions.size} app functions to enable")

                var triggerFollowUp = false
                var isBootstrapSuccessful = false

                synchronized(lock) {
                    if (functions.isNotEmpty()) {
                        // Transition to terminal COMPLETED state immediately
                        // upon finding functions.
                        searchState = SearchState.COMPLETED
                        isBootstrapSuccessful = true
                    } else {
                        // Standard follow-up triggers apply ONLY if the current
                        // search returned empty.
                        if (searchState == SearchState.SEARCH_PENDING) {
                            searchState = SearchState.SEARCHING
                            triggerFollowUp = true
                        } else if (searchState != SearchState.COMPLETED) {
                            searchState = SearchState.IDLE
                        }
                    }
                }

                if (isBootstrapSuccessful) {
                    LOG.d("Functions discovered. Finalizing bootstrapping immediately.")
                    tearDownObservation()
                    enableAppFunctionsBatch(functions, appFunctionManager)
                    return // Short-circuit and abort, bypassing any pending follow-up tasks.
                }

                if (triggerFollowUp) {
                    LOG.d("Executing pending follow-up search cycle directly...")
                    BACKGROUND_EXECUTOR.execute { performSearch(appFunctionManager) }
                }
            }

            override fun onError(error: Exception) {
                LOG.e("Failed to search app functions: ${error.message}", error)
                synchronized(lock) {
                    // Apply direct fallback transition on errors to maintain enabler resilience.
                    if (searchState == SearchState.SEARCH_PENDING) {
                        searchState = SearchState.SEARCHING
                        BACKGROUND_EXECUTOR.execute { performSearch(appFunctionManager) }
                    } else if (searchState != SearchState.COMPLETED) {
                        searchState = SearchState.IDLE
                    }
                }
            }
        }

    private fun enableAppFunctionsBatch(
        functions: List<AppFunctionMetadata>,
        manager: AppFunctionManager
    ) {
        LOG.d("Scheduling enabling tasks for a batch of ${functions.size} functions")
        for (function in functions) {
            val functionIdentifier = function.name.functionIdentifier
            BACKGROUND_EXECUTOR.execute {
                enableAppFunction(manager, functionIdentifier)
            }
        }
    }

    /**
     * Invokes the system API to enable an individual app function.
     */
    private fun enableAppFunction(manager: AppFunctionManager, functionIdentifier: String) {
        LOG.d("Calling setAppFunctionEnabled for: $functionIdentifier")
        manager.setAppFunctionEnabled(
            functionIdentifier,
            AppFunctionManager.APP_FUNCTION_STATE_ENABLED,
            BACKGROUND_EXECUTOR,
            object : OutcomeReceiver<Void, Exception> {
                override fun onResult(result: Void?) {
                    LOG.d("Successfully enabled app function: $functionIdentifier")
                }

                override fun onError(error: Exception) {
                    LOG.e(
                        "Failed to enable app function: $functionIdentifier, " +
                            "error: ${error.message}",
                        error
                    )
                }
            }
        )
    }

    private fun tearDownObservation() {
        val obs = synchronized(lock) {
            val temp = observation
            observation = null
            temp
        }

        if (obs != null) {
            try {
                obs.cancel()
                LOG.d("Observation cancelled successfully. Bootstrap completed.")
            } catch (e: Exception) {
                LOG.e("Error cancelling observation: ${e.message}", e)
            }
        }
    }

    // Synchronized getters and setters for testing.

    @VisibleForTesting
    fun isEnablingForTesting(): Boolean {
        return synchronized(lock) {
            searchState == SearchState.SEARCHING || searchState == SearchState.SEARCH_PENDING
        }
    }

    @VisibleForTesting
    fun isCompletedForTesting(): Boolean {
        return synchronized(lock) { searchState == SearchState.COMPLETED }
    }

    @VisibleForTesting
    fun getObservationForTesting(): AppFunctionObservation? {
        return synchronized(lock) { observation }
    }

    @VisibleForTesting
    fun resetForTesting() {
        tearDownObservation()
        synchronized(lock) {
            searchState = SearchState.IDLE
        }
    }

    @VisibleForTesting
    fun waitForExecutorToIdleForTesting() {
        val latch = java.util.concurrent.CountDownLatch(1)
        BACKGROUND_EXECUTOR.execute {
            latch.countDown()
        }
        latch.await(2, java.util.concurrent.TimeUnit.SECONDS)
    }
}
