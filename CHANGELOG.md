# CHANGELOG — HyperOS 4 Port for CMF Phone 1 (`Tetris`, A015)

---

## Gate 5 (5a–5d) & Skipped List / Flagship Unlocks (S1–S4) — `2026-12-26` *(TOP PRIORITY #1: Fingerprint/FOD active diagnosis; next: Standard AOD themes, Charging Animations, Full CN `pandora` Audit, Super Wallpapers, `MiuiCamera`)*

> **UNSKIPPABLE RULE:** Every single build tried, what worked, what did NOT work, root causes, SHA-256s, and next steps are recorded below immediately after every action.

### `2026-12-26 04:08` — Gate 7.2 (`pandora` `MediaViewer` + Flagship `bootanimation.zip`; `MIUIBestPhotos` Audited & Skipped) — PASSED & LIVE (`product_a`)
- **Donor audit (`work/gate1/pandora/product.img`) before porting `#2, #4, #5`:**
  - **`#4` `app/MediaViewer` (`47.9 MB`, `com.miui.mediaviewer`):** Multi-language with **English default** (`"Media viewer"`), `compileSdk=36`, Xiaomi HyperOS codec/transcode stack (`libmigalleryffmpeg.so`, `libmitranscoder.so`, `libimg_classify.so`, `libmiscene.so`). **Added.**
  - **`#5` `media/bootanimation.zip` (`250 KB`, `1220×2656` Xiaomi flagship):** Closer aspect ratio to CMF Phone 1's `1080×2400` than `RedmiPOCO` `1220×2712`. **Added.** *(Original backed up inside `/work/bootanimation_malachite_orig.zip`.)*
  - **`#2` `data-app/MIUIBestPhotos` (`48.1 MB`, `com.xiaomi.bestphotos`):** **Skipped** — actually China's Baidu Maps photo-spot finder (**`找机位` / `FindSpot`**), bundling `libBaiduMapSDK_base_v8_2_0.so`, `libBaiduMapSDK_map_for_bikenavi_v8_2_0.so`, `liblocSDK8b.so`, and China Mobile/Unicom/eSurfing agreements (`1,869` CJK runs).
- **Output:** `out/gate7_2/product.img` (`3,767,840,768 B`, SHA-256 `1a107f00f9eba362410521516b51549eb824a7a73f0dad7a091f3234dcab16a9`, UUID `e45d524d-04c1-5107-a7ae-e12778c65c03`). `MISS_PR=0`, `fsck.erofs` OK. **Flash:** `out/gate7_2/flash_g72.sh`; **Rollback:** `out/gate7_2/rollback_g71.sh` (`out/gate7_1/product.img`, `93eb79d3...`).
- **To-Do (next session):** Gate 7.3 — rebuild `system_ext.img` with bumped `mkfs.erofs -T 1230768001` so `PackageManager` rescans `Hosfx.apk` v2.0 and auto-grants `WRITE_SECURE_SETTINGS` (unlocks all 6 `secure:`/`global:` Instant toggles); optionally commit clean `work/hosfx/` source (no `keys/`/`build/`/`selinux_ref/`) to GitHub.
- **Status:** **PASSED & LIVE (`product_a`, `93.9s` flash, `~35s` boot):** `bc=1`, `Enforcing`, `package:/product/app/MediaViewer/MediaViewer.apk` (`flags=[ SYSTEM ]`), `/product/media/bootanimation.zip` (`255,264 B`), `MIUIScreenRecorder` `INTERNAL_SYSTEM_WINDOW: granted=true`, `Jio True5G IN_SERVICE`, `MemAvailable: 4,651,552 kB`, **`crashes=0`**, **`0` real AVCs**.

### `2026-12-26 04:01` — Gate 7 (`Hosfx` v1) & Gate 7.1 (`Hosfx` v2.0 + Screen Recorder / MediaEditor / DeskClock Fixed) — PASSED & LIVE
- **Gate 7.0 (`out/gate7_hosfx/system_ext.img`, `1,147,600,896 B`, SHA-256 `e631cfd1332b96c874db00d9f952560c48d8c0db2d383370c6a4d4ab941dd857`, UUID `b68de265-7e33-5881-9fde-a5258f9e82b3`) — PARTIAL (`hosfx_app` NPE):**
  - Built unrooted `Hosfx` (`com.cmf.hosfx`, `33 KB`, `work/hosfx/`, dedicated `hosfx.p12` key `acf22bf9...`, NOT platform key) in `/system_ext/priv-app/Hosfx/` with `hosfx.rc` (`on post-fs-data` blocking `exec_start hosfx_apply` + non-blocking `hosfx_watchdog`), `/metadata/hosfx/` 3-bootloop safe-mode guard + 600s timeout reboot + 180s SystemUI-alive counter reset, `privapp-permissions-hosfx.xml`, and `hosfx-hiddenapi-package-allowlist.xml`.
  - *Worked:* `FULL_SECILC_A17_PASS`, `init.svc.hosfx_apply=stopped`, `init.svc.hosfx_watchdog=running`, `android.permission.REBOOT: granted=true`, `adb shell setprop persist.sys.hosfx.blur 1` OK, `bc=1`, `Enforcing`, `Jio True5G IN_SERVICE`, `0` real AVCs.
  - *Did NOT work:* Launching `com.cmf.hosfx/.MainActivity` threw `NullPointerException: IActivityManager.attachApplicationExt` because `hosfx_app` only inherited `appdomain` (not `priv_app_all`, missing `activity_service` / binder rules).
- **Full System App Audit (`task-856`, 22 core & `product/data-app` apps):**
  - **18/18 passed with zero crashes:** `com.android.contacts`, `com.android.mms`, `com.android.settings`, `com.android.thememanager`, `com.android.deskclock`, `com.android.soundrecorder`, `com.android.providers.downloads.ui`, `com.mi.android.globalFileexplorer`, `com.miui.gallery`, `com.miui.securitycenter`, `com.miui.calculator`, `com.miui.compass`, `com.miui.notes`, `com.miui.weather2`, `com.xiaomi.calendar`, `com.xiaomi.scanner`, `com.nothing.camera`, `com.google.android.apps.safetyhub`.
  - **Root cause of Screen Recorder crash (`com.miui.screenrecorder/.service.RecorderService`):** `SecurityException: uid 10321 does not have android.permission.INTERNAL_SYSTEM_WINDOW`. All 3 `/product/data-app/` platform-signed (`6c02dd51` / `c9009d01...`) apps — **`MIUIScreenRecorder`**, **`MIMediaEditorGlobal`**, and **`MIUIDeskClockGlobal`** — had **`granted_special=0`** (missing `INTERNAL_SYSTEM_WINDOW`, `WRITE_SECURE_SETTINGS`, `CAPTURE_VIDEO_OUTPUT`, etc.) because `AppIdPermissionPolicy.shouldGrantPermissionBySignature()` requires `isSystem()==true`. *(Same cert in `/product/app/MIUIScreenshot` had `granted=true`.)*
- **Gate 7.1 (`out/gate7_1/system_ext.img`, `1,147,604,992 B`, SHA-256 `2529967cad56f9895803232b631f874f29a734109fa26b2951bffb587b6d95cc`; `out/gate7_1/product.img`, `3,732,733,952 B`, SHA-256 `93eb79d39c7675f5fc1384b22016fb04878f1619b21169ab28e2ea249dbaabd7`) — PASSED & LIVE (`system_ext_a` + `product_a`):**
  - **Screen Recorder + MediaEditor + DeskClock fixed:** Promoted `MIUIScreenRecorder`, `MIMediaEditorGlobal`, and `MIUIDeskClockGlobal` from `/product/data-app/` → `/product/app/` (`0:0`, `0755`/`0644`, `u:object_r:system_file:s0`). Verified live: `flags=[ SYSTEM ... ]`, `INTERNAL_SYSTEM_WINDOW: granted=true`, `WRITE_SECURE_SETTINGS: granted=true`, `CAPTURE_VIDEO_OUTPUT: granted=true` (`MIUIScreenRecorder`), floating overlay `StableScreenRecorderCore` rendered cleanly (`/tmp/sr_ok.png`, **`sr_crash=0`**, **`dc_crash=0`**).
  - **`Hosfx` v2.0 (`37 KB`, SHA-256 `71e541eb3ea96a3a6d6333d706ad17343b920215e85df28e287e01002df781ea`, `versionCode=2`):**
    - Added **`priv_app_all`** to `hosfx_app`, **`platform_app_36` read on `vendor_nt_display_prop`** (Screen Recorder AVC fix), and `mounton`/`sys_admin`/`labeledfs` rules for `hosfx_helper`. `FULL_SECILC_A17_PASS`, `MISS_SE=0`, `MISS_PR=0`, `fsck.erofs` OK.
    - **36 real toggles** grouped in HyperOS OLED rounded cards (`/tmp/hosfx_v2.png`, `u:r:hosfx_app:s0`, `hosfx_crash=0`, `ZERO_AVCS`, listed in `IA_SETTINGS`): **10 Instant (no-reboot)** `Settings` toggles, **8 Single-Reboot** `persist.sys.*` toggles, and **18 Flash-less `Tetris.xml` overrides** (`mount -o bind /metadata/hosfx/Tetris.xml /product/etc/device_features/Tetris.xml` in `hosfx_apply.sh`, skipped in Safe Mode).
    - *Live note:* `REBOOT` & `WRITE_SETTINGS` are `granted=true`. Because `mkfs.erofs -T 1230768000` kept the same `mtime` as Gate 7.0, cached `packages.xml` didn't auto-grant the newly added `WRITE_SECURE_SETTINGS` on upgrade (needs either a fresh `mtime` bump on next `system_ext` build or `pm grant` with USB Debugging Security Settings enabled). `adb install -r` refreshed `versionName=2.0` live.
  - **Rollback:** `out/gate7_1/rollback_g70_g67.sh` (`out/gate7_hosfx/system_ext.img` + `out/gate6_7/product.img`).

### `2026-12-26 03:45` — Gate 6.7 (Research-Verified `warhol` MediaTek Flags/Props + `MIUISystemAppUpdater` Restored) — PASSED & LIVE (`product_a`)
- **Gate 6.7 (`out/gate6_7/product.img`, `3,732,733,952 B`, SHA-256 `1129abda142eabe6b05d2aba029f7db83ca0a86ef5db223fbd8dd135c975d280`, UUID `e45d524d-04c1-5107-a7ae-e12778c65c03`) — PASSED & LIVE (`product_a`):**
  - **Restored `MIUISystemAppUpdater.apk` (`19,760,038 B`, `com.xiaomi.discover`)** from untouched `out/gate6/product.img` (`0:0`, `0644`, `u:object_r:system_file:s0`) per user request.
  - **Hardware compatibility research & bytecode audit (Gate 6.6 flags + `xiaomi17tpro_cn` / `warhol` extras):**
    - *Bytecode correction on `hide_flicker_backlight=true`:* Verified directly in `Settings.apk:classes3.dex` (`DcLightPreferenceController.isAvailable()` returns `false` when `hide_flicker_backlight=true`; `LowFlickerBacklightController` checks `support_dc_backlight || support_low_flicker_backlight`). It **hides** the unsupported DC dimming menu rather than enabling DC dimming — kept `true` alongside `support_dc_backlight=false` (CMF Phone 1 uses DC-like dimming down to ~18–20% and 960 Hz PWM below).
    - *Kept verified Gate 6.6 flags:* `support_round_corner=true` (radius 104 px), `support_widevine_l1=1`, `support_ar_core=true` (`com.google.ar.core` + gyro/accel), `support_lhdc_offload=true` (`Tetris-C5.0` `vendor.img` declares `AUDIO_FORMAT_LHDC` / `LHDC_LL` offload; `Settings.apk` gates `mLHDCV5Device` on `support_lhdc || support_lhdc_offload`), `support_24bit_record=true` (PCM_32_BIT up to 96/192 kHz), `support_night_driving_mode=true` (software), font scales (`0.86`–`1.40`).
    - *Added 5 verified compatible `warhol.xml` flags to `Tetris.xml`:* `support_displayfeature_gamemode_HDR=true` (`supportedHdrTypes=[2,3,4]` HLG/HDR10/HDR10+), `support_travel_comfort_solution=true`, `support_gamepad_gamebooster_shortcut=true`, `support_night_wakeup_mode=true`, `support_night_wakeup_mode_setting=true`.
    - *Added 8 verified compatible `warhol` props to `product/etc/build.prop`:* `persist.sys.hdr_dimmer_supported=true`, `persist.sys.hdr_dimmer.hight_perf_mode=true`, `persist.sys.hdr_dimmer_for_video_supported=true`, `persist.sys.gallery_hdr_boost_max_factor=2.25`, `persist.sys.support_ultra_hdr=true`, `persist.sys.smartpower.multitask.sched.support=true`, `persist.sys.turbosched.home_boost=true`, `persist.sys.touch_up_boost.enable=true`.
    - *Skipped incompatible `warhol` items:* `support_manual_brightness_boost=true` (CMF HBM is auto-lux/HDR gated at `minLux: 7500.0`), `debug.config.media.video.dolby_vision_suports=true` (no Dolby Vision HAL), `ro.vendor.audio.feature.spatial=5` (no spatial audio HAL).
  - *Offline & live verification:* `XML_VERIFY_OK count=308`, `PROP_VERIFY_OK`, `MISSING_XATTRS=0`, `fsck.erofs` OK; flashed in `96.1s`, booted `bc=1` in `~35s`, `selinux=Enforcing`, all 8 new props + `trim_rendernode=false` + `speedui_boost_start_enable=true` live, `package:com.xiaomi.discover` active, `Jio True5G IN_SERVICE` (NR_SA voice+data), `MemAvailable: 4,938,540 kB` (`4.94 GiB`), **`0` crashes**, **`0` real SELinux AVCs**. **Rollback:** `out/gate6_7/rollback_g66.sh` (`out/gate6_6/product.img`, `e390c889...`).

### `2026-12-26 03:36` — Gate 6.5 (`MiuiCamera` Removed) & Gate 6.6 (`pandora` Flagship Wallpapers, Variable Font & Device Flags)
- **Gate 6.5 (`out/gate6_5/product.img`, `3,619,139,584 B`, SHA-256 `9ed9a4fa55b52c99aa6ab0390ba878f616b8d5791aca24c52403ba9cbe67593a`) — PASSED & LIVE (`product_a`):**
  - Removed broken `product/priv-app/MiuiCamera` (`204 MB`, requires missing Xiaomi `mivi` + `vendor.xiaomi.hardware.campostproc` HALs) + cleaned `com.android.camera` block from `privapp-permissions-product.xml` (`NTCamera` uses `com.nothing.camera` in `system_ext`).
  - *Verified live:* `bc=1`, `Enforcing`, `crashes=0`, `MemAvailable: 5,170,820 kB` (`5.17 GiB`), `com.nothing.camera` + `net.sourceforge.opencamera` intact. **Rollback:** `out/gate6_5/rollback_g64.sh` (`out/gate6_4/product.img`, `9d4de884...`).
