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

package com.android.car.settings.bluetooth.audiosharing;

import android.content.Context;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.preference.PreferenceViewHolder;

import com.android.car.settings.R;
import com.android.car.ui.preference.CarUiTwoActionIconPreference;

/**
 * Custom preference for Audio Sharing Stream Name that tints the secondary action icon (QR) to
 * accent color and adds extra margin from the divider.
 */
public class AudioSharingStreamNamePreference extends CarUiTwoActionIconPreference {

    public AudioSharingStreamNamePreference(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    public AudioSharingStreamNamePreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public AudioSharingStreamNamePreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public AudioSharingStreamNamePreference(Context context) {
        super(context);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);

        ImageView iconView = (ImageView) holder.findViewById(R.id.car_ui_secondary_action_concrete);
        if (iconView != null) {
            // Tint to accent color
            TypedValue typedValue = new TypedValue();
            getContext().getTheme().resolveAttribute(android.R.attr.colorAccent, typedValue, true);
            iconView.setImageTintList(getContext().getColorStateList(typedValue.resourceId));
        }

        View secondaryAction = holder.findViewById(R.id.car_ui_secondary_action);
        if (secondaryAction != null) {
            // Add left margin to increase space from divider
            ViewGroup.MarginLayoutParams params =
                    (ViewGroup.MarginLayoutParams) secondaryAction.getLayoutParams();
            int extraMargin = getContext().getResources().getDimensionPixelSize(
                    R.dimen.audio_sharing_qr_icon_extra_margin_left);
            params.leftMargin = extraMargin;
            secondaryAction.setLayoutParams(params);
        }
    }
}
