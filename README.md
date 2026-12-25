# HyperOS 4 Port for CMF Phone 1 (`Tetris`, A015)

Port of **Xiaomi HyperOS 4 (Android 17, SDK 37)** onto the **CMF Phone 1** (`Tetris` / `A015`, MediaTek Dimensity 7300 / `mt6878`), keeping Nothing OS 5 (`Tetris-C5.0`) vendor/kernel/odm/boot intact.

## Active Live Builds (`00120647Y003635`, slot `_a`, SELinux `Enforcing`)

| Partition | Build | Size (bytes) | SHA-256 |
|---|---|---|---|
| `system_a` | **S2** | `1,038,512,128` | `cd5d15c5232267daaa9a2ffa1687de4c728498f1f995d31258b1fc9c3d6e233d` |
| `system_ext_a` | **Gate 7.1** (`Hosfx` v2.0 + `FOD4`) | `1,147,604,992` | `2529967cad56f9895803232b631f874f29a734109fa26b2951bffb587b6d95cc` |
| `product_a` | **Gate 7.2** (`MediaViewer` + Xiaomi bootanim) | `3,767,840,768` | `1a107f00f9eba362410521516b51549eb824a7a73f0dad7a091f3234dcab16a9` |

## Key Working Features
- **Under-Display Optical Fingerprint (`FOD2–FOD4`)**: Enrollment, unlock, `0.82f` dark dim overlay behind `NTFingerprintDimLayer` white spot (Global HBM panel), and direct black-screen/ring unlock via `scanCode=249` hook in `WindowRootView.dispatchKeyEvent()`.
- **Always-On Display**: Both Fullscreen AOD and Standard AOD themes work without 10s green/black bars (`STATE_DOZE_SUSPEND` clamped to `STATE_DOZE` + `0.0314f` floor + `is_aod_need_grayscale=false` + `support_special_localized_aod_brightness=true`).
- **Flagship Visuals & Wallpapers (`pandora` / `xiaomi17tpro_cn`)**: Live blur, Soft Light Glass, Stacked Recents, `ai_wallpaper/os3_dynamics`, `00_CMFdynamic` depth wallpapers, `03_SoftLight` wallpapers, `enable_video_depth`, `MILanProVF.mtz` variable font, and flagship `Tetris.xml` flags.
- **Comms & Clean Debloat**: `Jio True5G` voice+data (`LyraSdkSpp` preserved for `com.android.phone`), Xiaomi Dialer/Contacts/InCallUI (`redmi_cn`) + `MiuiMmsGlobal` (100% English, zero region block), Wallpaper Carousel / Mi Glance / GetApps / telemetry (`MSA`, `AnalyticsCore`, `MiSight`, `DebugLoggerUI`, `GoogleFeedback`) / broken `MiuiCamera` removed, `NTCamera` (S3e) + `OpenCamera` working.
- **Performance (zero visual loss)**: `12/12` core apps AOT-compiled to `speed`, `persist.sys.trim_rendernode.enable=false`, `persist.sys.speedui_boost_start_enable=true`, `MemAvailable ~5.14 GiB`.

## Documentation
- [hyperos4_cmf_phone1_port_brief-v4.md](./hyperos4_cmf_phone1_port_brief-v4.md) — Full project brief, rules, and live status (Section 10).
- [CHANGELOG.md](./CHANGELOG.md) — Complete chronological record of every gate, build, root cause, SHA-256, and rollback.
- [guidetofix.md](./guidetofix.md) — Deep technical root-cause & fix guide.
- [unhidden_settings.md](./unhidden_settings.md) — Unhidden HyperOS 4 settings audit.
- [INVENTORY.md](./INVENTORY.md) / [GATE2_REFERENCE_DIFF.md](./GATE2_REFERENCE_DIFF.md) — Base ROM inventory & diff.

> **Note:** No proprietary ROM dumps, `.img`/`.apk`/`.jar` binaries, or signing keys are committed to this repository.
