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

package com.android.car.settings.integration.test.legacy;

import static org.junit.Assume.assumeTrue;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Switch;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.AndroidJUnit4;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.BySelector;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import com.android.car.settings.integration.navigation.ScrollNavigator;
import com.android.car.settings.integration.navigation.ScrollNavigatorImpl;
import com.android.car.settings.integration.testplan.legacy.PrivacyPermissionTestPlan;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Concrete implementation of the {@link PrivacyPermissionTestPlan}.
 */
@RunWith(AndroidJUnit4.class)
public class PrivacyPermissionTest extends PrivacyPermissionTestPlan {

    private static final int TIMEOUT_MS = 5000;
    private static final String ACTION_SETTINGS = "android.settings.SETTINGS";

    private static final String PRIVACY = "Privacy";
    private static final String MICROPHONE = "Microphone";
    private static final String MICROPHONE_ACCESS = "Microphone access";
    private static final String[] EXPECTED_MICROPHONE_ENABLED_ITEMS = {
        "Use microphone", "Recently accessed", "Manage microphone permissions"
    };

    private static final String[] EXPECTED_MICROPHONE_ENABLED_ITEMS_V2 = {
        "Microphone access", "Manage microphone permissions", "Recently accessed"
    };

    private static final String CAMERA = "Camera";
    private static final String CAMERA_ACCESS = "Camera access";
    private static final String INFOTAINMENT_APPS = "Infotainment apps";
    private static final String[] EXPECTED_CAMERA_ENABLED_ITEMS_V1 = {
        "Use camera", "Recently accessed", "Manage camera permissions"
    };
    private static final String[] EXPECTED_CAMERA_ENABLED_ITEMS_V2 = {
        "Camera access", "Recently accessed", "Manage camera permissions"
    };
    private static final String PRIORITIZE_APP_PERFORMANCE = "Prioritize app performance";
    private static final String MAPS_PACKAGE = "com.google.android.apps.maps";

    private Context mContext;
    private UiDevice mDevice;
    private ScrollNavigator mNavigator;

    @Before
    public void setUp() {
        mContext = ApplicationProvider.getApplicationContext();
        mDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        mNavigator = new ScrollNavigatorImpl(mDevice);
    }

    @Test
    @Override
    public void testPrivacySettings() throws Exception {
        goHome();
        launchActionSettings();

        mNavigator.assertScrollToAndFind(PRIVACY);

        goHome();
    }

    @Test
    @Override
    public void testPrivacyCameraSettings() throws Exception {
        PackageManager pm = mContext.getPackageManager();
        assumeTrue(
                "Skip the device without a camera.",
                pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY));

        goHome();
        launchActionSettings();

        UiObject2 privacyObj = mNavigator.assertScrollToAndFind(PRIVACY);
        waitAndClick(privacyObj);

        UiObject2 camObj = mNavigator.assertScrollToAndFind(CAMERA);
        waitAndClick(camObj);

        if (Build.VERSION.SDK_INT >= 35) {
            for (String item : EXPECTED_CAMERA_ENABLED_ITEMS_V2) {
                mNavigator.assertScrollToAndFind(item);
            }
            UiObject2 camAccessObj = mNavigator.scrollToText(CAMERA_ACCESS);
            waitAndClick(camAccessObj);
            mNavigator.assertScrollToAndFind(INFOTAINMENT_APPS);
        } else {
            for (String item : EXPECTED_CAMERA_ENABLED_ITEMS_V1) {
                mNavigator.assertScrollToAndFind(item);
            }
        }
        enableCameraMic();
        goHome();
    }

    @Test
    @Override
    public void testPrivacyMicrophoneSettings() throws Exception {
        goHome();
        launchActionSettings();

        UiObject2 privacyObj = mNavigator.assertScrollToAndFind(PRIVACY);
        waitAndClick(privacyObj);

        UiObject2 micObj = mNavigator.assertScrollToAndFind(MICROPHONE);
        waitAndClick(micObj);

        if (Build.VERSION.SDK_INT >= 35) {
            for (String item : EXPECTED_MICROPHONE_ENABLED_ITEMS_V2) {
                mNavigator.assertScrollToAndFind(item);
            }
            UiObject2 micAccessObj = mNavigator.scrollToText(MICROPHONE_ACCESS);
            waitAndClick(micAccessObj);
            mNavigator.assertScrollToAndFind(INFOTAINMENT_APPS);
        } else {
            for (String item : EXPECTED_MICROPHONE_ENABLED_ITEMS) {
                mNavigator.assertScrollToAndFind(item);
            }
        }

        enableCameraMic();
        goHome();
    }

    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    @Test
    @Override
    public void testPrioritizeAppPerformanceSettings() throws Exception {
        goHome();
        Intent intent =
                new Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", MAPS_PACKAGE, /* fragment= */ null));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        mContext.startActivity(intent);
        mDevice.waitForIdle();

        mNavigator.assertScrollToAndFind(PRIORITIZE_APP_PERFORMANCE);

        goHome();
    }

    private void waitAndClick(UiObject2 object) {
        object.wait(Until.clickable(true), TIMEOUT_MS);
        object.click();
        mDevice.waitForIdle();
    }

    private void launchActionSettings() {
        final Intent intent = new Intent(ACTION_SETTINGS);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        mContext.startActivity(intent);
        mDevice.waitForIdle();
    }

    private void goHome() {
        final Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        mContext.startActivity(home);
        mDevice.waitForWindowUpdate(mDevice.getLauncherPackageName(), TIMEOUT_MS);
        mDevice.waitForIdle();
    }

    private void enableCameraMic() {
        BySelector switchSelector = By.clazz(Switch.class);
        UiObject2 switchButton = mDevice.findObject(switchSelector);
        if (switchButton != null && !switchButton.isChecked()) {
            switchButton.click();
            switchButton.wait(Until.checked(true), TIMEOUT_MS);
        }
    }
}
