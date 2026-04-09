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

package com.android.car.settings.wifi.hotspot;

import android.content.Context;
import android.net.TetheringManager;
import android.net.wifi.SoftApInfo;
import android.net.wifi.WifiClient;
import android.net.wifi.WifiManager;

import androidx.annotation.NonNull;

import com.android.car.settings.common.Logger;
import com.android.car.settings.wifi.WifiTetherUtil;
import com.android.settingslib.datastore.AbstractKeyedDataObservable;
import com.android.settingslib.datastore.KeyValueStore;
import com.android.settingslib.metadata.PreferenceChangeReason;

import java.util.List;

/**
 * KeyValueStore implementation for Wi-Fi Hotspot, mirroring the phone's implementation.
 */
public class WifiHotspotStore extends AbstractKeyedDataObservable<String> implements KeyValueStore {
    private static final Logger LOG = new Logger(WifiHotspotStore.class);
    public static final String KEY = "wifi_tether_state_switch";

    private final Context mContext;
    private final WifiManager mWifiManager;
    private final TetheringManager mTetheringManager;

    private final WifiManager.SoftApCallback mSoftApCallback = new WifiManager.SoftApCallback() {
        @Override
        public void onStateChanged(int state, int failureReason) {
            LOG.d("onStateChanged(), state=" + state);
            notifyChange(KEY, PreferenceChangeReason.VALUE);
        }

        @Override
        public void onConnectedClientsChanged(
                @NonNull SoftApInfo info, @NonNull List<WifiClient> clients) {
            // Client count changes can be handled here if needed
        }
    };

    public WifiHotspotStore(Context context) {
        mContext = context;
        mWifiManager = context.getSystemService(WifiManager.class);
        mTetheringManager = context.getSystemService(TetheringManager.class);
    }

    @Override
    public <T> T getValue(String key, Class<T> valueType) {
        if (!KEY.equals(key)) {
            return null;
        }
        if (mWifiManager == null) {
            return (T) Boolean.FALSE;
        }
        int state = mWifiManager.getWifiApState();
        boolean value = (state == WifiManager.WIFI_AP_STATE_ENABLING
                || state == WifiManager.WIFI_AP_STATE_ENABLED);
        return (T) Boolean.valueOf(value);
    }

    @Override
    public boolean contains(String key) {
        return KEY.equals(key);
    }

    @Override
    public <T> void setValue(String key, Class<T> valueType, T value) {
        if (!KEY.equals(key)) {
            LOG.e("invalid key! key=" + key);
            return;
        }
        if (!(value instanceof Boolean)) {
            throw new IllegalArgumentException("Invalid value type: " + valueType.getName()
                    + ". Expected Boolean.");
        }
        if (mTetheringManager == null) {
            LOG.e("TetheringManager is null, cannot set value");
            return;
        }
        boolean enable = (Boolean) value;
        LOG.d("Wifi Hotspot setValue: " + value);
        if (enable) {
            WifiTetherUtil.startTethering(mTetheringManager,
                    new TetheringManager.StartTetheringCallback() {
                    @Override
                    public void onTetheringFailed(int error) {
                        LOG.e("onTetheringFailed error=" + error);
                    }
                });
        } else {
            WifiTetherUtil.stopTethering(mTetheringManager);
        }
    }



    @Override
    protected void onFirstObserverAdded() {
        if (mWifiManager != null) {
            mWifiManager.registerSoftApCallback(mContext.getMainExecutor(), mSoftApCallback);
        }
    }

    @Override
    protected void onLastObserverRemoved() {
        if (mWifiManager != null) {
            mWifiManager.unregisterSoftApCallback(mSoftApCallback);
        }
    }
}
