package com.cmf.hosfx;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.BassBoost;
import android.media.audiofx.Equalizer;
import android.media.audiofx.Virtualizer;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Real hardware-backed Sound Effects & Dirac DSP panel for CMF Phone 1 (Tetris).
 * Controls Nothing's vendor Dirac DSP (libdiraceffect_NT.so, UUID ae737c63-f2c0-5457-909e-1e940c91b67b)
 * plus AOSP Equalizer, BassBoost, and Virtualizer (libbundlewrapper.so) on global session 0.
 */
public class AudioEffectsActivity extends Activity {
    private static final String TAG = "HosfxAudio";
    private static final String PREFS = "hosfx_audio";
    private static final UUID DIRAC_IMPL_UUID = UUID.fromString("ae737c63-f2c0-5457-909e-1e940c91b67b");
    private static final int DIRAC_PARAM_SET_CONFIG = 0x10012de0;
    private static final String[] DIRAC_MODES = {"MUSIC", "MOVIE", "GAME", "SPEECH"};
    private static final String[] DIRAC_LABELS = {"Music", "Movie", "Game", "Speech"};

    private static final String[] EQ_PRESET_NAMES = {"Flat", "Bass", "Vocal", "Rock", "Pop", "Classical", "Jazz"};
    // Values in normalized -100..+100 mapped onto Equalizer's min..max mB range
    private static final int[][] EQ_PRESET_CURVES = {
            {0, 0, 0, 0, 0},
            {70, 50, 0, -10, 10},
            {-20, 0, 55, 45, 10},
            {55, 25, -10, 35, 55},
            {-10, 30, 50, 30, -10},
            {35, 15, -10, 20, 35},
            {40, 20, -15, 25, 45},
    };

    private SharedPreferences mPrefs;
    private AudioEffect mDiracEffect;
    private Equalizer mEqualizer;
    private BassBoost mBassBoost;
    private Virtualizer mVirtualizer;

    private TextView mDiracStatus;
    private Button[] mDiracChips;
    private SeekBar[] mBandBars;
    private TextView[] mBandDbLabels;
    private boolean mSuppressUi = false;

