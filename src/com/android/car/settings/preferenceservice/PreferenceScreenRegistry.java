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

package com.android.car.settings.preferenceservice;

import android.content.Context;

import androidx.annotation.Nullable;

import com.android.car.settings.accessibility.CaptionsSettingsScreen;
import com.android.car.settings.applications.ApplicationDetailsScreen;
import com.android.car.settings.bluetooth.togglestate.BluetoothDeviceDetailsScreen;
import com.android.car.settings.bluetooth.togglestate.BluetoothSettingsScreen;
import com.android.car.settings.display.DisplaySettingsScreen;
import com.android.car.settings.location.togglestate.LocationAccessScreen;
import com.android.car.settings.network.mobiledata.MobileNetworkScreen;
import com.android.car.settings.network.networkandinternet.NetworkAndInternetScreen;
import com.android.car.settings.preferenceservice.preference.ExportedPreference;
import com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreen;
import com.android.car.settings.privacy.camera.CameraAccessScreen;
import com.android.car.settings.privacy.microphone.MicrophoneAccessScreen;
import com.android.car.settings.profiles.ProfileManagementScreen;
import com.android.car.settings.sound.SoundSettingsScreen;
import com.android.car.settings.wifi.details.togglestate.WifiDetailsScreen;
import com.android.car.settings.wifi.hotspot.WifiHotspotScreen;
import com.android.car.settings.wifi.togglestate.WifiSettingsScreen;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
/**
 * TODO(b/510032235): make accesses async
 * TODO(b/502712068): find alternative to annotation processing
 *
 * Registry of all exported preference screens.
 * Access is restricted to package-private so only the Service can use it.
 */
public class PreferenceScreenRegistry {
    private static PreferenceScreenRegistry sInstance;
    private final Map<String, PreferenceScreen> mScreens = new HashMap<>();

    private PreferenceScreenRegistry(Context context) {
        // Register the WifiHotspotScreen
        WifiHotspotScreen wifiHotspotScreen = new WifiHotspotScreen(context);
        mScreens.put(wifiHotspotScreen.getScreenKey(), wifiHotspotScreen);

        // Register the DisplaySettingsScreen
        DisplaySettingsScreen displaySettingsScreen = new DisplaySettingsScreen(context);
        mScreens.put(displaySettingsScreen.getScreenKey(), displaySettingsScreen);

        // Register the WifiSettingsScreen
        WifiSettingsScreen wifiSettingsScreen = new WifiSettingsScreen(context);
        mScreens.put(wifiSettingsScreen.getScreenKey(), wifiSettingsScreen);

        // Register the WifiDetailsScreen
        WifiDetailsScreen wifiDetailsScreen = new WifiDetailsScreen(context);
        mScreens.put(wifiDetailsScreen.getScreenKey(), wifiDetailsScreen);

        // Register the NetworkAndInternetScreen
        NetworkAndInternetScreen networkAndInternetScreen = new NetworkAndInternetScreen(context);
        mScreens.put(networkAndInternetScreen.getScreenKey(), networkAndInternetScreen);

        // Register the SoundSettingsScreen
        SoundSettingsScreen soundSettingsScreen = new SoundSettingsScreen(context);
        mScreens.put(soundSettingsScreen.getScreenKey(), soundSettingsScreen);

        // Register the MobileNetworkScreen
        MobileNetworkScreen mobileNetworkScreen = new MobileNetworkScreen(context);
        mScreens.put(mobileNetworkScreen.getScreenKey(), mobileNetworkScreen);

        // Register the BluetoothSettingsScreen
        BluetoothSettingsScreen bluetoothSettingsScreen = new BluetoothSettingsScreen(context);
        mScreens.put(bluetoothSettingsScreen.getScreenKey(), bluetoothSettingsScreen);

        // Register the BluetoothDeviceDetailsScreen
        BluetoothDeviceDetailsScreen bluetoothDeviceDetailsScreen =
                new BluetoothDeviceDetailsScreen(context);
        mScreens.put(bluetoothDeviceDetailsScreen.getScreenKey(), bluetoothDeviceDetailsScreen);

        // Register the ApplicationDetailsScreen
        ApplicationDetailsScreen applicationDetailsScreen =
                new ApplicationDetailsScreen(context);
        mScreens.put(applicationDetailsScreen.getScreenKey(), applicationDetailsScreen);

        // Register the LocationAccessScreen
        LocationAccessScreen locationAccessScreen = new LocationAccessScreen(context);
        mScreens.put(locationAccessScreen.getScreenKey(), locationAccessScreen);

        // Register the MicrophoneAccessScreen
        MicrophoneAccessScreen microphoneAccessScreen = new MicrophoneAccessScreen(context);
        mScreens.put(microphoneAccessScreen.getScreenKey(), microphoneAccessScreen);

        // Register the CameraAccessScreen
        CameraAccessScreen cameraAccessScreen = new CameraAccessScreen(context);
        mScreens.put(cameraAccessScreen.getScreenKey(), cameraAccessScreen);

        // Register the CaptionsSettingsScreen
        CaptionsSettingsScreen captionsSettingsScreen = new CaptionsSettingsScreen(context);
        mScreens.put(captionsSettingsScreen.getScreenKey(), captionsSettingsScreen);

        // Register the ProfileManagementScreen
        ProfileManagementScreen profileManagementScreen = new ProfileManagementScreen(context);
        mScreens.put(profileManagementScreen.getScreenKey(), profileManagementScreen);
    }

    /** Returns the singleton instance. */
    public static PreferenceScreenRegistry getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new PreferenceScreenRegistry(context.getApplicationContext());
        }
        return sInstance;
    }

    /** Returns all registered screens. */
    public Collection<PreferenceScreen> getAllExportedScreens() {
        return mScreens.values();
    }

    /** Returns the screen for the given key. */
    @Nullable
    public PreferenceScreen getExportedScreen(String screenKey) {
        return mScreens.get(screenKey);
    }

    /** Returns the exported preference record for the given screen and preference key. */
    @Nullable
    public ExportedPreference getExportedPreference(String screenKey, String preferenceKey) {
        PreferenceScreen screen = getExportedScreen(screenKey);
        return screen != null ? screen.getPreference(preferenceKey) : null;
    }

    /** Returns the exported preference record for the given preference key across all screens. */
    @Nullable
    public ExportedPreference getExportedPreference(String preferenceKey) {
        for (PreferenceScreen screen : mScreens.values()) {
            ExportedPreference preference = screen.getPreference(preferenceKey);
            if (preference != null) {
                return preference;
            }
        }
        return null;
    }
}
