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

package com.android.car.settings.integration.navigation;

import static org.junit.Assert.assertTrue;

import android.util.Log;

import androidx.annotation.Nullable;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.BySelector;
import androidx.test.uiautomator.Direction;
import androidx.test.uiautomator.StaleObjectException;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.UiObjectNotFoundException;
import androidx.test.uiautomator.UiScrollable;
import androidx.test.uiautomator.UiSelector;
import androidx.test.uiautomator.Until;

import java.util.List;

/**
 * Implementation of {@link ScrollNavigator} using Android UIAutomator APIs.
 */
public class ScrollNavigatorImpl implements ScrollNavigator {

    private static final String TAG = "ScrollNavigatorImpl";
    private static final int TIMEOUT_MS = 5000;
    private static final int UI_RESPONSE_TIMEOUT_MS = 5000;
    private static final int MAX_NUM_SCROLLABLES = 2;

    private static final String[] LAYOUT_RESOURCE_IDS = {
        "com.chassis.car.ui.plugin:id/car_ui_recycler_view",
        "com.chassis.car.ui.plugin:id/car_ui_internal_recycler_view"
    };

    private final UiDevice mDevice;

    public ScrollNavigatorImpl(UiDevice device) {
        if (device == null) {
            throw new IllegalArgumentException("UiDevice cannot be null");
        }
        this.mDevice = device;
    }

    @Override
    public List<UiObject2> scrollToAndFindAll(String text) {
        BySelector by = By.text(text);
        if (mDevice.hasObject(by)) {
            Log.d(TAG, String.format("'%s' is found on screen.", text));
            return mDevice.wait(Until.findObjects(by), UI_RESPONSE_TIMEOUT_MS);
        }
        Log.d(TAG, String.format("'%s' is not found on screen. Start scrolling.", text));

        for (int i = 0; i < MAX_NUM_SCROLLABLES; i++) {
            UiScrollable scrollable =
                    new UiScrollable(new UiSelector().scrollable(true).instance(i));
            scrollable.setMaxSearchSwipes(10);
            try {
                scrollable.scrollTextIntoView(text);
            } catch (UiObjectNotFoundException e) {
                // Ignore the exception if there's no scroll bar.
            }
            if (mDevice.hasObject(by)) {
                Log.d(TAG, String.format("'%s' is found after scrolling [%d].", text, i));
                return mDevice.wait(Until.findObjects(by), UI_RESPONSE_TIMEOUT_MS);
            }
        }

        mDevice.waitForIdle();
        Log.d(TAG, String.format("Finished scrolling '%s' into view.", text));

        Log.d(TAG, String.format("Retrying [%s] with resource ids.", by.toString()));
        return scrollToAndFindAllWithResourceId(by, LAYOUT_RESOURCE_IDS);
    }

    @Override
    public List<UiObject2> scrollHorizontallyAndFindAll(String text) {
        BySelector by = By.text(text);
        if (mDevice.hasObject(by)) {
            Log.d(TAG, String.format("'%s' is found on screen.", text));
            return mDevice.wait(Until.findObjects(by), UI_RESPONSE_TIMEOUT_MS);
        }
        Log.d(TAG, String.format("'%s' is not found on screen. Start horizontal scrolling.", text));

        for (int i = 0; i < MAX_NUM_SCROLLABLES; i++) {
            UiScrollable scrollable =
                    new UiScrollable(new UiSelector().scrollable(true).instance(i));
            scrollable.setAsHorizontalList();
            scrollable.setMaxSearchSwipes(10);
            try {
                scrollable.scrollIntoView(new UiSelector().text(text));
            } catch (UiObjectNotFoundException e) {
                // Ignore the exception if there's no scroll bar.
            }
            if (mDevice.hasObject(by)) {
                Log.d(TAG, String.format("'%s' is found after scrolling [%d].", text, i));
                break;
            }
        }

        mDevice.waitForIdle();
        Log.d(TAG, String.format("Finished scrolling '%s' into view.", text));
        return mDevice.wait(Until.findObjects(by), UI_RESPONSE_TIMEOUT_MS);
    }

    @Override
    @Nullable
    public UiObject2 scrollToText(String text) {
        List<UiObject2> objs = scrollToAndFindAll(text);
        return (objs != null && !objs.isEmpty()) ? objs.get(0) : null;
    }

    @Override
    public UiObject2 assertScrollToAndFind(String text) {
        List<UiObject2> objs = scrollToAndFindAll(text);
        assertTrue(String.format("Failed to find '%s'.", text), objs != null && !objs.isEmpty());
        return objs.get(0);
    }

    @Override
    public UiObject2 assertScrollHorizontallyAndFind(String text) {
        List<UiObject2> objs = scrollHorizontallyAndFindAll(text);
        assertTrue(String.format("Failed to find '%s'.", text), objs != null && !objs.isEmpty());
        return objs.get(0);
    }

    @Override
    public UiObject2 assertScrollToAndFindLast(String text) {
        List<UiObject2> objs = scrollToAndFindAll(text);
        assertTrue("Failed to find '" + text + "'.", objs != null && !objs.isEmpty());
        return objs.get(objs.size() - 1);
    }

    private List<UiObject2> scrollToAndFindAllWithResourceId(BySelector by, String[] resourceIds) {
        for (String objectPaneId : resourceIds) {
            Log.d(
                    TAG,
                    String.format(
                            "Searching for [%s] on layout with Resource ID=[%s]",
                            by.toString(), objectPaneId));
            List<UiObject2> scrollableViews =
                    mDevice.wait(Until.findObjects(By.res(objectPaneId)), UI_RESPONSE_TIMEOUT_MS);
            if (scrollableViews != null) {
                for (UiObject2 scrollableView : scrollableViews) {
                    try {
                        if (!scrollableView.isScrollable()) {
                            scrollableView = scrollableView.findObject(By.scrollable(true));
                        }
                        if (scrollableView != null) {
                            if (scrollableView.scrollUntil(Direction.DOWN, Until.findObject(by))
                                            != null
                                    || scrollableView.scrollUntil(
                                                    Direction.UP, Until.findObject(by))
                                            != null) {
                                Log.d(
                                        TAG,
                                        String.format(
                                                "Found item:[%s] in resource id=[%s]",
                                                by.toString(), objectPaneId));
                                return mDevice.findObjects(by);
                            }
                        }
                    } catch (StaleObjectException e) {
                        // Nothing to do. Skipping.
                    }
                }
            } else {
                Log.d(
                        TAG,
                        String.format(
                                "Unable to find any objects with Resource ID=[%s]", objectPaneId));
            }
        }
        Log.d(TAG, String.format("Item [%s] not found.", by.toString()));
        mDevice.waitForIdle();
        return mDevice.wait(Until.findObjects(by), UI_RESPONSE_TIMEOUT_MS);
    }
}