    private int mAccent;
    private int mAccentSoft;
    private int mChipBg;
    private int mChipText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mPrefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        initAudioEffects();
        buildUi();
        applySavedState();
    }

    private void initAudioEffects() {
        // 1. Find real Nothing vendor Dirac DSP descriptor dynamically
        try {
            AudioEffect.Descriptor diracDesc = null;
            AudioEffect.Descriptor[] all = AudioEffect.queryEffects();
            if (all != null) {
                for (AudioEffect.Descriptor d : all) {
                    if (DIRAC_IMPL_UUID.equals(d.uuid)
                            || (d.name != null && d.name.toLowerCase().contains("dirac"))) {
                        diracDesc = d;
                        break;
                    }
                }
            }
            if (diracDesc != null) {
                Constructor<AudioEffect> ctor = AudioEffect.class.getDeclaredConstructor(
                        UUID.class, UUID.class, int.class, int.class);
                ctor.setAccessible(true);
                mDiracEffect = ctor.newInstance(diracDesc.type, diracDesc.uuid, 0, 0);
                Log.i(TAG, "Attached Dirac effect: " + diracDesc.name + " uuid=" + diracDesc.uuid);
            } else {
                Log.w(TAG, "Dirac AudioEffect descriptor not found");
            }
        } catch (Throwable t) {
            Log.e(TAG, "Failed to attach Dirac effect", t);
        }

        // 2. Real AOSP Equalizer (libbundlewrapper.so) on global session 0
        try {
            mEqualizer = new Equalizer(0, 0);
            Log.i(TAG, "Attached Equalizer bands=" + mEqualizer.getNumberOfBands());
        } catch (Throwable t) {
            Log.e(TAG, "Failed to attach Equalizer", t);
        }

        // 3. Real AOSP BassBoost
        try {
            mBassBoost = new BassBoost(0, 0);
        } catch (Throwable t) {
            Log.e(TAG, "Failed to attach BassBoost", t);
        }

        // 4. Real AOSP Virtualizer
        try {
            mVirtualizer = new Virtualizer(0, 0);
        } catch (Throwable t) {
            Log.e(TAG, "Failed to attach Virtualizer", t);
        }
    }

    private void setDiracConfig(String mode) {
        if (mDiracEffect == null) return;
        try {
            byte[] val = (mode + "\0").getBytes(StandardCharsets.UTF_8);
            Method m = AudioEffect.class.getMethod("setParameter", int.class, byte[].class);
            int ret = (Integer) m.invoke(mDiracEffect, DIRAC_PARAM_SET_CONFIG, val);
            Log.i(TAG, "setDiracConfig(" + mode + ") ret=" + ret);
        } catch (Throwable t) {
            Log.e(TAG, "setDiracConfig failed", t);
        }
    }

    private void applySavedState() {
        boolean diracOn = mPrefs.getBoolean("dirac_on", true);
        String diracMode = mPrefs.getString("dirac_mode", "MUSIC");
        if (mDiracEffect != null) {
            try {
                mDiracEffect.setEnabled(diracOn);
                if (diracOn) setDiracConfig(diracMode);
            } catch (Throwable t) {
                Log.e(TAG, "Dirac apply failed", t);
            }
        }
        updateDiracUi(diracOn, diracMode);

        boolean eqOn = mPrefs.getBoolean("eq_on", false);
        if (mEqualizer != null) {
            try {
                short n = mEqualizer.getNumberOfBands();
                short[] range = mEqualizer.getBandLevelRange();
                for (short i = 0; i < n; i++) {
                    int lvl = mPrefs.getInt("eq_band_" + i, 0);
                    lvl = Math.max(range[0], Math.min(range[1], lvl));
                    mEqualizer.setBandLevel(i, (short) lvl);
                }
                mEqualizer.setEnabled(eqOn);
            } catch (Throwable t) {
                Log.e(TAG, "EQ apply failed", t);
            }
        }

        int bass = mPrefs.getInt("bass", 0);
        if (mBassBoost != null) {
            try {
                mBassBoost.setStrength((short) bass);
                mBassBoost.setEnabled(bass > 0);
            } catch (Throwable t) {
                Log.e(TAG, "BassBoost apply failed", t);
            }
        }

        int virt = mPrefs.getInt("virt", 0);
        if (mVirtualizer != null) {
            try {
                mVirtualizer.setStrength((short) virt);
                mVirtualizer.setEnabled(virt > 0);
            } catch (Throwable t) {
                Log.e(TAG, "Virtualizer apply failed", t);
            }
        }
    }

    private void updateDiracUi(boolean on, String mode) {
        if (mDiracStatus != null) {
            if (mDiracEffect == null) {
                mDiracStatus.setText("Dirac DSP unavailable on this audio session");
            } else if (on) {
                mDiracStatus.setText("Active · Hardware Dirac (" + mode + ")");
            } else {
                mDiracStatus.setText("Off · Bypassed");
            }
        }
        if (mDiracChips != null) {
            for (int i = 0; i < mDiracChips.length; i++) {
                boolean sel = DIRAC_MODES[i].equals(mode);
                mDiracChips[i].setBackground(roundRect(sel ? mAccent : mChipBg, dp(14)));
                mDiracChips[i].setTextColor(sel ? Color.WHITE : mChipText);
            }
        }
    }

    private void buildUi() {
        final int bg = getColor(R.color.hosfx_bg);
        final int cardBg = getColor(R.color.hosfx_card);
        final int dividerColor = getColor(R.color.hosfx_divider);
        final int textPrimary = getColor(R.color.hosfx_text_primary);
        final int textSecondary = getColor(R.color.hosfx_text_secondary);
        final int sectionColor = getColor(R.color.hosfx_section_title);
        mAccent = getColor(R.color.hosfx_accent);
        mAccentSoft = getColor(R.color.hosfx_accent_soft);
        mChipBg = getColor(R.color.hosfx_btn_secondary_bg);
        mChipText = getColor(R.color.hosfx_btn_secondary_text);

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
        content.setPadding(dp(16), dp(18), dp(16), dp(28));

        TextView title = new TextView(this);
        title.setText("Sound Effects");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setTextColor(textPrimary);
        title.setPadding(dp(8), dp(4), dp(8), dp(4));
        content.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Real CMF Phone 1 Dirac DSP + Equalizer & Surround");
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        subtitle.setTextColor(textSecondary);
        subtitle.setPadding(dp(8), 0, dp(8), dp(14));
        content.addView(subtitle);

        // === DIRAC DSP CARD ===
        content.addView(makeSectionTitle("DIRAC AUDIO DSP (HARDWARE)", sectionColor));
        LinearLayout diracCard = makeCard(cardBg, dp(22));
        diracCard.setPadding(dp(18), dp(16), dp(18), dp(16));

        LinearLayout diracRow = new LinearLayout(this);
        diracRow.setOrientation(LinearLayout.HORIZONTAL);
        diracRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout diracTextCol = new LinearLayout(this);
        diracTextCol.setOrientation(LinearLayout.VERTICAL);
        TextView dTitle = new TextView(this);
        dTitle.setText("Dirac Audio");
        dTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        dTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        dTitle.setTextColor(textPrimary);
        diracTextCol.addView(dTitle);

        mDiracStatus = new TextView(this);
        mDiracStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        mDiracStatus.setTextColor(textSecondary);
        diracTextCol.addView(mDiracStatus);
        diracRow.addView(diracTextCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Switch diracSwitch = makeSwitch(mPrefs.getBoolean("dirac_on", true), mAccent);
        diracSwitch.setEnabled(mDiracEffect != null);
        diracSwitch.setOnCheckedChangeListener((btn, checked) -> {
            mPrefs.edit().putBoolean("dirac_on", checked).apply();
            String mode = mPrefs.getString("dirac_mode", "MUSIC");
            try {
                if (mDiracEffect != null) {
                    mDiracEffect.setEnabled(checked);
                    if (checked) setDiracConfig(mode);
                }
            } catch (Throwable t) {
                Log.e(TAG, "Dirac toggle failed", t);
            }
            updateDiracUi(checked, mode);
        });
        diracRow.addView(diracSwitch);
        diracCard.addView(diracRow);

        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams chipRowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        chipRowLp.topMargin = dp(14);
        mDiracChips = new Button[DIRAC_MODES.length];
        for (int i = 0; i < DIRAC_MODES.length; i++) {
            final int idx = i;
            Button b = new Button(this);
            b.setText(DIRAC_LABELS[i]);
            b.setAllCaps(false);
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            b.setPadding(dp(8), dp(8), dp(8), dp(8));
            b.setStateListAnimator(null);
            b.setEnabled(mDiracEffect != null);
            b.setOnClickListener(v -> {
                String mode = DIRAC_MODES[idx];
                mPrefs.edit().putString("dirac_mode", mode).putBoolean("dirac_on", true).apply();
                diracSwitch.setChecked(true);
                if (mDiracEffect != null) {
                    try {
                        mDiracEffect.setEnabled(true);
                        setDiracConfig(mode);
                    } catch (Throwable t) {
                        Log.e(TAG, "Dirac mode failed", t);
                    }
                }
                updateDiracUi(true, mode);
            });
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(38), 1f);
            if (i < DIRAC_MODES.length - 1) blp.rightMargin = dp(8);
            chipRow.addView(b, blp);
            mDiracChips[i] = b;
        }
        diracCard.addView(chipRow, chipRowLp);
        content.addView(diracCard);

        // === EQUALIZER CARD ===
        if (mEqualizer != null) {
            content.addView(makeSectionTitle("EQUALIZER (5-BAND)", sectionColor));
            LinearLayout eqCard = makeCard(cardBg, dp(22));
            eqCard.setPadding(dp(18), dp(16), dp(18), dp(16));

            LinearLayout eqHeader = new LinearLayout(this);
            eqHeader.setOrientation(LinearLayout.HORIZONTAL);
            eqHeader.setGravity(Gravity.CENTER_VERTICAL);
            TextView eqTitle = new TextView(this);
            eqTitle.setText("Enable Equalizer");
            eqTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            eqTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            eqTitle.setTextColor(textPrimary);
            eqHeader.addView(eqTitle, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            final Switch eqSwitch = makeSwitch(mPrefs.getBoolean("eq_on", false), mAccent);
            eqSwitch.setOnCheckedChangeListener((btn, checked) -> {
                mPrefs.edit().putBoolean("eq_on", checked).apply();
                try {
                    mEqualizer.setEnabled(checked);
                } catch (Throwable t) {
                    Log.e(TAG, "EQ toggle failed", t);
                }
            });
            eqHeader.addView(eqSwitch);
            eqCard.addView(eqHeader);

            // Preset chips
            HorizontalScrollView hsv = new HorizontalScrollView(this);
            hsv.setHorizontalScrollBarEnabled(false);
            LinearLayout presetRow = new LinearLayout(this);
            presetRow.setOrientation(LinearLayout.HORIZONTAL);
            final short[] range = mEqualizer.getBandLevelRange();
            final short numBands = mEqualizer.getNumberOfBands();
            for (int p = 0; p < EQ_PRESET_NAMES.length; p++) {
                final int pidx = p;
                Button pb = new Button(this);
                pb.setText(EQ_PRESET_NAMES[p]);
                pb.setAllCaps(false);
                pb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                pb.setTextColor(mChipText);
                pb.setBackground(roundRect(mChipBg, dp(14)));
                pb.setPadding(dp(14), dp(4), dp(14), dp(4));
                pb.setStateListAnimator(null);
                pb.setOnClickListener(v -> {
                    mSuppressUi = true;
                    SharedPreferences.Editor ed = mPrefs.edit().putBoolean("eq_on", true);
                    eqSwitch.setChecked(true);
                    try {
                        mEqualizer.setEnabled(true);
                        int[] curve = EQ_PRESET_CURVES[pidx];
                        for (short i = 0; i < numBands; i++) {
                            int pct = i < curve.length ? curve[i] : 0;
                            int mb = pct >= 0 ? (range[1] * pct) / 100 : (range[0] * (-pct)) / 100;
                            mEqualizer.setBandLevel(i, (short) mb);
                            ed.putInt("eq_band_" + i, mb);
                            if (mBandBars != null && i < mBandBars.length) {
                                mBandBars[i].setProgress(mb - range[0]);
                                mBandDbLabels[i].setText(formatDb(mb));
                            }
                        }
                    } catch (Throwable t) {
                        Log.e(TAG, "Preset apply failed", t);
                    }
                    ed.apply();
                    mSuppressUi = false;
                });
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, dp(34));
                plp.rightMargin = dp(8);
                presetRow.addView(pb, plp);
            }
            hsv.addView(presetRow);
            LinearLayout.LayoutParams hsvLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            hsvLp.topMargin = dp(12);
            hsvLp.bottomMargin = dp(10);
            eqCard.addView(hsv, hsvLp);

            // Band sliders
            mBandBars = new SeekBar[numBands];
            mBandDbLabels = new TextView[numBands];
            int span = Math.max(1, range[1] - range[0]);
            for (short i = 0; i < numBands; i++) {
                final short band = i;
                int hz = mEqualizer.getCenterFreq(i) / 1000;
                String label = hz >= 1000 ? String.format("%.1f kHz", hz / 1000f) : (hz + " Hz");
                int curMb = mPrefs.getInt("eq_band_" + i, 0);

                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, dp(4), 0, dp(4));

                TextView freqTv = new TextView(this);
                freqTv.setText(label);
                freqTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                freqTv.setTextColor(textSecondary);
                row.addView(freqTv, new LinearLayout.LayoutParams(dp(58), LinearLayout.LayoutParams.WRAP_CONTENT));

                SeekBar bar = new SeekBar(this);
                bar.setMax(span);
                bar.setProgress(Math.max(0, Math.min(span, curMb - range[0])));
                bar.setProgressTintList(ColorStateList.valueOf(mAccent));
                bar.setThumbTintList(ColorStateList.valueOf(mAccent));
                row.addView(bar, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                TextView dbTv = new TextView(this);
                dbTv.setText(formatDb(curMb));
                dbTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                dbTv.setGravity(Gravity.END);
                dbTv.setTextColor(textPrimary);
                row.addView(dbTv, new LinearLayout.LayoutParams(dp(54), LinearLayout.LayoutParams.WRAP_CONTENT));

                bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                        int mb = range[0] + progress;
                        dbTv.setText(formatDb(mb));
                        if (!fromUser || mSuppressUi) return;
                        mPrefs.edit().putInt("eq_band_" + band, mb).putBoolean("eq_on", true).apply();
                        eqSwitch.setChecked(true);
                        try {
                            mEqualizer.setEnabled(true);
                            mEqualizer.setBandLevel(band, (short) mb);
                        } catch (Throwable ignored) {}
                    }
                    @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                    @Override public void onStopTrackingTouch(SeekBar seekBar) {}
                });

                eqCard.addView(row);
                mBandBars[i] = bar;
                mBandDbLabels[i] = dbTv;
            }
            content.addView(eqCard);
        }

        // === BASS BOOST & VIRTUALIZER CARD ===
        if (mBassBoost != null || mVirtualizer != null) {
            content.addView(makeSectionTitle("ENHANCEMENTS", sectionColor));
            LinearLayout enhCard = makeCard(cardBg, dp(22));
            enhCard.setPadding(dp(18), dp(14), dp(18), dp(14));

            if (mBassBoost != null) {
                enhCard.addView(makeSliderRow("Bass Boost", mPrefs.getInt("bass", 0), 1000,
                        textPrimary, textSecondary, val -> {
                            mPrefs.edit().putInt("bass", val).apply();
                            try {
                                mBassBoost.setStrength((short) val);
                                mBassBoost.setEnabled(val > 0);
                            } catch (Throwable ignored) {}
                        }));
            }
            if (mBassBoost != null && mVirtualizer != null) {
                View div = new View(this);
                div.setBackgroundColor(dividerColor);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1);
                dlp.topMargin = dp(8);
                dlp.bottomMargin = dp(8);
                enhCard.addView(div, dlp);
            }
            if (mVirtualizer != null) {
                enhCard.addView(makeSliderRow("Surround / Virtualizer", mPrefs.getInt("virt", 0), 1000,
                        textPrimary, textSecondary, val -> {
                            mPrefs.edit().putInt("virt", val).apply();
                            try {
                                mVirtualizer.setStrength((short) val);
                                mVirtualizer.setEnabled(val > 0);
                            } catch (Throwable ignored) {}
                        }));
            }
            content.addView(enhCard);
        }

        // === HARDWARE INFO CARD ===
        content.addView(makeSectionTitle("HARDWARE NOTES", sectionColor));
        LinearLayout infoCard = makeCard(cardBg, dp(22));
        infoCard.setPadding(dp(18), dp(14), dp(18), dp(14));

        TextView note = new TextView(this);
        note.setText("Dolby Atmos DSP is not included in Nothing OS 5 vendor firmware — this panel controls CMF Phone 1's real Dirac DSP (libdiraceffect_NT.so) and AOSP AudioFX instead.\n\nHaptics: CMF Phone 1 uses a basic ERM coin motor (regulator-vibrator) with no amplitude/waveform hardware controller, so linear-motor haptics (RichTap) are physically unsupported.");
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        note.setTextColor(textSecondary);
        note.setLineSpacing(dp(2), 1f);
        infoCard.addView(note);

        Button hapticBtn = new Button(this);
        hapticBtn.setText("Open Haptics Preview");
        hapticBtn.setAllCaps(false);
        hapticBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        hapticBtn.setTextColor(mAccent);
        hapticBtn.setBackground(roundRect(mAccentSoft, dp(14)));
        hapticBtn.setStateListAnimator(null);
        hapticBtn.setOnClickListener(v -> {
            try {
                Intent i = new Intent();
                i.setClassName("com.android.settings", "com.android.settings.haptic.HapticDetailActivity");
                startActivity(i);
            } catch (Throwable t) {
                Toast.makeText(this, "Unavailable", Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        hlp.topMargin = dp(12);
        infoCard.addView(hapticBtn, hlp);
        content.addView(infoCard);

        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
    }

    private interface IntCb { void onChanged(int value); }

    private LinearLayout makeSliderRow(String label, int initial, int max,
                                       int textPrimary, int textSecondary, IntCb cb) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        t.setTextColor(textPrimary);
        top.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView pct = new TextView(this);
        pct.setText((initial * 100 / max) + "%");
        pct.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        pct.setTextColor(textSecondary);
        top.addView(pct);
        wrap.addView(top);

        SeekBar sb = new SeekBar(this);
        sb.setMax(max);
        sb.setProgress(initial);
        sb.setProgressTintList(ColorStateList.valueOf(mAccent));
        sb.setThumbTintList(ColorStateList.valueOf(mAccent));
        sb.setPadding(0, dp(8), 0, dp(4));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                pct.setText((progress * 100 / max) + "%");
                if (fromUser) cb.onChanged(progress);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        wrap.addView(sb);
        return wrap;
    }

    private static String formatDb(int mb) {
        float db = mb / 100f;
        return (db > 0 ? "+" : "") + String.format("%.1f dB", db);
    }

    private TextView makeSectionTitle(String text, int color) {
        TextView sec = new TextView(this);
        sec.setText(text);
        sec.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        sec.setLetterSpacing(0.05f);
        sec.setTextColor(color);
        sec.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        sec.setPadding(dp(12), dp(16), dp(12), dp(8));
        return sec;
    }

    private Switch makeSwitch(boolean checked, int accent) {
        Switch sw = new Switch(this);
        sw.setChecked(checked);
        int[][] states = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{-android.R.attr.state_checked}
        };
        sw.setTrackTintList(new ColorStateList(states, new int[]{accent, Color.parseColor("#88888F")}));
        sw.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        return sw;
    }

    private LinearLayout makeCard(int color, int radiusPx) {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setBackground(roundRect(color, radiusPx));
        return ll;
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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Keep effects active on global session 0 (do NOT call release() on exit)
    }
}
