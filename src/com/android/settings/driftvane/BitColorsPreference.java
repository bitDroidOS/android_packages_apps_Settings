/*
 * SPDX-FileCopyrightText: bitDroid
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.driftvane;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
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
 * bitDroid: system colors without leaving Settings. Top row: "Wallpaper" (Material You from your
 * wallpaper) or one of the bitDroid presets. Bottom row: the palette style (how colorful the
 * whole system gets). Both go through Android's own theme engine, the same way the wallpaper
 * picker sets them.
 */
public class BitColorsPreference extends Preference {
    private static final String[] PRESET_NAMES = {
            "Vee Violet", "Sakura", "Mint", "Sky", "Sunset", "Lemon", "Matcha", "Cherry"};
    private static final String[] PRESET_HEX = {
            "8B6CFF", "FF6FAE", "3AD1C0", "4C8DFF", "FF8A3D", "E8C547", "7CB342", "E5384F"};
    private static final String[] STYLE_NAMES = {
            "Tonal", "Vibrant", "Expressive", "Rainbow", "Fruit salad", "Mono"};
    private static final String[] STYLE_KEYS = {
            "TONAL_SPOT", "VIBRANT", "EXPRESSIVE", "RAINBOW", "FRUIT_SALAD", "MONOCHROMATIC"};

