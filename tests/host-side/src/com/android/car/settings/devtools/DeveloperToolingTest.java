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

package com.android.car.settings.devtools;

import static com.google.common.truth.Truth.assertThat;
import static com.google.common.truth.Truth.assertWithMessage;

import com.android.tradefed.testtype.DeviceJUnit4ClassRunner;
import com.android.tradefed.testtype.junit4.BaseHostJUnit4Test;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Tests for development tools and shell scripts related to CarSettings.
 */
@RunWith(DeviceJUnit4ClassRunner.class)
public class DeveloperToolingTest extends BaseHostJUnit4Test {

    private static final String WIFI_FRAGMENT =
            "com.android.car.settings.wifi.WifiSettingsFragment";
    private static final String DEEP_LINK_ACTION =
            "android.settings.SETTINGS_EMBED_DEEP_LINK_ACTIVITY";
    private static final String INTENT_URI_EXTRA =
            "android.provider.extra.SETTINGS_EMBED_DEEP_LINK_INTENT_URI";
    private static final String TARGET_INTENT_URI =
            "intent:#Intent;action=android.intent.action.MAIN;"
            + "component=com.android.car.settings/"
            + "com.android.car.settings.common.SubSettingsActivity;"
            + "S.key_sub_settings_fragment=" + WIFI_FRAGMENT + ";end";

    /**
     * Tests fragment launching logic (equivalent to start_settings_fragment.sh).
     */
    @Test
    public void testLaunchWifiFragment() throws Exception {
        String command = String.format(
                "am start -a %s --es %s '%s' --es key_sub_settings_fragment '%s'",
                DEEP_LINK_ACTION, INTENT_URI_EXTRA, TARGET_INTENT_URI, WIFI_FRAGMENT);

        String output = getDevice().executeShellCommand(command);

        assertThat(output).contains("Starting: Intent { act=" + DEEP_LINK_ACTION);
    }

    /**
     * Verifies that the APK is in SINGLE-DEX mode (performance check).
     *
     * <p>This test mimics the logic in get_dex_metadata.sh.
     */
    @Test
    public void testDexMetadata_isSingleDex() throws Exception {
        String output = getDevice().executeShellCommand("pm path " + "com.android.car.settings");
        String remotePath = output.split(":")[1].trim();
        File apkFile = getDevice().pullFile(remotePath);

        try (ZipFile zip = new ZipFile(apkFile)) {
            int dexCount = 0;
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.getName().matches("classes.*\\.dex")) {
                    dexCount++;
                }
            }

            assertWithMessage("CarSettings should be in SINGLE-DEX mode whenever possible. "
                    + "Detected multi-dex, indicating potential bloat (too many linked methods).")
                    .that(dexCount)
                    .isEqualTo(1);
        } finally {
            apkFile.delete();
        }
    }
}
