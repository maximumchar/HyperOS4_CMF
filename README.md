# HyperOS 4 Port for CMF Phone 1 (`Tetris`, A015)

Port of **Xiaomi HyperOS 4 (Android 17, SDK 37)** onto the **CMF Phone 1** (`Tetris` / `A015`, MediaTek Dimensity 7300 / `mt6878`), keeping Nothing OS 5 (`Tetris-C5.0`) vendor/kernel/odm/boot intact.

## Active Live Builds (`00120647Y003635`, slot `_a`, SELinux `Enforcing`)

| Partition | Build | Size (bytes) | SHA-256 |
|---|---|---|---|
| `system_a` | **Gate 7.10** (Native `RT6010` AAC Richtap `RichtapBridge` haptics + S2 AOD clamp) | `990,482,432` | `a934319580daa6d99ae3a1b011145c2f6e69d152b90598c173af21ca5bcad67d` |
| `system_ext_a` | **Gate 7.8** (`FOD6` unlocked touch-dim fix + `Hosfx` v2.1 + `Settings` redirect) | `1,078,087,680` | `f8124ba60a160530a69fdf9dbbac0ef320157785729588bf09cd91ccb814588b` |
| `product_a` | **Gate 7.7** (Widgets restored + max animations + `CN MIUIThemeManager` Super Icons) | `3,614,023,680` | `78e19883c62e789fe1e1a4391e2a1d236db5a89771254104fb29b3eb979ae742` |

## Key Working Features
- **Linear Haptics (`ICS RT6010` AAC Richtap, Zero-Root Native Fix — Gate 7.10)**: Added `com.android.server.vibrator.RichtapBridge` directly into `services.jar` (`VintfHalVibrator$DefaultHalVibrator`), connecting to `IVibrator/default.getExtension()` → `IRichtapVibrator` (`f0=2318`, `dynamicScale=100`, `amp=255`). Replaces dummy `regulator_vibrator` calls across the entire OS (gestures, keyboard, Control Center, Settings haptics, ringtones, vibration tester) with zero runtime root required.
- **Under-Display Optical Fingerprint (`FOD2–FOD6`)**: Enrollment, unlock, direct black-screen/ring unlock (`scanCode=249` hook, guarded in `FOD6` so touching while unlocked never dims the screen), **`FingerDisplay` (`0x10006`)** low-power SCP hardware sensorhub wake-on-move, brightness-adaptive dim overlay matching Nothing OS's `nt_udfps_alpha_array` curve (`0.93f` dark → `0.15f` bright), and **`240 ms` delayed dim dismiss**.
- **Sound Effects & Dirac DSP (`Hosfx` v2.1 + `Settings` Redirect)**: Tapping **Settings → Sound & vibration → Sound effects** now opens `com.cmf.hosfx/.AudioEffectsActivity` directly (replacing crashing `com.miui.misound/.HeadsetSettingsActivity`), controlling Nothing OS's real hardware **Dirac DSP** (`libdiraceffect_NT.so`, `setDiracConfig` `MUSIC`/`MOVIE`/`GAME`/`SPEECH`) + 5-band Equalizer + Bass Boost + Surround.
- **Modern Widgets & Super Icons**: Restored `MIUIGlobalMinusScreenWidget` (`com.mi.globalminusscreen`) for HyperOS 4 Widgets, and swapped in `pandora` CN `MIUIThemeManager.apk` (`11.6.0.0`, same Xiaomi cert `c9009d01...`) unlocking `miui.intent.action.THEME_PICK_LARGEICON` (`LargeIconPickerActivity` — `1×2`, `2×1`, `2×2` Super Icons) and AI Animal Wallpapers.
- **`Hosfx` v2.1 (Unrooted Feature Switcher)**: 36 real toggles + Audio Effects / Dirac DSP panel with `WRITE_SECURE_SETTINGS`, `MODIFY_DEFAULT_AUDIO_EFFECTS`, `WRITE_SETTINGS`, and `REBOOT` auto-granted natively from `/system_ext/priv-app/Hosfx/`. Safe-mode watchdog reset tuned to `45s` / `5` failed boots so rapid flashes stop disabling Visual style & animations. Clean source included in [`hosfx/`](./hosfx/).
- **Always-On Display**: Both Fullscreen AOD and Standard AOD themes work without 10s green/black bars (`STATE_DOZE_SUSPEND` clamped to `STATE_DOZE` + `0.0314f` floor + `is_aod_need_grayscale=false` + `support_special_localized_aod_brightness=true`).
- **Flagship Visuals & Wallpapers (`pandora` / `xiaomi17tpro_cn`)**: **All** flagship animations ON (`persist.sys.advanced_visual_release=6`, `computility=6/4`), Live blur, Soft Light Glass, Stacked Recents, `ai_wallpaper/os3_dynamics`, `00_CMFdynamic` depth wallpapers, `03_SoftLight` wallpapers, `enable_video_depth`, `MILanProVF.mtz` variable font, and flagship `Tetris.xml` flags. Extra Gate 6.3/6.7/7.4 scheduler/perf props removed per user request.
- **Comms & Clean Debloat**: `Jio True5G` voice+data (`LyraSdkSpp` preserved for `com.android.phone`), Xiaomi Dialer/Contacts/InCallUI (`redmi_cn`) + `MiuiMmsGlobal` (100% English, zero region block), Wallpaper Carousel / Mi Glance / GetApps / telemetry (`MSA`, `AnalyticsCore`, `MiSight`, `DebugLoggerUI`, `GoogleFeedback`) / broken `MiuiCamera` removed, `NTCamera` (S3e) + `OpenCamera` working.

## Documentation
- [hyperos4_cmf_phone1_port_brief-v4.md](./hyperos4_cmf_phone1_port_brief-v4.md) — Full project brief, rules, and live status (Section 10).
- [CHANGELOG.md](./CHANGELOG.md) — Complete chronological record of every gate, build, root cause, SHA-256, and rollback.
- [guidetofix.md](./guidetofix.md) — Deep technical root-cause & fix guide.
- [unhidden_settings.md](./unhidden_settings.md) — Unhidden HyperOS 4 settings audit.
- [INVENTORY.md](./INVENTORY.md) / [GATE2_REFERENCE_DIFF.md](./GATE2_REFERENCE_DIFF.md) — Base ROM inventory & diff.

> **Note:** No proprietary ROM dumps, `.img`/`.apk`/`.jar` binaries, or signing keys are committed to this repository.
