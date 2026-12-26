package com.cmf.hosfx;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {
    private static final String TAG = "Hosfx";
    private static final String PROP_PREFIX = "persist.sys.hosfx.";
    private static final String PROP_SAFE_MODE = PROP_PREFIX + "safe_mode";
    private static final String ETC_FEATURES = "/system_ext/etc/hosfx/features.json";

    private static Method sGetProp;
    private static Method sSetProp;

    static {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            sGetProp = sp.getMethod("get", String.class, String.class);
            sSetProp = sp.getMethod("set", String.class, String.class);
        } catch (Throwable t) {
            Log.e(TAG, "SystemProperties unavailable", t);
        }
    }

    private static final class FeatureItem {
        final String id;
        final String mode; // "instant" | "reboot" | "xml"
        final String setting; // e.g. "secure:material_style"
        final String onVal;
        final String offVal;
        final String category;
        final String title;
        final String summary;
        final int defaultVal;
        Switch toggle;

        FeatureItem(String id, String mode, String setting, String onVal, String offVal,
                    String category, String title, String summary, int defaultVal) {
            this.id = id;
            this.mode = mode;
            this.setting = setting;
            this.onVal = onVal;
            this.offVal = offVal;
            this.category = category;
            this.title = title;
            this.summary = summary;
            this.defaultVal = defaultVal;
        }
    }

    private final List<FeatureItem> mFeatures = new ArrayList<>();
    private LinearLayout mPendingBanner;
    private LinearLayout mSafeBanner;
    private Button mRebootBtn;
    private boolean mDirty = false;
    private boolean mSuppressToggle = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadFeatures();
        buildUi();
    }

    private void loadFeatures() {
        mFeatures.clear();
        try {
            JSONObject root = new JSONObject(readFeaturesJson());
            JSONArray arr = root.getJSONArray("features");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                mFeatures.add(new FeatureItem(
                        o.getString("id"),
                        o.optString("mode", "reboot"),
                        o.optString("setting", ""),
                        o.optString("on", "1"),
                        o.optString("off", "0"),
                        o.optString("category", "General"),
                        o.getString("title"),
                        o.optString("summary", ""),
                        o.optInt("default", 0)
                ));
            }
        } catch (Throwable t) {
            Log.e(TAG, "Failed to parse features.json", t);
            Toast.makeText(this, "Failed to load features.json", Toast.LENGTH_LONG).show();
        }
    }

    private String readFeaturesJson() throws Exception {
        File f = new File(ETC_FEATURES);
        InputStream in = (f.exists() && f.canRead()) ? new FileInputStream(f) : getAssets().open("features.json");
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            in.close();
        }
    }

    private void buildUi() {
        final int bg = getColor(R.color.hosfx_bg);
        final int cardBg = getColor(R.color.hosfx_card);
        final int dividerColor = getColor(R.color.hosfx_divider);
        final int textPrimary = getColor(R.color.hosfx_text_primary);
        final int textSecondary = getColor(R.color.hosfx_text_secondary);
        final int sectionColor = getColor(R.color.hosfx_section_title);
        final int accent = getColor(R.color.hosfx_accent);
        final int accentSoft = getColor(R.color.hosfx_accent_soft);
        final int warnBg = getColor(R.color.hosfx_warn_bg);
        final int warnText = getColor(R.color.hosfx_warn_text);
        final int secBtnBg = getColor(R.color.hosfx_btn_secondary_bg);
        final int secBtnText = getColor(R.color.hosfx_btn_secondary_text);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = insets.getInsets(WindowInsets.Type.systemBars()).top;
            int bottom = insets.getInsets(WindowInsets.Type.systemBars()).bottom;
            v.setPadding(0, top, 0, bottom);
            return insets;
        });

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(20), dp(16), dp(24));

        TextView title = new TextView(this);
        title.setText("Hosfx Features");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setTextColor(textPrimary);
        title.setPadding(dp(8), dp(4), dp(8), dp(4));
        content.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(mFeatures.size() + " toggles · Instant, props & flash-less Tetris.xml overrides");
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        subtitle.setTextColor(textSecondary);
        subtitle.setPadding(dp(8), 0, dp(8), dp(14));
        content.addView(subtitle);

        // Safe-mode warning banner
        mSafeBanner = makeCard(warnBg, dp(20));
        mSafeBanner.setPadding(dp(16), dp(14), dp(16), dp(14));
        TextView safeText = new TextView(this);
        safeText.setText("Safe mode active: 3 incomplete boots detected. Heavy visual & XML overrides are paused.");
        safeText.setTextColor(warnText);
        safeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        mSafeBanner.addView(safeText);
        Button clearSafeBtn = new Button(this);
        clearSafeBtn.setText("Clear safe mode & re-apply next boot");
        clearSafeBtn.setAllCaps(false);
        clearSafeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        clearSafeBtn.setTextColor(warnText);
        clearSafeBtn.setBackground(roundRect(Color.TRANSPARENT, dp(12)));
        clearSafeBtn.setPadding(0, dp(8), 0, 0);
        clearSafeBtn.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        clearSafeBtn.setOnClickListener(v -> {
            if (writeProp(PROP_SAFE_MODE, "0")) {
                mSafeBanner.setVisibility(View.GONE);
                markDirty();
                Toast.makeText(this, "Safe mode cleared. Reboot to apply.", Toast.LENGTH_SHORT).show();
            }
        });
        mSafeBanner.addView(clearSafeBtn);
        LinearLayout.LayoutParams safeLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        safeLp.bottomMargin = dp(12);
        mSafeBanner.setVisibility("1".equals(readProp(PROP_SAFE_MODE, "0")) ? View.VISIBLE : View.GONE);
        content.addView(mSafeBanner, safeLp);

        // Pending reboot banner
        mPendingBanner = makeCard(accentSoft, dp(18));
        mPendingBanner.setPadding(dp(16), dp(12), dp(16), dp(12));
        TextView pendText = new TextView(this);
        pendText.setText("Reboot-only changes saved — tap \"Reboot to Apply\".");
        pendText.setTextColor(accent);
        pendText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        pendText.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        mPendingBanner.addView(pendText);
        LinearLayout.LayoutParams pendLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pendLp.bottomMargin = dp(12);
        mPendingBanner.setVisibility(View.GONE);
        content.addView(mPendingBanner, pendLp);

        // Quick link to real Dirac DSP + 5-band Equalizer panel
        LinearLayout audioCard = makeCard(cardBg, dp(22));
        audioCard.setPadding(dp(18), dp(14), dp(18), dp(14));
        audioCard.setOrientation(LinearLayout.HORIZONTAL);
        audioCard.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout audioCol = new LinearLayout(this);
        audioCol.setOrientation(LinearLayout.VERTICAL);
        TextView aTitle = new TextView(this);
        aTitle.setText("Sound Effects & Dirac DSP");
        aTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        aTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        aTitle.setTextColor(textPrimary);
        audioCol.addView(aTitle);
        TextView aSub = new TextView(this);
        aSub.setText("Hardware Dirac (Music / Movie / Game / Speech), 5-band EQ & Bass Boost");
        aSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        aSub.setTextColor(textSecondary);
        audioCol.addView(aSub);
        audioCard.addView(audioCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView aArrow = new TextView(this);
        aArrow.setText("›");
        aArrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        aArrow.setTextColor(textSecondary);
        aArrow.setPadding(dp(8), 0, 0, 0);
        audioCard.addView(aArrow);
        audioCard.setOnClickListener(v -> {
            startActivity(new android.content.Intent(this, AudioEffectsActivity.class));
        });
        LinearLayout.LayoutParams acLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        acLp.bottomMargin = dp(8);
        content.addView(audioCard, acLp);

        Map<String, List<FeatureItem>> groups = new LinkedHashMap<>();
        for (FeatureItem fi : mFeatures) {
            groups.computeIfAbsent(fi.category, k -> new ArrayList<>()).add(fi);
        }

        for (Map.Entry<String, List<FeatureItem>> entry : groups.entrySet()) {
            TextView sec = new TextView(this);
            sec.setText(entry.getKey().toUpperCase());
            sec.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            sec.setLetterSpacing(0.05f);
            sec.setTextColor(sectionColor);
            sec.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            sec.setPadding(dp(12), dp(14), dp(12), dp(8));
            content.addView(sec);

            LinearLayout card = makeCard(cardBg, dp(22));
            List<FeatureItem> items = entry.getValue();
            for (int i = 0; i < items.size(); i++) {
                card.addView(buildFeatureRow(items.get(i), textPrimary, textSecondary, accent, dividerColor));
                if (i < items.size() - 1) {
                    View div = new View(this);
                    div.setBackgroundColor(dividerColor);
                    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, 1);
                    dlp.leftMargin = dp(18);
                    dlp.rightMargin = dp(18);
                    card.addView(div, dlp);
                }
            }
            content.addView(card, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        TextView foot = new TextView(this);
        foot.setText("XML toggles bind-mount a generated /metadata/hosfx/Tetris.xml in post-fs-data (no reflash needed).\n3 incomplete boots trigger Safe Mode automatically.");
        foot.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        foot.setTextColor(textSecondary);
        foot.setPadding(dp(12), dp(18), dp(12), dp(8));
        foot.setLineSpacing(dp(2), 1.0f);
        content.addView(foot);

        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(dp(16), dp(12), dp(16), dp(16));
        bar.setBackgroundColor(bg);

        Button resetBtn = new Button(this);
        resetBtn.setText("Defaults");
        resetBtn.setAllCaps(false);
        resetBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        resetBtn.setTextColor(secBtnText);
        resetBtn.setBackground(roundRect(secBtnBg, dp(24)));
        resetBtn.setStateListAnimator(null);
        resetBtn.setOnClickListener(v -> resetDefaults());
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        rlp.rightMargin = dp(10);
        bar.addView(resetBtn, rlp);

        mRebootBtn = new Button(this);
        mRebootBtn.setText("Reboot");
        mRebootBtn.setAllCaps(false);
        mRebootBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        mRebootBtn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        mRebootBtn.setTextColor(Color.WHITE);
        mRebootBtn.setBackground(roundRect(accent, dp(24)));
        mRebootBtn.setStateListAnimator(null);
        mRebootBtn.setOnClickListener(v -> confirmReboot());
        bar.addView(mRebootBtn, new LinearLayout.LayoutParams(0, dp(48), 1.6f));

        root.addView(bar);
        setContentView(root);
    }

    private LinearLayout buildFeatureRow(FeatureItem fi, int textPrimary, int textSecondary, int accent, int offTrack) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(13), dp(16), dp(13));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tlp.rightMargin = dp(12);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(fi.title);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tvTitle.setTextColor(textPrimary);
        texts.addView(tvTitle);

        TextView tvSub = new TextView(this);
        tvSub.setText(fi.summary);
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvSub.setTextColor(textSecondary);
        tvSub.setPadding(0, dp(2), 0, 0);
        texts.addView(tvSub);

        row.addView(texts, tlp);

        Switch sw = new Switch(this);
        sw.setChecked(readFeatureState(fi));
        ColorStateList trackTint = new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{accent, offTrack}
        );
        ColorStateList thumbTint = new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{Color.WHITE, Color.WHITE}
        );
        sw.setTrackTintList(trackTint);
        sw.setThumbTintList(thumbTint);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (mSuppressToggle) return;
            if (writeFeatureState(fi, isChecked)) {
                if ("instant".equals(fi.mode)) {
                    Toast.makeText(this, fi.title + (isChecked ? ": ON (applied)" : ": OFF (applied)"), Toast.LENGTH_SHORT).show();
                } else {
                    markDirty();
                }
            } else {
                mSuppressToggle = true;
                sw.setChecked(!isChecked);
                mSuppressToggle = false;
                Toast.makeText(this, "Blocked by permission / SELinux policy", Toast.LENGTH_SHORT).show();
            }
        });
        row.setOnClickListener(v -> sw.toggle());
        fi.toggle = sw;
        row.addView(sw);
        return row;
    }

    private boolean readFeatureState(FeatureItem fi) {
        if ("instant".equals(fi.mode)) {
            String v = readSetting(fi.setting);
            if (v == null || v.isEmpty()) return fi.defaultVal == 1;
            return fi.onVal.equals(v) || (isNumericEqual(fi.onVal, v));
        }
        return "1".equals(readProp(PROP_PREFIX + fi.id, String.valueOf(fi.defaultVal)));
    }

    private boolean isNumericEqual(String a, String b) {
        try {
            return Math.abs(Double.parseDouble(a) - Double.parseDouble(b)) < 0.001;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean writeFeatureState(FeatureItem fi, boolean on) {
        if ("instant".equals(fi.mode)) {
            return writeSetting(fi.setting, on ? fi.onVal : fi.offVal);
        }
        return writeProp(PROP_PREFIX + fi.id, on ? "1" : "0");
    }

    private String readSetting(String spec) {
        try {
            String[] parts = spec.split(":", 2);
            if (parts.length != 2) return "";
            ContentResolver cr = getContentResolver();
            switch (parts[0]) {
                case "secure": return Settings.Secure.getString(cr, parts[1]);
                case "global": return Settings.Global.getString(cr, parts[1]);
                case "system": return Settings.System.getString(cr, parts[1]);
            }
        } catch (Throwable t) {
            Log.e(TAG, "readSetting failed: " + spec, t);
        }
        return "";
    }

    private boolean writeSetting(String spec, String val) {
        try {
            String[] parts = spec.split(":", 2);
            if (parts.length != 2) return false;
            ContentResolver cr = getContentResolver();
            switch (parts[0]) {
                case "secure": return Settings.Secure.putString(cr, parts[1], val);
                case "global": return Settings.Global.putString(cr, parts[1], val);
                case "system": return Settings.System.putString(cr, parts[1], val);
            }
        } catch (Throwable t) {
            Log.e(TAG, "writeSetting failed: " + spec + "=" + val, t);
        }
        return false;
    }

    private void resetDefaults() {
        mSuppressToggle = true;
        boolean allOk = true;
        for (FeatureItem fi : mFeatures) {
            boolean def = fi.defaultVal == 1;
            if (writeFeatureState(fi, def)) {
                if (fi.toggle != null) fi.toggle.setChecked(def);
            } else {
                allOk = false;
            }
        }
        mSuppressToggle = false;
        markDirty();
        Toast.makeText(this, allOk ? "Defaults restored (reboot to apply XML/props)." : "Some defaults could not be written.", Toast.LENGTH_SHORT).show();
    }

    private void markDirty() {
        mDirty = true;
        if (mPendingBanner != null) mPendingBanner.setVisibility(View.VISIBLE);
        if (mRebootBtn != null) mRebootBtn.setText("Reboot to Apply");
    }

    private void confirmReboot() {
        new AlertDialog.Builder(this)
                .setTitle("Reboot now?")
                .setMessage(mDirty ? "Your reboot-only Hosfx changes will take effect after rebooting." : "Restart the phone now?")
                .setNegativeButton("Later", null)
                .setPositiveButton("Reboot", (d, w) -> {
                    try {
                        PowerManager pm = getSystemService(PowerManager.class);
                        if (pm != null) pm.reboot("hosfx");
                    } catch (Throwable t) {
                        Log.e(TAG, "Reboot failed", t);
                        Toast.makeText(this, "Reboot denied: " + t.getMessage(), Toast.LENGTH_LONG).show();
                    }
                })
                .show();
    }

    private String readProp(String key, String def) {
        try {
            if (sGetProp != null) return (String) sGetProp.invoke(null, key, def);
        } catch (Throwable t) {
            Log.e(TAG, "getprop failed: " + key, t);
        }
        return def;
    }

    private boolean writeProp(String key, String val) {
        try {
            if (sSetProp != null) {
                sSetProp.invoke(null, key, val);
                return true;
            }
        } catch (Throwable t) {
            Log.e(TAG, "setprop failed: " + key + "=" + val, t);
        }
        return false;
    }

    private LinearLayout makeCard(int bgColor, int radiusPx) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(bgColor, radiusPx));
        return card;
    }

    private GradientDrawable roundRect(int color, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusPx);
        return d;
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
