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

package com.android.car.settings.activityembedding;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.window.embedding.ActivityEmbeddingController;
import androidx.window.embedding.SplitController;

import com.android.car.settings.R;
import com.android.car.settings.common.Logger;
import com.android.car.settings.common.TopLevelMenuFragment;
/**
 * Utility class for retrieving Activity Embedding configurations to handle dual-pane layout.
 */
public class ActivityEmbeddingUtils {
    public static final String EXTRA_IS_PLACEHOLDER_ACTIVITY =
            "com.android.car.settings.EXTRA_IS_PLACEHOLDER_ACTIVITY";
    // The smallest value of the smallest-width (sw) of the window in any rotation when
    // the split should be used.
    // Without rotation enabled, it is safe to set this number to 0dp;
    private static final int MIN_SMALLEST_SCREEN_SPLIT_WIDTH_DP = 0;

    private static final Logger LOG = new Logger(ActivityEmbeddingUtils.class);

    private static float sSplitRatio;

    /**
     * Returns {@code true} if Activity Split API is enabled and CarSettings is
     * not configured to force single pane.
     */
    public static boolean isEmbeddingActivityEnabled(Context context) {
        SplitController.SplitSupportStatus splitStatus =
                SplitController.getInstance(context).getSplitSupportStatus();
        LOG.v("Current embedding backend split status: " + splitStatus);
        boolean configForceSinglePane = context.getResources().getBoolean(
                R.bool.config_global_force_single_pane);
        return splitStatus == SplitController.SplitSupportStatus.SPLIT_AVAILABLE
                && !configForceSinglePane;
    }

    /**
     * Returns {@code true} if activity embedding is enabled by the system and CarSettings has
     * activated Activity Embedding based on the current application context.
     */
    public static boolean isEmbeddingSplitActivated(Activity activity) {
        return isEmbeddingActivityEnabled(activity)
                && ActivityEmbeddingController.getInstance(activity).isActivityEmbedded(activity);
    }

    /** Get the smallest pixel value of WIDTH of the window when the split should be used. */
    static int getMinCurrentScreenSplitWidthDp(Context context) {
        return context.getResources().getInteger(R.integer.config_activity_embed_split_min_cur_dp);
    }

    /**
     * Get the smallest pixel value of the SMALLEST-WIDTH (sw) of the window in any rotation when
     * the split should be used.
     * Effectively, (sw) is the height in dp when the width > height. Without rotation enabled, it
     * is safe to set this number to 0dp;
     */
    static int getMinSmallestScreenSplitWidthDp() {
        return MIN_SMALLEST_SCREEN_SPLIT_WIDTH_DP;
    }

    /**
     * Returns the ratio of the screen reserved for the left pane of Settings.
     */
    static float getSplitRatio(Context context) {
        return getSplitRatio(context, 0);
    }

    /**
     * Returns the ratio of the screen reserved for the left pane of Settings for a specific
     * parent width.
     */
    static float getSplitRatio(Context context, int parentWindowWidth) {
        int windowWidth = parentWindowWidth;
        if (windowWidth <= 0) {
            WindowManager wm = context.getSystemService(WindowManager.class);
            windowWidth = wm.getCurrentWindowMetrics().getBounds().width();
        }
        if (windowWidth <= 0) {
            LOG.e("Invalid window width: " + windowWidth
                    + ". Returning 0 to trigger SPLIT_TYPE_EXPAND (single pane).");
            return 0f;
        }

        // Step 1: Space reserved for top level icons
        float iconSpace = context.getResources().getDimension(R.dimen.icon_size)
                        + context.getResources().getDimension(
                                        R.dimen.ap_preference_item_icon_margin_end);

        // Step 2: Space reserved for the longest displaying in top level menu
        final String longestText = TopLevelMenuFragment.getLongestTopLevelText(context);
        TextView sampleTextView = new TextView(context);
        sampleTextView.setTextAppearance(R.style.TextAppearance_CarUi_PreferenceTitle);
        sampleTextView.setText(longestText);
        sampleTextView.measure(
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        float maxTextWidth = sampleTextView.getMeasuredWidth();

        // Step 3: Space reserved for margins and scrollbar
        float margins = context.getResources().getDimension(
                        R.dimen.top_level_recyclerview_margin_horizontal) * 2;

        // Step 4: Space reserved for top level edge fading
        float fadingEdgeBuffer = context.getResources().getDimension(
                        R.dimen.button_fading_edge_length);

        // Step 5: Space reserved for divider line between left and right pane
        float dividerWidth = context.getResources().getDimension(
                        R.dimen.top_level_divider_width);

        float measuredMenuWidth = iconSpace + maxTextWidth + margins + fadingEdgeBuffer
                        + dividerWidth;

        return measuredMenuWidth / (float) windowWidth;
    }

    /**
     * Returns the Intent to launch the default activity in dual-pane settings.
     */
    public static Intent getPlaceholderIntent(Context context) {
        return new Intent()
                .setClassName(context.getPackageName(),
                        context.getString(R.string.config_homepage_placeholder_class))
                .putExtra(EXTRA_IS_PLACEHOLDER_ACTIVITY, true);
    }

    /**
     * Returns the preference key of the default activity dual-pane settings.
     */
    public static String getPlaceholderPreferenceHighlightKey(Context context) {
        return context.getResources().getString(
                R.string.config_homepage_placeholder_preference_key);
    }

    /**
     * Returns the well-formed ComponentName String for the activity-alias for
     * {@link com.android.car.settings.common.CarSettingActivities.HomepageActivity}.
     */
    static String getHomepageActivityAliasName(Context context) {
        return context.getResources().getString(R.string.config_homepage_activity_alias_name);
    }

    private static int getTaskAreaCurrentWindowWidth(Context context) {
        WindowManager wm = context.getSystemService(WindowManager.class);
        return wm.getCurrentWindowMetrics().getBounds().width();
    }
}
