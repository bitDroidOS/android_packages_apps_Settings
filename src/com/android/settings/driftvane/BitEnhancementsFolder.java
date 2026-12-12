/*
 * SPDX-FileCopyrightText: bitDroid
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.driftvane;

import android.app.settings.SettingsEnums;
import android.os.Bundle;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

/** One folder of bitDroid Enhancements; the folder's XML comes in the "bit_xml" argument. */
public class BitEnhancementsFolder extends SettingsPreferenceFragment {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        String name = args == null ? null : args.getString("bit_xml");
        int res = name == null ? 0
                : getResources().getIdentifier(name, "xml", getContext().getPackageName());
        addPreferencesFromResource(res != 0 ? res : R.xml.bit_folder_about);
    }

    @Override
    public void onResume() {
        super.onResume();
        // the folder's own name in the toolbar (opened from a plain link it has none)
        if (getActivity() != null && getPreferenceScreen() != null
                && getPreferenceScreen().getTitle() != null) {
            getActivity().setTitle(getPreferenceScreen().getTitle());
        }
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }
}
