/*
 * SPDX-FileCopyrightText: bitDroid
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.driftvane;

import android.content.Context;
import android.provider.Settings;
import android.util.AttributeSet;

import androidx.preference.ListPreference;

/**
 * A ListPreference backed by a Settings.Secure integer (the island style and popup background).
 * The Lineage SDK has no secure-settings list preference, so this is ours.
 */
public class BitSecureListPreference extends ListPreference {

    public BitSecureListPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setPersistent(true);
    }

    private int def(String fallback) {
        try {
            return Integer.parseInt(fallback);
        } catch (Exception e) {
            return 0;
        }
    }

    @Override
    protected boolean persistString(String value) {
        try {
            Settings.Secure.putInt(getContext().getContentResolver(), getKey(), Integer.parseInt(value));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    protected String getPersistedString(String defaultReturnValue) {
        return String.valueOf(Settings.Secure.getInt(getContext().getContentResolver(), getKey(),
                def(defaultReturnValue)));
    }

    @Override
    protected void onSetInitialValue(Object defaultValue) {
        setValue(getPersistedString(defaultValue == null ? "0" : defaultValue.toString()));
    }
}
