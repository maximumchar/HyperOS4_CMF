package com.cmf.hosfx;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MainActivity extends Activity {
    private static final String TAG = "Hosfx";
    private static final String PROP_PREFIX = "persist.sys.hosfx.";
    private static final String PROP_SAFE_MODE = PROP_PREFIX + "safe_mode";
    private static final String ETC_FEATURES = "/system_ext/etc/hosfx/features.json";
    private static final String TAB_ALL = "All";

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
        final String setting;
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
    private final List<String> mCategories = new ArrayList<>();
    private final Map<String, TextView> mTabChips = new HashMap<>();
    private final Set<String> mCollapsed = new HashSet<>();

    private String mSelectedCategory = TAB_ALL;
    private String mSearchQuery = "";

    private LinearLayout mPendingBanner;
    private LinearLayout mSafeBanner;
    private LinearLayout mListContainer;
    private LinearLayout mAudioCard;
    private Button mRebootBtn;
    private boolean mDirty = false;
    private boolean mSuppressToggle = false;

    private int mBg, mCardBg, mDividerColor, mTextPrimary, mTextSecondary;
    private int mSectionColor, mAccent, mAccentSoft, mWarnBg, mWarnText, mSecBtnBg, mSecBtnText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadFeatures();
        initColors();
        buildUi();
    }

    private void initColors() {
        mBg = getColor(R.color.hosfx_bg);
        mCardBg = getColor(R.color.hosfx_card);
        mDividerColor = getColor(R.color.hosfx_divider);
        mTextPrimary = getColor(R.color.hosfx_text_primary);
        mTextSecondary = getColor(R.color.hosfx_text_secondary);
        mSectionColor = getColor(R.color.hosfx_section_title);
        mAccent = getColor(R.color.hosfx_accent);
        mAccentSoft = getColor(R.color.hosfx_accent_soft);
        mWarnBg = getColor(R.color.hosfx_warn_bg);
        mWarnText = getColor(R.color.hosfx_warn_text);
        mSecBtnBg = getColor(R.color.hosfx_btn_secondary_bg);
        mSecBtnText = getColor(R.color.hosfx_btn_secondary_text);
    }

    private void loadFeatures() {
        mFeatures.clear();
        mCategories.clear();
        try {
            JSONObject root = new JSONObject(readFeaturesJson());
            JSONArray arr = root.getJSONArray("features");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String cat = o.optString("category", "General");
                if (!mCategories.contains(cat)) mCategories.add(cat);
                mFeatures.add(new FeatureItem(
                        o.getString("id"),
                        o.optString("mode", "reboot"),
                        o.optString("setting", ""),
                        o.optString("on", "1"),
                        o.optString("off", "0"),
                        cat,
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
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(mBg);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = insets.getInsets(WindowInsets.Type.systemBars()).top;
            int bottom = insets.getInsets(WindowInsets.Type.systemBars()).bottom;
            v.setPadding(0, top, 0, bottom);
            return insets;
        });

        // Header + Search + Category Tabs (pinned nicely above scrollable content)
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(16), dp(14), dp(16), dp(8));

        TextView title = new TextView(this);
        title.setText("Hosfx Features");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setTextColor(mTextPrimary);
        title.setPadding(dp(4), 0, dp(4), dp(2));
        header.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(mFeatures.size() + " toggles across " + mCategories.size() + " categories");
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        subtitle.setTextColor(mTextSecondary);
        subtitle.setPadding(dp(4), 0, dp(4), dp(10));
        header.addView(subtitle);

        // Clean pill search bar
        EditText search = new EditText(this);
        search.setHint("Search features (e.g. blur, 120, aod, audio)...");
        search.setHintTextColor(mTextSecondary);
        search.setTextColor(mTextPrimary);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        search.setSingleLine(true);
        search.setBackground(roundRect(mCardBg, dp(18)));
        search.setPadding(dp(16), dp(10), dp(16), dp(10));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                mSearchQuery = s != null ? s.toString().trim().toLowerCase(Locale.ROOT) : "";
                renderList();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = dp(10);
        header.addView(search, slp);

        // Horizontal category pill strip
        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(0, dp(2), 0, dp(2));

        List<String> tabs = new ArrayList<>();
        tabs.add(TAB_ALL);
        tabs.addAll(mCategories);
        mTabChips.clear();
        for (final String tab : tabs) {
            TextView chip = new TextView(this);
            chip.setText(tab);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            chip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            chip.setPadding(dp(14), dp(7), dp(14), dp(7));
            chip.setOnClickListener(v -> {
                mSelectedCategory = tab;
                updateTabStyles();
                renderList();
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = dp(8);
            chipRow.addView(chip, clp);
            mTabChips.put(tab, chip);
        }
        chipScroll.addView(chipRow);
        header.addView(chipScroll);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(6), dp(16), dp(24));

        // Safe-mode warning banner
        mSafeBanner = makeCard(mWarnBg, dp(20));
        mSafeBanner.setPadding(dp(16), dp(14), dp(16), dp(14));
        TextView safeText = new TextView(this);
        safeText.setText("Safe mode active: incomplete boots detected. Heavy visual & XML overrides are paused.");
        safeText.setTextColor(mWarnText);
        safeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        mSafeBanner.addView(safeText);
        Button clearSafeBtn = new Button(this);
        clearSafeBtn.setText("Clear safe mode & re-apply next boot");
        clearSafeBtn.setAllCaps(false);
        clearSafeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        clearSafeBtn.setTextColor(mWarnText);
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
        safeLp.bottomMargin = dp(10);
        mSafeBanner.setVisibility("1".equals(readProp(PROP_SAFE_MODE, "0")) ? View.VISIBLE : View.GONE);
        content.addView(mSafeBanner, safeLp);

        // Pending reboot banner
        mPendingBanner = makeCard(mAccentSoft, dp(18));
        mPendingBanner.setPadding(dp(16), dp(12), dp(16), dp(12));
        TextView pendText = new TextView(this);
        pendText.setText("Reboot-only changes saved — tap \"Reboot to Apply\".");
        pendText.setTextColor(mAccent);
        pendText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        pendText.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        mPendingBanner.addView(pendText);
        LinearLayout.LayoutParams pendLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pendLp.bottomMargin = dp(10);
        mPendingBanner.setVisibility(View.GONE);
        content.addView(mPendingBanner, pendLp);

        // Quick link to real Dirac DSP + 5-band Equalizer panel
        mAudioCard = makeCard(mCardBg, dp(20));
        mAudioCard.setPadding(dp(18), dp(14), dp(18), dp(14));
        mAudioCard.setOrientation(LinearLayout.HORIZONTAL);
        mAudioCard.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout audioCol = new LinearLayout(this);
        audioCol.setOrientation(LinearLayout.VERTICAL);
        TextView aTitle = new TextView(this);
        aTitle.setText("Sound Effects & Dirac DSP");
        aTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        aTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        aTitle.setTextColor(mTextPrimary);
        audioCol.addView(aTitle);
        TextView aSub = new TextView(this);
        aSub.setText("Hardware Dirac presets, 5-band EQ & Bass Boost");
        aSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        aSub.setTextColor(mTextSecondary);
        audioCol.addView(aSub);
        mAudioCard.addView(audioCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView aArrow = new TextView(this);
        aArrow.setText("›");
        aArrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        aArrow.setTextColor(mTextSecondary);
        aArrow.setPadding(dp(8), 0, 0, 0);
        mAudioCard.addView(aArrow);
        mAudioCard.setOnClickListener(v -> startActivity(new Intent(this, AudioEffectsActivity.class)));
        LinearLayout.LayoutParams acLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        acLp.bottomMargin = dp(8);
        content.addView(mAudioCard, acLp);

        mListContainer = new LinearLayout(this);
        mListContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(mListContainer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView foot = new TextView(this);
        foot.setText("INSTANT applies right away · REBOOT / XML apply on next boot via /metadata/hosfx/Tetris.xml.\nTap any section header to collapse/expand it.");
        foot.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        foot.setTextColor(mTextSecondary);
        foot.setPadding(dp(8), dp(16), dp(8), dp(8));
        foot.setLineSpacing(dp(2), 1.0f);
        content.addView(foot);

        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // Bottom action bar
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(dp(16), dp(10), dp(16), dp(14));
        bar.setBackgroundColor(mBg);

        Button resetBtn = new Button(this);
        resetBtn.setText("Defaults");
        resetBtn.setAllCaps(false);
        resetBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        resetBtn.setTextColor(mSecBtnText);
        resetBtn.setBackground(roundRect(mSecBtnBg, dp(24)));
        resetBtn.setStateListAnimator(null);
        resetBtn.setOnClickListener(v -> resetDefaults());
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        rlp.rightMargin = dp(10);
        bar.addView(resetBtn, rlp);

        mRebootBtn = new Button(this);
        mRebootBtn.setText(mDirty ? "Reboot to Apply" : "Reboot");
        mRebootBtn.setAllCaps(false);
        mRebootBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        mRebootBtn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        mRebootBtn.setTextColor(Color.WHITE);
        mRebootBtn.setBackground(roundRect(mAccent, dp(24)));
        mRebootBtn.setStateListAnimator(null);
        mRebootBtn.setOnClickListener(v -> confirmReboot());
        bar.addView(mRebootBtn, new LinearLayout.LayoutParams(0, dp(46), 1.6f));

        root.addView(bar);
        setContentView(root);

        // Start with only the first 2 categories expanded on "All" so the screen isn't a wall of toggles
        for (int i = 2; i < mCategories.size(); i++) {
            mCollapsed.add(mCategories.get(i));
        }
        updateTabStyles();
        renderList();
    }

    private void updateTabStyles() {
        for (Map.Entry<String, TextView> e : mTabChips.entrySet()) {
            boolean sel = e.getKey().equals(mSelectedCategory);
            TextView tv = e.getValue();
            tv.setBackground(roundRect(sel ? mAccent : mCardBg, dp(16)));
            tv.setTextColor(sel ? Color.WHITE : mTextSecondary);
        }
    }

    private void renderList() {
        if (mListContainer == null) return;
        mListContainer.removeAllViews();

        boolean filtering = !mSearchQuery.isEmpty();
        boolean showAudioCard = (!filtering && (TAB_ALL.equals(mSelectedCategory) || "Audio & BT".equals(mSelectedCategory)))
                || (filtering && ("sound audio dirac eq equalizer bass".contains(mSearchQuery)
                        || "sound effects & dirac dsp".contains(mSearchQuery)));
        if (mAudioCard != null) mAudioCard.setVisibility(showAudioCard ? View.VISIBLE : View.GONE);

        Map<String, List<FeatureItem>> groups = new LinkedHashMap<>();
        for (FeatureItem fi : mFeatures) {
            if (!TAB_ALL.equals(mSelectedCategory) && !fi.category.equals(mSelectedCategory)) continue;
            if (filtering) {
                String hay = (fi.title + " " + fi.summary + " " + fi.category + " " + fi.mode).toLowerCase(Locale.ROOT);
                if (!hay.contains(mSearchQuery)) continue;
            }
            groups.computeIfAbsent(fi.category, k -> new ArrayList<>()).add(fi);
        }

        if (groups.isEmpty() && !showAudioCard) {
            TextView empty = new TextView(this);
            empty.setText("No matching features for \"" + mSearchQuery + "\"");
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            empty.setTextColor(mTextSecondary);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(36), dp(16), dp(36));
            mListContainer.addView(empty);
            return;
        }

        boolean singleTab = !TAB_ALL.equals(mSelectedCategory);
        for (Map.Entry<String, List<FeatureItem>> entry : groups.entrySet()) {
            final String cat = entry.getKey();
            List<FeatureItem> items = entry.getValue();
            boolean isCollapsed = !filtering && !singleTab && mCollapsed.contains(cat);

            LinearLayout secRow = new LinearLayout(this);
            secRow.setOrientation(LinearLayout.HORIZONTAL);
            secRow.setGravity(Gravity.CENTER_VERTICAL);
            secRow.setPadding(dp(10), dp(14), dp(10), dp(7));

            TextView sec = new TextView(this);
            sec.setText(cat.toUpperCase(Locale.ROOT) + "  ·  " + items.size());
            sec.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            sec.setLetterSpacing(0.05f);
            sec.setTextColor(mSectionColor);
            sec.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            secRow.addView(sec, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            if (!filtering && !singleTab) {
                TextView chev = new TextView(this);
                chev.setText(isCollapsed ? "▸ Show" : "▾ Hide");
                chev.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                chev.setTextColor(mTextSecondary);
                secRow.addView(chev);
                secRow.setOnClickListener(v -> {
                    if (mCollapsed.contains(cat)) mCollapsed.remove(cat);
                    else mCollapsed.add(cat);
                    renderList();
                });
            }
            mListContainer.addView(secRow);

            if (isCollapsed) continue;

            LinearLayout card = makeCard(mCardBg, dp(20));
            for (int i = 0; i < items.size(); i++) {
                card.addView(buildFeatureRow(items.get(i)));
                if (i < items.size() - 1) {
                    View div = new View(this);
                    div.setBackgroundColor(mDividerColor);
                    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, 1);
                    dlp.leftMargin = dp(18);
                    dlp.rightMargin = dp(18);
                    card.addView(div, dlp);
                }
            }
            mListContainer.addView(card, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }

    private LinearLayout buildFeatureRow(FeatureItem fi) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(12), dp(16), dp(12));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tlp.rightMargin = dp(12);

        LinearLayout titleLine = new LinearLayout(this);
        titleLine.setOrientation(LinearLayout.HORIZONTAL);
        titleLine.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(fi.title);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tvTitle.setTextColor(mTextPrimary);
        titleLine.addView(tvTitle, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView badge = new TextView(this);
        boolean isInst = "instant".equals(fi.mode);
        badge.setText(isInst ? "INSTANT" : ("xml".equals(fi.mode) ? "XML" : "REBOOT"));
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
        badge.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        badge.setTextColor(isInst ? mAccent : mTextSecondary);
        badge.setBackground(roundRect(isInst ? mAccentSoft : mDividerColor, dp(6)));
        badge.setPadding(dp(5), dp(1), dp(5), dp(1));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = dp(7);
        titleLine.addView(badge, blp);

        texts.addView(titleLine);

        TextView tvSub = new TextView(this);
        tvSub.setText(fi.summary);
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvSub.setTextColor(mTextSecondary);
        tvSub.setPadding(0, dp(2), 0, 0);
        texts.addView(tvSub);

        row.addView(texts, tlp);

        Switch sw = new Switch(this);
        sw.setChecked(readFeatureState(fi));
        ColorStateList trackTint = new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{mAccent, mDividerColor}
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
            return fi.onVal.equals(v) || isNumericEqual(fi.onVal, v);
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
