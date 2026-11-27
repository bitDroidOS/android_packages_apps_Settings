/*
 * SPDX-FileCopyrightText: bitDroid
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.driftvane;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.widget.EditText;
import android.widget.Toast;

import androidx.preference.Preference;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * bitDroid Play Integrity fingerprint: shows the one in use (patch date, age) and lets you
 * fetch the newest Pixel beta one from Google, import a pif.json, or go back to the built-in.
 *
 * Writes Settings.System "driftvane_pif_json", which DriftPixelProps (frameworks/base) applies
 * to Play services and the Play Store. Fingerprint/props only: no keyboxes, ever.
 */
public class BitPifPreference extends Preference {

    static final String KEY_JSON = "driftvane_pif_json";
    /** when we fetched/imported it, ms; and the build date Google published, ms */
    static final String KEY_TIME = "bitdroid_pif_time";
    static final String KEY_BUILD_DATE = "bitdroid_pif_build_date";

    private static final String GSI_PAGE =
            "https://developer.android.com/topic/generic-system-image/releases";

    /** Pixels that get the betas; the fingerprint is presented as one of them. */
    private static final String[][] BETA_PIXELS = {
        { "mustang", "Pixel 10 Pro XL" },
        { "blazer", "Pixel 10 Pro" },
        { "tokay", "Pixel 9" },
        { "caiman", "Pixel 9 Pro" },
        { "komodo", "Pixel 9 Pro XL" },
    };

    private final Handler mMain = new Handler(Looper.getMainLooper());

