/*
 * SPDX-FileCopyrightText: bitDroid
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.driftvane;

import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.AttributeSet;

import androidx.preference.SwitchPreferenceCompat;

import java.util.ArrayList;
import java.util.List;

/**
 * A status bar icon switch: on = the icon shows. Key is "bit_icon_" + the icon's slot; hidden
 * slots are kept in Settings.Secure "icon_blacklist", the list SystemUI already reads.
 */
public class BitIconSwitchPreference extends SwitchPreferenceCompat {
    private static final String LIST = "icon_blacklist";

    public BitIconSwitchPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setPersistent(false);
    }

    private String slot() {
        String k = getKey() == null ? "" : getKey();
        return k.startsWith("bit_icon_") ? k.substring("bit_icon_".length()) : k;
    }

    private List<String> hidden() {
        String v = Settings.Secure.getString(getContext().getContentResolver(), LIST);
        List<String> out = new ArrayList<>();
        if (!TextUtils.isEmpty(v)) {
            for (String s : v.split(",")) if (!s.trim().isEmpty()) out.add(s.trim());
        }
        return out;
    }

    @Override
    public void onAttached() {
        super.onAttached();
        setChecked(!hidden().contains(slot()));
    }

    @Override
    protected void onClick() {
        super.onClick();
        List<String> h = hidden();
        h.remove(slot());
        if (!isChecked()) h.add(slot());
        Settings.Secure.putString(getContext().getContentResolver(), LIST, TextUtils.join(",", h));
    }
}
