/*
 * SPDX-FileCopyrightText: bitDroid
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.driftvane;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.PathShape;
import android.os.Bundle;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;

/**
 * bitDroid Enhancements home: every group of settings is a folder, shown as a two-column grid
 * of Bloom cards. Each card has its own tone of the wallpaper's palette and its own Bloom shape
 * (cookie, clover, sun, flower) behind the icon; tapping one opens that folder.
 */
public class BitFolderGridPreference extends Preference {

    private static final String[] XML = {
            "bit_folder_island", "bit_folder_statusbar", "bit_folder_lockscreen", "bit_folder_qs",
            "bit_folder_volume", "bit_folder_motion", "bit_folder_look", "bit_folder_spoof", "bit_folder_about" };
    private static final int[] TITLES = {
            R.string.bit_folder_island_title, R.string.bit_folder_statusbar_title,
            R.string.bit_folder_lock_title, R.string.bit_folder_qs_title,
            R.string.bit_folder_volume_title, R.string.bit_folder_motion_title,
            R.string.bit_folder_look_title, R.string.bit_folder_spoof_title,
            R.string.bit_folder_about_title };
    private static final int[] SUMMARIES = {
            R.string.bit_folder_island_summary, R.string.bit_folder_statusbar_summary,
            R.string.bit_folder_lock_summary, R.string.bit_folder_qs_summary,
            R.string.bit_folder_volume_summary, R.string.bit_folder_motion_summary,
            R.string.bit_folder_look_summary, R.string.bit_folder_spoof_summary,
            R.string.bit_folder_about_summary };
    private static final int[] ICONS = {
            R.drawable.ic_bit_folder_island, R.drawable.ic_bit_folder_statusbar,
            R.drawable.ic_bit_folder_lock, R.drawable.ic_bit_folder_qs,
            R.drawable.ic_bit_folder_volume, R.drawable.ic_bit_folder_motion,
            R.drawable.ic_bit_folder_look, R.drawable.ic_bit_folder_spoof,
            R.drawable.ic_bit_folder_about };
    // { shape tone, icon tone, card tone dark, card tone light }
    private static final int[][] TONES = {
            { android.R.color.system_accent1_200, android.R.color.system_accent1_900,
              android.R.color.system_accent1_800, android.R.color.system_accent1_50 },
            { android.R.color.system_accent3_200, android.R.color.system_accent3_900,
              android.R.color.system_accent3_800, android.R.color.system_accent3_50 },
            { android.R.color.system_accent2_200, android.R.color.system_accent2_900,
              android.R.color.system_accent2_800, android.R.color.system_accent2_50 },
    };

