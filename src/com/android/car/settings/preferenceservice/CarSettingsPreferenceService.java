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

import android.annotation.NonNull;
import android.os.OutcomeReceiver;
import android.service.settings.preferences.GetValueRequest;
import android.service.settings.preferences.GetValueResult;
import android.service.settings.preferences.MetadataRequest;
import android.service.settings.preferences.MetadataResult;
import android.service.settings.preferences.SetValueRequest;
import android.service.settings.preferences.SetValueResult;
import android.service.settings.preferences.SettingsPreferenceMetadata;
import android.service.settings.preferences.SettingsPreferenceService;
import android.service.settings.preferences.SettingsPreferenceValue;

import com.android.car.settings.common.Logger;
import com.android.car.settings.preferenceservice.preference.BasePreferenceMetadata;
import com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreen;
import com.android.settingslib.datastore.KeyValueStore;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Service that allows privileged application to get or set CarSettings preferences.
 */
public class CarSettingsPreferenceService extends SettingsPreferenceService {
    private static final Logger LOG = new Logger(CarSettingsPreferenceService.class);
    private PreferenceScreenRegistry mPreferenceScreenRegistry;

    @Override
    public void onCreate() {
        super.onCreate();
        mPreferenceScreenRegistry = PreferenceScreenRegistry.getInstance(this);
    }

    @Override
    public void onGetAllPreferenceMetadata(@NonNull MetadataRequest request,
            @NonNull OutcomeReceiver<MetadataResult, Exception> callback) {
        LOG.v("onGetAllPreferenceMetadata(%s)".formatted(request));
        Collection<PreferenceScreen> screens = mPreferenceScreenRegistry.getAllExportedScreens();
        List<SettingsPreferenceMetadata> metadataList = new ArrayList<>();

        for (PreferenceScreen screen : screens) {
            List<BasePreferenceMetadata> hierarchy = screen.getPreferenceHierarchy();
            for (BasePreferenceMetadata prefMetadata : hierarchy) {
                SettingsPreferenceMetadata metadata = getSettingsPreferenceMetadata(
                        screen.getScreenKey(), prefMetadata);
                metadataList.add(metadata);
            }
        }

        MetadataResult result = new MetadataResult.Builder(MetadataResult.RESULT_OK)
                .setMetadataList(metadataList)
                .build();
        callback.onResult(result);
    }

    private SettingsPreferenceMetadata getSettingsPreferenceMetadata(String screenKey,
            BasePreferenceMetadata metadata) {
        // TODO: decide later if we should use an abstract method for BasePreferenceMetadata
        // or define a separate interface for subclasses
        return new SettingsPreferenceMetadata.Builder(screenKey, metadata.getKey())
                .setTitle(getString(metadata.getTitle()))
                .build();
    }

    @Override
    public void onGetPreferenceValue(@NonNull GetValueRequest request,
            @NonNull OutcomeReceiver<GetValueResult, Exception> callback) {
        LOG.v("onGetPreferenceValue(%s)".formatted(request));
        String screenKey = request.getScreenKey();
        String preferenceKey = request.getPreferenceKey();

        PreferenceScreen screen = mPreferenceScreenRegistry.getExportedScreen(screenKey);
        KeyValueStore store = screen != null ? screen.getStore(preferenceKey) : null;
        BasePreferenceMetadata pref = screen != null ? screen.getMetadata(preferenceKey) : null;

        if (store == null || pref == null || pref.getValueType() == null) {
            callback.onResult(
                    new GetValueResult.Builder(GetValueResult.RESULT_UNSUPPORTED).build());
            return;
        }

        Class<?> valueType = pref.getValueType();
        Object value = store.getValue(preferenceKey, valueType);

        if (value == null) {
            LOG.e("Error getting preference value for key %s: value is null"
                    .formatted(preferenceKey));
            callback.onResult(new GetValueResult.Builder(
                    GetValueResult.RESULT_INTERNAL_ERROR).build());
            return;
        }

        int type = getTypeConstant(valueType);
        if (type == -1) {
            LOG.e("Error getting preference value for key %s: unsupported type %s"
                    .formatted(preferenceKey, valueType.getName()));
            callback.onResult(new GetValueResult.Builder(
                    GetValueResult.RESULT_INTERNAL_ERROR).build());
            return;
        }

        SettingsPreferenceValue.Builder valueBuilder = new SettingsPreferenceValue.Builder(type);

        // TODO(b/510075871): support other types using kotlin when expression
        switch (type) {
            case SettingsPreferenceValue.TYPE_BOOLEAN:
                valueBuilder.setBooleanValue((Boolean) value);
                break;
            case SettingsPreferenceValue.TYPE_STRING:
                valueBuilder.setStringValue((String) value);
                break;
            case SettingsPreferenceValue.TYPE_INT:
                valueBuilder.setIntValue((Integer) value);
                break;
        }


        SettingsPreferenceMetadata metadata = getSettingsPreferenceMetadata(screenKey, pref);
        SettingsPreferenceValue preferenceValue = valueBuilder.build();

        callback.onResult(new GetValueResult.Builder(GetValueResult.RESULT_OK)
                .setMetadata(metadata)
                .setValue(preferenceValue)
                .build());
    }

