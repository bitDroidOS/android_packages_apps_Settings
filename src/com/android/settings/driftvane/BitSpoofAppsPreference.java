/*
 * SPDX-FileCopyrightText: bitDroid
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.driftvane;

import android.app.AlertDialog;
import android.content.Context;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.widget.EditText;

import androidx.preference.Preference;

/** Apps that see the phone as a Pixel 10 Pro XL (Settings.System "bitdroid_spoof_apps", comma list). */
public class BitSpoofAppsPreference extends Preference {

    static final String KEY = "bitdroid_spoof_apps";

    public BitSpoofAppsPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setPersistent(false);
    }

    @Override
    public void onAttached() {
        super.onAttached();
        update();
    }

    private void update() {
        String v = Settings.System.getString(getContext().getContentResolver(), KEY);
        setSummary(TextUtils.isEmpty(v) ? "None. Tap to add package names." : v.replace(",", ", "));
    }

    @Override
    protected void onClick() {
        EditText box = new EditText(getContext());
        box.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        box.setHint("com.example.app, com.other.app");
        box.setText(Settings.System.getString(getContext().getContentResolver(), KEY));
        new AlertDialog.Builder(getContext())
                .setTitle(getTitle())
                .setMessage("Package names, separated by commas. Restart the app after changing.")
                .setView(box)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    String clean = box.getText().toString().replaceAll("[^A-Za-z0-9_.,]", "")
                            .replaceAll(",+", ",").replaceAll("^,|,$", "");
                    Settings.System.putString(getContext().getContentResolver(), KEY,
                            clean.isEmpty() ? null : clean);
                    update();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