- **Gate 6.6 (`out/gate6_6/product.img`, `3,717,406,720 B`, SHA-256 `e390c889102aeab68cd5126a5e448097766f7695a84383286ac5ebb9c2f1f077`) — PASSED & LIVE (`product_a`):**
  - Added flagship **`pandora` (Xiaomi 17 Pro CN, `OS4.0.10.0.XBLCNXM`)** extras:
    - `media/wallpaper/ai_wallpaper/os3_dynamics/` (`30 MB` — 6 HyperOS 4 AI Dynamic Video Wallpapers + config).
    - `media/wallpaper/wallpaper_cmf_dynamic/` (`8 KB` — `isSupportFullScreenAod: true` dynamic config).
    - `media/wallpaper/wallpaper_group/00_CMFdynamic/` + `03_SoftLight/` (`51 MB` — 4 animated Depth/Subject-masked Dynamic Wallpapers + 7 Soft Light Glass depth-masked wallpapers).
    - `media/wallpaper/sysui_editor_wallpaper_group/enable_video_depth` (Video Depth Lockscreen marker).
    - `media/theme/MILanProVF.mtz` (`20 MB` — MiLanPro Variable Font theme pack).
    - 11 safe flagship `pandora.xml` flags in `Tetris.xml`: `support_round_corner=true`, `support_24bit_record=true`, `support_ar_core=true`, `support_widevine_l1=1`, `hide_flicker_backlight=true`, `support_night_driving_mode=true`, `support_lhdc_offload=true`, `godzillaui_font_scale=1.40`, `hugeui_font_scale=1.40`, `largeui_font_scale=1.25`, `mediumui_font_scale=1.05`, `smallui_font_scale=0.86`.
  - *Verified offline & live:* `TETRIS_XML_OK added=11`, `FIXED_XATTRS=0`, `MISSING_XATTRS=0`, `fsck.erofs` OK; `bc=1`, `Enforcing`, `crashes=0`, `MemAvailable: 5,139,364 kB` (`5.14 GiB`), all new wallpaper dirs, `enable_video_depth`, and `MILanProVF.mtz` confirmed on `/product`. **Rollback:** `out/gate6_6/rollback_g65.sh` (`out/gate6_5/product.img`, `9ed9a4fa...`).
  - *Bonus `xiaomi17tpro_cn` (`warhol`) MediaTek flagship audit ready for Gate 6.7:* `support_manual_brightness_boost`, `support_displayfeature_gamemode_HDR`, `support_gamepad_gamebooster_shortcut`, `support_travel_comfort_solution`, `support_night_wakeup_mode(_setting)`, plus `persist.sys.turbosched.home_boost`, `persist.sys.touch_up_boost.enable`, `persist.sys.smartpower.multitask.sched.support`, `persist.sys.support_ultra_hdr`, `persist.sys.hdr_dimmer_*`.

### `2026-12-26 03:26` — Build FOD4 (`system_ext_a`) + Gate 6.4 (`product_a`) + Final Audit (`MiuiCamera`, CN Widgets, Super Wallpapers)
- **Build `FOD4` (`out/gate5_fod4/system_ext.img`, `1,147,564,032 B`, SHA-256 `c6ebefc0431159cac4670c9824a4f2521672e373b4bb9607234e43e8d973afe3`, `MiuiSystemUI.apk` `835dd000eafb...`, `classes2.dex` `f13042e282a5...`, `classes3.dex` `03e1654d7f01...`, signed `cmf_port2.p12`) — PASSED & LIVE (`system_ext_a`):**
  - *Root cause of black-screen/ring direct unlock failure (`03:20:21` live log):* When `STATE_OFF (1)` / `DOZE (3)`, `GF_HAL` fires `EVENT_FINGER_DOWN` and `focaltech_tp` sends `KeyEvent(scanCode=249, ACTION_DOWN/UP)` to `NotificationShade`, **not** a `MotionEvent` on `gxzw_touch`; `MiuiGxzwIconView.onTouchDown()` never ran and `GF_HAL` timed out (`GF_ERROR_UI_READY_TIMEOUT`). Also `FingerprintManager.sendAcquiredResult(6, 2)` drops `vendorCode` (`Invalid acquired message: 6, 2`).
  - *Fix:* Hooked `scanCode == 0xf9` (`249`) at the top of `WindowRootView.dispatchKeyEvent(KeyEvent)` (`classes2.dex`, `final` method!) to invoke `MiuiFingerPrintFactory.getFingerPrintManager().onFpsPointerDown()` / `onFpsPointerUp()`. Also cleared `MiuiGxzwManager.startDozing()`'s premature `0.657f` overlay alpha → `0.0f` and removed premature `addOverlayView()` (`classes3.dex`) so AOD stays un-dimmed until finger press.
  - *Offline checks:* `dexdump -c` OK on both dexes, `apksigner` OK, `bad_comp=[]`, `ds_store=[]`, `MISSING_XATTRS=0`, `fsck.erofs` OK. **Rollback:** `out/gate5_fod4/rollback_fod3.sh` (`out/gate5_fod3/system_ext.img`, `c9b2e82c...`).
- **Gate 6.4 (`out/gate6_4/product.img`, `3,804,790,784 B`, SHA-256 `9d4de884e6324106e8596e67b28f1c3bf2a400f9e190255b1d06fd852ebb80d8`) — PASSED & LIVE (`product_a`):**
  - Restored **12 user-requested APKs** from untouched `out/gate6/product.img`: `MiuixEditor_global`, `MIUIFrequentPhrase`, `MIUIAICR`, `AIService`, `MiLinkOS4GlobalLiteV1`, `mi_connect_service`, `MIUITouchAssistant`, `CrossDeviceServices`, `DeviceIntegrationService`, `AiAsstVision`, `PhotoTable`, `MIUIHealthGlobal` *(Heart rate UI restored as requested; CMF's Goodix sensor hardware doesn't support heart-rate measurement)* + restored `privapp-permissions-product.xml` blocks for `com.xiaomi.aicr` and `com.xiaomi.aiservice`.
  - Kept **25** pure bloat/factory-test/dead-HW/cloud/duplicate-launcher/Google-stub removals intact + `LyraSdkSpp` + `trim_rendernode=false` + `speedui_boost_start_enable=true`.
  - *Offline & live verification (`task-637`):* `XML_PARSE_OK`, `FIXED_XATTRS=0`, `MISSING_XATTRS=0`, `fsck.erofs` OK; `bc=1`, `Enforcing`, `com.android.phone` PID `2453` (`IN_SERVICE` voice + data), **`0` `FATAL EXCEPTION` crashes**, **`0` AVCs**, `trim_rn=false`, `speedui_boost=true`, `HOME=com.miui.home`, `DIALER=com.android.contacts`, `SMS=com.android.mms`, **`MemAvailable: 5,098,456 kB` (`5.10 GiB`)**, `logcat -G 4M`. **Rollback:** `out/gate6_4/rollback_g63.sh` (`out/gate6_3/product.img`, `2078deb7...`).
- **Final audits on remaining optional items:**
  - *`MiuiCamera` (`204 MB`):* All 10 dex files depend on Xiaomi proprietary `mivi` + `vendor.xiaomi.hardware.campostproc` HALs (absent in Nothing OS 5 `vendor.img`). Keep `NTCamera` (S3e, working) + `OpenCamera`.
  - *Chinese widgets in English (`pandora` `MIUIPersonalAssistantPhoneOS4.apk`, `25.4 MB`):* Contains **4,189 CJK strings** + `AssistantOverlayService` (Mi Glance `-1` screen) + `CTAAuthActivity` (CN gate). Kept out to preserve 100% English UI and zero Mi Glance.
  - *Super Wallpapers:* Confirmed `0` `MiuiSuperWallpaper*` APKs exist in any local donor ROM (`redmi_global`, `redmi_cn`, `pandora`, `xiaomi17tpro_cn`, `xiaomi17tpro_eea`).

### `2026-12-26 03:15` — Build FOD3 (`system_ext_a`) + Gate 6.2/6.3 Debloat (`product_a`) & `LyraSdkSpp` Fix
- **Build `FOD2` USER-CONFIRMED WORKING (`03:10`):** User confirmed both **fingerprint enrollment AND unlock work!**
- **Build `FOD3` (`out/gate5_fod3/system_ext.img`, `1,147,559,936 B`, SHA-256 `c9b2e82caf1f6993fde7bd2410a2ca10444a4853f72c2d4168516345200fbca7`, `MiuiSystemUI.apk` `75a929bea465...`, `classes3.dex` `3ae6036336a4...`, signed `cmf_port2.p12`) — FLASHING NOW:**
  - *Why:* CMF Phone 1's Samsung `S6E8FC3X02` panel uses **Global HBM** (not Local HBM). Stock Nothing OS draws a full-screen semi-transparent black dim layer while keeping the white circle above it so only the spot appears bright.
  - *Verified WindowManager Z-order (`getWindowLayerFromTypeLw`):* `MiuiGxzwOverlayView` (`type 0x7e5 / 2021`) = **Layer `34`**; `NTFingerprintDimLayer` (`type 0x7e2 / 2018`) = **Layer `35`** (circle naturally renders ABOVE the dim layer!).
  - *Fix:* Patched `MiuiGxzwOverlayView.onCollectStateChange(Z)` to show black `0xFF000000` overlay at `0.82f` alpha (`0x3f51eb85`) on finger down (both lockscreen/AOD and enrollment) and clear to `0.0f` + `removeOverlayView()` immediately on finger up.
  - *Offline checks:* `dexdump -c` OK, `apksigner` OK, `bad_comp=[]`, `ds_store=[]`, `MISSING_XATTRS=0`, `fsck.erofs` OK. **Rollback:** `out/gate5_fod3/rollback_fod2.sh` (`out/gate5_fod2/system_ext.img`, `0913581b...`).
- **Gate 6.2 (`out/gate6_2/product.img`, `3,662,929,920 B`, SHA-256 `572ce1cc1b11f17a385f38730dc991c9e95bfd6fc93628b2ea7fdb60d281c9d0`) — PARTIAL (caught `com.android.phone` crash):**
  - Removed 38 bloat/factory-test/dead-HW/cloud/AI/stub APKs from `product/`: `LXAutoTest_CUS`, `WtSarTest`, `WtSarControl`, `MMIGroup_NoIcon_CUS.apk`, `DeviceInfoQR`, `XMRemoteController`, `XMDualCameraCaliO16`, `SmartHome`, `MIUIHuanjiGlobal`, `MIDrop`, `MIUIHealthGlobal`, `MIUITouchAssistant`, `MIUIFrequentPhrase`, `MiuixEditor_global`, `PhotoTable`, `MiLauncherGlobal`, `MIUIBarrage`, `MIServiceGlobal`, `AppFinder`, `MIUISystemAppUpdater`, `Updater`, `MIUICloudServiceGlobal`, `MIUIMiCloudSyncGlobal`, `MIUICloudBackupGlobal`, `MiuiFindDevice`, `MIUIAICR`, `AIService`, `MiLinkOS4GlobalLiteV1`, `mi_connect_service`, `LyraSdkSpp`, `MiAONServiceV`, `AiAsstVision`, `LinkToWindows`, `CrossDeviceServices`, `DeviceIntegrationService`, `GoogleOne_arm64`, `Videos`, `FamilyLinkParentalControls` (+ cleaned 8 dangling `<privapp-permissions>` XML blocks, uninstalled `/data/app` updates `com.xiaomi.aicr` & `com.xiaomi.mi_connect_service`).
  - Enabled zero-visual-loss reopen perf tweaks in `product/etc/build.prop`: `persist.sys.trim_rendernode.enable=false`, `persist.sys.speedui_boost_start_enable=true`.
  - *Worked:* `/product` shrunk `3.9G → 3.5G`, `MemAvailable` jumped **`4.29 GiB → 5.21 GiB` (`+920 MB`)**, `trim_rn=false`, `speedui_boost=true`.
  - *Did NOT work:* `com.android.phone` (`MtkTeleService`) crash-looped with `NoClassDefFoundError: com.xiaomi.continuity.ServiceName$Builder` (manifest requires `uses-library:'continuity_sdk_app'`, confirmed in `artd` log as `/product/app/LyraSdkSpp/LyraSdkSpp.apk`).
- **Gate 6.3 (`out/gate6_3/product.img`, `3,665,199,104 B`, SHA-256 `2078deb7b63193ca72ad236a87a249331543778d9eb1f956e1f57cef368b1e8f`) — PASSED & LIVE (`product_a`):**
  - Restored **only** `product/app/LyraSdkSpp` (`3.9 MB`, exact xattrs preserved from `out/gate6/product.img`), keeping all **37 other removals** + perf tweaks. `MISSING_XATTRS=0`, `fsck.erofs` OK. **Rollback:** `out/gate6_3/rollback_g62.sh` / `out/gate6_2/rollback_g61.sh` (`out/gate6/product.img`, `3a3e5166...`).
  - **Combined live verification (Gate 6.3 + FOD3 flashed together, `task-570`):** `bc=1`, `selinux=Enforcing`, `com.android.phone` PID `2456` healthy, **`Jio True5G` `IN_SERVICE` (voice + data)**, **`0` `FATAL EXCEPTION` crashes**, `home=com.miui.home`, `dialer=com.android.contacts`, `sms=com.android.mms`, `trim_rn=false`, `speedui_boost=true`, **`MemAvailable: 5,106,568 kB` (`5.11 GiB`)**, `package:com.xiaomi.continuity.sdkapp` present. *Awaits user FOD3 dim-layer check, Weather reopen check, and selection of any removed apps to restore.*
- **Live AOT compilation (`task-487`, `12/12 Success`):** Compiled `com.android.systemui`, `com.android.settings`, `com.android.contacts` (`run-from-apk → speed`), `com.miui.aod`, `com.miui.securitycenter`, `com.android.incallui`, `com.android.mms`, `com.android.camera`, `com.miui.notes` (`verify → speed`), plus `com.miui.home`, `com.miui.weather2`, `com.miui.gallery`. *(Note: rerun after reboot/flashes on freshly replaced APKs like `MiuiSystemUI`.)*

