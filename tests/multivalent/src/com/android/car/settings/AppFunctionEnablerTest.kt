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
import android.content.Context
import android.os.OutcomeReceiver
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.dx.mockito.inline.extended.ExtendedMockito
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.timeout
import org.mockito.Mockito.verify
import org.mockito.MockitoSession
import org.mockito.quality.Strictness

@RunWith(AndroidJUnit4::class)
class AppFunctionEnablerTest {

    private var mockitoSession: MockitoSession? = null

    @Mock
    private lateinit var mockContext: Context

    @Mock
    private lateinit var mockAppFunctionManager: AppFunctionManager

    @Mock
    private lateinit var mockObservation: AppFunctionObservation

    @Before
    fun setUp() {
        mockitoSession = ExtendedMockito.mockitoSession()
            .initMocks(this)
            .strictness(Strictness.LENIENT)
            .startMocking()

        Mockito.`when`(mockContext.getSystemService(AppFunctionManager::class.java))
            .thenReturn(mockAppFunctionManager)

        Mockito.`when`(mockAppFunctionManager.observeAppFunctions(any(), any()))
            .thenReturn(mockObservation)
    }

    @After
    fun tearDown() {
        AppFunctionEnabler.resetForTesting()
        mockitoSession?.finishMocking()
        mockitoSession = null
    }

    /**
     * Checks that [enableAppFunctions] registers the observer and triggers initial search.
     */
    @Test
    fun enableAppFunctions_registersObserverAndSearches() {
        AppFunctionEnabler.enableAppFunctions(mockContext)

        verify(mockAppFunctionManager, timeout(1000)).observeAppFunctions(any(), any())
        verify(mockAppFunctionManager, timeout(1000)).searchAppFunctions(any(), any(), any())
    }

    /**
     * Checks that [enableAppFunctions] does not crash when AppFunctionManager is not available.
     */
    @Test
    fun enableAppFunctions_nullManager_doesNotCrash() {
        Mockito.`when`(
            mockContext.getSystemService(AppFunctionManager::class.java)
        ).thenReturn(null)

        AppFunctionEnabler.enableAppFunctions(mockContext)

        AppFunctionEnabler.waitForExecutorToIdleForTesting()

        assertThat(AppFunctionEnabler.isEnablingForTesting()).isFalse()
        assertThat(AppFunctionEnabler.isCompletedForTesting()).isFalse()
        assertThat(AppFunctionEnabler.getObservationForTesting()).isNull()
    }

    /**
     * Checks that observer metadata changes trigger a new search.
     */
    @Test
    fun onAppFunctionMetadataChanged_triggersSearch() {
        doAnswer { invocation ->
            val receiver: OutcomeReceiver<List<AppFunctionMetadata>, Exception> =
                invocation.getArgument(2)
            receiver.onResult(emptyList())
            null
        }.`when`(mockAppFunctionManager).searchAppFunctions(any(), any(), any())

        val observerCaptor = ArgumentCaptor.forClass(AppFunctionObserver::class.java)

        AppFunctionEnabler.enableAppFunctions(mockContext)

        verify(
            mockAppFunctionManager,
            timeout(1000)
        ).observeAppFunctions(any(), observerCaptor.capture())
        val observer = observerCaptor.value

        AppFunctionEnabler.waitForExecutorToIdleForTesting()
        assertThat(AppFunctionEnabler.isEnablingForTesting()).isFalse()

        Mockito.clearInvocations(mockAppFunctionManager)

        observer.onAppFunctionMetadataChanged(
            setOf(CarSettingsApplication.CAR_SETTINGS_PACKAGE_NAME)
        )

        verify(mockAppFunctionManager, timeout(1000)).searchAppFunctions(any(), any(), any())
    }

    /**
     * Checks that observer state changes are ignored and do not trigger searches.
     */
    @Test
    fun onAppFunctionStatesChanged_ignoredAndDoesNotTriggerSearch() {
        val observerCaptor = ArgumentCaptor.forClass(AppFunctionObserver::class.java)

        AppFunctionEnabler.enableAppFunctions(mockContext)

        verify(
            mockAppFunctionManager,
            timeout(1000)
        ).observeAppFunctions(any(), observerCaptor.capture())
        val observer = observerCaptor.value

        verify(mockAppFunctionManager, timeout(1000)).searchAppFunctions(any(), any(), any())

        Mockito.clearInvocations(mockAppFunctionManager)

        val mockFunctionName = Mockito.mock(AppFunctionName::class.java)
        Mockito.`when`(
            mockFunctionName.packageName
        ).thenReturn(CarSettingsApplication.CAR_SETTINGS_PACKAGE_NAME)
        observer.onAppFunctionStatesChanged(setOf(mockFunctionName))

        AppFunctionEnabler.waitForExecutorToIdleForTesting()
        verify(mockAppFunctionManager, Mockito.never()).searchAppFunctions(any(), any(), any())
    }

