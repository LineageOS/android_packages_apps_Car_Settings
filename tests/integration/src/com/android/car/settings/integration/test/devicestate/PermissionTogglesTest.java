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

package com.android.car.settings.integration.test.devicestate;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assume.assumeTrue;

import android.content.Context;
import android.content.pm.PackageManager;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.AndroidJUnit4;
import androidx.test.uiautomator.UiDevice;

import com.android.car.settings.integration.appfunctions.DeviceStateHelper;
import com.android.car.settings.integration.navigation.ScrollNavigator;
import com.android.car.settings.integration.navigation.ScrollNavigatorImpl;
import com.android.car.settings.integration.testplan.devicestate.PermissionTogglesTestPlan;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Concrete implementation of {@link PermissionTogglesTestPlan}.
 */
@RunWith(AndroidJUnit4.class)
public class PermissionTogglesTest extends PermissionTogglesTestPlan {

    private static final String MICROPHONE_SCREEN_ID = "microphone_access_screen";
    private static final String CAMERA_SCREEN_ID = "camera_access_screen";
    private static final String INFOTAINMENT_APPS_TEXT = "Infotainment apps";
    private static final String PRIVACY_CATEGORY = "PRIVACY";

    private Context mContext;
    private UiDevice mDevice;
    private ScrollNavigator mNavigator;
    private DeviceStateHelper mDeviceStateHelper;

    @Before
    public void setUp() {
        mContext = ApplicationProvider.getApplicationContext();
        mDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        mNavigator = new ScrollNavigatorImpl(mDevice);
        mDeviceStateHelper = new DeviceStateHelper(mDevice);
    }

    @After
    public void tearDown() {
        goHome();
    }

    @Test
    @Override
    public void testLaunchMicrophoneAccessAndFindInfotainmentApps() throws Exception {
        goHome();

        String intentUri = mDeviceStateHelper.getSettingsInfoIntentUri(
                MICROPHONE_SCREEN_ID, PRIVACY_CATEGORY);
        assertNotNull("Failed to retrieve intent URI for microphone access screen", intentUri);

        mDeviceStateHelper.launchIntent(intentUri);

        mNavigator.assertScrollToAndFind(INFOTAINMENT_APPS_TEXT);
    }

    @Test
    @Override
    public void testLaunchCameraAccessAndFindInfotainmentApps() throws Exception {
        PackageManager pm = mContext.getPackageManager();
        assumeTrue(
                "Skip the device without a camera.",
                pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY));

        goHome();

        String intentUri = mDeviceStateHelper.getSettingsInfoIntentUri(
                CAMERA_SCREEN_ID, PRIVACY_CATEGORY);
        assertNotNull("Failed to retrieve intent URI for camera access screen", intentUri);

        mDeviceStateHelper.launchIntent(intentUri);

        mNavigator.assertScrollToAndFind(INFOTAINMENT_APPS_TEXT);
    }

    private void goHome() {
        mDevice.pressHome();
        mDevice.waitForIdle();
    }
}