### `2026-12-26 03:06` — Build FOD2 (`system_ext_a`) + Telemetry Cleanup + Standard AOD Confirmed + Carousel/Glance Verified Gone
- **Build `FOD2` (`out/gate5_fod2/system_ext.img`, `1,147,559,936 B`, SHA-256 `0913581b5f75cf000e3a64863de3fd90f62bdd016ad269b52fb7697cf62ea950`, UUID `b68de265-7e33-5881-9fde-a5258f9e82b3`) — FLASHED & LIVE (`system_ext_a`):**
  - *Disassembly verification:* `hwcomposer.mtk_common.so` (`HWCLayer::setupPrivateHandle` @ `0x128f40`) detects `"NTFingerprintDimLayer"` → `[layer+3520] |= 1` → `HWCDisplay::validate()` sets `[HWCDisplay+1072]=1` (`hbm:1`) → `HWCDispatcher::setJob()` (`0xd74d4`) copies `[HWCDisplay+1072]` → `[x23+44]` → `AsyncPowerModeThread::threadLoop()` (`0xeef0c`). In `vendor_boot.img`, `mediatek-drm.ko` `mtk_drm_crtc_atomic_flush()` (`0x84fb8–0x84fdc`) calls `mtk_drm_crtc_set_panel_hbm()` → `panel_set_hbm_pack()` → `mtk_panel_proc_hbm(en)` when `HBM_ENABLE != 0`.
  - *FOD2 `MiuiSystemUI.apk` (`7a5711a8f03f...`, `classes3.dex` `abb95f19152d...`, signed `cmf_port2.p12`):* Renamed `MiuiGxzwHightlightContainer` title `"gxzw_icon"` → `"NTFingerprintDimLayer"` (`MiuiGxzwManager.smali:607`), bumped `AidlUiReadyRunnable` delay `40ms` → `80ms`, removed raw `/sys/panel_feature/hbm_mode` writes, kept `/sys/panel_feature/ui_status` writes (`"1"` / `"0"`).
  - *Leftover `system_ext` telemetry removed:* `app/MiSightService` (`10M`), `app/DebugLoggerUI` (`1.1M`), `priv-app/GoogleFeedback` (`560K`), `bin/misight` (`812K`, was running PID 1339), `etc/init/init.misight.rc`, and removed `<privapp-permissions package="com.google.android.feedback">` block from `privapp-permissions-gms-international-system-ext.xml` (`XML_CLEAN_OK`).
  - *Checks & flash:* `dexdump -c` OK, `apksigner` OK, `bad_comp=[]`, `ds_store=[]`, `secilc -N -m -M true -G -c 30` OK (`1.7M`), `MISSING_XATTRS=0`, `fsck.erofs` OK, flashed (`28.5s`, `userdata`/`system_a`/`product_a` preserved). Booted `bc=1`, `selinux=Enforcing`, `misight=0`, `pkgs=0`, `0` crashes, `logcat -G 4M`. **Rollback:** `out/gate5_fod2/rollback_fod1.sh` (`out/gate5_fod1/system_ext.img`, `307b5ffd...`). *Awaits user fingerprint tap test.*
- **User confirmation:** Standard (non-fullscreen) AOD themes **CONFIRMED WORKING** (`"yep 2 works."`) with Gate 6.1's `is_aod_need_grayscale=false` & `support_special_localized_aod_brightness=true`.
- **Wallpaper Carousel & Mi Glance removal:** Confirmed **0** matching packages in `pm list packages -u` or `product.img` (`MiGalleryLockScreenGlobalOs4` & `MIUIGlobalMinusScreenWidget` were already removed in Gate 6.1). Uninstalled leftover `/data/app` `com.xiaomi.discover` (GetApps/MiPicks updater → `Success`).
- **Chinese Widgets in English (added to to-do list):** Confirmed `pandora` `MIUIPersonalAssistantPhoneOS4.apk` (`25.41.89.00-11121917`, `43.5 MB`, cert `c9009d01ebf9...`) includes built-in `en` locale (`App vault`) + `zh-rCN`/`zh-rHK`/`zh-rTW` (`Widget`, `Shortcuts`, `Steps`, `Calendar`, `Weather` strings present). Note: server-side CN cloud widget cards may still return Chinese text.
- **Zero-visual-loss performance audit:** Found `com.android.systemui`, `com.android.settings`, `com.android.contacts` running `status=run-from-apk` (interpreted) and `com.miui.aod`, `com.miui.securitycenter`, `com.android.camera`, `com.miui.notes`, `com.android.mms`, `com.android.incallui` at `status=verify` only; started `cmd package compile -m speed -f` across 12 core apps including `com.miui.home` & `com.miui.weather2` (no visual effects disabled).

### `2026-12-26 02:33` — To-Do Addition: Weather App Reopen Lag
- Logged user report: opening Weather app once → going home → reopening Weather lags slightly. Added to Section 10 to-do list in `hyperos4_cmf_phone1_port_brief-v4.md` (to profile `gfxinfo`/transition/blur after FOD1).

### `2026-12-26 02:53` — Gate 6 + Gate 6.1 + Gate 7 Health Check & Charging/CN Audit — PASSED & LIVE (`product_a`)
- **User confirmations logged (`02:41`):** Soft Light Glass toggle, Double-tap to lock & Stacked Recents, Face Unlock re-enrollment completion animation, and Black-screen Tap-to-Wake **ALL confirmed WORKING**.
- **Gate 6.0 (`out/gate6/product.img`, `4,218,945,536 B`, SHA-256 `28ba9a6632219bd64980adf9ba928ec33f96566d658ad6b4b0358eb0f30b8784`) — PARTIAL:**
  - Removed 26 APKs from `product/`: `MSA-Global`, `AnalyticsCore` (+ `pm uninstall com.miui.analytics` `/data/app` update -> `Success`), `MiBugReportOS4Global`, `MiSightServiceGlobal`, `LogManager_malachite`, `com.xiaomi.ugd`, `com.google.mainline.telemetry`, `com.google.mainline.adservices`, `PlayAutoInstallStubApp`, `ThirdAppAssistantGlobal`, `MIUIYellowPageGlobal`, `GameCenterGlobal`, `MIUIMiPicks`, `MIBrowserGlobal_builtin_before_2021`, `MIUIGlobalMinusScreenWidget`, `MIUICleanMasterGlobal-cleaner`, `MIUIMusicGlobal`, `MIUIVideoPlayer`, `MISTORE_OVERSEA`, `MICOMMUNITY_OVERSEA`, `POCOCOMMUNITY_OVERSEA`, `GlobalWPSLITE`, `MiGalleryLockScreenGlobalOs4`, `GoogleDialer_arm64`, `Messages_arm64_xxhdpi`, `GoogleContacts` + 3 dangling permission XMLs + `cust_features.xml` line 366 (`com.google.android.dialer` -> `com.android.contacts`).
  - Installed `redmi_cn` `MIUIContactsT` (`18.30.00.77`, cert `e4431422e25a`), `InCallUI` (`40.01.64`, cert `e4431422e25a`), `MiuiMms` (`18.0.0.54`, cert `d45f076fe23a`), and EEA `SafetyCenterMiuiOverlay.apk`.
  - *Worked:* Booted cleanly (`29s`, `Enforcing`, 0 crashes), `[x] com.miui.safetycenter.res.overlay`, `MIUIContactsT` (Dialer + floating glass dialpad, VoNR/5G+, India location) **verified 100% English** (`/tmp/g6_dialer.png`, `/tmp/g6_pad.png`), set default `DIALER=com.android.contacts` & `SMS=com.android.mms`.
  - *Did NOT work:* `redmi_cn` `MiuiMms.apk` launched `RegionCheckActivity` (*"Version error — Install a version of Messaging that's compatible with your device and system"*, `/tmp/g6_mms.png`). Note `com.miui.misightservice` also remains at `/system_ext/app/MiSightService/MiSightService.apk`.
- **Gate 6.1 (`out/gate6/product.img`, `4,227,137,536 B`, SHA-256 `3a3e5166d5aae9fb74a9ff54f99b0210f319df891d61d0de9d55803cded580fd`) — PASSED & LIVE (`product_a`):**
  - Replaced `cn_MiuiMms` with `MiuiMmsGlobal.apk` (`18.0.0.54-gl`, SHA-256 `d9faed31796635c3c47c637c9689c521a9a45d038e7ab672034a246f353aca0b`, same cert `d45f076fe23a`, ad-free without `MSA-Global`/`AnalyticsCore`).
  - Added 3 safe `pandora.xml` flags to `Tetris.xml`: `is_aod_need_grayscale=false`, `support_special_localized_aod_brightness=true`, `support_bluetooth_boost=true`.
  - Verified `XML_PARSE_OK`, `MISSING_XATTRS=0`, `fsck.erofs` OK, `Xattr size: 16`, flashed (`2m15s`, `userdata`/`system_a`/`system_ext_a` preserved).
  - **Live verification PASSED:** `bc=1`, `Enforcing`, `touch_single=1`, `touch_fod=1`, `com.android.contacts`/`com.android.incallui` (`redmi_cn`) & `com.android.mms` (`MiuiMmsGlobal`) active as `DIALER`/`SMS` defaults, Xiaomi Messages opened cleanly to `NewMessageActivity` (**100% English, zero region block**, `/tmp/g6_mms_ok.png`), `[x] com.miui.safetycenter.res.overlay`, `HAL deaths: 0`, `MemAvailable: 4.29 GiB`, `32.0°C`, SystemUI GPU `3/7/9/11ms` (`Pipeline=Skia (OpenGL)`), zero crashes, `/product` shrunk `4.7G → 3.9G`.
  - **Rollback:** `out/gate6/rollback_g5s4.sh` (`out/gate5_s4/product.img`, `874a506f...`).
- **Charging animations & `pandora` CN hidden-features audit:**
  - Confirmed **no separate charging animation style picker UI exists in HyperOS 4** (`Settings`, `MISettings`, `MIUIAod`, `SecurityCenter`, `ThemeManager`). Both `pandora` CN and Global `MiuiSystemUI.apk` ship the exact same 71 `com.miui.charge.*` classes (`MiuiShaderChargeView`, `VideoChargeView`, etc.); `ChargeUtils.SUPPORT_CHARGE_SHADER` is already `true` (via `BACKGROUND_BLUR_SUPPORTED`).
  - Kept Global versions of `MIUIAod`, `MIUIThemeManagerGlobal`, `MIUISecurityCenterGlobal`, `MIUIFileExplorerGlobal`, `MIUIGalleryGlobal`, `MIUIWeatherGlobal` (newer `versionCode`, matching EEA versions, avoiding CN ICP/CN-only store/missing `misecurity` HAL/CN weather API).
  - Note: automated Weather reopen lag capture skipped `input keyevent HOME` (`SecurityException: INJECT_EVENTS`); needs manual user swipe test or USB Debugging Security Settings.

### `2026-12-26 02:39` — Build FOD1 Live Test Result & Exact Kernel/HWC Root Cause Saved (Paused per User)
- **Live FOD1 test result (`/tmp/fod1_live.log`, `02:36:26`):**
  - *Worked:* `writeFodSysfs /sys/panel_feature/hbm_mode=1 OK`, `writeFodSysfs /sys/panel_feature/ui_status=1 OK`, zero SELinux denials, and user confirmed the **entire screen jumped to full HBM brightness** on touch. `ui_status=0` and `hbm_mode=0` also cleared cleanly on finger up.
  - *Did NOT work:* `[GF_HAL]` still timed out `+401ms` after `ui_status=1` (`GF_ERROR_UI_READY_TIMEOUT, errno=1143`).
- **Exact remaining root cause proved from `vendor_boot.img` (`goodix_fp.ko`, `mtk_panel_ext.ko`, `panel-samsung-s6e8fc3x02.ko`, `mediatek-drm.ko`) & `vendor.img` (`hwcomposer.mtk_common.so`):**
  1. `goodix_fp.ko` `gf_fb_notifier_callback` (`0x1080–0x10bc`) only sends netlink `9` (`FP_UI_READY #^_^#`) when `mtk_disp_notifier_call_chain(2 /* FP_NOTIFIER_EVENT_UI */, {hbm_status, ui_status})` delivers **`hbm_status == 1 && ui_status == 1`**.
  2. `panel-samsung-s6e8fc3x02.ko` `ui_status_store` (`/sys/panel_feature/ui_status`) calls `mtk_panel_proc_ui_status(val)` (sets `g_lcm_ui_status=1` and emits `{g_lcm_hbm_status, g_lcm_ui_status}`).
  3. **`hbm_mode_store` (`/sys/panel_feature/hbm_mode`) sends raw DSI HBM commands (`0xE053`, `0x0551`, `0x0BF7`) and sleeps `~17 x udelay`, WITHOUT calling `mtk_panel_proc_hbm(1)`**, so **`g_lcm_hbm_status` stayed `0`**!
  4. The **only** function calling `mtk_panel_proc_hbm(1)` is **`panel_set_hbm_pack`** (`0x23f0`), invoked by `mediatek-drm.ko` `mtk_drm_crtc_set_panel_hbm()` when `hwcomposer.mtk_common.so` sets DRM CRTC property **`HBM_ENABLE = 1`** (`DrmModeCrtc` @ `0x1891dc`, `is_hbm` in `DrmDevice::triggerOverlaySession`).
  5. In `hwcomposer.mtk_common.so` `HWCLayer::setupPrivateHandle()` (`0x128f1c–0x128f60`), a layer name containing **`"NTFingerprintDimLayer"`** sets `[layer+3520] |= 0x1` and `[layer+360] |= 0x10000`.
- **Saved for Build FOD2 (paused per user):** Trace what sets `is_hbm` (`[x24+1]`) in `hwcomposer.mtk_common.so` (`triggerOverlaySession` / `HWCDisplay`) or trigger DRM `HBM_ENABLE = 1` (removing raw `/sys/panel_feature/hbm_mode` write so `panel_set_hbm_pack` sets `g_lcm_hbm_status=1`).

### `2026-12-26 02:35` — Build FOD1 (`out/gate5_fod1/system_ext.img`) — FLASHED & BOOTED (Awaiting User Enrollment Test)
- Flashed via `out/gate5_fod1/flash_fod1.sh` (`59s`, `system_ext_a` only; `system_a`, `product_a`, `userdata` preserved).
- Boot verification PASSED: `sys.boot_completed=1`, `getenforce=Enforcing`, `sys.touch.single_en.enable=1`, `sys.touch.fod_en.enable=1`, `vendor.nothing.hardware.biometrics.fingerprint-service` (`1414`), `system_server` (`1760`), `com.android.systemui` (`2446`) all alive, `HAL deaths since last reboot: 0`, zero crashes, zero AVCs. Expanded logcat ring buffers via `logcat -G 4M`.
- **Next:** User tests Settings → Fingerprint enrollment (2–3 presses); inspect `writeFodSysfs` + `[GF_HAL]` `EVENT_UI_READY` logs.

