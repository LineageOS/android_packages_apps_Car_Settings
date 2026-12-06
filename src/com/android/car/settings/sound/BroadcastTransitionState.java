/*
 * Copyright (C) 2024 The Android Open Source Project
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

package com.android.car.settings.sound;

/**
 * Tracks in-flight broadcast transition states to prevent duplicate operations
 * and coordinate broadcast startup, teardown, and audio route selection.
 */
public class BroadcastTransitionState {
    private boolean mStoppingBroadcast;
    private boolean mStartingBroadcast;
    private boolean mSelectingBroadcast;

    public boolean isStoppingBroadcast() {
        return mStoppingBroadcast;
    }

    public void setStoppingBroadcast(boolean stoppingBroadcast) {
        mStoppingBroadcast = stoppingBroadcast;
    }

    public boolean isStartingBroadcast() {
        return mStartingBroadcast;
    }

    public void setStartingBroadcast(boolean startingBroadcast) {
        mStartingBroadcast = startingBroadcast;
    }

    public boolean isSelectingBroadcast() {
        return mSelectingBroadcast;
    }

    public void setSelectingBroadcast(boolean selectingBroadcast) {
        mSelectingBroadcast = selectingBroadcast;
    }

    /** Resets all in-flight broadcast transition states. */
    public void reset() {
        mStoppingBroadcast = false;
        mStartingBroadcast = false;
        mSelectingBroadcast = false;
    }
}