    @Override
    public void onSetPreferenceValue(@NonNull SetValueRequest request,
            @NonNull OutcomeReceiver<SetValueResult, Exception> callback) {
        LOG.v("onSetPreferenceValue(%s)".formatted(request));
        String screenKey = request.getScreenKey();
        String preferenceKey = request.getPreferenceKey();
        PreferenceScreen screen = mPreferenceScreenRegistry.getExportedScreen(screenKey);
        KeyValueStore store = screen != null ? screen.getStore(preferenceKey) : null;
        BasePreferenceMetadata pref = screen != null ? screen.getMetadata(preferenceKey) : null;

        if (pref == null || store == null || pref.getValueType() == null) {
            callback.onResult(new SetValueResult.Builder(
                    SetValueResult.RESULT_UNSUPPORTED).build());
            return;
        }

        SettingsPreferenceValue preferenceValue = request.getPreferenceValue();
        try {
            Class<?> valueType = pref.getValueType();
            boolean success = false;
            // TODO(b/510075871): support other types using kotlin when expression
            if (valueType == Boolean.class) {
                if (preferenceValue.getType() == SettingsPreferenceValue.TYPE_BOOLEAN) {
                    store.setValue(preferenceKey, Boolean.class,
                            preferenceValue.getBooleanValue());
                    success = true;
                }
            } else if (valueType == String.class) {
                if (preferenceValue.getType() == SettingsPreferenceValue.TYPE_STRING) {
                    store.setValue(preferenceKey, String.class,
                            preferenceValue.getStringValue());
                    success = true;
                }
            } else if (valueType == Integer.class) {
                if (preferenceValue.getType() == SettingsPreferenceValue.TYPE_INT) {
                    store.setValue(preferenceKey, Integer.class,
                            preferenceValue.getIntValue());
                    success = true;
                }
            }

            if (success) {
                callback.onResult(new SetValueResult.Builder(SetValueResult.RESULT_OK).build());
            } else {
                LOG.e("Error setting preference value: unknown type %d"
                        .formatted(preferenceValue.getType()));
                callback.onResult(new SetValueResult.Builder(
                        SetValueResult.RESULT_INTERNAL_ERROR).build());
            }
        } catch (Exception e) {
            LOG.e("Error setting preference value", e);
            callback.onResult(new SetValueResult.Builder(
                    SetValueResult.RESULT_INTERNAL_ERROR).build());
        }
    }

    private static int getTypeConstant(Class<?> valueType) {
        if (valueType == Boolean.class) {
            return SettingsPreferenceValue.TYPE_BOOLEAN;
        }
        if (valueType == String.class) {
            return SettingsPreferenceValue.TYPE_STRING;
        }
        if (valueType == Integer.class) {
            return SettingsPreferenceValue.TYPE_INT;
        }
        return -1;
    }
}