### `2026-12-26 02:32` — Build FOD1 (`out/gate5_fod1/system_ext.img`) — READY TO FLASH (Awaiting User Permission)
- **Root cause proved (live 4 MiB trace + NOS5 binary disassembly):**
  - Live 4-touch enrollment log (`/tmp/fod_live.log`, `02:26:10–02:26:25`) proved Build S1's `MiuiGxzwIconView.notifyAidlFodPointer` bridge **already worked**: `onTouchDown` → `notifyAidlFodPointer down=true reqId=-1 sensorId=0` → Settings `onUdfpsPointerDown` → `+40ms` `sent onUdfpsUiEvent(2) reqId=-1 sensorId=0` → zero exceptions → `+450ms` `GF_ERROR_UI_READY_TIMEOUT, errno=1143` on all 4 touches.
  - Disassembled NOS5 `vendor.nothing.hardware.biometrics.fingerprint-service` (`0xc2c0`): `FakeFingerprintEngine::onUiReadyImpl()` is a **NO-OP** (only logs `ALOGD("onUiReadyImpl")` and returns).
  - Disassembled NOS5 `/system/bin/surfaceflinger` (`0x271194`, `0x528918`): NOS5's custom `SurfaceFlinger` watches for the `"NTUdfpsIllumination"` layer and writes 1-byte `"1"`/`"0"` to **`/sys/panel_feature/ui_status`** (`0660 system:system`, `vendor_sysfs_nt_display`). `libgf_hal.so` (`waitSensorUIReady()`, `450ms` timeout) waits on `EVENT_UI_READY` triggered by that write. HyperOS 4's Xiaomi `surfaceflinger` never writes `/sys/panel_feature/ui_status`.
  - Confirmed `MiuiSystemUI.apk` already has `config_enableFodCircleHalo=true` (`drawable/gxzw_white_halo_light.webp`) and live contexts `com.android.systemui` = `u:r:system_app:s0` (`uid=system`), `system_server` = `u:r:system_server:s0`.
- **Changes in Build FOD1 (`/work/current/system_ext` → `out/gate5_fod1/system_ext.img`):**
  1. `MiuiSystemUI.apk` (`classes3.dex` `38c0565a...` → `633edf643c250df29da3127f6b1d74043d16b7f44a864d76b137852d314ca256`): Added `MiuiGxzwIconView$AidlUiReadyRunnable.writeFodSysfs(path, val)` writing `/sys/panel_feature/hbm_mode="1"` then `/sys/panel_feature/ui_status="1"` at `+40ms` before `onUdfpsUiEvent(2)`, and clearing `ui_status="0"` then `hbm_mode="0"` on `notifyAidlFodPointer(false)`.
  2. `system_ext_sepolicy.cil`: Appended `(allow system_app vendor_sysfs_nt_display (file (read write getattr open)))` and `(allow system_app sysfs (file (read write getattr open)))`.
  3. Kept `NTCamera.apk` (`S3e`) and `nothing-hiddenapi-package-allowlist.xml` intact.
- **Offline verification PASSED:** `dexdump -c` OK, `comp=0` on all `.dex` & `resources.arsc`, `0` `.DS_Store`, `apksigner verify` `CN=CMF-HOS4-P2` (`6465064c8fb4ecf71029bda15b8166713617eb94d96206d82eaa6ab29af85faa`), `MiuiSystemUI_fod1.apk` SHA-256 `9edf528be0e53976086a6bf9601fad933941e8a3b62b8ba334ea81befd03484f`, `secilc -N -m -M true -G -c 30` exit `0` (`1,674,869` B), `MISSING_XATTRS=0`, `mkfs.erofs 1.9.4` (UUID `b68de265-7e33-5881-9fde-a5258f9e82b3`), `fsck.erofs` OK, `dump.erofs -S --path=/` `Xattr size: 16`.
- **Output:** `out/gate5_fod1/system_ext.img` (`1,155,502,080` B, SHA-256 `307b5ffde9e255ba23273478d9e8fcc4c467baaf468eb3584bfe745be5a1ce26`, total slot `_a` `~8.078 GiB` < `9.000 GiB` `super`).
- **Flash / Rollback:** `out/gate5_fod1/flash_fod1.sh` (preserves `system_a`, `product_a`, `userdata`); rollback `out/gate5_fod1/rollback_s3e.sh` (`out/gate5_s3/system_ext.img`, `228a6961...`). **Awaiting user permission to flash.**

### `2026-12-26 02:25` — Priority Update & FOD Static Diagnostic Audit (No Build/Flash Yet)
- **Priority change:** User moved **fixing fingerprint (`FOD`) to #1 top priority** on the to-do list.
- **Verified OK (eliminated as blockers):**
  - Live `MiuiSystemUI.apk` matches `work/gate5/s1/MiuiSystemUI.apk` (`62,483,747` B); `dumpsys package com.android.systemui` confirms `USE_BIOMETRIC_INTERNAL: granted=true`, `MANAGE_FINGERPRINT: granted=true`, `MANAGE_BIOMETRIC: granted=true`.
  - `services.jar` (`classes.dex`): `FingerprintService$1.onPointerDown/onUdfpsUiEvent` -> `FingerprintProvider` -> `BiometricScheduler.lambda$getCurrentClientIfMatches$0` (`-1L` wildcard accepted) -> `FingerprintEnrollClient.onUdfpsUiEvent(2)` -> `ISession.onUiReady()` is intact.
  - `vendor.nothing.hardware.biometrics.fingerprint-service` (PID `1417`) running, `HAL deaths: 0`, `[irq/63-goodix_fp_irq]` active.
  - `nos5_ref/fingerprint.default.so` `gf_hal_set_hbm_cyan_status` calls `__open_2("/sys/panel_feature/hbm_mode", O_RDWR)` and writes `"1"`/`"0"`. `vendor.noth.fingerprint.goodix.config.rc:4` sets `chmod 0666 /sys/panel_feature/hbm_mode`. Live `ls -laZ /sys/panel_feature/` shows `hbm_mode` is `u:object_r:sysfs:s0`, and `plat_pub_versioned.cil` + `vendor_sepolicy.cil` already allow `hal_fingerprint` / `hal_fingerprint_default` `read`, `open`, and `write` on `sysfs_34_0`.
- **Open anomalies / next diagnostic step:**
  - `02:16:02.264` logged `MiuiGxzwViewIcon: notifyAidlFodPointer down=false reqId=-1 sensorId=0`, and `02:16:03.688–03.691` showed `ACTION_DOWN` -> `turnOnScreen` -> `show highlight view` -> Settings `onUdfpsPointerDown`, yet `onTouchDown` / `notifyAidlFodPointer down=true` / `sent onUdfpsUiEvent(2)` were missing and `acquiredInfo:5, vendorCode:0` timed out `+458ms` later (`main` ring buffer was only `256 KiB`).
  - `MiuiGxzwHighlightView.setInvertColorStatus` only calls `mPaint.setColor(-1)` (white) when `mInvertColor == true` (check `mSupportHalo`/`0x7f05002b` draw path too).
  - Expanded live `logcat` ring buffers via `adb shell logcat -G 4M` (`main`/`system`/`crash`/`kernel` all `4 MiB`). Ready to capture a clean live enrollment touch trace.

| Build | Partition | Size (B) | SHA-256 | Status |
|---|---|---|---|---|
| `out/gate5a/product.img` | `product_a` | `5,018,828,800` | `d8a0419536defc1c80717f6311a95316b7dcef200cc78f48502df8879d026d49` | PARTIAL (Control Center dark/invisible borders; cleaned) |
| `out/gate5b/product.img` | `product_a` | `5,018,828,800` | `0ae1ec10809009a7d33024e8e34ed1919363290d64c72133b5f8bb337` | PARTIAL (telemetry stripped; Control Center still broken; cleaned) |
| `out/gate5c/product.img` | `product_a` | `5,018,828,800` | `7ffe93c5a49b0ad891d4b5bdb4d36313f487eddaf1aaf802da53a37e20b864d8` | PARTIAL (backdrop fixed; tile borders still invisible; cleaned) |
| `out/gate5d/product.img` | `product_a` | `5,018,828,800` | `5bb52d03a7420985c90977987a59b132a95c12db3e1e7d010beafb4f79da6ad9` | **PASSED** (Control Center visually verified; rollback for `product_a`) |
| `out/gate5_s1/system_ext.img` | `system_ext_a` | `1,066,954,752` | `b01e516cedb9cb343956fffa452dd819134e1d780d6d1e29f961994939cd5774` | **PASSED** (`sys.touch.*=1`, zero AVCs, FOD `-1L` bridge; rollback for `system_ext_a`) |
| `out/gate5_s2/system.img` | `system_a` | `1,038,512,128` | `cd5d15c5232267daaa9a2ffa1687de4c728498f1f995d31258b1fc9c3d6e233d` | **PARTIAL & LIVE** (Fullscreen AOD works completely! Normal/standard AOD themes still broken) |
| `out/gate5_s3/system_ext.img` (S3) | `system_ext_a` | `1,155,211,264` | `74f295773c4a523979147675534ca460e7bd0492014117af19073c5e8505b71c` | DID NOT WORK (`CameraApp.onCreate`: missing `NtFeaturesUtils`) |
| `out/gate5_s3/system_ext.img` (S3b) | `system_ext_a` | `1,155,211,264` | `177d380e688bc7dc4de767951f094ac9faaca3355531606843b0665b69fbed77` | PARTIAL (`CameraApp.onCreate` OK; `CameraActivity:257` missing `com.nothing.kafka.EventObserver`) |
| `out/gate5_s3/system_ext.img` (S3c) | `system_ext_a` | `1,155,211,264` | `3fddad040049f6e7071914aa824be656400170c5096bef45dfd673273573261a` | PARTIAL (`CameraActivity` opens permission dialog; `UFSService` NPE on hidden API `waitForDeclaredService`) |
| `out/gate5_s3/system_ext.img` (S3d) | `system_ext_a` | `1,085,186,048` | `8c38c440a8208c1bd911e2caff78566968f7791022ac1778f6f70723f1c3a5eb` | PARTIAL (`hiddenApiEnforcementPolicy=0`, `UFSService` connected; black viewfinder + locked modes + Home gesture blocked) |
| `out/gate5_s3/system_ext.img` (S3e) | `system_ext_a` | `1,085,452,288` | `228a696143025cc033e3b38a04857ab68ad999a105cf618763fb2e746953bc25` | **PASSED & LIVE** (`NTCamera` live viewfinder + mode switching + Home gesture pill verified!) |
| `out/gate5_s4/product.img` | `product_a` | `5,018,828,800` | `874a506f5554699bf4256c34994dd86e5b195c9f63719661b5ad60ae26a182bd` | **PASSED & LIVE** (`Tetris.xml` 17 flags verified live, `miBlurOpen=true`, `Skia (OpenGL)`, GPU `2/3/4/5ms`, `33.0°C`) |

### Full Trial History (What Worked / What Did Not Work)
1. **Gate 5a (`product.img`):** Raised 10 `ro/persist.sys.computility*` props (`3->6`, V2 `2->4`) + 9 visual/blur/Soft Light Glass props (`advanced_visual_release=3`, `background_blur_supported=true`, `background_blur_status_default=true`, `bionic_material_supported=true`, `color_sample_enabled=true`, `ro.display.disable_notify_pop_up=true`, `ro.fling.optimize.sf.device=true`, `ro.config.miui_smart_orientation_enable=true`, `persist.sys.vk.com.android.systemui=1`).
   - *Worked:* Booted in 18s, `Enforcing`, zero crashes, `ComputilityLevel=6/V2=4`, `support_{view,window}_{smoothcorner,mishadow}` flipped `true`.
   - *Did NOT work:* Control Center showed a dark grey blur backdrop with zero tile/button/slider borders, and `mali_platform_hal: useCompressionVulkan ... 0` spammed logcat.
2. **Gate 5b (`product.img`):** Removed 124 partner tracking/revenue-share props + 2 init `.rc` files (`clinetid_rsa_terr_gio3_1230.rc`, `init.miui.google_revenue_share_v4_tier2.rc`) and disabled 4 telemetry props (`oneTrack=false`, `miui_art_report.enable=0`, `connsys.coredump.mode=0`, `preload.enable=false`).
   - *Worked:* Clean 18s boot, `Enforcing`, tracking/telemetry gone.
   - *Did NOT fix:* Control Center invisible borders persisted.
3. **Gate 5c (`product.img`):** Attempt #1 for Control Center (`persist.sys.vk.com.android.systemui=1 -> 0` to match `Tetris-C5.0` `RE GLES`) + 14 `Tetris.xml` UX/display flags from `warhol.xml`.
   - *Worked:* Bright colorful wallpaper blur restored, Vulkan spam gone, `Pipeline=Skia (OpenGL)`, all 14 `Tetris.xml` entries present.
   - *Did NOT work:* Control Center tile/button/slider borders were STILL invisible (`cc_after.png`).
4. **Control Center Root Cause & Gate 5d (`product.img`):**
   - `dumpsys activity service com.android.systemui/.SystemUIService` showed `ShadeBlurController.miBlurOpen=false` while `MIUISystemUIPlugin` tiles were in transparent `MiBackgroundBlendColors` mode.
   - Found `malachite`'s `/product/overlay/DevicesOverlay.apk` (priority `72`) overrides `bool/shade_screenshot_blur=true` & `bool/force_shade_low_end_anim=true` (absent on flagship `pandora`/`xiaomi17tpro_cn`/`eea`).
   - Added `shade_screenshot_blur=false` & `force_shade_low_end_anim=false` to `CmfSystemUIResOverlay.apk` (priority `75 > 72`, signed with `cmf_port.p12` matching `8e57cdf8...`).
   - *Worked:* `miBlurOpen=true`, `combined=1.0`, visually verified via `cc_5d_classic_full.png` (crisp translucent glass cards/pills/sliders/toggles over live blurred wallpaper, `Pipeline=Skia (OpenGL)`, 50th GPU `2ms`, 99th GPU `10ms`, `30.0°C`).
   - *Limitation:* ADB `settings put secure material_style 1` denied `WRITE_SECURE_SETTINGS` without USB Debugging Security Settings; user tests Soft Light Glass via Settings → Display → Material style.
