/*
 * SPDX-FileCopyrightText: bitDroid
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.driftvane;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

/**
 * bitDroid: the live capsule preview at the top of Enhancements › Island. It redraws the moment
 * you change the island's shape, color, border, width or height, so you see what you pick.
 */
public class BitIslandPreviewPreference extends Preference {
    private static final String[] KEYS = {
            "bitdroid_island_color", "bitdroid_island_shape", "bitdroid_island_outline",
            "bitdroid_island_w", "bitdroid_island_h", "bitdroid_island_style"};

    private PreviewView view;
    private final ContentObserver observer = new ContentObserver(new Handler(Looper.getMainLooper())) {
        @Override
        public void onChange(boolean selfChange) {
            if (view != null) view.invalidate();
        }
    };

    public BitIslandPreviewPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setSelectable(false);
        setLayoutResource(com.android.settings.R.layout.bitdroid_card_rows);
    }

    @Override
    public void onAttached() {
        super.onAttached();
        ContentResolver cr = getContext().getContentResolver();
        for (String k : KEYS) cr.registerContentObserver(Settings.Secure.getUriFor(k), false, observer);
    }

    @Override
    public void onDetached() {
        getContext().getContentResolver().unregisterContentObserver(observer);
        super.onDetached();
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        // reuse the card-rows layout: hide its texts and rows, put the preview in the first row
        View t = holder.findViewById(android.R.id.title);
        View s = holder.findViewById(android.R.id.summary);
        if (t != null) t.setVisibility(View.GONE);
        if (s != null) s.setVisibility(View.GONE);
        ViewGroup row = (ViewGroup) holder.findViewById(com.android.settings.R.id.bit_row1);
        if (row == null) return;
        row.removeAllViews();
        float d = getContext().getResources().getDisplayMetrics().density;
        int w = getContext().getResources().getDisplayMetrics().widthPixels - (int) (28 * d);
        view = new PreviewView(getContext());
        row.addView(view, new FrameLayout.LayoutParams(w, (int) (150 * d)));
    }

    private static int secure(Context c, String k, int def) {
        try {
            return Settings.Secure.getInt(c.getContentResolver(), k, def);
        } catch (Exception e) {
            return def;
        }
    }

    private static int mix(int a, int b, float t) {
        return Color.rgb((int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }

    private static class PreviewView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF r = new RectF();
        // the sample song's art color (a warm orange-pink)
        private static final int ART = 0xFFFF8A5B;
        private static final int VIOLET = 0xFF8B6CFF, PINK = 0xFFFF6FAE, TEAL = 0xFF3AD1C0;

        PreviewView(Context c) { super(c); }

        @Override
        protected void onDraw(Canvas c) {
            Context ctx = getContext();
            float d = getResources().getDisplayMetrics().density;
            float W = getWidth(), H = getHeight();
            // the "screen" behind it
            r.set(0, 0, W, H);
            p.setShader(new LinearGradient(0, 0, W, H, 0xFF1E2A44, 0xFF2B1E3E, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, 26 * d, 26 * d, p);
            p.setShader(null);

            int color = secure(ctx, "bitdroid_island_color", 0);
            int shape = secure(ctx, "bitdroid_island_shape", 0);
            boolean outline = secure(ctx, "bitdroid_island_outline", 0) == 1;
            float sw = Math.max(0.5f, Math.min(1.6f, secure(ctx, "bitdroid_island_w", 100) / 100f));
            float sh = Math.max(0.8f, Math.min(1.4f, secure(ctx, "bitdroid_island_h", 100) / 100f));

            float ph = 36 * d * sh, pw = 230 * d * sw;
            float left = (W - pw) / 2f, top = (H - ph) / 2f;
            r.set(left, top, left + pw, top + ph);
            float rad = ph * (shape == 0 ? 0.24f : 0.5f);
            int wall;
            try { wall = ctx.getColor(android.R.color.system_accent1_800); } catch (Exception e) { wall = 0xFF2A2540; }
            switch (color) {
                case 1: p.setColor(Color.BLACK); break;
                case 2: p.setShader(new LinearGradient(left, 0, left + pw, 0, mix(VIOLET, Color.BLACK, 0.45f),
                        mix(PINK, Color.BLACK, 0.52f), Shader.TileMode.CLAMP)); break;
                case 3: p.setColor(wall); break;
                default: p.setShader(new LinearGradient(left, 0, left + pw, 0, mix(ART, Color.BLACK, 0.45f),
                        mix(ART, Color.BLACK, 0.7f), Shader.TileMode.CLAMP));
            }
            c.drawRoundRect(r, rad, rad, p);
            p.setShader(null);
            if (outline) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.5f * d);
                p.setShader(new LinearGradient(left, 0, left + pw, 0, new int[] {ART, VIOLET, PINK, TEAL},
                        null, Shader.TileMode.CLAMP));
                RectF o = new RectF(r);
                o.inset(0.75f * d, 0.75f * d);
                c.drawRoundRect(o, rad, rad, p);
                p.setShader(null);
                p.setStyle(Paint.Style.FILL);
            }
            // the camera in the middle
            p.setColor(0xFF0A0A0A);
            c.drawCircle(W / 2f, H / 2f, ph * 0.3f, p);
            // album art cookie on the left
            float cs = ph - 6 * d, ccx = left + 3 * d + cs / 2f, ccy = H / 2f;
            path.reset();
            for (int i = 0; i <= 90; i++) {
                double th = 2 * Math.PI * i / 90;
                float rr = (cs / 2f / 1.09f) * (1 + 0.09f * (float) Math.cos(9 * th));
                float x = ccx + rr * (float) Math.cos(th), y = ccy + rr * (float) Math.sin(th);
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            path.close();
            p.setShader(new LinearGradient(ccx - cs / 2, ccy - cs / 2, ccx + cs / 2, ccy + cs / 2,
                    ART, 0xFFB03C78, Shader.TileMode.CLAMP));
            c.drawPath(path, p);
            p.setShader(null);
            // equalizer + title on the right
            float x = W / 2f + ph * 0.55f;
            p.setColor(ART);
            float[] bars = {0.55f, 1f, 0.4f};
            for (int i = 0; i < 3; i++) {
                float bh = 12 * d * bars[i];
                RectF b = new RectF(x + i * 5 * d, ccy + 6 * d - bh, x + i * 5 * d + 3 * d, ccy + 6 * d);
                c.drawRoundRect(b, 1.5f * d, 1.5f * d, p);
            }
            p.setColor(Color.WHITE);
            p.setTextSize(13 * d);
            p.setFakeBoldText(true);
            c.save();
            c.clipRect(x, top, left + pw - 8 * d, top + ph);
            c.drawText("Midnight City", x + 20 * d, ccy + 5 * d, p);
            c.restore();
            p.setFakeBoldText(false);
        }
    }
}
