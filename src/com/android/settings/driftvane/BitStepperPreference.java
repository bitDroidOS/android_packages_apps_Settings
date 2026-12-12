/*
 * SPDX-FileCopyrightText: bitDroid
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.driftvane;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

/**
 * A Settings.Secure integer with − / slider / + and a reset button, like
 * "Width scale  100%  [−] ——●—— [+]  ↺".
 *
 * XML (app namespace): app:bitMin, app:bitMax, app:bitStep, app:bitDefault,
 * app:bitUnit ("%" or "dp10" for tenths of a dp).
 */
public class BitStepperPreference extends Preference {

    private final int mMin, mMax, mStep, mDefault;
    private final String mUnit;
    private int mValue;

    public BitStepperPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        android.content.res.TypedArray a = context.obtainStyledAttributes(
                attrs, com.android.settings.R.styleable.BitStepperPreference);
        mMin = a.getInt(com.android.settings.R.styleable.BitStepperPreference_bitMin, 0);
        mMax = a.getInt(com.android.settings.R.styleable.BitStepperPreference_bitMax, 100);
        mStep = Math.max(1, a.getInt(com.android.settings.R.styleable.BitStepperPreference_bitStep, 1));
        mDefault = a.getInt(com.android.settings.R.styleable.BitStepperPreference_bitDefault, 0);
        String u = a.getString(com.android.settings.R.styleable.BitStepperPreference_bitUnit);
        mUnit = u == null ? "" : u;
        a.recycle();
        setLayoutResource(com.android.settings.R.layout.bit_stepper);
        setSelectable(false);
        setPersistent(false);
    }

    private int read() {
        return clamp(Settings.Secure.getInt(getContext().getContentResolver(), getKey(), mDefault));
    }

    private void write(int v) {
        mValue = clamp(v);
        Settings.Secure.putInt(getContext().getContentResolver(), getKey(), mValue);
    }

    private int clamp(int v) { return Math.max(mMin, Math.min(mMax, v)); }

    private String label(int v) {
        if ("dp10".equals(mUnit)) return String.format(java.util.Locale.US, "%.1f dp", v / 10f);
        return v + mUnit;
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        mValue = read();
        Context ctx = getContext();
        float d = ctx.getResources().getDisplayMetrics().density;

        LinearLayout row = (LinearLayout) holder.findViewById(com.android.settings.R.id.bit_stepper_row);
        if (row == null) return;
        row.removeAllViews();

        TextView value = new TextView(ctx);
        value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        value.setTypeface(Typeface.create("google-sans-medium", Typeface.NORMAL));
        value.setMinWidth(Math.round(64 * d));
        value.setText(label(mValue));

        SeekBar bar = new SeekBar(ctx);
        bar.setMax((mMax - mMin) / mStep);
        bar.setProgress((mValue - mMin) / mStep);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                if (!fromUser) return;
                write(mMin + p * mStep);
                value.setText(label(mValue));
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });

        Runnable sync = () -> { value.setText(label(mValue)); bar.setProgress((mValue - mMin) / mStep); };

        row.addView(value);
        row.addView(pill(ctx, "−", d, v -> { write(mValue - mStep); sync.run(); }));
        row.addView(bar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(pill(ctx, "+", d, v -> { write(mValue + mStep); sync.run(); }));
        row.addView(pill(ctx, "↺", d, v -> { write(mDefault); sync.run(); }));
    }

    private static TextView pill(Context ctx, String text, float d, View.OnClickListener l) {
        TextView b = new TextView(ctx);
        b.setText(text);
        b.setGravity(Gravity.CENTER);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        b.setTextColor(ctx.getColor(android.R.color.system_accent1_900));
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(ctx.getColor(android.R.color.system_accent1_100));
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.round(36 * d), Math.round(36 * d));
        lp.setMarginStart(Math.round(4 * d));
        b.setLayoutParams(lp);
        b.setOnClickListener(l);
        return b;
    }
}