    /**
     * Checks that concurrent calls to [enableAppFunctions] prevent redundant searches.
     */
    @Test
    fun concurrentInvocations_preventsRedundantSearches() {
        var capturedReceiver: OutcomeReceiver<List<AppFunctionMetadata>, Exception>? = null
        doAnswer { invocation ->
            capturedReceiver = invocation.getArgument(2)
            null
        }.`when`(mockAppFunctionManager).searchAppFunctions(any(), any(), any())

        AppFunctionEnabler.enableAppFunctions(mockContext)
        AppFunctionEnabler.waitForExecutorToIdleForTesting()

        verify(mockAppFunctionManager).searchAppFunctions(any(), any(), any())
        assertThat(AppFunctionEnabler.isEnablingForTesting()).isTrue()

        Mockito.clearInvocations(mockAppFunctionManager)

        AppFunctionEnabler.enableAppFunctions(mockContext)
        AppFunctionEnabler.waitForExecutorToIdleForTesting()

        verify(mockAppFunctionManager, Mockito.never()).searchAppFunctions(any(), any(), any())

        // Complete the first search to trigger follow-up search (since state was pending)
        capturedReceiver?.onResult(emptyList())
        AppFunctionEnabler.waitForExecutorToIdleForTesting()

        // Verify that the follow-up search was triggered
        verify(mockAppFunctionManager).searchAppFunctions(any(), any(), any())

        AppFunctionEnabler.waitForExecutorToIdleForTesting()
        assertThat(AppFunctionEnabler.isEnablingForTesting()).isTrue()
    }

    /**
     * Checks that if an observer event fires while a search is in flight, a follow-up search is
     * scheduled.
     */
    @Test
    fun observerTriggeredWhileSearchInFlight_schedulesFollowUpSearch() {
        var capturedReceiver: OutcomeReceiver<List<AppFunctionMetadata>, Exception>? = null
        var searchCount = 0

        doAnswer { invocation ->
            searchCount++
            capturedReceiver = invocation.getArgument(2)
            null
        }.`when`(mockAppFunctionManager).searchAppFunctions(any(), any(), any())

        val observerCaptor = ArgumentCaptor.forClass(AppFunctionObserver::class.java)

        AppFunctionEnabler.enableAppFunctions(mockContext)

        verify(
            mockAppFunctionManager,
            timeout(1000)
        ).observeAppFunctions(any(), observerCaptor.capture())
        val observer = observerCaptor.value

        AppFunctionEnabler.waitForExecutorToIdleForTesting()
        assertThat(searchCount).isEqualTo(1)

        // Simulate observer firing while Search #1 is active (in-flight)
        observer.onAppFunctionMetadataChanged(
            setOf(CarSettingsApplication.CAR_SETTINGS_PACKAGE_NAME)
        )
        AppFunctionEnabler.waitForExecutorToIdleForTesting()

        // Complete Search #1
        capturedReceiver?.onResult(emptyList())
        AppFunctionEnabler.waitForExecutorToIdleForTesting()

        // Verify that a SECOND search (follow-up) is successfully executed
        assertThat(searchCount).isEqualTo(2)
    }

    /**
     * Checks that successful enabling of app functions transitions the state to COMPLETED terminal
     * state.
     */
    @Test
    fun successfulEnabling_transitionsToCompletedTerminalState() {
        val mockMetadata = Mockito.mock(AppFunctionMetadata::class.java)
        val mockFunctionName = Mockito.mock(AppFunctionName::class.java)
        Mockito.`when`(mockMetadata.name).thenReturn(mockFunctionName)
        Mockito.`when`(mockFunctionName.functionIdentifier).thenReturn("mock_function_id")

        // 1. Mock search to return a non-empty list instantly
        doAnswer { invocation ->
            val receiver: OutcomeReceiver<List<AppFunctionMetadata>, Exception> =
                invocation.getArgument(2)
            receiver.onResult(listOf(mockMetadata))
            null
        }.`when`(mockAppFunctionManager).searchAppFunctions(any(), any(), any())

        // 2. Mock enabling to succeed instantly
        doAnswer { invocation ->
            val receiver = invocation.getArgument<OutcomeReceiver<Void, Exception>>(3)
            receiver.onResult(null)
            null
        }.`when`(
            mockAppFunctionManager
        ).setAppFunctionEnabled(eq("mock_function_id"), Mockito.anyInt(), any(), any())

        // 3. Kick off enabler bootstrap
        AppFunctionEnabler.enableAppFunctions(mockContext)
        AppFunctionEnabler.waitForExecutorToIdleForTesting()

        // 4. Verify observation is cancelled and state becomes COMPLETED
        verify(mockObservation).cancel()
        assertThat(AppFunctionEnabler.isCompletedForTesting()).isTrue()
        assertThat(AppFunctionEnabler.isEnablingForTesting()).isFalse()

        // 5. Verify immutability: clear history and trigger again
        Mockito.clearInvocations(mockAppFunctionManager)
        AppFunctionEnabler.enableAppFunctions(mockContext)
        AppFunctionEnabler.waitForExecutorToIdleForTesting()

        // Prove searchAppFunctions is NEVER called again because terminal state short-circuits
        // it instantly.
        verify(mockAppFunctionManager, Mockito.never()).searchAppFunctions(any(), any(), any())
    }
}
