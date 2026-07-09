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

package com.android.car.settings.applications.specialaccess.computercontrol;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.IdRes;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.car.settings.R;

/**
 * Custom Preference for displaying the Agent app and Target app header info.
 */
public class ComputerControlConsentDetailsHeaderPreference extends Preference {

    private Drawable mAgentIcon;
    private Drawable mTargetIcon;
    private CharSequence mAgentLabel;
    private CharSequence mSubHeading;
    private CharSequence mContentHeading;

    public ComputerControlConsentDetailsHeaderPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ComputerControlConsentDetailsHeaderPreference(Context context) {
        super(context);
        init();
    }

    private void init() {
        setLayoutResource(R.layout.computer_control_consent_details_header);
        setSelectable(false);
    }

    /** Sets the Agent application icon. */
    public void setAgentIcon(Drawable agentIcon) {
        if (agentIcon != mAgentIcon) {
            mAgentIcon = agentIcon;
            notifyChanged();
        }
    }

    /** Sets the Target application icon. */
    public void setTargetIcon(Drawable targetIcon) {
        if (targetIcon != mTargetIcon) {
            mTargetIcon = targetIcon;
            notifyChanged();
        }
    }

    /** Sets the Agent application label. */
    public void setAgentLabel(CharSequence agentLabel) {
        if (!TextUtils.equals(agentLabel, mAgentLabel)) {
            mAgentLabel = agentLabel;
            notifyChanged();
        }
    }

    /** Sets the top sub-heading text. */
    public void setSubHeading(CharSequence subHeading) {
        if (!TextUtils.equals(subHeading, mSubHeading)) {
            mSubHeading = subHeading;
            notifyChanged();
        }
    }

    /** Sets the main content heading text. */
    public void setContentHeading(CharSequence contentHeading) {
        if (!TextUtils.equals(contentHeading, mContentHeading)) {
            mContentHeading = contentHeading;
            notifyChanged();
        }
    }

    Drawable getAgentIcon() {
        return mAgentIcon;
    }

    Drawable getTargetIcon() {
        return mTargetIcon;
    }

    CharSequence getAgentLabel() {
        return mAgentLabel;
    }

    CharSequence getSubHeading() {
        return mSubHeading;
    }

    CharSequence getContentHeading() {
        return mContentHeading;
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        View itemView = holder.itemView;
        setIconView(itemView, R.id.agent_app_icon, mAgentIcon);
        setIconView(itemView, R.id.target_app_icon, mTargetIcon);
        setTextView(itemView, R.id.agent_app_label, mAgentLabel);
        setTextView(itemView, R.id.sub_heading, mSubHeading);
        setTextView(itemView, R.id.content_heading, mContentHeading);
    }

    private void setTextView(View view, @IdRes int id, CharSequence text) {
        TextView textView = view.findViewById(id);
        if (textView != null) {
            textView.setText(text);
            textView.setVisibility(TextUtils.isEmpty(text) ? View.GONE : View.VISIBLE);
        }
    }

    private void setIconView(View view, @IdRes int id, Drawable icon) {
        ImageView iconView = view.findViewById(id);
        if (iconView != null) {
            iconView.setImageDrawable(icon);
            iconView.setVisibility(icon == null ? View.GONE : View.VISIBLE);
        }
    }
}
