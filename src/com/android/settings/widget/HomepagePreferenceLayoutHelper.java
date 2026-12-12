/*
 * Copyright (C) 2022 The Android Open Source Project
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

package com.android.settings.widget;

import android.view.View;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;
import com.android.settings.flags.Flags;
import com.android.settingslib.widget.SettingsThemeHelper;

/** Helper for homepage preference to manage layout. */
public class HomepagePreferenceLayoutHelper {

    private View mIcon;
    private View mText;
    private View mAlertFrame;
    private View mAlertUnnumbered;
    private View mAlertNumberedFrame;
    private TextView mAlertNumberText;
    private boolean mIconVisible = true;
    private int mIconPaddingStart = -1;
    private int mTextPaddingStart = -1;
    private int mAlertValue = -1;

    /** The interface for managing preference layouts on homepage */
    public interface HomepagePreferenceLayout {
        /** Returns a {@link HomepagePreferenceLayoutHelper}  */
        HomepagePreferenceLayoutHelper getHelper();
    }

    private final Preference mPreference;

    public HomepagePreferenceLayoutHelper(Preference preference) {
        mPreference = preference;
        // bitDroid Bloom Settings: the everyday pages are bento tiles, two to a row
        // bitDroid Bloom Settings: every page on the home screen is a bento tile (two to a row;
        // bitDroid Enhancements spans the whole row), including ones apps add like Google
        preference.setLayoutResource(R.layout.bitdroid_home_tile);
    }

