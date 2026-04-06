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

package com.android.car.settings.build;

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
 * Tests that verify the build integrity and package content of CarSettings.
 *
 * <p>These tests pull the APK from the device and inspect it programmatically
 * to avoid relying on brittle ADB shell output formatting.
 */
@RunWith(DeviceJUnit4ClassRunner.class)
public class BuildDependencyTest extends BaseHostJUnit4Test {

    private static final String PKG = "com.android.car.settings";

    /**
     * Verifies that androidx.test.core library files are not present in the APK structure.
     */
    @Test
    public void testDependencyNotIncluded_androidxTestCore() throws Exception {
        assertPathNotIncludedInApk("androidx/test/core/", "androidx.test.core");
    }

    /**
     * Verifies that services.core (System Server logic) is not statically linked.
     *
     * <p>Candidate: services.core
     * <p>Why it should not be included:
     * 1. APK Bloat: Bundling the system server implementation adds massive overhead to the APK.
     * 2. Architectural Integrity: Apps should interact with system services via Binder APIs,
     *    not by bundling the service implementation classes.
     * 3. Runtime Conflicts: Statically linking core system classes can lead to classloader
     *    conflicts and ClassCastExceptions when passing objects between the app and the system.
     */
    @Test
    public void testDependencyNotIncluded_servicesCore() throws Exception {
        // Checking for a path inside services.core (com.android.server)
        assertPathNotIncludedInApk("com/android/server/", "services.core");
    }

    /**
     * Generalized helper to assert that a specific resource/package path is NOT in the APK.
     *
     * @param pathPrefix The internal path to look for (e.g. "androidx/test/core/")
     * @param libraryName The human-readable name of the library for error messages.
     */
    private void assertPathNotIncludedInApk(String pathPrefix, String libraryName)
            throws Exception {
        File apkFile = pullApk();
        try (ZipFile zip = new ZipFile(apkFile)) {
            boolean found = false;
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.getName().startsWith(pathPrefix)) {
                    found = true;
                    break;
                }
            }

            assertWithMessage(String.format(
                    "Library '%s' (path: %s) was found bundled inside the production APK. "
                    + "This indicates an incorrect 'static_libs' dependency in Android.bp.",
                    libraryName, pathPrefix))
                    .that(found)
                    .isFalse();
        } finally {
            apkFile.delete();
        }
    }

    /**
     * Helper to locate and pull the CarSettings APK from the device.
     */
    private File pullApk() throws Exception {
        String output = getDevice().executeShellCommand("pm path " + PKG);
        assertWithMessage("Failed to find path for package: " + PKG)
                .that(output).contains("package:");

        String remotePath = output.split(":")[1].trim();
        File localFile = getDevice().pullFile(remotePath);
        assertWithMessage("Failed to pull APK from " + remotePath).that(localFile).isNotNull();
        return localFile;
    }
}
