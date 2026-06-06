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

package com.android.car.settings.language;

import android.app.ActivityManager;
import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.os.RemoteException;

import androidx.annotation.VisibleForTesting;
import androidx.preference.ListPreference;

import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceController;
import com.android.internal.app.LocalePicker;

import java.util.Locale;

/**
 * Controls the numbering format used by the system.
 */
public class RegionalNumberingFormatPreferenceController
        extends PreferenceController<ListPreference> {

    public static final String NUMBERING_FORMAT_DEFAULT = "default";
    public static final String NUMBERING_FORMAT_LATIN = "latn";
    public static final String NUMBERING_FORMAT_ARABIC = "arab";
    public static final String[] NUMBERING_FORMATS = new String[] {
            NUMBERING_FORMAT_DEFAULT,
            NUMBERING_FORMAT_LATIN,
            NUMBERING_FORMAT_ARABIC};
    public static final String[] DEFAULT_NUMBERING_SYSTEM_LANGUAGES = new String[] {"ar"};

    public RegionalNumberingFormatPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
    }

    @Override
    protected Class<ListPreference> getPreferenceType() {
        return ListPreference.class;
    }

    @Override
    protected void updateState(ListPreference preference) {
        Locale locale = getConfiguredLocale();
        String nu = NUMBERING_FORMAT_DEFAULT;
        if (locale.getUnicodeLocaleKeys().contains("nu")) {
            String type = locale.getUnicodeLocaleType("nu");
            if (type != null) {
                nu = type;
            }
        }
        preference.setValue(nu);

        preference.setEntries(new CharSequence[]{
                getContext().getString(R.string.numbering_format_default),
                getContext().getString(R.string.numbering_format_latn),
                getContext().getString(R.string.numbering_format_arab)
        });
        preference.setEntryValues(NUMBERING_FORMATS);

        // Set summary based on current value
        if (NUMBERING_FORMAT_LATIN.equals(nu)) {
            preference.setSummary(getContext().getString(R.string.numbering_format_latn));
        } else if (NUMBERING_FORMAT_ARABIC.equals(nu)) {
            preference.setSummary(getContext().getString(R.string.numbering_format_arab));
        } else {
            preference.setSummary(getContext().getString(R.string.numbering_format_default));
        }
    }

    @Override
    public boolean handlePreferenceChanged(ListPreference preference, Object newValue) {
        String nu = (String) newValue;
        Locale currentLocale = getConfiguredLocale();
        Locale.Builder builder = new Locale.Builder().setLocale(currentLocale);
        if (NUMBERING_FORMAT_DEFAULT.equals(nu)) {
            builder.setUnicodeLocaleKeyword("nu", null);
        } else {
            builder.setUnicodeLocaleKeyword("nu", nu);
        }
        Locale newLocale = builder.build();
        LocalePicker.updateLocale(newLocale);
        return true;
    }

    @Override
    public int getDefaultAvailabilityStatus() {
        Locale locale = getConfiguredLocale();
        if (locale == null) {
            return CONDITIONALLY_UNAVAILABLE;
        }

        for (String lang : DEFAULT_NUMBERING_SYSTEM_LANGUAGES) {
            if (locale.getLanguage().equals(lang)) {
                return AVAILABLE;
            }
        }
        return DISABLED_FOR_PROFILE;
    }

    @VisibleForTesting
    Locale getConfiguredLocale() {
        try {
            Locale configLocale =
                    ActivityManager.getService().getConfiguration().getLocales().get(0);
            return configLocale != null ? configLocale : Locale.getDefault();
        } catch (RemoteException e) {
            return Locale.getDefault();
        }
    }
}
