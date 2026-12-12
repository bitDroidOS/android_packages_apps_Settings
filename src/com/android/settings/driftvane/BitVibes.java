package com.android.settings.driftvane;

import android.animation.TimeInterpolator;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Random;

/**
 * bitDroid Vibes: one tap changes the whole look at once (accent color and palette style, the
 * Capsule island's color and shape, the volume panel and the font). The last chip, Surprise me,
 * rolls a random mix. Plus the shared pop-in and squish motion used by the Settings cards.
 */
public final class BitVibes {

    private BitVibes() { }

    // name, accent, palette style, island color (0 album, 1 black, 2 bitDroid, 3 wallpaper),
    // island shape (0 rounded square, 1 pill), font package (null = default), font family,
    // second gradient color for the chip
    private static final Object[][] VIBES = {
            { "Midnight", "8B6CFF", "TONAL_SPOT", 0, 0, "com.bitdroid.font.rounded", "bit-rounded", 0xFF2A1F5C },
            { "Sakura", "FF6FAE", "VIBRANT", 2, 1, "com.bitdroid.font.poppins", "bit-poppins", 0xFF8B6CFF },
            { "Lagoon", "3AD1C0", "EXPRESSIVE", 3, 0, "com.bitdroid.font.dmsans", "bit-dmsans", 0xFF4C8DFF },
            { "Ember", "FF8A3D", "FRUIT_SALAD", 0, 1, "com.bitdroid.font.montserrat", "bit-montserrat", 0xFFE5384F },
            { "Meadow", "7CB342", "TONAL_SPOT", 3, 0, null, "", 0xFFE8C547 },
            { "Mono", "8B8B8B", "MONOCHROMATIC", 1, 1, null, "", 0xFF1A1A1A },
    };
    private static final String[] COLORS = { "8B6CFF", "FF6FAE", "3AD1C0", "4C8DFF", "FF8A3D", "E8C547", "7CB342", "E5384F" };
    private static final String[] STYLES = { "TONAL_SPOT", "VIBRANT", "EXPRESSIVE", "RAINBOW", "FRUIT_SALAD" };
    private static final String[][] FONTS = {
            { null, "" }, { "com.bitdroid.font.rounded", "bit-rounded" }, { "com.bitdroid.font.poppins", "bit-poppins" },
            { "com.bitdroid.font.dmsans", "bit-dmsans" }, { "com.bitdroid.font.montserrat", "bit-montserrat" } };

    static final TimeInterpolator SPRING = new OvershootInterpolator(1.6f);
    static final TimeInterpolator EASE = new PathInterpolator(0.2f, 0f, 0f, 1f);

    /** The Vibes strip: a title and a row of gradient chips. */
    public static View build(Context ctx, float d, boolean night) {
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);

        TextView t = new TextView(ctx);
        t.setText("Vibes · one tap, whole new look");
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        t.setTypeface(Typeface.create("google-sans-medium", Typeface.NORMAL));
        t.setTextColor(ctx.getColor(night ? android.R.color.system_neutral2_200
                : android.R.color.system_neutral2_700));
        t.setPadding(Math.round(6 * d), 0, 0, Math.round(8 * d));
        col.addView(t);

