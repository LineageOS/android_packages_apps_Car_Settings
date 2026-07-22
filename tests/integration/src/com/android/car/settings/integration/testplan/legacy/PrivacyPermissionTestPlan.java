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

package com.android.car.settings.integration.testplan.legacy;

/**
 * Define the privacy and permission settings integration tests that need to be run.
 */
public abstract class PrivacyPermissionTestPlan {

    /**
     * Tests that the Settings application MUST display the Privacy section at the top-level
     * in the Settings app tree.
     */
    public abstract void testPrivacySettings() throws Exception;

    /**
     * Tests that the camera access toggle settings work correctly.
     */
    public abstract void testPrivacyCameraSettings() throws Exception;

    /**
     * Tests that the microphone access toggle settings work correctly.
     */
    public abstract void testPrivacyMicrophoneSettings() throws Exception;

    /**
     * Tests that the app details settings has a per-app "Prioritize app performance" toggle.
     */
    public abstract void testPrioritizeAppPerformanceSettings() throws Exception;
}