    public BitColorsPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.bitdroid_card_rows);
        setSelectable(false);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        Context ctx = getContext();
        float d = ctx.getResources().getDisplayMetrics().density;
        LinearLayout row1 = (LinearLayout) holder.findViewById(R.id.bit_row1);
        LinearLayout row2 = (LinearLayout) holder.findViewById(R.id.bit_row2);
        View row2Scroll = holder.findViewById(R.id.bit_row2_scroll);
        if (row1 == null || row2 == null) return;
        row1.removeAllViews();
        row2.removeAllViews();
        if (row2Scroll != null) row2Scroll.setVisibility(View.VISIBLE);

        final String preset = BitThemeJson.presetColor(ctx);
        final String style = BitThemeJson.style(ctx);

        String chosen = "Wallpaper";
        for (int i = 0; i < PRESET_HEX.length; i++) if (PRESET_HEX[i].equalsIgnoreCase(preset)) chosen = PRESET_NAMES[i];
        if (preset != null && chosen.equals("Wallpaper")) chosen = "#" + preset;
        String styleName = "Tonal";
        for (int i = 0; i < STYLE_KEYS.length; i++) if (STYLE_KEYS[i].equals(style)) styleName = STYLE_NAMES[i];
        TextView summary = (TextView) holder.findViewById(android.R.id.summary);
        if (summary != null) summary.setText(chosen + " · " + styleName + " palette");

        // "Wallpaper": the three main colors of the current wallpaper
        int[] wp = wallpaperColors(ctx);
        row1.addView(swatch(ctx, d, wp, "Wallpaper", preset == null, v -> {
            BitThemeJson.setWallpaperColors(ctx);
            notifyChanged();
        }));
        for (int i = 0; i < PRESET_HEX.length; i++) {
            final String hex = PRESET_HEX[i];
            int c = Color.parseColor("#" + hex);
            row1.addView(swatch(ctx, d, new int[] {c, lighten(c, 0.45f), darken(c, 0.35f)},
                    PRESET_NAMES[i], hex.equalsIgnoreCase(preset), v -> {
                        BitThemeJson.setPreset(ctx, hex);
                        notifyChanged();
                    }));
        }

        for (int i = 0; i < STYLE_KEYS.length; i++) {
            final String key = STYLE_KEYS[i];
            row2.addView(chip(ctx, d, STYLE_NAMES[i], key.equals(style), v -> {
                BitThemeJson.setStyle(ctx, key);
                notifyChanged();
            }));
        }
    }

    private static int[] wallpaperColors(Context ctx) {
        int a = ctx.getColor(android.R.color.system_accent1_400);
        int b = ctx.getColor(android.R.color.system_accent2_300);
        int c = ctx.getColor(android.R.color.system_accent3_400);
        try {
            WallpaperColors wc = WallpaperManager.getInstance(ctx)
                    .getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
            if (wc != null) {
                a = wc.getPrimaryColor().toArgb();
                if (wc.getSecondaryColor() != null) b = wc.getSecondaryColor().toArgb();
                if (wc.getTertiaryColor() != null) c = wc.getTertiaryColor().toArgb();
            }
        } catch (Exception ignored) { }
        return new int[] {a, b, c};
    }

    private static View swatch(Context ctx, float d, int[] colors, String name, boolean selected,
            View.OnClickListener click) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding((int) (5 * d), 0, (int) (5 * d), 0);
        card.addView(new Swatch(ctx, colors, selected),
                new LinearLayout.LayoutParams((int) (62 * d), (int) (62 * d)));
        TextView label = new TextView(ctx);
        label.setText(name);
        label.setTextSize(12);
        label.setGravity(Gravity.CENTER);
        label.setPadding(0, (int) (6 * d), 0, 0);
        label.setTextColor(ctx.getColor(selected
                ? android.R.color.system_accent1_200 : android.R.color.system_neutral1_300));
        card.addView(label);
        card.setOnClickListener(click);
        card.setContentDescription(name);
        return card;
    }

    static View chip(Context ctx, float d, String name, boolean selected, View.OnClickListener click) {
        TextView t = new TextView(ctx);
        t.setText(name);
        t.setTextSize(14);
        t.setPadding((int) (16 * d), (int) (9 * d), (int) (16 * d), (int) (9 * d));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(100 * d);
        if (selected) {
            bg.setColor(ctx.getColor(android.R.color.system_accent1_200));
            t.setTextColor(ctx.getColor(android.R.color.system_accent1_900));
        } else {
            bg.setColor(Color.TRANSPARENT);
            bg.setStroke((int) (1 * d), ctx.getColor(android.R.color.system_neutral2_500));
            t.setTextColor(ctx.getColor(android.R.color.system_neutral1_100));
        }
        t.setBackground(bg);
        t.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart((int) (4 * d));
        lp.setMarginEnd((int) (4 * d));
        t.setLayoutParams(lp);
        return t;
    }

    private static int lighten(int c, float f) {
        return Color.rgb((int) (Color.red(c) + (255 - Color.red(c)) * f),
                (int) (Color.green(c) + (255 - Color.green(c)) * f),
                (int) (Color.blue(c) + (255 - Color.blue(c)) * f));
    }

    private static int darken(int c, float f) {
        return Color.rgb((int) (Color.red(c) * (1 - f)), (int) (Color.green(c) * (1 - f)),
                (int) (Color.blue(c) * (1 - f)));
    }

    /** A round swatch split like Pixel's: big half on top, two quarters below. Ring when chosen. */
    private static class Swatch extends View {
        private final int[] colors;
        private final boolean selected;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();

        Swatch(Context ctx, int[] colors, boolean selected) {
            super(ctx);
            this.colors = colors;
            this.selected = selected;
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), dd = getResources().getDisplayMetrics().density;
            float inset = selected ? 7 * dd : 3 * dd;
            r.set(inset, inset, w - inset, h - inset);
            p.setStyle(Paint.Style.FILL);
            p.setColor(colors[0]);
            c.drawArc(r, 180, 180, true, p);
            p.setColor(colors[1]);
            c.drawArc(r, 90, 90, true, p);
            p.setColor(colors[2]);
            c.drawArc(r, 0, 90, true, p);
            if (selected) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.5f * dd);
                p.setColor(getContext().getColor(android.R.color.system_accent1_200));
                c.drawCircle(w / 2f, h / 2f, Math.min(w, h) / 2f - 1.5f * dd, p);
            }
        }
    }
}