    public BitFolderGridPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.bit_folder_grid);
        setSelectable(false);
    }

    private static Path bloom(int lobes, float amp) {
        Path p = new Path();
        float r = 50f / (1f + amp) * 0.98f;
        for (int i = 0; i < 144; i++) {
            double t = 2 * Math.PI * i / 144;
            float rr = (float) (r * (1 + amp * Math.cos(lobes * t)));
            float x = (float) (50 + rr * Math.cos(t));
            float y = (float) (50 + rr * Math.sin(t));
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
        return p;
    }

    private static final int[][] SHAPES = { { 9, 8 }, { 4, 14 }, { 12, 5 }, { 6, 10 } };

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        LinearLayout root = (LinearLayout) holder.findViewById(R.id.bit_folder_root);
        if (root == null) return;
        fill(root, getContext());
    }

    /** The whole grid as one plain view (used as the Enhancements page header). */
    public static View build(Context ctx) {
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        float d = ctx.getResources().getDisplayMetrics().density;
        root.setPadding(Math.round(12 * d), Math.round(8 * d), Math.round(12 * d), Math.round(12 * d));
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        fill(root, ctx);
        return root;
    }

    private static void fill(LinearLayout root, Context ctx) {
        root.removeAllViews();
        float d = ctx.getResources().getDisplayMetrics().density;
        boolean night = (ctx.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;

        TextView hello = new TextView(ctx);
        hello.setText(R.string.bit_folders_hello);
        hello.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        hello.setTypeface(Typeface.create("google-sans-medium", Typeface.NORMAL));
        hello.setTextColor(ctx.getColor(night ? android.R.color.system_accent1_100
                : android.R.color.system_accent1_900));
        hello.setPadding(Math.round(6 * d), Math.round(4 * d), 0, Math.round(14 * d));
        root.addView(hello);
        root.addView(BitVibes.build(ctx, d, night));

        LinearLayout row = null;
        for (int i = 0; i < XML.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                root.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            View c = card(ctx, i, d, night);
            row.addView(c, new LinearLayout.LayoutParams(0, Math.round(148 * d), 1f));
            BitVibes.pop(c, i + 2);
        }
    }

    private static View card(Context ctx, int i, float d, boolean night) {
        int[] tone = TONES[i % TONES.length];
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(16 * d);
        card.setPadding(pad, pad, pad, Math.round(14 * d));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ctx.getColor(night ? tone[2] : tone[3]));
        // alternate corners a little so the grid feels grown, not stamped
        float big = 30 * d, small = 14 * d;
        boolean left = i % 2 == 0;
        bg.setCornerRadii(left
                ? new float[] { big, big, small, small, big, big, big, big }
                : new float[] { small, small, big, big, big, big, big, big });
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(big);
        card.setBackground(new RippleDrawable(
                ColorStateList.valueOf(night ? 0x33FFFFFF : 0x22000000), bg, mask));
        card.setClickable(true);
        card.setFocusable(true);
        BitVibes.squish(card);
        final int idx = i;
        card.setOnClickListener(v -> new SubSettingLauncher(ctx)
                .setDestination(BitEnhancementsFolder.class.getName())
                .setArguments(args(XML[idx]))
                .setTitleRes(TITLES[idx])
                .setSourceMetricsCategory(SettingsEnums.PAGE_UNKNOWN)
                .launch());

        ImageView icon = new ImageView(ctx);
        int[] sh = SHAPES[i % SHAPES.length];
        ShapeDrawable shape = new ShapeDrawable(new PathShape(bloom(sh[0], sh[1] / 100f), 100f, 100f));
        shape.getPaint().setColor(ctx.getColor(tone[0]));
        shape.getPaint().setAntiAlias(true);
        icon.setBackground(shape);
        icon.setImageResource(ICONS[i]);
        icon.setImageTintList(ColorStateList.valueOf(ctx.getColor(tone[1])));
        int ip = Math.round(11 * d);
        icon.setPadding(ip, ip, ip, ip);
        card.addView(icon, new LinearLayout.LayoutParams(Math.round(48 * d), Math.round(48 * d)));

        View space = new View(ctx);
        card.addView(space, new LinearLayout.LayoutParams(1, 0, 1f));

        TextView title = new TextView(ctx);
        title.setText(TITLES[i]);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
        title.setTypeface(Typeface.create("google-sans-medium", Typeface.NORMAL));
        title.setTextColor(ctx.getColor(night ? android.R.color.system_neutral1_50
                : android.R.color.system_neutral1_900));
        title.setSingleLine(true);
        card.addView(title);

        TextView sum = new TextView(ctx);
        sum.setText(SUMMARIES[i]);
        sum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        sum.setTextColor(ctx.getColor(night ? android.R.color.system_neutral2_200
                : android.R.color.system_neutral2_700));
        sum.setMaxLines(2);
        card.addView(sum);

        // a little gap around each card
        LinearLayout wrap = new LinearLayout(ctx);
        int g = Math.round(5 * d);
        wrap.setPadding(g, g, g, g);
        wrap.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return wrap;
    }

    private static Bundle args(String xml) {
        Bundle b = new Bundle();
        b.putString("bit_xml", xml);
        return b;
    }
}
