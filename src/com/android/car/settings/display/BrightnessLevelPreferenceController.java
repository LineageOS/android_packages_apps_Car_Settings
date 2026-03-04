/*
 * Copyright (C) 2018 The Android Open Source Project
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

import static android.os.UserManager.DISALLOW_CONFIG_BRIGHTNESS;

import static com.android.car.settings.appfunctions.devicestate.UtilsKt.deviceStateItem;
import static com.android.car.settings.appfunctions.devicestate.UtilsKt.deviceStateItemMetadata;
import static com.android.car.settings.appfunctions.devicestate.UtilsKt.setDeviceStateItemResponse;
import static com.android.car.settings.enterprise.ActionDisabledByAdminDialogFragment.DISABLED_BY_ADMIN_CONFIRM_DIALOG_TAG;
import static com.android.car.settings.enterprise.EnterpriseUtils.hasUserRestrictionByDpm;
import static com.android.car.settings.enterprise.EnterpriseUtils.hasUserRestrictionByUm;
import static com.android.settingslib.display.BrightnessUtils.GAMMA_SPACE_MAX;
import static com.android.settingslib.display.BrightnessUtils.GAMMA_SPACE_MIN;
import static com.android.settingslib.display.BrightnessUtils.convertGammaToLinear;
import static com.android.settingslib.display.BrightnessUtils.convertLinearToGamma;

import android.car.drivingstate.CarUxRestrictions;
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
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;

import com.android.car.settings.CarSettingsApplication;
import com.android.car.settings.R;
import com.android.car.settings.appfunctions.devicestate.DeviceStatePreferenceManager;
import com.android.car.settings.appfunctions.devicestate.SetterHelper;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.Logger;
import com.android.car.settings.common.PreferenceController;
import com.android.car.settings.common.SeekBarPreference;
import com.android.car.settings.enterprise.EnterpriseUtils;
import com.android.internal.display.BrightnessSynchronizer;

import com.google.android.appfunctions.schema.common.v1.devicestate.DeviceStateItem;
import com.google.android.appfunctions.schema.common.v1.devicestate.DeviceStateItemMetadata;
import com.google.android.appfunctions.schema.common.v1.devicestate.SetDeviceStateItemResponse;

/** Business logic for changing the brightness of the display. */
public class BrightnessLevelPreferenceController extends PreferenceController<SeekBarPreference>
        implements DeviceStatePreferenceManager {

    private static final Logger LOG = new Logger(BrightnessLevelPreferenceController.class);
    private static final Uri BRIGHTNESS_URI = Settings.System.getUriFor(
            Settings.System.SCREEN_BRIGHTNESS);
    private final Handler mHandler = new Handler(Looper.getMainLooper());

    private final ContentObserver mBrightnessObserver = new ContentObserver(mHandler) {
        @Override
        public void onChange(boolean selfChange) {
            refreshUi();
        }
    };

    @VisibleForTesting
    final int mMaximumBacklight;
    @VisibleForTesting
    final int mMinimumBacklight;
    private final boolean mIsVisibleBackgroundUsersSupported;
    private DisplayManager mDisplayManager;

    public BrightnessLevelPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions);

        PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        mMaximumBacklight = powerManager.getMaximumScreenBrightnessSetting();
        mMinimumBacklight = powerManager.getMinimumScreenBrightnessSetting();
        UserManager userManager = context.getSystemService(UserManager.class);
        mIsVisibleBackgroundUsersSupported =
                userManager != null && userManager.isVisibleBackgroundUsersSupported();
        if (mIsVisibleBackgroundUsersSupported) {
            mDisplayManager = context.getSystemService(DisplayManager.class);
        }
    }

    @Override
    protected Class<SeekBarPreference> getPreferenceType() {
        return SeekBarPreference.class;
    }

    @Override
    protected void onCreateInternal() {
        super.onCreateInternal();
        setClickableWhileDisabled(getPreference(), /* clickable= */ true, p -> {
            if (hasUserRestrictionByDpm(getContext(), DISALLOW_CONFIG_BRIGHTNESS)) {
                showActionDisabledByAdminDialog();
            } else {
                Toast.makeText(getContext(),
                        getContext().getString(R.string.action_unavailable),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onStartInternal() {
        super.onStartInternal();
        getContext().getContentResolver().registerContentObserver(BRIGHTNESS_URI,
                /* notifyForDescendants= */ false, mBrightnessObserver);
    }

    @Override
    protected void onStopInternal() {
        super.onStopInternal();
        getContext().getContentResolver().unregisterContentObserver(mBrightnessObserver);
    }

    @Override
    protected void updateState(SeekBarPreference preference) {
        preference.setMax(GAMMA_SPACE_MAX);
        preference.setValue(getSeekbarValue());
        preference.setContinuousUpdate(true);
    }

    @Override
    protected boolean handlePreferenceChanged(SeekBarPreference preference, Object newValue) {
        int gamma = (Integer) newValue;
        saveScreenBrightnessGammaValue(gamma);
        return true;
    }

    private void saveScreenBrightnessGammaValue(int gamma) {
        int linear = convertGammaToLinear(gamma, mMinimumBacklight, mMaximumBacklight);
        saveScreenBrightnessLinearValue(linear);
    }

    private int getSeekbarValue() {
        int linear = getScreenBrightnessLinearValue();
        return convertLinearToGamma(linear, mMinimumBacklight, mMaximumBacklight);
    }

    @Override
    public int getDefaultAvailabilityStatus() {
        if (hasUserRestrictionByUm(getContext(), DISALLOW_CONFIG_BRIGHTNESS)
                || hasUserRestrictionByDpm(getContext(), DISALLOW_CONFIG_BRIGHTNESS)) {
            return AVAILABLE_FOR_VIEWING;
        }
        return AVAILABLE;
    }

    private void showActionDisabledByAdminDialog() {
        getFragmentController().showDialog(
                EnterpriseUtils.getActionDisabledByAdminDialog(getContext(),
                        DISALLOW_CONFIG_BRIGHTNESS),
                DISABLED_BY_ADMIN_CONFIRM_DIALOG_TAG);
    }

    @VisibleForTesting
    int getScreenBrightnessLinearValue() {
        if (mIsVisibleBackgroundUsersSupported && mDisplayManager != null) {
            float linearFloat = mDisplayManager.getBrightness(getMyOccupantZoneDisplayId());
            return BrightnessSynchronizer.brightnessFloatToInt(linearFloat);
        }

        try {
            return Settings.System.getIntForUser(getContext().getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, UserHandle.myUserId());
        } catch (Settings.SettingNotFoundException e) {
            LOG.w("Can't find setting for SCREEN_BRIGHTNESS.");
            return mMaximumBacklight;
        }
    }

    @VisibleForTesting
    void saveScreenBrightnessLinearValue(int linear) {
        if (mIsVisibleBackgroundUsersSupported) {
            if (mDisplayManager != null) {
                float linearFloat = BrightnessSynchronizer.brightnessIntToFloat(linear);
                mDisplayManager.setBrightness(getMyOccupantZoneDisplayId(), linearFloat);
            }
        } else {
            Settings.System.putIntForUser(getContext().getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, linear, UserHandle.myUserId());
        }
    }

    private int getMyOccupantZoneDisplayId() {
        return ((CarSettingsApplication) getContext().getApplicationContext())
                .getMyOccupantZoneDisplayId();
    }

    @Override
    @NonNull
    // TODO(b/501179231) add read only flag when needed.
    public DeviceStateItemMetadata getDeviceStateItemMetadata(@NonNull Context context) {
        return deviceStateItemMetadata(context, getPreferenceKey(),
                R.string.display_settings_screen_brightness_purpose,
                getPreference().getTitle().toString(),
                null,
                Boolean.TRUE,
                context.getString(R.string.display_settings_screen_brightness_values,
                        GAMMA_SPACE_MIN, GAMMA_SPACE_MAX),
                R.string.display_settings_screen_brightness_hint);
    }

    @Override
    @NonNull
    // TODO(b/501179231) add read only flag when needed.
    public DeviceStateItem getDeviceStateItem(@NonNull Context ctx) {
        return deviceStateItem(
                ctx,
                R.string.display_settings_screen_brightness_key,
                R.string.display_settings_screen_brightness_purpose,
                getPreference().getTitle().toString(),
                R.string.display_settings_screen_brightness_hint,
                "" + getSeekbarValue());
    }

    @Override
    @NonNull
    public SetDeviceStateItemResponse changeValue(@NonNull SetterHelper helper) {
        int oldValue = getSeekbarValue();
        int newValue = oldValue;
        switch (helper.getAfType()) {
            case SET_ITEM:
                newValue = Integer.parseInt(helper.getSetItemParams().getValue());
                LOG.d("changeValue value: " + newValue);
                break;
            case OFFSET_BY_VALUE:
                double offset = helper.getOffsetByValueParams().getValueAdjustment();
                LOG.d("changeValue offset: " + offset);
                newValue += (int) offset;
                break;
            case ADJUST_BY_PERCENTAGE:
                int percent = helper.getAdjustByPercentageParams().getPercentageAdjustment();
                LOG.d("changeValue percent: " + percent);
                newValue = (int) Math.round(newValue * (1 + ((double) percent) / 100.0));
                break;
            default:
                String error = "Unexpected SetDeviceStateAfType";
                LOG.e(error + ": " + helper.getAfType());
                return setDeviceStateItemResponse(false, "" + getSeekbarValue(), error);
        }

        newValue = Math.clamp(newValue, GAMMA_SPACE_MIN, GAMMA_SPACE_MAX);
        LOG.d("oldValue: " + oldValue + " newValue(clamped): " + newValue);
        saveScreenBrightnessGammaValue(newValue);
        return setDeviceStateItemResponse(true, "" + getSeekbarValue(), null);
    }
}