5. **Build S1 (`system_ext.img` — Issues 3 & 1):**
   - Replaced `sys.touch.single_en.enable u:object_r:system_private_prop:s0` (which logged `W libc: Access denied finding property "sys.touch.single_en.enable"`) with NOS5's `sys.touch. u:object_r:system_prop:s0`.
   - Patched `TouchWakeUpFeatureManager.onGestureWakeupSettingsChanged(Z)` to set `sys.touch.single_en.enable` unconditionally, and `onSystemBooted()` to set `sys.touch.fod_en.enable=1`.
   - Patched `MiuiGxzwIconView.notifyAidlFodPointer(Z)` (+ `MiuiGxzwIconView$AidlUiReadyRunnable`) to fall back `0L -> -1L` wildcard for `BiometricScheduler`, delay `onUdfpsUiEvent(2)` by `40ms` for frame commit, and log failures; re-signed `MiuiSystemUI.apk` with `cmf_port2.p12`.
   - *Worked:* `secilc -N` exit `0`, `Enforcing`, zero crashes, both `sys.touch.single_en.enable=1` & `sys.touch.fod_en.enable=1` active at boot, zero `proc_touchpanel` AVCs. *(Awaits user physical tap-to-wake & FOD enrollment tests.)*
6. **Build S2 (`system.img` — Issue 2):**
   - Discovered live `CmfFrameworkResOverlay.apk` is signed with an older Gate 4.0 key (`d14ba973...`, NOT `cmf_port.p12`), so avoided touching `product.img`/overlay.
   - Patched both `PowerManagerService.setDozeOverrideFromDreamManagerInternal` overloads in `services.jar` to clamp `STATE_DOZE_SUSPEND (4) -> STATE_DOZE (3)` and enforce a `0.0314f` (~31 nits) brightness floor when `state == 3`.
   - Also discovered `chroot /work/current/system /system/bin/secilc` left a 0-byte `/work/current/system/file_contexts` missing xattr and deleted it.
   - *Worked:* Clean 16s boot, `Enforcing`, zero crashes. *(Awaits user 15–30s AOD visual test.)*
7. **Build S3 -> S3b -> S3c -> S3d -> S3e (`system_ext.img` — Issue 6 `NTCamera`):**
   - *S3 (`74f29577...`) Did NOT work:* Clean boot (`privapp-permissions-NTCamera.xml` valid), crashed at `CameraApp.onCreate:101` with `RuntimeException: com.nothing.NtFeaturesUtils`.
   - *S3b (`177d380e...`) Partial:* Added `classes8.dex` with 4 Nothing reflection shims (`NtFeaturesUtils`, `Utils`, `ConfigGrabber`, `ConfigObserver`), re-signed `NTCamera.apk` with `cmf_port.p12`. Note: initial launch attempt before FBE unlock returned `Error type 3` until `sys.user.0.ce_available=true`. Once unlocked, `CameraApp.onCreate` **PASSED**, then `CameraActivity.onCreate:257` crashed with `ClassNotFoundException: com.nothing.kafka.EventObserver`.
   - *S3c (`3fddad04...`) Partial:* Exhaustive DEX diff found all 4 remaining missing classes (`EventObserver`, `IThermalStateListener`, `IThermalMitigationRegistry`, `com.android.internal.camera.flags.Flags`); added to 8-class `classes8.dex` shim. `CameraActivity` launched and opened the runtime permission dialog (`ntcam_s3c.png`), while background `UFSService.onCreate:61` -> `UFSManager.connectNtCameraServiceLocked:199` threw `NullPointerException` because `ApiHelper.getMethod("android.os.ServiceManager", "waitForDeclaredService", String.class)` returned `null` (`hiddenApiEnforcementPolicy=2`).
   - *S3d (`8c38c440a8208c1bd911e2caff78566968f7791022ac1778f6f70723f1c3a5eb`, `1,085,186,048 B`) — PARTIAL & LIVE (`system_ext_a`):* Added `/system_ext/etc/sysconfig/nothing-hiddenapi-package-allowlist.xml` (`<hidden-api-whitelisted-app package="com.nothing.camera" />`, matching NOS5). Verified `com.nothing.camera` runs in `u:r:platform_app_36:s0` (`platform_app_34_0`, already in `vendor_hal_noth_camera_client`), zero SELinux edits needed. *Worked:* `Enforcing`, `hiddenApiEnforcementPolicy=0`, `UFSService` (`com.camera.ufs.service`) connected cleanly to `vendor.noth.hardware.camera.INtCamSession` with zero crashes & zero AVCs, full Nothing Camera UI rendered (`ntcam_s3d.png`). *Did NOT work (user + live test confirmed):* Viewfinder stayed black and mode switching was locked (`ntcam_live_test.png`). *Root cause:* On Android 17 (HyperOS 4), `Flags.seamlessTransitions()` is `true` in `CameraDeviceImpl.finalizeOutputConfigs:1643`, calling `makeDeferredAndRemoveSurfaces()` on **every** entry passed to `finalizeOutputConfigurations`. When `NTCamera` passed all 7 streams (1 deferred preview + 6 non-deferred `ImageReader`s), the non-deferred entries threw `IllegalArgumentException: Deferred config is not part of this session`, caught by `ModuleContext` before `CaptureRequest.Builder.addTarget(previewSurface)` -> stuck at `CameraState: 5 (ALREADY_SESSION)`. User also reported **Home swipe gesture stops working inside `NTCamera`** (`NavigationBarHelper.hideNavigationBar()` calls `WindowInsetsController.hide(WindowInsets.Type.navigationBars())`).
   - *S3e (`228a696143025cc033e3b38a04857ab68ad999a105cf618763fb2e746953bc25`, `1,085,452,288 B`) — PASSED & LIVE (`system_ext_a`):*
     1. Added `com.nothing.NtCameraCompat.finalizeOutputConfigurations` in `classes8.dex` (tries batch call, catches `IllegalArgumentException`, retries each `OutputConfiguration` individually and ignores non-deferred rejections) and patched `ProxySession.finalizeOutputConfigurations` (`classes.dex`) to call it.
     2. Patched `NavigationBarHelper.isGestureNavigationEnabled(Context)` (`classes5.dex`) to `return false` so `NTCamera` routes to `resetDefaultNavigationBar()` (`show(navigationBars())`) and edge-to-edge `CameraActivity.setWindowFullScreen()` (hiding only `statusBars()` while keeping Home gesture instant).
     3. Repacked `NTCamera.apk` with `zip -0 -j` (`comp=0` verified on `classes.dex`, `classes5.dex`, `classes8.dex`, `resources.arsc`), `zipalign -f -p 4`, signed with `cmf_port.p12` (`8e57cdf8...`), `dexdump -c` OK, `MISSING_REAL_XATTRS=0`, `mkfs.erofs 1.9.4`, `fsck.erofs` OK, `Xattr size: 16`.
     4. Flashed via `out/gate5_s3/flash_gate5_s3.sh` (`27.0s`). **Verified live (`00120647Y003635`):** `bc=1`, `ce=true`, `Enforcing`, `sys.touch.single_en.enable=1`, `sys.touch.fod_en.enable=1`, `hiddenApiEnforcementPolicy=0`, **zero `Deferred config` errors**, `CameraState: 7, ALREADY_PREVIEW`, `UFSService` connected to `INtCamSession`, both `com.nothing.camera` & `com.camera.ufs.service` alive, zero crashes. Visually confirmed via `ntcam_s3e.png` (`2.4 MB`): live viewfinder rendering cleanly, switched cleanly into `VIDEO` (`1080P · 30`), and bottom Home gesture indicator pill restored!
8. **Xiaomi 17 Pro CN (`pandora`) Launcher & iOS Stacked Recents + Issue 4:**
   - Diffed `MiuiHome_17pro_cn.apk` (`8.01.03.338`) vs installed `MiuiHome_global.apk` (`8.01.03.339`): identical `HyperLauncher` commit `31f3d6c0`, zero unique strings/assets. BOTH include `gesture_tap_lock` ("Double tap to lock screen") & `recents_layout_style_stack` ("Stack" iOS-style overlapping recents), gated by `devicePerformanceManager---after getCompUtilityLevel()` (now `6` Ultra via Gate 5a).
9. **Build S4 (`product.img`, `874a506f5554699bf4256c34994dd86e5b195c9f63719661b5ad60ae26a182bd`, `5,018,828,800 B`) — PASSED & LIVE (`product_a`):**
   - Flipped 5 & inserted 12 safe flagship `pandora.xml` software/UI flags in `Tetris.xml` (`HOST_XMLLINT_OK`, `PROD_MISSING_COUNT=0`, `S4_FSCK_OK`, `Xattr size: 16`). Excluded absent-hardware/QCOM-only flags.
   - Flashed via `out/gate5_s4/flash_gate5_s4.sh` (`125.8s`). Booted cleanly (`bc=1`, `ce=true` in 32s, `Enforcing`, `sys.touch.single_en.enable=1`, `sys.touch.fod_en.enable=1`, all checked `Tetris.xml` flags verified live, `miBlurOpen=true`, `Pipeline=Skia (OpenGL)`, GPU 50th/90th/95th/99th `2/3/4/5ms`, CPU 50th/90th/95th/99th `8/48/200/2300ms`, battery `33.0°C`).
10. **New User Feedback & Investigations (`2026-12-26`):**
    - **AOD (Build S2 partial pass):** User confirmed **Fullscreen AOD works completely** (10-second green/black bars fixed!). **Normal/standard non-fullscreen AOD themes in AOD settings do NOT work yet** -> queued for investigation/fix once USB reconnects (also check `pandora.xml` flags `is_aod_need_grayscale=false` & `support_special_localized_aod_brightness=true`, and donor `MIUIAod.apk` sizes: `redmi_global` `84.6 MB` vs `xiaomi17tpro_eea` `90.7 MB` vs `pandora` `114.6 MB` vs `xiaomi17tpro_cn` `118.7 MB`).
    - **Super Wallpapers & Theme Store Redirect (donor scan completed):** Neither `redmi_global`, `xiaomi17tpro_eea`, `xiaomi17tpro_cn`, nor `pandora` pre-installs Super Wallpaper APKs (`MiuiSuperWallpaper*`) inside `product.img` or `mi_ext.img` — they are downloadable add-ons served through the Theme Store. Global ROMs ship `MIUIThemeManagerGlobal.apk` (`20.6–21.9 MB`, no `MIUIThemeStore`), which lacks `pandora`/`warhol`'s `ai_wallpaper`, `wallpaper_cmf_dynamic`, `MILanProVF.mtz`, and `MIUIThemeManager.apk` (`18.3–18.7 MB`) + `MIUIThemeStore`, so customization menus redirect to the Theme Store. *(Queue `MIUIThemeManager` / `ai_wallpaper` / `MIUIAod` evaluation and/or sideloaded Super Wallpaper APKs for Gate 6 / next build.)*
    - **`MiuiCamera` live diagnostic & `dumpsys media.camera` (`2026-12-26`):**
      - Hardware (`dumpsys media.camera`, `Camera 0`): exposes `8192x6144` (50MP max-res JPEG & YUV via `nothing.scaler.availableStreamConfigurations` & `android.scaler.availableStreamConfigurationsMaximumResolution`), `com.mediatek.streamingfeature.availableHfpsMaxResolutions = [3840 2160 60]` (4K60 / 1080p60 with EIS), and `1920x1080@120/240fps` high-speed.
      - Live `com.android.camera/.Camera` launch (`miuicamera_diag.png`): never calls `CameraService::connect`; hits `MCAM_CameraTimer` 3-2-1 auto-close (`"Can't connect to camera"`) due to missing Xiaomi HAL/camera-ID/`campostproc` config on CMF's Nothing MTK HAL (`MCAM_ComponentUtil: INVALID BEAUTY`, `ITouchFeature: NoSuchElementException`, `No installed splits`).
    - **Pending / To-Do List (`2026-12-26`):**
      1. **Normal/standard AOD themes fix** (Fullscreen AOD confirmed working!).
      2. **Different charging animations settings** *(charging animation style picker missing on Global; audit `MIUIAod` / `Settings` / `MiuiSystemUI` / `pandora` CN)*.
      3. **Full audit of CN-exclusive Xiaomi 17 Pro (`pandora`) & `IS_INTERNATIONAL_BUILD`-gated hidden settings/features** *(all classic MIUI/HyperOS CN features hidden or stripped in Global ROMs — charging animations, battery/charging controls, local personalization/AI wallpapers/themes without Theme Store redirect, CN `MIUIAod`/`Settings`/`SecurityCenter`/`Gallery` features, kept in English UI)*.
      4. **Super Wallpapers & stopping unwanted Theme Store redirects** (evaluate `pandora` `ai_wallpaper`, `MIUIThemeManager`, and/or sideloadable `MiuiSuperWallpaper*` APKs).
      5. **`MiuiCamera` (50MP + 1080p60 + 4K30)** (evaluate feasibility of patching `MiuiCamera` vs Nothing MTK HAL vs `NTCamera` — hardware already exposes `8192x6144` 50MP & `4K60`/`1080p60`).
      6. **Cleanup done (`2026-12-26`):** Removed superseded `out/gate4_2b`, `out/gate4_2d`, `out/gate5a`, `out/gate5b`, `out/gate5c`. Active images: `out/gate5_s2/system.img`, `out/gate5_s3/system_ext.img` (S3e), `out/gate5_s4/product.img`; rollbacks: `out/gate4_2c/system.img`, `out/gate5_s1/system_ext.img`, `out/gate5d/product.img`.

---

## Gate 4.2: Hardware Test Root Causes & Staged Plan — `2026-12-25` *(Superseded by Gate 5 above)*

### Hardware Test Inputs Inspected
- `fp.log`, `network.log`, `aod.png`, `aod_display.txt`, `aod_power.txt`, `Photo on 25-12-26 at 9.48 PM.jpg` (`aod_dmesg.txt` ignored as `0` bytes because `su` is unavailable on current boot).
- Reference extractions in `work/gate4_2/` from `Tetris-C5.0`, `CMF-ColorOS17` (`TetrisUdfpsIllumination.apk`), `MtkTeleService`, `MIUIAod`, `miui-services`, `MiuiSystemUI`, `Settings`, and live `adb` read-only checks.

