/*
 * SPDX-FileCopyrightText: bitDroid
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.driftvane;

import android.content.Context;
import android.provider.Settings;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * bitDroid: tiny helper for Settings.Secure "theme_customization_overlay_packages", the JSON the
 * system theme engine (SystemUI ThemeOverlayController) reads for wallpaper colors, accent
 * presets, palette style and fonts. Other things live in the same JSON (icon packs, shapes), so
 * we always read, change only our keys, and write back.
 */
final class BitThemeJson {
    private static final String TAG = "BitThemeJson";

    static final String SYSTEM_PALETTE = "android.theme.customization.system_palette";
    static final String ACCENT_COLOR = "android.theme.customization.accent_color";
    static final String COLOR_SOURCE = "android.theme.customization.color_source";
    static final String THEME_STYLE = "android.theme.customization.theme_style";
    static final String FONT = "android.theme.customization.font";
    static final String TIMESTAMP = "_applied_timestamp";

    static final String SOURCE_PRESET = "preset";
    static final String SOURCE_HOME = "home_wallpaper";

    private BitThemeJson() {}

    static JSONObject read(Context ctx) {
        String s = Settings.Secure.getStringForUser(ctx.getContentResolver(),
                Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES, ctx.getUserId());
        if (s == null || s.isEmpty()) return new JSONObject();
        try {
            return new JSONObject(s);
        } catch (JSONException e) {
            Log.w(TAG, "bad theme json, starting fresh", e);
            return new JSONObject();
        }
    }

    static void write(Context ctx, JSONObject o) {
        try {
            o.put(TIMESTAMP, System.currentTimeMillis());
        } catch (JSONException ignored) { }
        Settings.Secure.putStringForUser(ctx.getContentResolver(),
                Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES, o.toString(), ctx.getUserId());
    }

    /** Seed color like "8B6CFF", or null when colors come from the wallpaper. */
    static String presetColor(Context ctx) {
        JSONObject o = read(ctx);
        if (!SOURCE_PRESET.equals(o.optString(COLOR_SOURCE))) return null;
        String c = o.optString(SYSTEM_PALETTE, null);
        if (c == null || c.isEmpty()) return null;
        return c.startsWith("#") ? c.substring(1).toUpperCase() : c.toUpperCase();
    }

    static String style(Context ctx) {
        return read(ctx).optString(THEME_STYLE, "TONAL_SPOT");
    }

    static void setPreset(Context ctx, String hex) {
        JSONObject o = read(ctx);
        try {
            o.put(SYSTEM_PALETTE, hex);
            o.put(ACCENT_COLOR, hex);
            o.put(COLOR_SOURCE, SOURCE_PRESET);
            if (!o.has(THEME_STYLE)) o.put(THEME_STYLE, "TONAL_SPOT");
        } catch (JSONException e) { return; }
        write(ctx, o);
    }

    static void setWallpaperColors(Context ctx) {
        JSONObject o = read(ctx);
        o.remove(SYSTEM_PALETTE);
        o.remove(ACCENT_COLOR);
        try {
            o.put(COLOR_SOURCE, SOURCE_HOME);
        } catch (JSONException e) { return; }
        write(ctx, o);
    }

    static void setStyle(Context ctx, String style) {
        JSONObject o = read(ctx);
        try {
            o.put(THEME_STYLE, style);
        } catch (JSONException e) { return; }
        write(ctx, o);
    }

    static String font(Context ctx) {
        String f = read(ctx).optString(FONT, null);
        return (f == null || f.isEmpty()) ? null : f;
    }

    /** pkg = font overlay package, or null for the default font. */
    static void setFont(Context ctx, String pkg) {
        JSONObject o = read(ctx);
        try {
            if (pkg == null) o.remove(FONT); else o.put(FONT, pkg);
        } catch (JSONException e) { return; }
        write(ctx, o);
    }
}
