/*
 * Copyright 2024 The Android Open Source Project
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

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.graphics.drawable.Drawable;

import androidx.annotation.VisibleForTesting;

import com.android.car.settings.Flags;
import com.android.car.settings.R;
import com.android.car.settings.common.BaseActionItem;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.Logger;
import com.android.car.settings.common.MultiActionPreference;
import com.android.car.settings.common.ToggleButtonActionItem;
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry;
import com.android.car.settings.preferenceservice.preference.ExportedPreference;
import com.android.car.settings.preferenceservice.preference.ExportedPreferenceController;
import com.android.settingslib.datastore.KeyValueStore;
import com.android.settingslib.datastore.KeyedObserver;

/**
 * PreferenceController for the day/night theme mode.
 */
public class ThemeTogglePreferenceController extends
        ExportedPreferenceController<Integer, MultiActionPreference> {

    private static final Logger LOG = new Logger(ThemeTogglePreferenceController.class);

    static final int FORCED_SENSOR_MODE = 0;
    static final int FORCED_DAY_MODE = 1;
    static final int FORCED_NIGHT_MODE = 2;

    private final ExportedPreference mPreference;

    private final KeyedObserver<String> mObserver = (key, reason) -> {
        LOG.d("onKeyChanged key=" + key);
        refreshUi();
    };

    public ThemeTogglePreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController,
            CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mPreference = createExportedPreference();
        if (mPreference == null) {
            throw new IllegalStateException("Preference with key '" + preferenceKey
                    + "' is not registered in PreferenceScreenRegistry.");
        }
    }

    @Override
    protected void onCreateInternal() {
        super.onCreateInternal();
        getPreference().setSelectable(false);
        if (getAutoButton() != null) {
            getAutoButton().setDrawable(getThemeModeIcon(FORCED_SENSOR_MODE));
            getAutoButton().setOnClickListener(isChecked -> {
                if (isChecked) {
                    setPreferenceValue(FORCED_SENSOR_MODE);
                }
                refreshUi();
            });
        }
        if (getDayButton() != null) {
            getDayButton().setDrawable(getThemeModeIcon(FORCED_DAY_MODE));
            getDayButton().setOnClickListener(isChecked -> {
                if (isChecked) {
                    setPreferenceValue(FORCED_DAY_MODE);
                }
                refreshUi();
            });
        }
        if (getNightButton() != null) {
            getNightButton().setDrawable(getThemeModeIcon(FORCED_NIGHT_MODE));
            getNightButton().setOnClickListener(isChecked -> {
                if (isChecked) {
                    setPreferenceValue(FORCED_NIGHT_MODE);
                }
                refreshUi();
            });
        }
    }

    @Override
    protected void onStartInternal() {
        super.onStartInternal();
        getPreferenceStorage().addObserver(
                ThemeToggleStore.KEY, mObserver, getContext().getMainExecutor());
    }

    @Override
    protected void onStopInternal() {
        super.onStopInternal();
        getPreferenceStorage().removeObserver(ThemeToggleStore.KEY, mObserver);
    }

    @Override
    protected void updateState(MultiActionPreference preference) {
        if (getAutoButton() != null) {
            boolean checked = getPreferenceValue() == FORCED_SENSOR_MODE;
            getAutoButton().setChecked(checked);
            getAutoButton().setEnabled(!checked);
        }
        if (getDayButton() != null) {
            boolean checked = getPreferenceValue() == FORCED_DAY_MODE;
            getDayButton().setChecked(checked);
            getDayButton().setEnabled(!checked);
        }
        if (getNightButton() != null) {
            boolean checked = getPreferenceValue() == FORCED_NIGHT_MODE;
            getNightButton().setChecked(checked);
            getNightButton().setEnabled(!checked);
        }
    }

    @Override
    protected Class<MultiActionPreference> getPreferenceType() {
        return MultiActionPreference.class;
    }

    @Override
    public int getDefaultAvailabilityStatus() {
        if (!android.car.feature.Flags.carNightGlobalSetting() || !Flags.uiThemeToggle()) {
            return UNSUPPORTED_ON_DEVICE;
        }
        return AVAILABLE;
    }

    @VisibleForTesting
    ToggleButtonActionItem getAutoButton() {
        BaseActionItem item = getPreference().getActionItem(
                MultiActionPreference.ActionItem.ACTION_ITEM1);
        if (item instanceof ToggleButtonActionItem) {
            return (ToggleButtonActionItem) item;
        }
        return null;
    }

    @VisibleForTesting
    ToggleButtonActionItem getDayButton() {
        BaseActionItem item = getPreference().getActionItem(
                MultiActionPreference.ActionItem.ACTION_ITEM2);
        if (item instanceof ToggleButtonActionItem) {
            return (ToggleButtonActionItem) item;
        }
        return null;
    }

    @VisibleForTesting
    ToggleButtonActionItem getNightButton() {
        BaseActionItem item = getPreference().getActionItem(
                MultiActionPreference.ActionItem.ACTION_ITEM3);
        if (item instanceof ToggleButtonActionItem) {
            return (ToggleButtonActionItem) item;
        }
        return null;
    }

    protected KeyValueStore getPreferenceStorage() {
        return mPreference.getPreferenceStorage();
    }

    @Override
    public Integer getPreferenceValue() {
        Integer val = getPreferenceStorage().getValue(ThemeToggleStore.KEY, Integer.class);
        return val != null ? val : FORCED_SENSOR_MODE;
    }

    @Override
    public boolean setPreferenceValue(Integer value) {
        getPreferenceStorage().setValue(ThemeToggleStore.KEY, Integer.class, value);
        return true;
    }

    /** Self-explanatory */
    public ExportedPreference createExportedPreference() {
        return PreferenceScreenRegistry.getInstance(getContext())
                .getExportedPreference(getPreferenceKey());
    }

    private Drawable getThemeModeIcon(int mode) {
        return switch (mode) {
            case FORCED_SENSOR_MODE -> getContext().getDrawable(
                    R.drawable.ic_theme_toggle_auto_button);
            case FORCED_DAY_MODE -> getContext().getDrawable(R.drawable.ic_theme_toggle_day_button);
            case FORCED_NIGHT_MODE -> getContext().getDrawable(
                    R.drawable.ic_theme_toggle_night_button);
            default -> null;
        };
    }
}
