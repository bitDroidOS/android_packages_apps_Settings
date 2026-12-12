/*
 * SPDX-FileCopyrightText: bitDroid
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.driftvane;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.SystemProperties;
import android.util.AttributeSet;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

/**
 * bitDroid: the big Bloom card at the top of About phone, with the turning cookie logo, the
 * version, the device and its maintainer, and buttons for the website and the source.
 */
public class BitdroidAboutHeaderPreference extends Preference {

    public BitdroidAboutHeaderPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.bitdroid_about_header);
        setSelectable(false);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        String ver = SystemProperties.get("ro.lineage.display.version",
                SystemProperties.get("ro.lineage.version", Build.VERSION.RELEASE));
        String device = Build.MODEL;
        String codename = SystemProperties.get("ro.lineage.device", Build.DEVICE);
        String maint = maintainerFor(codename);
        ((TextView) holder.findViewById(R.id.bitdroid_about_version)).setText(
                "Version " + ver.replace("LineageOS", "bitDroid").replace("lineage-", "")
                        + " · Android " + Build.VERSION.RELEASE);
        ((TextView) holder.findViewById(R.id.bitdroid_about_device)).setText(
                device + " (" + codename + ")");
        ((TextView) holder.findViewById(R.id.bitdroid_about_maintainer)).setText(
                "Maintained by " + maint);
        holder.findViewById(R.id.bitdroid_about_site).setOnClickListener(v ->
                open("https://bitdroidos.github.io"));
        holder.findViewById(R.id.bitdroid_about_source).setOnClickListener(v ->
                open("https://github.com/bitDroidOS"));
    }

    private static String maintainerFor(String codename) {
        switch (codename) {
            case "blazer": case "mustang": return "@jpb896";
            case "rango": return "@Dragynbane222";
            default: return "Alex Desrosier";
        }
    }

    private void open(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
        } catch (Exception ignored) { }
    }
}
