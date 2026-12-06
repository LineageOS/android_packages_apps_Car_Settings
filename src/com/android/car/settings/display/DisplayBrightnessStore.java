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

package com.android.car.settings.display;

import static com.android.settingslib.display.BrightnessUtils.GAMMA_SPACE_MAX;
import static com.android.settingslib.display.BrightnessUtils.GAMMA_SPACE_MIN;
import static com.android.settingslib.display.BrightnessUtils.convertGammaToLinear;
import static com.android.settingslib.display.BrightnessUtils.convertLinearToGamma;

import android.content.Context;
import android.database.ContentObserver;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.Settings;

import com.android.car.settings.CarSettingsApplication;
import com.android.car.settings.R;
import com.android.car.settings.common.Logger;
import com.android.internal.display.BrightnessSynchronizer;
import com.android.settingslib.datastore.AbstractKeyedDataObservable;
import com.android.settingslib.datastore.KeyValueStore;
import com.android.settingslib.metadata.PreferenceChangeReason;

/**
 * KeyValueStore implementation for Display Brightness.
 */
public class DisplayBrightnessStore extends AbstractKeyedDataObservable<String>
        implements KeyValueStore {
    private static final Logger LOG = new Logger(DisplayBrightnessStore.class);
    private static final Uri BRIGHTNESS_URI = Settings.System.getUriFor(
            Settings.System.SCREEN_BRIGHTNESS);

    private final Context mContext;
    private final String mKey;
    final int mMaximumBacklight;
    final int mMinimumBacklight;
    private final boolean mIsVisibleBackgroundUsersSupported;
    private DisplayManager mDisplayManager;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final ContentObserver mBrightnessObserver = new ContentObserver(mHandler) {
        @Override
        public void onChange(boolean selfChange) {
            LOG.d("Brightness changed externally, notifying observers");
            notifyChange(mKey, PreferenceChangeReason.VALUE);
        }
    };

    public DisplayBrightnessStore(Context context) {
        mContext = context;
        mKey = context.getString(R.string.display_settings_screen_brightness_key);

        PowerManager powerManager = context.getSystemService(PowerManager.class);
        mMaximumBacklight = powerManager.getMaximumScreenBrightnessSetting();
        mMinimumBacklight = powerManager.getMinimumScreenBrightnessSetting();

        UserManager userManager = context.getSystemService(UserManager.class);
        mIsVisibleBackgroundUsersSupported =
                userManager != null && userManager.isVisibleBackgroundFullUsersSupported();
        if (mIsVisibleBackgroundUsersSupported) {
            mDisplayManager = context.getSystemService(DisplayManager.class);
        }
    }

    @Override
    public <T> T getValue(String key, Class<T> valueType) {
        if (!mKey.equals(key)) {
            return null;
        }
        if (valueType != Integer.class) {
            throw new IllegalArgumentException("Unsupported value type: " + valueType.getName()
                    + ". Expected Integer.");
        }
        int seekbarValue = getSeekbarValue();
        // Convert to percentage (0-100) to match what WritableDeviceState expects
        int percentage = (int) Math.round((double) seekbarValue * 100.0 / GAMMA_SPACE_MAX);
        return (T) Integer.valueOf(percentage);
    }

    @Override
    public boolean contains(String key) {
        return mKey.equals(key);
    }

    @Override
    public <T> void setValue(String key, Class<T> valueType, T value) {
        if (!mKey.equals(key)) {
            LOG.e("invalid key! key=" + key);
            return;
        }
        if (valueType != Integer.class) {
            throw new IllegalArgumentException("Unsupported value type: " + valueType.getName()
                    + ". Expected Integer.");
        }
        int percentage = (Integer) value;
        int gammaValue = (int) Math.round((double) percentage * GAMMA_SPACE_MAX / 100.0);
        applyValue(gammaValue);
    }

    private int getSeekbarValue() {
        int linear = getScreenBrightnessLinearValue();
        return convertLinearToGamma(linear, mMinimumBacklight, mMaximumBacklight);
    }

    int getScreenBrightnessLinearValue() {
        if (mIsVisibleBackgroundUsersSupported && mDisplayManager != null) {
            int displayId = getMyOccupantZoneDisplayId();
            float linearFloat = mDisplayManager.getBrightness(displayId);
            int linear = BrightnessSynchronizer.brightnessFloatToInt(linearFloat);
            LOG.d("getScreenBrightnessLinearValue displayId: " + displayId + " linear: " + linear);
            return linear;
        }

        try {
            return Settings.System.getIntForUser(mContext.getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, UserHandle.myUserId());
        } catch (Settings.SettingNotFoundException e) {
            LOG.w("Can't find setting for SCREEN_BRIGHTNESS.");
            return mMaximumBacklight;
        }
    }

    private void applyValue(int newValue) {
        int clampedValue = Math.clamp(newValue, GAMMA_SPACE_MIN, GAMMA_SPACE_MAX);
        LOG.d("applyValue: newValue=" + newValue + ", clampedValue=" + clampedValue);
        saveScreenBrightnessGammaValue(clampedValue);
    }

    private void saveScreenBrightnessGammaValue(int gamma) {
        int linear = convertGammaToLinear(gamma, mMinimumBacklight, mMaximumBacklight);
        saveScreenBrightnessLinearValue(linear);
    }

    void saveScreenBrightnessLinearValue(int linear) {
        if (mIsVisibleBackgroundUsersSupported) {
            if (mDisplayManager != null) {
                int displayId = getMyOccupantZoneDisplayId();
                float linearFloat = BrightnessSynchronizer.brightnessIntToFloat(linear);
                mDisplayManager.setBrightness(displayId, linearFloat);
            }
        } else {
            Settings.System.putIntForUser(mContext.getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, linear, UserHandle.myUserId());
        }
    }

    private int getMyOccupantZoneDisplayId() {
        return ((CarSettingsApplication) mContext.getApplicationContext())
                .getMyOccupantZoneDisplayId();
    }

    @Override
    protected void onFirstObserverAdded() {
        mContext.getContentResolver().registerContentObserver(BRIGHTNESS_URI,
                /* notifyForDescendants= */ false, mBrightnessObserver);
    }

    @Override
    protected void onLastObserverRemoved() {
        mContext.getContentResolver().unregisterContentObserver(mBrightnessObserver);
    }
}
