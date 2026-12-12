/*
 * SPDX-FileCopyrightText: bitDroid
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.driftvane;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

/**
 * bitDroid: the system font, picked from cards that each show "Aa" in that font. A font is a
 * theme overlay (category android.theme.customization.font) that the system theme engine turns
 * on; only fonts whose overlay is actually installed in the ROM are shown. The choice is also saved
 * for the system (bitdroid_font_family), which makes it the default font of EVERY app from the
 * next start, so a quick restart puts it on every letter of the phone.
 */
public class BitFontPreference extends Preference {
    /** overlay package (null = default), preview family, name */
    private static final String[][] FONTS = {
            {null, "sans-serif", "Default"},
            {"com.bitdroid.font.rounded", "bit-rounded", "Rounded"},
            {"com.bitdroid.font.poppins", "bit-poppins", "Poppins"},
            {"com.bitdroid.font.dmsans", "bit-dmsans", "DM Sans"},
            {"com.bitdroid.font.montserrat", "bit-montserrat", "Montserrat"},
            {"com.bitdroid.font.casual", "casual", "Casual"},
            {"com.android.theme.font.notoserifsource", "serif", "Serif"},
    };

    public BitFontPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.bitdroid_card_rows);
        setSelectable(false);
    }

    private static boolean installed(Context ctx, String pkg) {
        if (pkg == null) return true;
        try {
            ctx.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        Context ctx = getContext();
        float d = ctx.getResources().getDisplayMetrics().density;
        LinearLayout row = (LinearLayout) holder.findViewById(R.id.bit_row1);
        if (row == null) return;
        row.removeAllViews();
        String cur = BitThemeJson.font(ctx);
        String curName = "Default";
        for (String[] f : FONTS) {
            final String pkg = f[0];
            if (!installed(ctx, pkg)) continue;
            boolean sel = (pkg == null && cur == null) || (pkg != null && pkg.equals(cur));
            if (sel) curName = f[2];
            final String family = f[1];
            final String name = f[2];
            row.addView(card(ctx, d, f[1], f[2], sel, () -> {
                if (sel) return;
                BitThemeJson.setFont(ctx, pkg);
                android.provider.Settings.Secure.putString(ctx.getContentResolver(), "bitdroid_font_family",
                        pkg == null ? "" : family);
                // switching the font reloads Settings, which would close a popup right away, so the
                // ask is remembered and shown once the page has settled (and a Restart button stays
                // on this card until the phone restarts)
                ui(ctx).edit().putString("pending_name", name).putInt("pending_boot", bootCount(ctx))
                        .putBoolean("ask", true).putLong("picked_at", android.os.SystemClock.uptimeMillis()).apply();
                notifyChanged();
            }));
        }
        TextView summary = (TextView) holder.findViewById(android.R.id.summary);
        if (summary != null) summary.setText(curName + " · on every app after a restart");

        // the Restart button, while a new font is waiting for a restart
        android.content.SharedPreferences ui = ui(ctx);
        String pending = ui.getString("pending_name", null);
        boolean waiting = pending != null && ui.getInt("pending_boot", -1) == bootCount(ctx);
        View scroll = holder.findViewById(R.id.bit_row2_scroll);
        LinearLayout row2 = (LinearLayout) holder.findViewById(R.id.bit_row2);
        if (scroll != null && row2 != null) {
            row2.removeAllViews();
            scroll.setVisibility(waiting ? View.VISIBLE : View.GONE);
            if (waiting) row2.addView(restartPill(holder.itemView.getContext(), d, pending));
        }
        if (waiting && ui.getBoolean("ask", false)) {
            final Context act = holder.itemView.getContext();
            final View anchor = holder.itemView;
            long wait = Math.max(0, 1500 - (android.os.SystemClock.uptimeMillis() - ui.getLong("picked_at", 0)));
            anchor.postDelayed(() -> {
                // only on the page that's really on screen, and only once
                if (!anchor.isAttachedToWindow() || !ui(act).getBoolean("ask", false)) return;
                ui(act).edit().putBoolean("ask", false).apply();
                askRestart(act, pending);
            }, wait + 300);
        }
    }

    private static android.content.SharedPreferences ui(Context ctx) {
        return ctx.getSharedPreferences("bitdroid_font_ui", Context.MODE_PRIVATE);
    }

    private static int bootCount(Context ctx) {
        return android.provider.Settings.Global.getInt(ctx.getContentResolver(),
                android.provider.Settings.Global.BOOT_COUNT, 0);
    }

    private static void reboot(Context ctx) {
        android.os.PowerManager pm = ctx.getSystemService(android.os.PowerManager.class);
        if (pm != null) pm.reboot(null);
    }

    private static View restartPill(Context ctx, float d, String name) {
        TextView b = new TextView(ctx);
        b.setText("↻  Restart to put " + name + " on every app");
        b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
        b.setTypeface(android.graphics.Typeface.create("google-sans-medium", android.graphics.Typeface.NORMAL));
        b.setTextColor(ctx.getColor(android.R.color.system_accent1_900));
        int ph = Math.round(18 * d), pv = Math.round(12 * d);
        b.setPadding(ph, pv, ph, pv);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(ctx.getColor(android.R.color.system_accent1_200));
        bg.setCornerRadius(100 * d);
        b.setBackground(bg);
        b.setClickable(true);
        b.setOnClickListener(v -> reboot(ctx));
        BitVibes.squish(b);
        return b;
    }

    /** Apps that are already open keep their old font until they restart: offer a restart. */
    private static void askRestart(Context ctx, String name) {
        try {
            new android.app.AlertDialog.Builder(ctx)
                    .setTitle(name + " everywhere")
                    .setMessage("Settings and the system already use " + name + ". Restart the phone to put it on "
                            + "every app and every letter.")
                    .setPositiveButton("Restart now", (dlg, w) -> reboot(ctx))
                    .setNegativeButton("Later", null)
                    .show();
        } catch (Exception ignored) { }
    }

    private static LinearLayout card(Context ctx, float d, String family, String name, boolean sel,
            Runnable click) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding((int) (10 * d), (int) (12 * d), (int) (10 * d), (int) (10 * d));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(22 * d);
        bg.setColor(ctx.getColor(sel ? android.R.color.system_accent1_800 : android.R.color.system_neutral1_800));
        if (sel) bg.setStroke((int) (2 * d), ctx.getColor(android.R.color.system_accent1_200));
        card.setBackground(bg);
        Typeface tf = Typeface.create(family, Typeface.NORMAL);
        TextView aa = new TextView(ctx);
        aa.setText("Aa");
        aa.setTypeface(Typeface.create(tf, Typeface.BOLD));
        aa.setTextSize(30);
        aa.setTextColor(sel ? ctx.getColor(android.R.color.system_accent1_100) : Color.WHITE);
        aa.setGravity(Gravity.CENTER);
        card.addView(aa);
        TextView label = new TextView(ctx);
        label.setText(name);
        label.setTypeface(tf);
        label.setTextSize(13);
        label.setGravity(Gravity.CENTER);
        label.setTextColor(ctx.getColor(sel ? android.R.color.system_accent1_200 : android.R.color.system_neutral1_300));
        card.addView(label);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) (96 * d), (int) (96 * d));
        lp.setMarginStart((int) (5 * d));
        lp.setMarginEnd((int) (5 * d));
        card.setLayoutParams(lp);
        card.setOnClickListener(v -> click.run());
        card.setContentDescription(name + " font");
        return card;
    }
}
