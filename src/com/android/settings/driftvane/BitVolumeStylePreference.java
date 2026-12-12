/*
 * SPDX-FileCopyrightText: bitDroid
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.driftvane;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.provider.Settings;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

/**
 * bitDroid: pick the volume panel by looking at it. A row of little phone screens, one per style
 * (Classic, Island, One UI, Edge, Dial, Dock), each drawn the way that panel looks. Tap one to use
 * it; it's saved as Settings.System "bitdroid_volume_style".
 */
public class BitVolumeStylePreference extends Preference {
    static final String KEY = "bitdroid_volume_style";
    private static final String[] NAMES = {"Classic", "Island", "One UI", "Edge", "Dial", "Dock", "Pill", "Glow", "Pie"};
    private static final String[] HINTS = {
            "The side panel", "Drops from the island", "Wide card on top",
            "A thin line on the edge", "Round dial", "Pill at the bottom",
            "Android 16, grey and blue", "Glowing gradient", "Android 9 cards"};

    public BitVolumeStylePreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.bitdroid_volume_styles);
        setSelectable(false);
    }

    private int current() {
        return Settings.System.getInt(getContext().getContentResolver(), KEY, 1); // Island by default
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        LinearLayout row = (LinearLayout) holder.findViewById(R.id.bit_volume_cards);
        if (row == null) return;
        row.removeAllViews();
        Context ctx = getContext();
        float d = ctx.getResources().getDisplayMetrics().density;
        int cur = current();
        TextView summary = (TextView) holder.findViewById(android.R.id.summary);
        if (summary != null) summary.setText(NAMES[Math.max(0, Math.min(cur, 8))] + " · " + HINTS[Math.max(0, Math.min(cur, 8))]);
        for (int i = 0; i < NAMES.length; i++) {
            final int style = i;
            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setPadding((int) (6 * d), 0, (int) (6 * d), 0);
            Mini mini = new Mini(ctx, style, style == cur);
            card.addView(mini, new LinearLayout.LayoutParams((int) (104 * d), (int) (196 * d)));
            TextView label = new TextView(ctx);
            label.setText(NAMES[i]);
            label.setTextSize(13);
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, (int) (6 * d), 0, 0);
            label.setTextColor(ctx.getColor(style == cur
                    ? android.R.color.system_accent1_200 : android.R.color.system_neutral1_300));
            card.addView(label);
            card.setOnClickListener(v -> {
                if (style == cur) return;
                Settings.System.putInt(ctx.getContentResolver(), KEY, style);
                notifyChanged();
                // a fresh SystemUI lays the new panel out from scratch (switching back to Classic
                // used to leave it where the last style had put it, mid-screen)
                android.widget.Toast.makeText(ctx, NAMES[style] + " volume panel. Restarting SystemUI…",
                        android.widget.Toast.LENGTH_SHORT).show();
                v.postDelayed(() -> ctx.sendBroadcastAsUser(
                        new android.content.Intent("org.driftvane.action.RESTART_SYSTEMUI")
                                .setPackage("com.android.systemui"),
                        android.os.UserHandle.SYSTEM), 700);
            });
            row.addView(card);
        }
    }

    /** A tiny phone screen with that volume panel drawn on it. */
    private static class Mini extends View {
        private final int style;
        private final boolean selected;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Mini(Context c, int style, boolean selected) {
            super(c);
            this.style = style;
            this.selected = selected;
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density;
            RectF screen = new RectF(2 * d, 2 * d, w - 2 * d, h - 2 * d);
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, 0, w, h, 0xFF5B47C9, 0xFF0F5C63, Shader.TileMode.CLAMP));
            c.drawRoundRect(screen, 16 * d, 16 * d, p);
            p.setShader(null);
            // the island
            p.setColor(Color.BLACK);
            c.drawRoundRect(new RectF(w / 2 - 14 * d, 7 * d, w / 2 + 14 * d, 14 * d), 4 * d, 4 * d, p);
            float level = 0.62f;
            switch (style) {
                case 1: { // Island: black pill under the camera with a bar
                    RectF pill = new RectF(10 * d, 6 * d, w - 10 * d, 24 * d);
                    p.setColor(Color.BLACK);
                    c.drawRoundRect(pill, 9 * d, 9 * d, p);
                    p.setColor(0x33FFFFFF);
                    c.drawRoundRect(new RectF(26 * d, 13.5f * d, w - 24 * d, 16.5f * d), 2 * d, 2 * d, p);
                    p.setColor(Color.WHITE);
                    c.drawRoundRect(new RectF(26 * d, 13.5f * d, 26 * d + (w - 50 * d) * level, 16.5f * d), 2 * d, 2 * d, p);
                    c.drawCircle(17 * d, 15 * d, 4 * d, p);
                    break;
                }
                case 2: { // One UI: wide card at the top
                    RectF card = new RectF(7 * d, 18 * d, w - 7 * d, 62 * d);
                    p.setColor(0xF2201E26);
                    c.drawRoundRect(card, 10 * d, 10 * d, p);
                    p.setColor(0x26FFFFFF);
                    c.drawRoundRect(new RectF(13 * d, 32 * d, w - 13 * d, 41 * d), 5 * d, 5 * d, p);
                    p.setColor(Color.WHITE);
                    c.drawRoundRect(new RectF(13 * d, 32 * d, 13 * d + (w - 26 * d) * level, 41 * d), 5 * d, 5 * d, p);
                    for (int i = 0; i < 3; i++) {
                        float x0 = 13 * d + i * ((w - 26 * d) / 3f);
                        p.setColor(i == 0 ? 0xFF8AB4FF : 0x14FFFFFF);
                        c.drawRoundRect(new RectF(x0 + 1 * d, 46 * d, x0 + (w - 26 * d) / 3f - 1 * d, 55 * d), 4 * d, 4 * d, p);
                    }
                    break;
                }
                case 3: { // Edge: thin line on the right with a bubble
                    float x = w - 8 * d, top = h * 0.3f, bot = h * 0.7f;
                    p.setColor(0x33FFFFFF);
                    c.drawRoundRect(new RectF(x - 2 * d, top, x, bot), 1 * d, 1 * d, p);
                    p.setColor(Color.WHITE);
                    float lv = bot - (bot - top) * level;
                    c.drawRoundRect(new RectF(x - 2 * d, lv, x, bot), 1 * d, 1 * d, p);
                    p.setColor(Color.BLACK);
                    c.drawCircle(x - 12 * d, lv, 7 * d, p);
                    break;
                }
                case 4: { // Dial: a cookie with a ring
                    float cx = w - 26 * d, cy = h / 2, r = 20 * d;
                    Path path = new Path();
                    for (int i = 0; i <= 120; i++) {
                        double t = i / 120.0 * 2 * Math.PI;
                        float rr = (float) (r * (0.93 + 0.07 * Math.cos(10 * t)));
                        float px = cx + rr * (float) Math.cos(t), py = cy + rr * (float) Math.sin(t);
                        if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
                    }
                    p.setColor(0xF2201E26);
                    c.drawPath(path, p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(3 * d);
                    p.setStrokeCap(Paint.Cap.ROUND);
                    RectF arc = new RectF(cx - 13 * d, cy - 13 * d, cx + 13 * d, cy + 13 * d);
                    p.setColor(0x26FFFFFF);
                    c.drawArc(arc, 135, 270, false, p);
                    p.setColor(0xFF8AB4FF);
                    c.drawArc(arc, 135, 270 * level, false, p);
                    p.setStyle(Paint.Style.FILL);
                    break;
                }
                case 5: { // Dock: segmented pill at the bottom
                    RectF pill = new RectF(8 * d, h - 30 * d, w - 8 * d, h - 14 * d);
                    p.setColor(0xFF2A1F4A);
                    c.drawRoundRect(pill, 8 * d, 8 * d, p);
                    p.setColor(Color.WHITE);
                    c.drawRoundRect(new RectF(11 * d, h - 27 * d, 21 * d, h - 17 * d), 3 * d, 3 * d, p);
                    int n = 10;
                    float sx = 25 * d, ex = w - 12 * d, step = (ex - sx) / n;
                    for (int i = 0; i < n; i++) {
                        boolean lit = (i + 0.5f) / n <= level;
                        p.setColor(lit ? 0xFFC7BFFF : 0x26FFFFFF);
                        float hh = lit ? 5 * d : 3 * d;
                        c.drawRoundRect(new RectF(sx + i * step + 0.5f * d, h - 22 * d - hh, sx + (i + 1) * step - 0.5f * d, h - 22 * d + hh), 1 * d, 1 * d, p);
                    }
                    break;
                }
                case 6: { // Pill: grey Android 16 pill on the right
                    RectF pill = new RectF(w - 24 * d, h * 0.22f, w - 8 * d, h * 0.78f);
                    p.setColor(0xFF3A3A40);
                    c.drawRoundRect(pill, 8 * d, 8 * d, p);
                    p.setColor(0xFF4C8DFF);
                    c.drawCircle(pill.centerX(), pill.top + 8 * d, 6 * d, p);
                    float sb = pill.bottom - 10 * d, st = pill.top + 18 * d;
                    float lv = sb - (sb - st) * level;
                    c.drawRoundRect(new RectF(pill.left + 3 * d, lv, pill.right - 3 * d, sb), 6 * d, 6 * d, p);
                    p.setColor(0x804C8DFF);
                    c.drawRect(pill.centerX() - 0.6f * d, st, pill.centerX() + 0.6f * d, lv, p);
                    break;
                }
                case 7: { // Glow: thick glass pill with a gradient fill
                    RectF pill = new RectF(w - 30 * d, h * 0.2f, w - 10 * d, h * 0.8f);
                    p.setColor(0xE61A1A22);
                    c.drawRoundRect(pill, 10 * d, 10 * d, p);
                    float lv = pill.bottom - pill.height() * Math.max(level, 0.3f);
                    p.setShader(new android.graphics.LinearGradient(0, lv, 0, pill.bottom,
                            new int[] {0xFFFF6FAE, 0xFFB06CFF, 0xFF4C8DFF}, null, android.graphics.Shader.TileMode.CLAMP));
                    c.drawRoundRect(new RectF(pill.left, lv, pill.right, pill.bottom), 10 * d, 10 * d, p);
                    p.setShader(null);
                    break;
                }
                case 8: { // Pie: two white cards on the right
                    RectF a = new RectF(w - 26 * d, h * 0.3f, w - 8 * d, h * 0.66f);
                    RectF b = new RectF(w - 26 * d, h * 0.68f, w - 8 * d, h * 0.8f);
                    p.setColor(Color.WHITE);
                    c.drawRoundRect(a, 3 * d, 3 * d, p);
                    c.drawRoundRect(b, 3 * d, 3 * d, p);
                    float st = a.top + 10 * d, sb = a.bottom - 5 * d, lv = sb - (sb - st) * level;
                    p.setColor(0x553C4043);
                    c.drawRect(a.centerX() - 0.5f * d, st, a.centerX() + 0.5f * d, sb, p);
                    p.setColor(0xFF1A73E8);
                    c.drawRect(a.centerX() - 0.5f * d, lv, a.centerX() + 0.5f * d, sb, p);
                    c.drawCircle(a.centerX(), lv, 2.5f * d, p);
                    c.drawCircle(b.centerX(), b.centerY(), 2.5f * d, p);
                    break;
                }
                default: { // Classic: tall side panel
                    RectF panel = new RectF(w - 22 * d, h * 0.28f, w - 8 * d, h * 0.72f);
                    p.setColor(0xF21D192B);
                    c.drawRoundRect(panel, 7 * d, 7 * d, p);
                    p.setColor(Color.WHITE);
                    float top = panel.bottom - 4 * d - (panel.height() - 8 * d) * level;
                    c.drawRoundRect(new RectF(panel.left + 3 * d, top, panel.right - 3 * d, panel.bottom - 4 * d), 4 * d, 4 * d, p);
                    break;
                }
            }
            if (selected) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(3 * d);
                p.setColor(getContext().getColor(android.R.color.system_accent1_200));
                c.drawRoundRect(screen, 16 * d, 16 * d, p);
                p.setStyle(Paint.Style.FILL);
            }
        }
    }
}
