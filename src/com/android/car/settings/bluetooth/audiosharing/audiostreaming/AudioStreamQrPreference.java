/*
 * Copyright (C) 2025 The Android Open Source Project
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

package com.android.car.settings.bluetooth.audiosharing.audiostreaming;

import android.content.Context;
import android.graphics.Bitmap;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.preference.PreferenceViewHolder;

import com.android.car.settings.R;
import com.android.car.ui.preference.CarUiPreference;

/**
 * A Preference used to show the QR code for joining the broadcast stream.
 */
public class AudioStreamQrPreference extends CarUiPreference {

    private Bitmap mImage;
    private String mPassword;

    public AudioStreamQrPreference(
            Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    public AudioStreamQrPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public AudioStreamQrPreference(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public AudioStreamQrPreference(Context context) {
        this(context, null);
    }

    private void init() {
        setLayoutResource(R.layout.audio_stream_qr_preference);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        ImageView qrCode = (ImageView) holder.findViewById(R.id.audio_sharing_qr_code);
        if (qrCode != null && mImage != null) {
            qrCode.setImageBitmap(mImage);
        }
        TextView passwordView = (TextView) holder.findViewById(R.id.audio_sharing_password);
        if (passwordView != null) {
            if (TextUtils.isEmpty(mPassword)) {
                passwordView.setVisibility(View.GONE);
            } else {
                String passwordText = getContext().getString(
                        R.string.audio_stream_qr_code_password, mPassword);
                passwordView.setText(passwordText);
                passwordView.setVisibility(View.VISIBLE);
            }
        }
    }

    /**
     * Sets information for this preference.
     */
    public void setPreferenceInfo(Bitmap bmp, @Nullable String password) {
        mImage = bmp;
        mPassword = password;
        notifyChanged();
    }
}
