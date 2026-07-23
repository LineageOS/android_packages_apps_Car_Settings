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

package com.android.car.settings.integration.testplan.devicestate;

/**
 * Test plan for verifying permission toggles and settings screen integrations.
 */
public abstract class PermissionTogglesTestPlan {

    /**
     * Tests that we can use AppFunctionManager to retrieve the intent
     * for the microphone access screen, launch it, and verify that the
     * "Infotainment apps" controls are displayed.
     */
    public abstract void testLaunchMicrophoneAccessAndFindInfotainmentApps() throws Exception;

    /**
     * Tests that we can use AppFunctionManager to retrieve the intent
     * for the camera access screen, launch it, and verify that the
     * "Infotainment apps" controls are displayed.
     */
    public abstract void testLaunchCameraAccessAndFindInfotainmentApps() throws Exception;
}