### Root Causes Diagnosed (Investigation Only)
1. **Fingerprint (no sensor illumination, `GF_ERROR_UI_READY_TIMEOUT`):**
   - `TetrisUdfpsIllumination.apk` (COS17) writes `/sys/devices/platform/soc/1401a000.dsi0/hbm` (`"scan_v1 begin ..."`, `"1"`, `"0"`, `"scan_v1 end ..."`) and `/sys/panel_feature/ui_status` (`"1"`, `"0"`). On the live `Tetris-C5.0` kernel, `/sys/devices/platform/soc/1401a000.dsi0/hbm` (`hbm_timing`) **does not exist**, while `/sys/panel_feature/ui_status` (`u:object_r:vendor_sysfs_nt_display:s0`, `0660 system:system`) and `/sys/panel_feature/hbm_mode` (`0666`) exist.
   - Stock NOS5 (`NothingSystemUI` + `nt-services.jar`) never writes `ui_status` or `hbm_mode`: `NTUdfpsIlluminationController` draws a white spot overlay (`NTUdfpsView`) and calls `onPointerDown` + `onUdfpsUiEvent(2)`, while `fingerprint.default.so` (`gf_hal_set_hbm_cyan_status`) opens `/sys/panel_feature/hbm_mode` directly after receiving `onUiReady`.
   - `fp.log` shows `EVENT_FINGER_DOWN` reaching `[GF_HAL]` (`22:00:50.825`), `ACTION_DOWN` reaching `gxzw_touch` & `[Gesture Monitor] miui-touch-fod`, and `scanCode=249` reaching `NewFingerprintInternalActivity`, followed `450 ms` later (`22:00:51.289`) by `Wait ui ready timeout.` / `acquired_info=5` / `GF_ERROR_UI_READY_TIMEOUT, errno=1143`. **`MiuiGxzwIconView.onTouchDown()`, `onPointerDown()`, `onUdfpsUiEvent(2)` (`onUiReady`), scan result, and `onPointerUp()` never fire** because `MiuiGxzwIconView.onTouch()` is a no-op stub returning `true` and `MiuiGxzwIconView$2.onPointerEvent()` returns early when `!mQuickOpenView.mShowed && (getStrongAuthForUser(0) & 1) == 0` (always true once unlocked / during Settings enrollment).
2. **AOD (Fullscreen only, 8 green/black bars at 10s):**
   - Fullscreen AOD skips `DozeService.setDozeScreenBrightness()` (`"skip for full aod"` in `MIUIAod`), whereas standard AOD themes invoke `MiuiDozeBrightnessTimeoutAdapter` / `DreamServiceUtils.setDozeScreenBrightness()` with low doze brightness (`0.01`).
   - At `~10.0s` (`aod_power.txt`, `aod_display.txt`: `21:51:56` -> `21:52:06`, `22:01:52` -> `22:02:02`), `MiuiDozeBrightnessTimeoutAdapter` (`10000 ms`) releases `aod:dozeHostDrawWakeLock` and `DozeService$1` switches display state `DOZE` -> `DOZE_SUSPEND` (`mDozeScreenStateOverrideFromDreamManager=4`, `mBrightnessState=0.030953107`), while `Tetris-C5.0` `vendor/build.prop` sets `ro.vendor.display.set_doze_fps_modeid=0` (`60 Hz`). Stock NOS5 `SystemUI_Tetris.apk` explicitly disables `doze_suspend_display_state_supported=false` because the panel has no true AOD mode.
3. **Refresh Rate (`60 Hz -> 20 Hz`, `120 Hz -> 60 Hz`, missing Developer toggle):**
   - Custom `60 Hz` drops to **`20 Hz` render rate** (inside hardware panel `mode 0 / 60 Hz vsync`) because Gate 4.1's `DisplayModeDirectorImpl` edit requires `miuiRefreshRate >= 120.0f` before setting `min = miuiRefreshRate`, leaving `60 Hz` at `(0.0, 60.0)` while SurfaceFlinger `ContentDetection=true` idles down `mPrimaryFrameRates` (`60 -> 30 -> 20 Hz`).
   - Custom `120 Hz` flips `(120, 120) <-> (0, 120)` at every `[RefreshRate] UP policyStart` / `DOWN policyEnd` because `mSceneMaxRefreshRate` / `mLockedMaxRefreshRate` / `mVideoMaxRefreshRate` / `mPluginMaxRefreshRate` branches in `DisplayModeDirectorImpl.getMiuiRefreshRateRange()` hardcode `min = 0.0f` (and Open Camera triggers `CAMERA_REFRESH_RATE_ENABLE`).
   - `"Force peak refresh rate"` (`ForcePeakRefreshRatePreferenceController`) is hidden because `Settings/res/values/bools.xml` sets `config_show_smooth_display=false`.
4. **Preferred Network Type (empty list):**
   - Live `/system_ext/framework/miui-services.jar` (`a5ae6f34...`) on the phone still hardcodes `"/mi_ext/product/etc/cust_features"` and `"/mi_ext/product/opcust/"` inside `CustFeatureResolveHelper.getCustFeatureFile()` (lines `948, 1045, 1121, 1321` of live DEX; only dead constants at lines `28, 30` were updated in that JAR, whereas `work/gate4_1/decoded/miui-services` has `/product/...` unbuilt). `service call HyperOSCustFeatureResolve` confirmed zero XMLs loaded (every key returned caller default). `PreferredNetworkTypeListPreferenceFragment.loadXml(I)` receives non-null `[]`, iterates 0 times, and returns early before the `R.xml.preferred_network_type_mtk_nr` fallback.
   - Additionally, `cust_features.xml` & `in/cust_features.xml` used bare `"33"`/`"9"`/`"0"`/`"1"` instead of `loadXml`'s required `"<mode>,<string_res_name>"` format (`33,preferred_network_type_pref_entries_5g_preferred`, `9,preferred_network_type_pref_entries_4g_preferred`, `0,preferred_network_type_pref_entries_3g_preferred`, `1,preferred_network_type_pref_entries_only_2g`).
5. **Double Tap (wake vs lock):**
   - Double tap to lock is launcher/SystemUI scope (deferred to Gate 5).
   - Single/double tap to wake is a separate hardware bridge gap: `focaltech_tp.ko` (`fts_ts`) supports `KEY_WAKEUP`, `/proc/touchpanel/gesture_mode` (`on property:sys.touch.single_en.enable=*` in `init.mt6878.rc:1378`), and `/proc/touchpanel/fts_gesture_mode` (`0666`), while `TouchWakeUpFeatureManager` calls Xiaomi's missing `ITouchFeature` HAL (`NoSuchElementException`).
6. **Face Unlock:** Checkmark passes cleanly; flagship animation & device-tier flags deferred to Gates 5/6.

### Pre-Build Manual Verification Tests *(require explicit user OK before running on phone)*
- **Test A (AOD 120 Hz hold — non-root ADB):** Temporarily test `cmd display set-user-preferred-display-mode 1080 2400 120.00001 0 false` (clear right after with `cmd display clear-user-preferred-display-mode 0`) to check whether the 10s bars persist at `DOZE_SUSPEND`.
- **Test B (FOD sysfs illumination — requires root + user OK):** Read `/sys/panel_feature/hbm_mode` and `/sys/panel_feature/ui_status`, write `1` to verify hardware illumination, and immediately restore original values. (`su` is not present on current boot.)
- **Test C (Tap-to-wake — requires root or test build):** Test `sys.touch.single_en.enable=1` / `/proc/touchpanel/fts_gesture_mode` with `fts_ts`.

### Staged Gate 4.2 Build Plan *(one change group per build; each has rollback)*
1. **Build 4.2a (`system_ext` + `product`): `CustFeatureResolveHelper` + Preferred Network Type — PASSED (`2026-12-25`):**
   - **Device verification passed:** Flashed via `out/gate4_2a/flash_gate4_2a.sh` (`userdata` & `system_a` preserved), booted cleanly (`sys.boot_completed=1`, SELinux `Enforcing`, zero crash-buffer entries). `service call HyperOSCustFeatureResolve` confirmed all 4 network items (`33,preferred_network_type_pref_entries_5g_preferred` ... `1,preferred_network_type_pref_entries_only_2g`), `cust_sim_features.xml` (Jio `405/854` `support_lte_and_above_only=true`), `config_wifi_sar_pattern=22`, `dfx_sim_abnormal_monitor_support=true`, and `support_sleep_mode=true` load cleanly. User confirmed **Preferred network type** menu works on hardware.
   - Rebuilt `system_ext/framework/miui-services.jar` (`91396381ebfa...`) from live DEX (`work/gate4_2/live_miui_services_d/`) fixing all 4 remaining `/mi_ext/product/{etc/cust_features,opcust}/` literals in `CustFeatureResolveHelper.getCustFeatureFile()` (lines `948, 1045, 1121, 1321` -> `/product/...`; verified 0 `/mi_ext/` paths remain in `classes2.dex`).
   - Updated `product/etc/cust_features/{cust_features.xml,in/cust_features.xml}` (`d94388d18876...`, `ba331a5f8cfb...`, `xmllint` passed) to `"<mode>,<string_res_name>"` items (`33,preferred_network_type_pref_entries_5g_preferred`, `9,preferred_network_type_pref_entries_4g_preferred`, `0,preferred_network_type_pref_entries_3g_preferred`, `1,preferred_network_type_pref_entries_only_2g`).
   - **Pre-build AOD 120 Hz check (`Test A`):** Temporarily tested non-root `cmd display set-user-preferred-display-mode 1080 2400 120.00001 0 false` and `settings put system min_refresh_rate 120.0` (cleared right after); confirmed neither overrides `PRIORITY_MIUI_REFRESH_RATE` (`(0.0, 120.0)`), so holding 120 Hz in `DOZE_SUSPEND` requires Build `4.2b`/`4.2d` or root.
   - **Outputs (`out/gate4_2a/`, SHA-256 in `out/gate4_2a/SHA256SUMS.txt`):**
     - `out/gate4_2a/system_ext.img` (`72f93222a492...`, `1,066,946,560` B)
     - `out/gate4_2a/product.img` (`fd9a933b9add...`, `5,018,824,704` B)
     - Total slot `_a` logical size (`with out/gate4_1/system.img` + `nos5` vendor/`*_dlkm`): `8,585,027,584` B (`7.995 GiB` < `9.000 GiB` `super`). Verified 0 missing `security.selinux` xattrs (`Xattr size: 16` on `/`), `mkfs.erofs 1.9.4`, and `fsck.erofs`.
   - *Flash script:* `out/gate4_2a/flash_gate4_2a.sh` (preserves `system_a` & `userdata`).
   - *Rollback:* `out/gate4_2a/rollback_gate4_1.sh` (flashes `out/gate4_1/{system_ext,product}.img`).
2. **Build 4.2b (`system_ext` + `product`): Refresh Rate Lock (`60 Hz` & `120 Hz`) + `"Force peak refresh rate"` — PASSED (`2026-12-25`):**
   - **Device & user verification passed:** Flashed via `out/gate4_2b/flash_gate4_2b.sh` (`userdata` & `system_a` preserved), booted cleanly (`sys.boot_completed=1`, SELinux `Enforcing`, zero crash-buffer entries). `[x] com.cmf.tetris.overlay.settings` enabled with verified IDMAP (`0x7f050091 -> 0x7f010000`). User confirmed on hardware: **60 Hz PASS** (no drop to 20 Hz), **Custom 120 Hz PASS**, **Default PASS**, and **Force peak refresh rate** toggle available. (Always On AOD still drops to 60 Hz after ~6-6.5s and shows thinner bars even with Force peak refresh rate on — confirms hardware/display driver AOD `DOZE`/`DOZE_SUSPEND` mode issue, to be fixed in Build **4.2d**.)
   - Edited `DisplayModeDirectorImpl.smali` (`work/gate4_2/live_miui_services_d/`), added `applyCustomMinRefreshRate(RefreshRateRange)` at `:goto_8` of `getMiuiRefreshRateRange()`, and added `min_refresh_rate` (`Settings.System`) observation in `registerMiuiContentObserver` + `updateMiuiRefreshRateEnhance`.
   - Enforces `[120, 120]` when `min_refresh_rate >= 120.0f` ("Force peak refresh rate"), `[target, target]` (clamped to `range.max`) when `is_smart_fps == 0` (`Custom 60 Hz` -> `[60, 60]`, `Custom 120 Hz` -> `[120, 120]`), and leaves `Dynamic` (`is_smart_fps == 1`) unchanged (`[0, 120]`).
   - Built `work/gate4_2/miui-services_42b.jar` (`86856934f668...`, `dexdump -c` verified `classes.dex` & `classes2.dex`, `0` `/mi_ext/` paths).
   - Compiled & v3-signed static RRO `work/gate4_2/overlays_out/CmfSettingsResOverlay.apk` (`449724f22890...`, `targetPackage="com.android.settings"`, `isStatic="true"`, `priority="1100"`, `bool/config_show_smooth_display=true`) placed in `product/overlay/CmfSettingsResOverlay.apk`.
   - **Outputs (`out/gate4_2b/`, SHA-256 in `out/gate4_2b/SHA256SUMS.txt`):**
     - `out/gate4_2b/system_ext.img` (`fefa207af482...`, `1,066,946,560` B, UUID `b68de265-7e33-5881-9fde-a5258f9e82b3`, `Xattr size: 16`)
     - `out/gate4_2b/product.img` (`c954cb3af981...`, `5,018,828,800` B, UUID `e45d524d-04c1-5107-a7ae-e12778c65c03`, `Xattr size: 16`)
     - Verified `0` missing `security.selinux` xattrs, `mkfs.erofs 1.9.4`, and `fsck.erofs`.
   - *Flash script:* `out/gate4_2b/flash_gate4_2b.sh` (preserves `system_a` & `userdata`).
   - *Rollback:* `out/gate4_2b/rollback_gate4_2a.sh` (flashes `out/gate4_2a/{system_ext,product}.img`).
3. **Build 4.2c (`system` + `system_ext`): FOD Touch Bridge, AIDL UI-Ready Dispatch & Key Rotation (`cmf_port2`) — FLASHED (`2026-12-25`, paused per user to finish at the end):**
   - **Device check:** Booted cleanly (`Enforcing`, 0 crashes), both `cmf_port` (`Settings`) and `cmf_port2` (`SystemUI`) running under UID `1000`. Enrollment still timed out (`work/gate4_2/fod_42c2_diag.log` saved; noticed `init.mt6878.rc:1376` also has `sys.touch.fod_en.enable` -> `/proc/touchpanel/fod_mode`). User paused FOD + AOD to address at the end after Tap-to-Wake.
   - *(Build artifacts kept in `out/gate4_2c/` with `SHA256SUMS.txt` and `rollback_gate4_2b.sh`.)*