    public BitPifPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setPersistent(false);
    }

    @Override
    public void onAttached() {
        super.onAttached();
        refreshSummary();
    }

    private String json() {
        return Settings.System.getString(getContext().getContentResolver(), KEY_JSON);
    }

    private void refreshSummary() {
        String j = json();
        if (TextUtils.isEmpty(j)) {
            setSummary("Built-in fingerprint (bitDroid default). Tap to fetch a fresh one.");
            return;
        }
        try {
            JSONObject o = new JSONObject(j);
            String fp = o.optString("FINGERPRINT", "?");
            String patch = o.optString("SECURITY_PATCH", "unknown");
            long built = Settings.System.getLong(getContext().getContentResolver(), KEY_BUILD_DATE, 0);
            StringBuilder sb = new StringBuilder(fp).append("\nSecurity patch: ").append(patch);
            if (built > 0) {
                long age = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - built);
                // Google pulls beta fingerprints roughly six weeks after the next beta ships;
                // this is an estimate, not something Google publishes.
                long left = Math.max(0, 42 - age);
                sb.append("\nAge: ").append(age).append(" days  ·  about ")
                        .append(left).append(" days left (estimate)");
            }
            setSummary(sb.toString());
        } catch (Exception e) {
            setSummary("Saved fingerprint is broken. Tap › Reset.");
        }
    }

    @Override
    protected void onClick() {
        new AlertDialog.Builder(getContext())
                .setTitle(getTitle())
                .setItems(new CharSequence[] {
                        "Fetch newest Pixel beta fingerprint",
                        "Import pif.json (paste)",
                        "Reset to built-in",
                }, (d, which) -> {
                    if (which == 0) fetch();
                    else if (which == 1) importDialog();
                    else save(null, 0);
                })
                .show();
    }

    private void toast(String s) {
        mMain.post(() -> Toast.makeText(getContext(), s, Toast.LENGTH_LONG).show());
    }

    private void save(String json, long buildDate) {
        Context c = getContext();
        Settings.System.putString(c.getContentResolver(), KEY_JSON, json);
        Settings.System.putLong(c.getContentResolver(), KEY_TIME,
                json == null ? 0 : System.currentTimeMillis());
        Settings.System.putLong(c.getContentResolver(), KEY_BUILD_DATE, buildDate);
        mMain.post(() -> {
            refreshSummary();
            // Play services caches its integrity verdict per process: restart it to use the new one
            Toast.makeText(c, json == null ? "Back to the built-in fingerprint"
                    : "Saved. Force-stop Google Play services (or reboot) to use it.",
                    Toast.LENGTH_LONG).show();
        });
    }

    private void importDialog() {
        EditText box = new EditText(getContext());
        box.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        box.setHint("{ \"FINGERPRINT\": \"google/…\", \"MODEL\": \"…\", … }");
        new AlertDialog.Builder(getContext())
                .setTitle("Paste pif.json")
                .setView(box)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    try {
                        JSONObject in = new JSONObject(box.getText().toString());
                        JSONObject out = new JSONObject();
                        Iterator<String> it = in.keys();
                        while (it.hasNext()) {
                            String k = it.next();
                            Object v = in.get(k);
                            // only plain Build / Build.VERSION fields; keybox or spoof flags are ignored
                            if (k.matches("[A-Z_]+") && (v instanceof String || v instanceof Number)) {
                                out.put(k, String.valueOf(v));
                            }
                        }
                        if (!out.has("FINGERPRINT")) throw new IllegalArgumentException("no FINGERPRINT");
                        save(out.toString(), 0);
                    } catch (Exception e) {
                        toast("Not a valid pif.json: " + e.getMessage());
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void fetch() {
        toast("Fetching from developer.android.com…");
        new Thread(() -> {
            try {
                String page = get(GSI_PAGE);
                Fetched f = parse(page);
                JSONObject o = new JSONObject();
                String[] px = BETA_PIXELS[0];
                o.put("MANUFACTURER", "Google");
                o.put("BRAND", "google");
                o.put("MODEL", px[1]);
                o.put("DEVICE", px[0]);
                o.put("PRODUCT", px[0] + "_beta");
                o.put("ID", f.id);
                o.put("INCREMENTAL", f.incremental);
                o.put("RELEASE", f.release);
                o.put("SECURITY_PATCH", f.patch);
                o.put("TYPE", "user");
                o.put("TAGS", "release-keys");
                o.put("FINGERPRINT", "google/" + px[0] + "_beta/" + px[0] + ":" + f.release + "/"
                        + f.id + "/" + f.incremental + ":user/release-keys");
                save(o.toString(), f.date);
            } catch (Exception e) {
                toast("Couldn't fetch (" + e.getMessage() + "). Import a pif.json instead.");
            }
        }, "bitPifFetch").start();
    }

    private static String get(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) bitDroid");
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            return sb.toString();
        } finally {
            c.disconnect();
        }
    }

    static final class Fetched {
        String id, incremental, release, patch;
        long date;
    }

    /** The GSI page lists the newest beta first: its gsi_gms_arm64 zip name carries ID and build number. */
    static Fetched parse(String page) throws Exception {
        Fetched f = new Fetched();
        Matcher zip = Pattern.compile(
                "gsi_gms_arm64-exp-([A-Z0-9]+\\.[0-9]{6}\\.[0-9]{3}(?:\\.[A-Z0-9]+)?)-([0-9]+)-[0-9a-f]+\\.zip")
                .matcher(page);
        if (!zip.find()) throw new Exception("no GSI build on the page");
        f.id = zip.group(1);
        f.incremental = zip.group(2);
        String before = page.substring(0, zip.start());

        Matcher rel = Pattern.compile("Android ([0-9]{2})").matcher(before);
        f.release = "17";
        while (rel.find()) f.release = rel.group(1); // the heading nearest the zip

        Matcher patch = Pattern.compile("[Ss]ecurity patch level(?:<[^>]*>|[^A-Za-z0-9<])*([A-Z][a-z]+) ([0-9]{4})")
                .matcher(before);
        String pm = null, py = null;
        while (patch.find()) { pm = patch.group(1); py = patch.group(2); }
        if (pm != null) {
            Date d = new SimpleDateFormat("MMMM yyyy", Locale.US).parse(pm + " " + py);
            f.patch = new SimpleDateFormat("yyyy-MM", Locale.US).format(d) + "-05";
        } else {
            f.patch = "";
        }

        Matcher date = Pattern.compile("Date(?:<[^>]*>|[^A-Za-z0-9<])*([A-Z][a-z]+ [0-9]{1,2}, [0-9]{4})").matcher(before);
        String ds = null;
        while (date.find()) ds = date.group(1);
        f.date = ds == null ? System.currentTimeMillis()
                : new SimpleDateFormat("MMMM d, yyyy", Locale.US).parse(ds).getTime();
        return f;
    }
}