        HorizontalScrollView hs = new HorizontalScrollView(ctx);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i <= VIBES.length; i++) {
            final boolean surprise = i == VIBES.length;
            final Object[] v = surprise ? null : VIBES[i];
            int c1 = surprise ? 0xFFFF6FAE : (0xFF000000 | Integer.parseInt((String) v[1], 16));
            int c2 = surprise ? 0xFF3AD1C0 : (int) v[7];
            View chip = chip(ctx, d, surprise ? "Surprise me" : (String) v[0], c1, c2, surprise);
            chip.setOnClickListener(x -> {
                squishOnce(x);
                apply(ctx, surprise ? roll() : v);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.round(112 * d), Math.round(76 * d));
            lp.setMarginEnd(Math.round(10 * d));
            row.addView(chip, lp);
            pop(chip, i);
        }
        hs.addView(row);
        col.addView(hs);
        col.setPadding(0, 0, 0, Math.round(12 * d));
        return col;
    }

    private static View chip(Context ctx, float d, String name, int c1, int c2, boolean surprise) {
        LinearLayout chip = new LinearLayout(ctx);
        chip.setOrientation(LinearLayout.VERTICAL);
        chip.setGravity(Gravity.BOTTOM | Gravity.START);
        int p = Math.round(12 * d);
        chip.setPadding(p, p, p, p);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[] { c1, c2 });
        g.setCornerRadii(new float[] { 26 * d, 26 * d, 26 * d, 26 * d, 26 * d, 26 * d, 10 * d, 10 * d });
        chip.setBackground(g);
        chip.setClickable(true);
        chip.setFocusable(true);
        squish(chip);

        TextView dot = new TextView(ctx);
        dot.setText(surprise ? "✦" : "●");
        dot.setTextSize(TypedValue.COMPLEX_UNIT_SP, surprise ? 18 : 10);
        dot.setTextColor(0xCCFFFFFF);
        chip.addView(dot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, 0, 1f));

        TextView n = new TextView(ctx);
        n.setText(name);
        n.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        n.setTypeface(Typeface.create("google-sans-medium", Typeface.NORMAL));
        n.setTextColor(0xFFFFFFFF);
        n.setShadowLayer(6 * d, 0, d, 0x40000000);
        chip.addView(n);
        return chip;
    }

    private static Object[] roll() {
        Random r = new Random();
        String[] f = FONTS[r.nextInt(FONTS.length)];
        return new Object[] { "Surprise", COLORS[r.nextInt(COLORS.length)], STYLES[r.nextInt(STYLES.length)],
                r.nextInt(4), r.nextInt(2), f[0], f[1], 0 };
    }

    private static void apply(Context ctx, Object[] v) {
        try {
            BitThemeJson.setPreset(ctx, (String) v[1]);
            BitThemeJson.setStyle(ctx, (String) v[2]);
            Settings.Secure.putInt(ctx.getContentResolver(), "bitdroid_island_color", (int) v[3]);
            Settings.Secure.putInt(ctx.getContentResolver(), "bitdroid_island_shape", (int) v[4]);
            String pkg = (String) v[5];
            boolean fontOk = pkg == null || installed(ctx, pkg);
            if (fontOk) {
                String before = BitThemeJson.font(ctx);
                BitThemeJson.setFont(ctx, pkg);
                Settings.Secure.putString(ctx.getContentResolver(), "bitdroid_font_family",
                        pkg == null ? "" : (String) v[6]);
                if (!java.util.Objects.equals(before, pkg)) {
                    Toast.makeText(ctx, v[0] + " is on. Restart once to put the new font on every app.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
            }
            Toast.makeText(ctx, v[0] + " is on", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(ctx, "Couldn't switch the look", Toast.LENGTH_SHORT).show();
        }
    }

    private static boolean installed(Context ctx, String pkg) {
        try {
            ctx.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** Pop a card in: a quick spring up from slightly small, staggered by its place. */
    public static void pop(View v, int index) {
        v.setAlpha(0f);
        v.setScaleX(0.88f);
        v.setScaleY(0.88f);
        v.setTranslationY(18 * v.getResources().getDisplayMetrics().density);
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                .setStartDelay(Math.min(index, 10) * 35L).setDuration(420).setInterpolator(SPRING).start();
    }

    /** Cards squish a little under your finger and spring back. Doesn't eat the click. */
    public static void squish(View v) {
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.95f).scaleY(0.95f).setStartDelay(0).setDuration(120)
                            .setInterpolator(EASE).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(380)
                            .setInterpolator(SPRING).start();
                    break;
            }
            return false;
        });
    }

    private static void squishOnce(View v) {
        v.animate().scaleX(0.9f).scaleY(0.9f).setDuration(90).withEndAction(() ->
                v.animate().scaleX(1f).scaleY(1f).setDuration(360).setInterpolator(SPRING).start()).start();
    }
}