4. **Build 4.2d (`system_ext` only): Tap-to-Wake Hardware Property Bridge — PARTIAL (`2026-12-25`, deferred to end per user):**
   - **Device & user verification:** Flashed via `out/gate4_2d/flash_gate4_2d.sh` (`system_ext_a` only, `57s`, preserves `system_a`, `product_a`, `userdata`), booted cleanly (`sys.boot_completed=1`, SELinux `Enforcing`, zero crashes). With `gesture_wakeup=1`, tapping wakes from the **10s AOD screen**, but does **not** wake when the screen is completely black (suspend/screen-off — likely needs `fts_gesture_mode` / `DozeFileNodeNotifyHelper` or `init` SELinux check; user deferred both remaining Tap-to-Wake + AOD + FOD items to the absolute end and approved moving to **Gate 5**).
   - Mapped `sys.touch.single_en.enable u:object_r:system_private_prop:s0` (`487` entries, no duplicates, `system_ext_property_contexts` `ba13b854fe40...`), matching `system_server` `property_service set` permission already present in `system_ext_sepolicy.cil` and `/vendor/etc/init/hw/init.mt6878.rc:1378` (`write /proc/touchpanel/gesture_mode ${sys.touch.single_en.enable}`).
   - Edited `TouchWakeUpFeatureManager.onGestureWakeupSettingsChanged(Z)` (`work/gate4_2/live_miui_services_d/`) to set `sys.touch.single_en.enable` = `"1"`/`"0"` (wrapped in `try/catch`), built `work/gate4_2/miui-services.jar` (`1eb92f84d0d2...`, `dexdump -c` passed).
   - **Output (`out/gate4_2d/`, SHA-256 in `out/gate4_2d/SHA256SUMS.txt`):**
     - `out/gate4_2d/system_ext.img` (`8b05dec2c108...`, `1,067,003,904` B, UUID `b68de265-7e33-5881-9fde-a5258f9e82b3`, `Xattr size: 16`), verified `0` missing xattrs, `mkfs.erofs 1.9.4`, `fsck.erofs`.
   - *Rollback:* `out/gate4_2d/rollback_gate4_2c.sh` (flashes `out/gate4_2c/system_ext.img`).
5. **Build 4.2e (`product` / `system_ext` / `system`): AOD 10s Bars Fix + FOD Completion *(deferred to end of project/post-Gate 6 per user)*.**

---

## Gate 4.1: 4G/5G Network Switch, Always-High 120 Hz, Always-On & Fullscreen AOD, Optical FOD AIDL Bridge & Face Unlock Tick — `2026-12-25`

### Status
- **Gate 4.1 FLASHED & BOOTED (`2026-12-25`) — Hardware test complete (moved to Gate 4.2 for remaining fixes):**
  - **Passed:** Boot/SELinux Enforcing, calls/SMS, Home/Recents navigation, Open Camera launch speed, Face Unlock completion checkmark without crashing.
  - **Failed / Regressed (investigated above for Gate 4.2):** FOD sensor illumination & enrollment (`GF_ERROR_UI_READY_TIMEOUT`), AOD standard theme blank + 8 green/black bars after 10s in Always On, Refresh Rate (`60 Hz -> 20 Hz` jitter, `120 Hz -> 60 Hz` drops, missing Developer `"Force peak refresh rate"` toggle), Preferred Network Type list still empty, Double-tap to wake/lock missing.
  - Flashed `out/gate4_1/{system,system_ext,product}.img` via `out/gate4_1/flash_gate4_1.sh` (`userdata` preserved). Booted cleanly (`sys.boot_completed=1`, SELinux `Enforcing`, zero crash-buffer entries).
  - **Live ADB verification passed:**
    - `com.android.systemui` (`u:r:system_app:s0`, UID `1000`) & `com.android.settings` (`sharedUser=android.uid.system/1000`, `u:r:system_app:s0`) running cleanly; `[x] com.cmf.tetris.overlay.systemui`.
    - `is_smart_fps=0`, `miui_refresh_rate=120`, `PRIORITY_MIUI_REFRESH_RATE -> RenderVote{ RefreshRateVote{ mMinRefreshRate=120.0, mMaxRefreshRate=120.0 } }`.
    - `ro.hardware.fp.fod.location=447,2016`, `ro.hardware.fp.fod=true`, `persist.vendor.sys.fp.vendor=goodix_fod`, `FingerprintProvider/default` alive (`HAL deaths since last reboot: 0`).
    - `/product/etc/device_features/Tetris.xml` (`is_video_screen=false`, `is_only_support_keycode_goto=false`, `support_aod_fullscreen=true`) and `/product/etc/cust_features/{,in/}cust_features.xml` (`preferred_network_type_list_for_fiveg_device`: `33, 9, 0, 1`) active.
  - Camera work (`NTCamera` port / `MiuiCamera` updates) explicitly postponed until after all other gates pass, per user request.

### Trial & Diagnostic History (What Worked / What Did Not Work)
1. **Gate 4.1 Attempt 1 (`system`, `system_ext`, `product`) — DID NOT WORK (fast bootloop to bootloader before ADB):**
   - Suspected `CustFeatureResolveHelper` returning `null` (`PeriodicCleanerService.sCleanWhiteList.addAll(sExtraWhiteList)` NPE in `SystemServer`), `MiPermissionManagerServiceImpl` clobbering `v5 = ":"`, and missing signature permission / `checkSignatures` grants for `cmf_port`-signed `Settings` & `MiuiSystemUI`.
2. **Gate 4.1 Attempt 2 (rebuilt `services.jar` + `miui-services.jar` fixing NPE + permission grants) — DID NOT WORK (fast bootloop to bootloader before ADB):**
   - All `dexdump -c` DEX checksums passed (`rc=0`), and `Settings.apk`/`MiuiSystemUI.apk` zip comparison flagged stray macOS `.DS_Store` + `res/.DS_Store` entries, but DEX/API edits were not the primary early crash.
3. **Isolation Test (`out/gate3/system.img` + `out/gate4/system_ext.img` + Gate 4.1 `product.img`) — DID NOT WORK (isolated bootloop to `product.img`!) -> LED TO TRUE ROOT CAUSE:**
   - Because `out/gate3/system.img` and `out/gate4/system_ext.img` already booted cleanly in Gate 4, bootlooping with ONLY Gate 4.1 `product.img` proved the image build itself was broken.
   - `dump.erofs -S --path=/` revealed Gate 4 `product.img` `/` had `Xattr size: 16` (`u:object_r:system_file:s0`), while Gate 4.1 `product.img` `/` had **`Xattr size: 0` (unlabeled)**!
   - **Why:** `cp -al /work/g4_build /work/g4_1_build` hardlinked files (preserving file xattrs) but created new directories & symlinks WITHOUT `--preserve=xattr`, stripping `security.selinux` (`?`) from **`1,357` directories and symlinks** across `system` (`rootfs`), `system_ext`, and `product` (plus `init.miui.cust.rc` & `init.miui.opconfig.rc` lacked xattrs). Under SELinux `Enforcing`, `init` failed before `adbd` could stay up.
   - **Verified Fix Applied:** Stripped `.DS_Store`/`res/.DS_Store` from `Settings.apk` & `MiuiSystemUI.apk`, re-aligned and re-signed both, restored all `1,357` missing `security.selinux` xattrs from `g4_build` onto `g4_1_build` (plus `u:object_r:system_file:s0` on `init.miui.cust.rc` & `init.miui.opconfig.rc`; audited **0** missing xattrs across all 3 trees excluding char-like placeholder `/dev/null` which also had `Xattr size: 0` in working Gate 3), repacked all 3 EROFS images, and confirmed `Xattr size: 16` on `/` of all 3 images via `dump.erofs -S`.

### Root Causes Found on Gate 4 Live Testing & Smali/XML Inspection
1. **`CustFeatureResolveHelper` (`NullPointerException` in `PeriodicCleanerService`):** Returning `null` on missing string-array features broke `PeriodicCleanerService.sCleanWhiteList.addAll(sExtraWhiteList)` during boot; restored `Collections.emptyList()` fallback while keeping `/product/opcust` & `/product/etc/cust_features` paths (since `preferred_network_type_list_for_fiveg_device` is now provided directly in `cust_features.xml` & `in/cust_features.xml`).
2. **`MiPermissionManagerServiceImpl` & `AppIdPermissionPolicy` & `ComputerEngine`:** Restored `v5 = ":"` before `partAllowlist` lookup in `canJoinSharedUserId`, added `cmf_port` (`8E:57:...`) signature permission grant in `AppIdPermissionPolicy.shouldGrantPermissionBySignature` (`com.android.settings`, `com.android.systemui`), and added `isCmfPortMiuiPair` in `ComputerEngine.checkSignaturesInternal` (`SIGNATURE_MATCH` for `(cmf_port, MIUI_platform)` pairs).
2. **Refresh Rate Option A (Default Dynamic + Custom 120 Hz locked at 120 Hz):** `MISettings` already sets `is_smart_fps=1` for Default and `is_smart_fps=0` + `miui_refresh_rate=120` for Custom 120 Hz, but `DisplayModeDirectorImpl.getMiuiRefreshRateRange()` always built `RefreshRateRange(0f, miuiRefreshRate)`, allowing idle drops to 60 Hz, and `registerMiuiContentObserver` / `updateMiuiRefreshRateEnhance` did not observe `"is_smart_fps"`.
3. **AOD "Always on" option missing & no Fullscreen AOD:** `Tetris.xml` inherited `is_video_screen=true` & `is_only_support_keycode_goto=true` from `malachite` (hiding the "Always on" radio button in `MIUIAod` and forcing wake-by-key-only), lacked `support_aod_fullscreen=true`, and `CmfSystemUIResOverlay` lacked `config_support_aod_feature_for_device=true`.
4. **Fingerprint enrollment not advancing on optical UDFPS:** Nothing's AIDL HAL (`vendor.nothing.hardware.biometrics.fingerprint-service`) waits for `IFingerprintService.onPointerDown` + `onUdfpsUiEvent(2)` (`ISession.onUiReady()`), whereas `MiuiSystemUI`'s `MiuiGxzwIconView` only notified MIUI's legacy FOD stack and `product/etc/build.prop` lacked `ro.hardware.fp.fod.location=447,2016`.
5. **Face unlock enrollment stuck before checkmark/Done UI:** `NewMultiFaceEnrollFragment.initProgressView()` skipped attaching the completion `AnimatorListener` (`$15`) onto the first ring `circle_0` (`miui_face_input_progress_0`), so `startFinishAnim()` never fired `mHandler.sendEmptyMessageDelayed(4, 1500)`.

### Changes in This Build (`/work/g4_1_build` -> `out/gate4_1/`)
1. **`system/system/framework/services.jar`:** Exempted `p0.isSystem()` re-signed `com.android.settings` and `com.android.systemui` in `PackageManagerServiceUtils.verifySignatures()`, granted signature permissions for those `cmf_port`-signed system packages in `AppIdPermissionPolicy.shouldGrantPermissionBySignature()`, and matched `(cmf_port, MIUI_platform)` pairs in `ComputerEngine.checkSignaturesInternal()`.
2. **`system_ext/framework/miui-services.jar`:**
   - `CustFeatureResolveHelper.smali`: Updated default paths to `/product/opcust` & `/product/etc/cust_features` (keeping `Collections.emptyList()` fallback so `PeriodicCleanerService.sCleanWhiteList.addAll` stays non-null).
   - `MiPermissionManagerServiceImpl.smali`: Allowed `com.android.settings` and `com.android.systemui` signed with `cmf_port` (`8E:57:...`) to join `android.uid.system`/`android.uid.systemui`, preserving `v5 = ":"` for `partAllowlist` lookups.
   - `DisplayModeDirectorImpl.smali`: Registered and handled `Settings.System` `"is_smart_fps"` observer; locked `RefreshRateRange(miuiRefreshRate, miuiRefreshRate)` when `is_smart_fps == 0` and `miuiRefreshRate >= 120.0f` while keeping Default dynamic (`0f`).
3. **`system_ext/priv-app/Settings/Settings.apk` (`NewMultiFaceEnrollFragment.smali`, re-signed with `cmf_port.p12`):** Attached `NewMultiFaceEnrollFragment$15` animator listener to `circle_0` in `initProgressView()`.
4. **`system_ext/priv-app/MiuiSystemUI/MiuiSystemUI.apk` (`UdfpsController$UdfpsOverlayController.smali` & `MiuiGxzwIconView.smali`, re-signed with `cmf_port.p12`):** Captured active `requestId`/`sensorId` from `showUdfpsOverlay`/`hideUdfpsOverlay` and bridged `onTouchDown()` / `onTouchUp()` via `notifyAidlFodPointer(Z)` (`FingerprintManager.onPointerDown`, `onUdfpsUiEvent(2, ...)`, `onPointerUp`).
5. **`system_ext/etc/selinux/{system_ext_mac_permissions.xml,system_ext_property_contexts}`:** Mapped `cmf_port` DER certificate to `seinfo=platform` and mapped `ro.hardware.fp.fod.location` to `exported_system_prop` (`486` entries, no duplicates).
6. **`product/` configs & overlay:**
   - `product/overlay/CmfSystemUIResOverlay.apk`: Added `config_support_aod_feature_for_device=true`.
   - `product/etc/device_features/Tetris.xml`: Set `is_video_screen=false`, `is_only_support_keycode_goto=false`, added `support_aod_fullscreen=true`.
   - `product/etc/cust_features/{cust_features.xml,in/cust_features.xml}`: Added `preferred_network_type_list_for_fiveg_device` (`33, 9, 0, 1`).
   - `product/etc/build.prop`: Added `ro.hardware.fp.fod.location=447,2016`.
7. **Cleaned stale ART/fsverity artifacts:** Removed `.odex`/`.vdex`/`.art`/`.prof`/`.fsv_meta` for the 4 modified JARs/APKs (`services.*`, `miui-services.*`, `Settings/oat`, `MiuiSystemUI/{oat,MiuiSystemUI.apk.prof}`).
8. **Offline verification:**
   - All 5 XMLs (`Tetris.xml`, `cust_features.xml`, `in/cust_features.xml`, `system_ext_mac_permissions.xml`, `plat_mac_permissions.xml`) and `system_ext_property_contexts` (`486` entries) validated cleanly.
   - Android 17 `chroot /system/bin/secilc -N -m -M true -G -c 30` compiled `g4_1_build` (`plat + system_ext + product` + `nos5` `vendor`) cleanly (`exit=0`, `1.6M` `sepolicy`).
   - Repacked with `mkfs.erofs 1.9.4` (`-b 4096 -zlz4 -T 1230768000`) & passed `fsck.erofs` + `dump.erofs -S` UID/perm/xattr checks.

### Outputs (`out/gate4_1/`, SHA-256 in `out/gate4_1/SHA256SUMS.txt`)
- `out/gate4_1/system.img` (`1,038,512,128` B)
- `out/gate4_1/system_ext.img` (`1,066,946,560` B)
- `out/gate4_1/product.img` (`5,018,824,704` B)
- **Total slot `_a` logical size (with `nos5` `vendor`/`odm`/`*_dlkm` + `system_dlkm`):** `8,585,027,584` B (`7.995 GiB`) vs `9,663,676,416` B (`9.000 GiB`) `super` (`~1,028.7 MiB` headroom).

### Flash Instructions (`out/gate4_1/flash_gate4_1.sh` — Preserves `userdata`)
1. Reboot to `fastbootd`, delete/create `system_a` (`1038512128`), `system_ext_a` (`1066946560`), and `product_a` (`5018824704`), flash all 3 Gate 4.1 images, verify active slot `a`, and reboot.

