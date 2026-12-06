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

import static com.google.common.truth.Truth.assertThat;

import static org.testng.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.net.TetheringManager;
import android.net.wifi.WifiManager;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.concurrent.Executor;

@RunWith(AndroidJUnit4.class)
public class WifiHotspotStoreTest {

    private Context mContext;
    private WifiHotspotStore mStore;

    @Mock
    private WifiManager mMockWifiManager;
    @Mock
    private TetheringManager mMockTetheringManager;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mContext = spy(ApplicationProvider.getApplicationContext());

        when(mContext.getSystemService(WifiManager.class)).thenReturn(mMockWifiManager);
        when(mContext.getSystemService(TetheringManager.class)).thenReturn(mMockTetheringManager);
        when(mContext.getMainExecutor()).thenReturn(Runnable::run);

        mStore = new WifiHotspotStore(mContext);
    }

    /**
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest.
     * Invalid key should return null instead of raising exception.
     */
    @Test
    public void getValue_invalidKey_returnsNull() {
        Object value = mStore.getValue("invalid_key", Boolean.class);
        assertThat(value).isNull();
    }

    /**
     * Return false to indicate that WiFi hotspot is not available. This test should be updated if
     * we decide to raise Exception later instead.
     */
    @Test
    public void getValue_wifiManagerNull_returnsFalse() {
        Context context = mock(Context.class);
        when(context.getSystemService(WifiManager.class)).thenReturn(null);
        WifiHotspotStore store = new WifiHotspotStore(context);

        Boolean value = store.getValue(WifiHotspotStore.KEY, Boolean.class);
        assertThat(value).isFalse();
    }

    /** Core functionality of data store. When ENABLED the store should return true */
    @Test
    public void getValue_wifiApEnabled_returnsTrue() {
        when(mMockWifiManager.getWifiApState()).thenReturn(WifiManager.WIFI_AP_STATE_ENABLED);

        Boolean value = mStore.getValue(WifiHotspotStore.KEY, Boolean.class);
        assertThat(value).isTrue();
    }

    /**
     * Special case for transition state. The current behavior is to report {@code true} to user
     * so that any UI components listening shall toggles flip to "enabled".
     */
    @Test
    public void getValue_wifiApEnabling_returnsTrue() {
        when(mMockWifiManager.getWifiApState()).thenReturn(WifiManager.WIFI_AP_STATE_ENABLING);

        Boolean value = mStore.getValue(WifiHotspotStore.KEY, Boolean.class);
        assertThat(value).isTrue();
    }

    /** Core functionality of data store. When DISABLED the store should return false */
    @Test
    public void getValue_wifiApDisabled_returnsFalse() {
        when(mMockWifiManager.getWifiApState()).thenReturn(WifiManager.WIFI_AP_STATE_DISABLED);

        Boolean value = mStore.getValue(WifiHotspotStore.KEY, Boolean.class);
        assertThat(value).isFalse();
    }

    /**
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest.
     * Invalid key should return null instead of raising exception.
     */
    @Test
    public void setValue_invalidKey_doesNotInteract() {
        mStore.setValue("invalid_key", Boolean.class, true);
        verify(mMockTetheringManager, org.mockito.Mockito.never())
                .startTethering(eq(TetheringManager.TETHERING_WIFI), any(), any());
    }

    /**
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest.
     * Invalid type on SET should raise Exceptions.
     */
    @Test
    public void setValue_invalidType_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () ->
                mStore.setValue(WifiHotspotStore.KEY, String.class, "not a boolean")
        );
    }

    /** Edge case where tethering manager is null. Set should not raise exceptions. */
    @Test
    public void setValue_tetheringManagerNull_returnsSafely() {
        Context context = mock(Context.class);
        when(context.getSystemService(WifiManager.class)).thenReturn(mMockWifiManager);
        when(context.getSystemService(TetheringManager.class)).thenReturn(null);
        WifiHotspotStore store = new WifiHotspotStore(context);

        // Do not need to verify() or assert(), only that this returns without raising exception.
        store.setValue(WifiHotspotStore.KEY, Boolean.class, true);
    }

    /** Core functionality of data store. When set true is called, start tethering. */
    @Test
    public void setValue_enableTrue_startsTethering() {
        mStore.setValue(WifiHotspotStore.KEY, Boolean.class, true);
        verify(mMockTetheringManager).startTethering(
                eq(TetheringManager.TETHERING_WIFI),
                any(Executor.class),
                any(TetheringManager.StartTetheringCallback.class)
        );
    }

    /** Core functionality of data store. When set false is called, stop tethering. */
    @Test
    public void setValue_enableFalse_stopsTethering() {
        mStore.setValue(WifiHotspotStore.KEY, Boolean.class, false);
        verify(mMockTetheringManager).stopTethering(eq(TetheringManager.TETHERING_WIFI));
    }

    /** Tests that contains returns true on predefined key */
    @Test
    public void contains_validKey_returnsTrue() {
        assertThat(mStore.contains(WifiHotspotStore.KEY)).isTrue();
    }

    /**
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest.
     * Invalid key should return null instead of raising exception.
     */
    @Test
    public void contains_invalidKey_returnsFalse() {
        assertThat(mStore.contains("invalid_key")).isFalse();
    }
}
