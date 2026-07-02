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

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;

import com.android.car.settings.R;
import com.android.car.settings.common.PreferenceController;
import com.android.car.settings.common.SettingsFragment;
import com.android.car.ui.AlertDialogBuilder;
import com.android.settingslib.bluetooth.LocalBluetoothLeBroadcast;
import com.android.settingslib.bluetooth.LocalBluetoothManager;

import java.util.Objects;

/**
 * Dialog fragment for editing the audio sharing stream name.
 * The custom implementation is needed because this dialog is opened from a
 * {@code CarUiTwoActionIconPreference} and not from a {@code EditTextPreference} as in other
 * cases but the implementation is still consistent with other dialogs.
 */
public class StreamNameEditDialogFragment extends DialogFragment implements TextWatcher,
        TextView.OnEditorActionListener {

    public static final String TAG = "StreamNameEditDialogFragment";
    private static final String ARG_PREF_KEY = "pref_key";
    private static final String ARG_CURRENT_NAME = "current_name";
    private static final String KEY_NAME = "stream_name";

    private AlertDialog mAlertDialog;
    private String mStreamName;
    private String mOriginalName;

    /**
     * Creates a new instance of {@link StreamNameEditDialogFragment}.
     *
     * @param prefKey the preference key
     * @param currentName the current stream name
     * @return the dialog fragment instance
     */
    public static StreamNameEditDialogFragment newInstance(String prefKey, String currentName) {
        StreamNameEditDialogFragment fragment = new StreamNameEditDialogFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PREF_KEY, prefKey);
        args.putString(ARG_CURRENT_NAME, currentName);
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        String prefKey = getArguments().getString(ARG_PREF_KEY);
        mOriginalName = getArguments().getString(ARG_CURRENT_NAME);
        mStreamName = mOriginalName;
        if (savedInstanceState != null) {
            mStreamName = savedInstanceState.getString(KEY_NAME, mOriginalName);
        }

        Context context = requireContext();
        AlertDialogBuilder builder = new AlertDialogBuilder(context)
                .setTitle(R.string.audio_sharing_stream_name_title)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    updateStreamName(getEditedName());
                    notifyController(prefKey);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .setEditBox(mStreamName, /* textChangedListener= */ this, /* inputFilters= */ null,
                        InputType.TYPE_CLASS_TEXT);

        mAlertDialog = builder.create();

        mAlertDialog.setOnShowListener(d -> {
            EditText nameView = getNameView();
            if (mStreamName != null && nameView != null) {
                nameView.setSelection(mStreamName.length());
            }
            if (nameView != null) {
                nameView.setOnEditorActionListener(this);
                nameView.setImeOptions(EditorInfo.IME_ACTION_DONE);
                if (nameView.requestFocus()) {
                    InputMethodManager imm = context.getSystemService(InputMethodManager.class);
                    if (imm != null) {
                        imm.showSoftInput(nameView, InputMethodManager.SHOW_IMPLICIT);
                    }
                }
            }
            refreshOkButton();
        });

        return mAlertDialog;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_NAME, getEditedName());
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
        mStreamName = s.toString();
    }

    @Override
    public void afterTextChanged(Editable s) {
        refreshOkButton();
    }

    @Override
    public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
        if (actionId == EditorInfo.IME_ACTION_DONE) {
            String editedName = getEditedName();
            if (TextUtils.isEmpty(editedName)) {
                return false;
            }
            updateStreamName(editedName);
            notifyController(getArguments().getString(ARG_PREF_KEY));
            if (mAlertDialog != null && mAlertDialog.isShowing()) {
                mAlertDialog.dismiss();
            }
            return true;
        }
        return false;
    }

    private void refreshOkButton() {
        if (mAlertDialog != null) {
            Button okButton = mAlertDialog.getButton(DialogInterface.BUTTON_POSITIVE);
            if (okButton != null) {
                String editedName = getEditedName();
                okButton.setEnabled(
                        !TextUtils.isEmpty(editedName) && !Objects.equals(editedName,
                                mOriginalName));
            }
        }
    }

    private String getEditedName() {
        return mStreamName != null ? mStreamName.trim() : "";
    }

    private EditText getNameView() {
        return mAlertDialog.getWindow().findViewById(R.id.textbox);
    }

    private void notifyController(String prefKey) {
        Fragment target = getTargetFragment();
        if (target instanceof SettingsFragment) {
            SettingsFragment sf = (SettingsFragment) target;
            PreferenceController controller = sf.getPreferenceControllersLookup().get(prefKey);
            if (controller != null) {
                controller.refreshUi();
            }
        }
    }

    private void updateStreamName(String newName) {
        LocalBluetoothManager btManager =
                LocalBluetoothManager.getInstance(requireContext(), null);
        if (btManager != null && btManager.getProfileManager() != null) {
            LocalBluetoothLeBroadcast broadcast =
                    btManager.getProfileManager().getLeAudioBroadcastProfile();
            if (broadcast != null) {
                broadcast.setBroadcastName(newName);
                if (!broadcast.getAllBroadcastMetadata().isEmpty()) {
                    broadcast.updateBroadcast();
                }
            }
        }
    }
}