### Rollback Step
1. Reboot to `fastbootd`, restore `out/gate3/system.img` (`1044688896`), `out/gate4/system_ext.img` (`1080709120`), and `out/gate4/product.img` (`5018820608`), then reboot.

---

## Gate 4: Hardware Overlays, Navigation/Recents, 5G/4G Network UI, Refresh Rate, AOD, FOD & Camera Speed — `2026-12-25`

### Status
- **Gate 4 FLASHED & BOOTED (`2026-12-25`):** Flashed `system_ext_a` and `product_a` via `out/gate4/flash_gate4.sh` (`userdata` preserved). Booted cleanly (`sys.boot_completed=1`, SELinux `Enforcing`, zero crash-buffer entries).
- **Live ADB verification passed:**
  - `ro.miui.product.home=com.miui.home`, `LauncherProxyService` `isConnected=true` / `mBound=true`, `mRecentsComponent=com.miui.home/com.miui.home.recents.RecentsActivity`, `[x] android.miui.home.launcher.res`.
  - `[x] com.cmf.tetris.overlay.framework`, `[x] com.cmf.tetris.overlay.systemui`, `[x] com.cmf.tetris.overlay.telephony`.
  - `ro.vendor.radio.5g=3`, `ro.vendor.fps.switch.default=true`, `ro.vendor.idle_fps=60`, `ro.vendor.smart_dfps.enable=true`, `ro.hardware.fp.fod=true`, `persist.vendor.sys.fp.vendor=goodix_fod`, `persist.vendor.sys.fp.fod.location.X_Y=447,2016`.
  - `dumpsys display`: 11-point Nothing brightness LUT (`2.32..1200.0` nits, `hbmMax=0.6`), `60.0` / `120.00001` Hz modes, `mDefaultPeakRefreshRate=121.0`.
- **Awaiting user hardware confirmation:** calls/VoLTE/5G-4G UI, 60/120/Auto Hz switcher, Home/Recents gestures, FOD enrollment/unlock, AOD display, and Open Camera launch speed.

### Root Causes Found in Gate 3 Live Logs & Smali/XML Inspection
1. **Refresh rate stuck at 120 Hz + no 60/120/Auto menu:** `FeatureParser` looks for `/product/etc/device_features/Tetris.xml` (only `malachite.xml` existed), AND `init` dropped `ro.vendor.fps.switch.default`, `ro.vendor.fps.switch.thermal`, `ro.vendor.idle_fps`, `ro.vendor.smart_dfps.enable` because unmapped `ro.vendor.*` matched `vendor_default_prop` in `plat_property_contexts`.
2. **4G/5G Preferred Network Type & 5G switch hidden:** `MiuiFrameworkTelephonyResOverlay.apk` (`priority=1000`) sets `<bool name="config_is_hide_fiveg_and_network">true</bool>` (checked by `FeatureConfiguration` -> `TelephonyManagerEx.isHideFiveGAndNetwork()` -> `FiveGUtils`), AND `ro.vendor.radio.5g=3` was dropped as `vendor_default_prop`.
3. **Home/Recents gesture & 3-button Home/Recents broken:** `system_ext/etc/init/init.miui.ext.rc` only sets `ro.miui.product.home="com.miui.home"` for `POCO|Redmi|Xiaomi`, not `ro.product.brand=Nothing`. Without it, `MiuiHomeLauncherResOverlay.apk` never loaded, `config_recentsComponentName` resolved missing `com.android.launcher3`, `LauncherProxyService` stayed `proxy=null`, and `GestureStubHome` stayed `<none>`.
4. **AOD horizontal green lines / black screen & display brightness LUT mismatch:** `/product/etc/displayconfig/display_id_4627039422300187648.xml` overrode Nothing's calibrated vendor XML with `malachite`'s 4-point curve (`hbmMax=0.499951`); `AospFrameworkResOverlay` disabled `config_dozeAlwaysOnEnabled`, `MiuiSystemUI` had `doze_display_state_supported=false`, `Tetris.xml` (`support_aod=true`) was missing, and `DisplayPowerController` drove DOZE at `56.05 nits` (`FallbackBrightnessStrategy`).
5. **Fingerprint missing in Settings & FOD:** `FingerprintServiceStubImpl` & `MiuiGxzwUtils` require `ro.hardware.fp.fod=true`, `persist.vendor.sys.fp.vendor=goodix_fod`, and `persist.vendor.sys.fp.fod.location.X_Y` / `width_height` (`447,2016` and `186,186` for CMF optical UDFPS `540|2109|93`). Nothing's AIDL HAL (`vendor.nothing.hardware.biometrics.fingerprint-service`) already implements `onPointerDown` / `onUiReady` / HBM control.
6. **Open Camera 5.17 s viewfinder delay (`5172 ms` `ICameraService` stall):** 24× `avc: denied { find }` from `cameraserver` on `mtk_hal_atms_service` (`IATMs/default`), plus `vendor_default_prop` & `vendor_turbosched_prop` read denials (`cameraserver`, `audioserver`, `mediaserver`, `system_server`).

### Changes in This Build (`/work/g4_build` -> `out/gate4/`, `system` unchanged)
1. **`product/etc/device_features/Tetris.xml`:** Copied from `malachite.xml` with `support_ir=false` (CMF Phone 1 has no IR blaster; keeps `fpsList=[120,60]`, `support_max_fps=120`, `support_smart_fps=true`, `smart_fps_value=120`, `support_aod=true`, `fod_solution=3`, `support_nfc=false`, `battery_capacity_typ=5000`).
2. **`product/etc/displayconfig/display_id_4627039422300187648.xml`:** Replaced with Nothing CMF stock 11-point brightness/HBM curve (`2.0..1200.0` nits, HBM `0.6` @ `7500.0` lux) + `ambientLightHorizonLong=3000`, `ambientLightHorizonShort=1000`.
3. **3 signed static RRO overlays added to `product/overlay/` (`priority=1100`, built with `aapt2`, `zipalign`, `apksigner`):**
   - `CmfFrameworkResOverlay.apk` (`targetPackage=android`): `config_dozeAlwaysOnDisplayAvailable=true`, `config_dozeAlwaysOnEnabled=true`, `config_dozeAfterScreenOffByDefault=true`, `config_powerDecoupleAutoSuspendModeFromDisplay=true`, `config_powerDecoupleInteractiveModeFromDisplay=true`, `config_screenBrightnessDoze=5`, `config_screenBrightnessDozeFloat=0.01`, `config_screenBrightnessDimFloat=0.01`, `config_screenBrightnessSettingDefaultFloat=0.1`, `config_defaultPeakRefreshRate=121`, `config_defaultRefreshRate=121`, `config_recentsComponentName=com.miui.home/com.miui.home.recents.RecentsActivity`.
   - `CmfSystemUIResOverlay.apk` (`targetPackage=com.android.systemui`): `doze_display_state_supported=true`, `doze_suspend_display_state_supported=false`.
   - `CmfTelephonyResOverlay.apk` (`targetPackage=com.miui.rom`): `config_is_hide_fiveg_and_network=false`.
4. **`product/etc/build.prop`:** Added `ro.hardware.fp.fod=true`, `ro.hardware.fp.fod.touch.ctl.version=2.0`, `persist.vendor.sys.fp.vendor=goodix_fod`, `persist.vendor.sys.fp.fod.location.X_Y=447,2016`, `persist.vendor.sys.fp.fod.size.width_height=186,186`.
5. **`system_ext/etc/init/init.miui.ext.rc`:** Added `on init && property:ro.product.brand=Nothing` → `setprop ro.miui.product.home "com.miui.home"`.
6. **`system_ext/etc/selinux/system_ext_property_contexts`:** Mapped `ro.vendor.radio.5g`, `ro.vendor.radio.features_common`, `ro.vendor.fps.`, `ro.vendor.idle_fps`, `ro.vendor.smart_dfps.enable`, `ro.vendor.display.touch.idle.enable`, `ro.hardware.fp.fod`, `ro.hardware.fp.fod.touch.ctl.version`, `persist.vendor.sys.fp.vendor`, and `persist.vendor.sys.fp.fod.` to `exported_system_prop`.
7. **`system_ext/etc/selinux/system_ext_sepolicy.cil`:** Added `(typeattributeset hal_mtk_atms_client (cameraserver))`, `mtk_hal_atms_service` / `hal_mtk_atms_server` binder+fd rules, `vendor_default_prop` read rules (`cameraserver`, `audioserver`, `mediaserver`, `system_server`), `cameraserver` → `vendor_turbosched_prop` read, and `platform_app`/`untrusted_app` → `vendor_nt_display_prop` read.
8. **Offline verification:**
   - Android 17 `chroot /system/bin/secilc -N -m -M true -G -c 30` compiled `g4_build` (`plat + system_ext + product` + `nos5` `vendor`) cleanly (`exit=0`, `1,674,845` B).
   - Repacked with `mkfs.erofs 1.9.4` (`-b 4096 -zlz4 -T 1230768000`) & verified with `fsck.erofs`.

### Outputs (`out/gate4/`, SHA-256 in `out/gate4/SHA256SUMS.txt`)
- `out/gate4/system_ext.img` (`794002c9c9df...`, `1,080,709,120` B)
- `out/gate4/product.img` (`4f0c1ea4ca90...`, `5,018,820,608` B)
- **Total slot `_a` logical size (with `out/gate3/system.img` + `nos5` `vendor`/`odm`/`*_dlkm`):** `8,604,962,816` B (`8.014 GiB`) vs `9,663,676,416` B (`9.000 GiB`) `super` (`~1,009.7 MiB` headroom).

### Flash Instructions (`out/gate4/flash_gate4.sh` — Preserves `userdata`)
1. Reboot to `fastbootd`, resize/flash `system_ext_a` and `product_a`, verify active slot `a`, and reboot.

### Rollback Step
1. Reboot to `fastbootd`, delete/create `system_ext_a` (`1080709120`) and `product_a` (`5018791936`), and flash `out/gate3/system_ext.img` and `out/gate3/product.img`.

---

## Gate 3: Unmodified Global Base (`redmi_global` `OS4.0.2.0.XOOMIXM`) — `2026-12-25`

### Status
- **Gate 3 PASSED (`2026-12-25`):** Flashed cleanly via `out/gate3/flash_gate3.sh`, showed Xiaomi HyperOS boot logo, and booted directly to HyperOS 4 Setup Wizard on first attempt.

### Inputs (unmodified, SHA-256 recorded in `out/gate3/SHA256SUMS.txt`)
- `work/gate1/redmi_global/system.img` (`2b3812d9d455...`, `956,366,848` B)
- `work/gate1/redmi_global/system_ext.img` (`973f0fa3b785...`, `1,034,727,424` B)
- `work/gate1/redmi_global/product.img` (`6cd7ff25ddc6...`, `3,771,326,464` B)
- `work/gate1/redmi_global/mi_ext.img` (`3bd7b82f6f6f...`, `1,165,258,752` B)
- Kept unmodified on device (`Tetris-C5.0` / `nos5`): `boot`, `init_boot`, `vendor_boot`, `dtbo`, `vendor`, `vendor_dlkm`, `odm`, `odm_dlkm`, `system_dlkm`, `vbmeta` (`0x2`), `vbmeta_system` (`0x2`), `vbmeta_vendor` (`0x2`).

### Changes in This Build (Boot-Only, No Visual Changes)
1. **Merged `mi_ext` into `system`, `system_ext`, and `product`** (because `vendor_boot/first_stage_ramdisk/fstab.mt6878` does not mount `mi_ext`; 0 file collisions):
   - `mi_ext/system/*` → `system/system/`
   - `mi_ext/system_ext/*` → `system_ext/`
   - `mi_ext/product/*` → `product/`
   - Merged 36 unique properties from `mi_ext/etc/build.prop` into `product/etc/build.prop` (excluding `ro.vendor.build.ab_ota_partitions`).
   - Copied `mi_ext/etc/init/clinetid_rsa_terr_gio3_1230.rc` and `init.miui.google_revenue_share_v4_tier2.rc` into `product/etc/init/`; omitted `init.miui.mi_ext.rc` (overlayfs mounts for `/mnt/vendor/mi_ext`).
2. **Avoided missing-partition boot stalls:** Added `0.1`s timeout to `wait ${ro.miui.block_device_path}/opconfig` (`product/etc/init/init.miui.opconfig.rc`) and `wait ${ro.miui.block_device_path}/cust` (`system_ext/etc/init/init.miui.cust.rc`).
3. **Offline verification:**
   - `chroot /work/g3_build/system /system/bin/secilc -m -M true -G -N -c 30` compiled `plat_sepolicy.cil` + `34.0` mappings + `system_ext_sepolicy.cil` + `product_sepolicy.cil` + `nos5` `plat_pub_versioned.cil` + `vendor_sepolicy.cil` cleanly.
   - Repacked with `mkfs.erofs 1.9.4` (`-b 4096 -zlz4 -T 1230768000` + original UUIDs), preserving Linux `uid`/`gid`/mode/symlinks and `security.selinux` xattrs.

### Outputs (`out/gate3/`, SHA-256 in `out/gate3/SHA256SUMS.txt`)
- `out/gate3/system.img` (`880964f76dc6...`, `1,044,688,896` B)
- `out/gate3/system_ext.img` (`97fcb749740e...`, `1,080,709,120` B)
- `out/gate3/product.img` (`ea10ef5a499d...`, `5,018,791,936` B)
- **Total slot `_a` logical size (with `nos5` `vendor`/`odm`/`*_dlkm`):** `8,604,934,144` B (`8.014 GiB`) vs `9,663,676,416` B (`9.000 GiB`) `super` (`1,009.7 MiB` headroom).

### Flash Instructions (User Runs — Requires Data Wipe)
1. Back up any personal files on internal storage (`erase userdata` wipes everything).
2. Reboot to `fastbootd` (`adb reboot fastboot`) and verify `fastboot getvar is-userspace` == `yes` and `fastboot getvar current-slot` == `a`.
3. Delete leftover ColorOS `my_*` partitions and resize `system_a`/`system_ext_a`/`product_a`, flash the 3 Gate 3 images, erase `userdata`/`metadata` (in bootloader mode if `fastbootd` rejects `erase`), and reboot.

### Rollback Step
1. Reboot to `fastbootd` (`adb reboot fastboot` or `Volume Down + Power` → `fastboot reboot fastboot`).
2. Resize/flash `Tetris-C5.0-261203-1421-Official-by-TRS/{system,system_ext,product}.img` to `system_a`, `system_ext_a`, `product_a`, erase `userdata` + `metadata`, and reboot (or run `Tetris-C5.0-261203-1421-Official-by-TRS/Flash All Mac.sh`).
3. Last-resort recovery: flash `nothing_stock/` (`Tetris_B4.1-261028-1606`) + `nothing_stock/vbmeta*.img`.