    /** Sets whether the icon should be visible */
    public void setIconVisible(boolean visible) {
        mIconVisible = visible;
        if (mIcon != null) {
            mIcon.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    /** Sets the icon padding start */
    public void setIconPaddingStart(int paddingStart) {
        mIconPaddingStart = paddingStart;
        if (mIcon != null && paddingStart >= 0) {
            mIcon.setPaddingRelative(paddingStart, mIcon.getPaddingTop(), mIcon.getPaddingEnd(),
                    mIcon.getPaddingBottom());
        }
    }

    /** Sets the text padding start */
    public void setTextPaddingStart(int paddingStart) {
        mTextPaddingStart = paddingStart;
        if (mText != null && paddingStart >= 0) {
            mText.setPaddingRelative(paddingStart, mText.getPaddingTop(), mText.getPaddingEnd(),
                    mText.getPaddingBottom());
        }
    }

    /** Sets the alert value and view */
    public void setAlert(int value) {
        if (Flags.homepageTileAlert()) {
            mAlertValue = value;
            if (mAlertFrame != null && mAlertUnnumbered != null
                    && mAlertNumberedFrame != null && mAlertNumberText != null) {
                mAlertFrame.setVisibility((value > 0) ? View.VISIBLE : View.GONE);
                // only display number if it's single digit, more than 1
                if (value == 1 || value > 9) {
                    mAlertNumberedFrame.setVisibility(View.GONE);
                    mAlertUnnumbered.setVisibility(View.VISIBLE);
                    mAlertFrame.setContentDescription(mAlertFrame.getResources()
                            .getString(R.string.homepage_unnumbered_alert_description));
                } else if (value > 1) {
                    mAlertUnnumbered.setVisibility(View.GONE);
                    mAlertNumberedFrame.setVisibility(View.VISIBLE);
                    mAlertNumberText.setVisibility(View.VISIBLE);
                    mAlertNumberText.setText(String.valueOf(value));
                    mAlertFrame.setContentDescription(mAlertFrame.getResources()
                            .getString(R.string.homepage_numbered_alert_description, value));
                }
            }
        }
    }

    void onBindViewHolder(PreferenceViewHolder holder) {
        mIcon = holder.findViewById(R.id.icon_frame);
        mText = holder.findViewById(R.id.text_frame);
        mAlertFrame = holder.findViewById(R.id.alert_frame);
        mAlertUnnumbered = holder.findViewById(R.id.alert_unnumbered);
        mAlertNumberedFrame = holder.findViewById(R.id.alert_numbered_frame);
        mAlertNumberText = (TextView) holder.findViewById(R.id.alert_number_fg);
        setIconVisible(mIconVisible);
        setIconPaddingStart(mIconPaddingStart);
        setTextPaddingStart(mTextPaddingStart);
        setAlert(mAlertValue);
        bitColorIcon(holder);
        // bitDroid: style bento tiles here (this runs whichever list adapter Settings uses), and
        // drop the list's rounded-group background once the adapter has set it
        if (isBitTile(mPreference)) {
            styleBitTile(holder, mPreference);
            final View item = holder.itemView;
            item.post(() -> item.setBackground(null));
        }
    }

    // bitDroid: every top level icon sits in its own colorful squircle, like app icons.
    private static final java.util.Map<String, Integer> BIT_COLORS = java.util.Map.ofEntries(
            java.util.Map.entry("top_level_driftvane", 0xFF7C5CFF),
            java.util.Map.entry("top_level_network", 0xFF4A8CFF),
            java.util.Map.entry("top_level_connected_devices", 0xFF19A7A0),
            java.util.Map.entry("top_level_apps", 0xFF3FB27F),
            java.util.Map.entry("top_level_notifications", 0xFFE5534B),
            java.util.Map.entry("top_level_sound", 0xFFE0559A),
            java.util.Map.entry("top_level_priority_modes", 0xFF8E6BE8),
            java.util.Map.entry("top_level_communal", 0xFF2FA4D8),
            java.util.Map.entry("top_level_display", 0xFFF0A23C),
            java.util.Map.entry("top_level_wallpaper", 0xFFD35FB7),
            java.util.Map.entry("top_level_storage", 0xFF5B8DEF),
            java.util.Map.entry("top_level_battery", 0xFF43B05C),
            java.util.Map.entry("top_level_system", 0xFF7A8699),
            java.util.Map.entry("top_level_about_device", 0xFF6D7CFF),
            java.util.Map.entry("top_level_safety_center", 0xFF33B07A),
            java.util.Map.entry("top_level_security", 0xFF33B07A),
            java.util.Map.entry("top_level_privacy", 0xFF9B59D0),
            java.util.Map.entry("top_level_location", 0xFF2E9BD6),
            java.util.Map.entry("top_level_accessibility", 0xFF3A7BD5),
            java.util.Map.entry("top_level_emergency", 0xFFE5484D),
            java.util.Map.entry("top_level_accounts", 0xFFEF7D45),
            java.util.Map.entry("top_level_google", 0xFF4A8CFF),
            java.util.Map.entry("top_level_wellbeing", 0xFF2FB38E),
            java.util.Map.entry("top_level_support", 0xFF7C5CFF));
    private static final int[] BIT_FALLBACK = {
            0xFF7C5CFF, 0xFF19A7A0, 0xFFE0559A, 0xFFF0A23C, 0xFF4A8CFF, 0xFF3FB27F, 0xFFD35FB7 };

    private static int darker(int c) {
        int r = (int) (((c >> 16) & 0xFF) * 0.78f);
        int g = (int) (((c >> 8) & 0xFF) * 0.78f);
        int b = (int) ((c & 0xFF) * 0.78f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    // bitDroid Bloom: each top level icon sits on a Material You shape (cookie, clover, sunny or
    // soft square), in the wallpaper's tones with a dark icon on top. The shape and tone come from
    // the row, so they stay the same every time.
    private static android.graphics.Path bloomPath(int lobes, float amp, float rot) {
        android.graphics.Path p = new android.graphics.Path();
        float r = 50f / (1f + amp) * 0.98f;
        int n = 144;
        for (int i = 0; i < n; i++) {
            double t = 2 * Math.PI * i / n;
            float rr = (float) (r * (1 + amp * Math.cos(lobes * (t + rot))));
            float x = (float) (50 + rr * Math.cos(t));
            float y = (float) (50 + rr * Math.sin(t));
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
        return p;
    }

    private static android.graphics.Path softSquare() {
        android.graphics.Path p = new android.graphics.Path();
        p.addRoundRect(2f, 2f, 98f, 98f, 32f, 32f, android.graphics.Path.Direction.CW);
        return p;
    }

    private static final int[][] BLOOM_TONES = {
            { android.R.color.system_accent1_200, android.R.color.system_accent1_900 },
            { android.R.color.system_accent2_200, android.R.color.system_accent2_900 },
            { android.R.color.system_accent3_200, android.R.color.system_accent3_900 },
            { android.R.color.system_accent1_100, android.R.color.system_accent1_900 },
    };

    /** The Settings home pages shown as two-per-row bento tiles. */
    public static final java.util.Set<String> BIT_TILES = java.util.Set.of(
            "top_level_network", "top_level_connected_devices",
            "top_level_apps", "top_level_notifications",
            "top_level_sound", "top_level_display",
            "top_level_wallpaper", "top_level_priority_modes",
            "top_level_storage", "top_level_battery", "top_level_communal");

    public static boolean isBitTile(Preference p) {
        return p instanceof HomepagePreferenceLayout;
    }

    /** Tiles that take the whole row. */
    public static boolean isWideBitTile(Preference p) {
        return isBitTile(p) && "top_level_driftvane".equals(p.getKey());
    }

    // card tones per accent family: { dark theme, light theme }
    private static final int[][] BLOOM_CARDS = {
            { android.R.color.system_accent1_800, android.R.color.system_accent1_50 },
            { android.R.color.system_accent2_800, android.R.color.system_accent2_50 },
            { android.R.color.system_accent3_800, android.R.color.system_accent3_50 },
            { android.R.color.system_accent1_800, android.R.color.system_accent1_50 },
    };

    /** Paints a bento tile's card in its own tone, with a ripple, and drops the list background. */
    public static void styleBitTile(PreferenceViewHolder holder, Preference pref) {
        View card = holder.findViewById(R.id.bit_tile_card);
        if (card == null) return;
        android.content.Context ctx = card.getContext();
        String key = pref.getKey() == null ? "" : pref.getKey();
        int h = Math.abs(key.hashCode());
        boolean night = (ctx.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        int color = ctx.getColor(BLOOM_CARDS[(h / 4) % BLOOM_CARDS.length][night ? 0 : 1]);
        float d = ctx.getResources().getDisplayMetrics().density;
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(28 * d);
        android.graphics.drawable.GradientDrawable mask = new android.graphics.drawable.GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(28 * d);
        card.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(night ? 0x33FFFFFF : 0x22000000), bg, mask));
        card.setDuplicateParentStateEnabled(true);
        holder.itemView.setBackground(null);
    }

    private void bitColorIcon(PreferenceViewHolder holder) {
        View v = holder.findViewById(android.R.id.icon);
        if (!(v instanceof android.widget.ImageView) || mPreference.getIcon() == null) return;
        android.widget.ImageView icon = (android.widget.ImageView) v;
        String key = mPreference.getKey() == null ? "" : mPreference.getKey();
        int h = Math.abs(key.hashCode());
        android.graphics.Path path;
        switch (h % 4) {
            case 0: path = bloomPath(9, 0.075f, 0f); break;              // cookie
            case 1: path = bloomPath(4, 0.13f, (float) (Math.PI / 4)); break; // clover
            case 2: path = bloomPath(12, 0.05f, 0f); break;             // sunny
            default: path = softSquare(); break;                         // soft square
        }
        int[] tone = BLOOM_TONES[(h / 4) % BLOOM_TONES.length];
        android.content.Context ctx = icon.getContext();
        android.graphics.drawable.ShapeDrawable bg = new android.graphics.drawable.ShapeDrawable(
                new android.graphics.drawable.shapes.PathShape(path, 100f, 100f));
        bg.getPaint().setColor(ctx.getColor(tone[0]));
        bg.getPaint().setAntiAlias(true);
        icon.setBackground(bg);
        float d = icon.getResources().getDisplayMetrics().density;
        int pad = Math.round(11 * d);
        icon.setPadding(pad, pad, pad, pad);
        icon.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        // The homepage icons are a colored circle with the symbol on top; tinting all of it made a
        // plain dot. Show just the symbol (the top layer) on our Bloom shape.
        android.graphics.drawable.Drawable src = mPreference.getIcon();
        if (src instanceof android.graphics.drawable.LayerDrawable) {
            android.graphics.drawable.LayerDrawable ld = (android.graphics.drawable.LayerDrawable) src;
            if (ld.getNumberOfLayers() >= 2) {
                android.graphics.drawable.Drawable fg = ld.getDrawable(ld.getNumberOfLayers() - 1);
                // TintDrawable paints its own color; take the plain symbol inside it
                if (fg instanceof android.graphics.drawable.DrawableWrapper
                        && ((android.graphics.drawable.DrawableWrapper) fg).getDrawable() != null) {
                    fg = ((android.graphics.drawable.DrawableWrapper) fg).getDrawable();
                }
                if (fg != null) {
                    android.graphics.drawable.Drawable.ConstantState cs = fg.getConstantState();
                    icon.setImageDrawable(cs != null ? cs.newDrawable(icon.getResources()).mutate() : fg);
                }
            }
        }
        icon.setImageTintList(android.content.res.ColorStateList.valueOf(ctx.getColor(tone[1])));
    }
}
