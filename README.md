# HyperOS 4 Port for CMF Phone 1 (`Tetris` / `A015`)

Full binary port of **Xiaomi HyperOS 4 (Android 17, SDK 37)** onto the **CMF Phone 1** (`Tetris` / `A015`, MediaTek Dimensity 7300 / `mt6878`), preserving the Nothing OS 5 (`Tetris-C5.0`) vendor, kernel, ODM, and boot chain.

> **Disclaimer:** Do **NOT** re-lock the bootloader on this ROM. Back up your personal data and NV partitions (`nvram`, `nvdata`, `nvcfg`, `protect1`, `protect2`, `persist`) before flashing. This repository contains **no** proprietary ROM images, `.apk`/`.jar` binaries, signing keys, or SuperKeys.

---

## How to Flash (GitHub Releases)

Because GitHub Releases caps individual assets at `2 GiB`, the public ROM zip is split into **4 chunks** (`HyperOS4_CMF_v1.0_Public.zip.000`–`.003`). It ships **stock unrooted `boot_stock.img`** (never a personal SuperKey-patched boot image) plus the **FolkPatch `115478` APK**.

### 1. Download & Reassemble
Download all `HyperOS4_CMF_v1.0_Public.zip.*` parts from the [**`v1.0-gate7.20` Release**](https://github.com/maximumchar/HyperOS4_CMF/releases/tag/v1.0-gate7.20) into one folder, then merge:
- **macOS / Linux:**
  ```bash
  cat HyperOS4_CMF_v1.0_Public.zip.* > HyperOS4_CMF_v1.0_Public.zip
  unzip HyperOS4_CMF_v1.0_Public.zip
  cd HyperOS4_CMF_v1.0
  ```
- **Windows (CMD):**
  ```bat
  copy /b HyperOS4_CMF_v1.0_Public.zip.000+HyperOS4_CMF_v1.0_Public.zip.001+HyperOS4_CMF_v1.0_Public.zip.002+HyperOS4_CMF_v1.0_Public.zip.003 HyperOS4_CMF_v1.0_Public.zip
  ```
  Right-click → **Extract All**.

### 2. Flash
1. Ensure your CMF Phone 1 bootloader is **unlocked** and `adb`/`fastboot` (Android `platform-tools`) are in `PATH`.
2. Boot into **bootloader fastboot mode**: `adb reboot bootloader` (or hold Power + Volume Down).
3. Run:
   - **macOS / Linux:** `./flash_mac_linux.sh`
     - Optional flags: `--keep-data` (dirty flash), `--with-firmware` (recommended if coming from older Nothing OS 2.6/3.x — excludes `preloader`), `--skip-verify`, `--no-reboot`.
   - **Windows:** `flash_windows.bat`
4. Scripts automatically run `fastboot snapshot-update cancel`, delete stale `-cow` snapshots, shrink unused slot `_b` / `_a` partitions to `0`, use `resize-logical-partition` first (falling back to `create-logical-partition`), enforce `set-active=a`, and **never** touch `preloader`, `nvram`, `nvdata`, `nvcfg`, `protect1`, `protect2`, or `persist`.
5. First boot takes ~1–2 minutes (`speed-profile` dexopt). **Do NOT re-lock the bootloader.**

### 3. Optional Root (FolkPatch `115478`)
1. Install `apks/FolkPatch_115478_93ffffc9_on_main-release.apk`.
2. Copy `images/boot_stock.img` to your phone, patch it inside **FolkPatch** with your own SuperKey, and flash the patched image to `boot_a` via `fastboot flash boot_a <patched.img>`.

> **Looking for just the Nothing Camera port for another CMF Phone 1 custom ROM?**
> Grab the standalone Magisk / KernelSU / APatch / FolkPatch root module from its dedicated repository: [**`maximumchar/NTCamera-CMF-Phone1`**](https://github.com/maximumchar/NTCamera-CMF-Phone1) ([**`v1.0` Release**](https://github.com/maximumchar/NTCamera-CMF-Phone1/releases/tag/v1.0)).

---

## Active Final Build (`Gate 7.20`, slot `_a`, SELinux `Enforcing`)

| Partition | Source / Build | Size (bytes) | SHA-256 |
|---|---|---:|---|
| `system_a` | **Gate 7.19** (`malachite` `OS4.0.2.0` + SCP guard + `RichtapBridge` + S2 AOD clamp + `speed-profile` + `aux.packagelist`) | `990,482,432` | `d3a7da7d1103545eccc5734247d4729798c92dcb512796dd067f8e60b8ea4800` |
| `system_ext_a` | **Gate 7.20** (`FOD7b` + `120 Hz` PowerKeeper overrides + `NTCamera` Gate 7.20 + `Settings.apk` + `Hosfx` v2.1) | `1,078,210,560` | `0e11d4c61db7fb2c20f7d1bdc548b3c5c100cdf148363197159e773f79426a90` |
| `product_a` | **Gate 7.16** (Global Theme Manager `3.4.1.34-global` + `MIUISystemUIPlugin` + role/perm defaults + `pandora` visuals) | `3,616,980,992` | `537a15c5c94740229141c1c49f59bf083808f452c60a65548aba7a8f439d1e3b` |
| `vendor_a`, `vendor_dlkm_a`, `odm_a`, `odm_dlkm_a`, `system_dlkm_a`, `vendor_boot_a`, `dtbo_a`, `init_boot_a`, `vbmeta*` | **Nothing OS 5** (`Tetris-C5.0-261203-1421-Official-by-TRS`) | — | verified in `SHA256SUMS.txt` |
| `boot_a` (public release) | **Stock unrooted** (`6.1.162-android14-11`) — patch inside bundled **FolkPatch `115478`** APK if you want root | `67,108,864` | `2d4247313e8442fefe19ec0f51c0d60ce25addcec38eef096eab7226e54a4711` |

Total logical size inside `9.000 GiB` `super` (`nothing_dynamic_partitions_a` max `8.996 GiB`): **`7,146,418,176 B` (`6.656 GiB`)** — `2.340 GiB` headroom.

---

## ROMs & Sources Used

| Role | Build / Codename | Version |
|---|---|---|
| Vendor, kernel, ODM, boot, optional firmware | Nothing OS 5 CMF Phone 1 port (`Tetris-C5.0-261203-1421-Official-by-TRS`) | Android 17 vendor base, kernel `6.1.162-android14-11-g65896c4edca1-ab15242664` |
| Primary HyperOS 4 base (`system`, `system_ext`, `product`) | Redmi Note 14 Pro 5G Global (`malachite`) | `OS4.0.2.0.XOOMIXM` |
| Dialer / Contacts / InCallUI donor | Redmi Note 14 Pro 5G China (`malachite`) | `OS4.0.3.0.XOOCNXM` |
| Flagship display/HDR flags & diffs | Xiaomi 17T Pro China (`warhol`) | `OS4.0.6.0.XPSCNXM` |
| Privacy / telemetry stripping & `SafetyCenterMiuiOverlay` | Xiaomi 17T Pro EEA (`warhol`) | `OS4.0.1.0.XPSEUXM` |
| Flagship wallpapers, font, `MediaViewer`, boot animation | Xiaomi 17 Pro China (`pandora`) | `OS4.0.10.0.XBLCNXM` |
| Reference port diff (Gate 2) | ColorOS 17 port for CMF Phone 1 (`CMF-ColorOS17`) | Reference only |

---

## What Works

- **Boot & Core OS:** Boots cleanly with **SELinux `Enforcing`**, zero crash-buffer errors, `speed-profile` first-boot dexopt, and `120 Hz` default.
- **Calls, 5G Data, SMS, Wi-Fi, Bluetooth:** `Jio True5G NR_SA` voice + data (`LyraSdkSpp` preserved), Xiaomi Dialer/Contacts/InCallUI (English UI, liquid-glass dialpad, `DIALER` default baked in via `CmfRoleDefaultsOverlay`), `MiuiMmsGlobal` (English UI, no region block, `SMS` default baked in).
- **Audio & Sensors:** Speaker, earpiece, microphone (calls + Recorder), ringtone, ringback, proximity (`ltr569_ps`), auto-brightness (`ltr569_als`), auto-rotate (`icm4n607_acc`).
- **Linear Haptics (Native, Zero-Root):** `RichtapBridge` in `services.jar` driving CMF Phone 1's real calibrated **`ICS RT6010` AAC Richtap LRA** (`f0=2318`, `/dev/aac_richtap`).
- **Optical Under-Display Fingerprint (`FOD7b`):** Enrollment, unlock, direct screen-off unlock (`scanCode=249` hook), `FingerDisplay` (`0x10006`) low-power SCP wake-on-move ring, Nothing brightness-adaptive dim curve (`0.93f→0.15f`), `240 ms` flash-free dismiss, **no** stuck lockscreen light, and **no** Control Center dim bug.
- **Always-On Display (AOD):** Both **Fullscreen AOD** and **Standard AOD** themes (no 10 s green/black bar artifact).
- **Control Center, Volume Bar & Visuals:** Live HyperOS 4 Control Center + Volume Bar (`MIUISystemUIPlugin`, `miBlurOpen=true`), `advanced_visual_release=6`, `computility=6/V2=4`, Soft Light Glass / blur, Stacked Recents, double-tap to lock, `pandora` dynamic wallpapers (`ai_wallpaper/os3_dynamics`, `00_CMFdynamic`, `03_SoftLight`, `enable_video_depth`), `MILanProVF.mtz` variable font, Widgets (`com.mi.globalminusscreen`).
- **Refresh Rate (`120 Hz`):** Gate 4.2b `[120, 120]` lock + PowerKeeper `60 → 120 Hz` override in `miui-services.jar` for `incallui`, `dialer`, `soundrecorder`, `deskclock`, `calendar`, `maps`, `scanner`, `downloads`, `cleaner`, `player`, and `com.nothing.camera`.
- **Nothing Camera (`NTCamera` `16.1.00.93.20` — Gate 7.20):** Photo (`4096×3072` full-res saved in ~1.5 s with valid EXIF), **Portrait** (dual-camera `[0, 2]` bokeh, ~2.8 s), **50 MP**, **Motion Photo**, **Watermark**, **Video (`1080p60`)**, and edge-to-edge Home swipe gesture. *(Also available standalone at [`NTCamera-CMF-Phone1`](https://github.com/maximumchar/NTCamera-CMF-Phone1).)*
- **Theme Manager & Personalization:** Global Theme Manager **`3.4.1.34-global`** (`vc=3040134`, prevents `com.xiaomi.discover` downgrade), working `Settings → Personalization` (`WallpaperSettingsActivity`) and `Settings → Apps → Special access → Install unknown apps`.
- **Sound Effects / Dirac DSP (`Hosfx` v2.1):** **Settings → Sound & vibration → Sound effects** launches `com.cmf.hosfx/.AudioEffectsActivity` controlling Nothing's real `libdiraceffect_NT.so` Dirac DSP (`MUSIC`/`MOVIE`/`GAME`/`SPEECH`) + 5-band EQ + Bass Boost + Surround. Unrooted `Hosfx` v2.1 includes **36 feature toggles** (`WRITE_SECURE_SETTINGS` granted natively). Source in [`hosfx/`](./hosfx/).
- **Privacy & Debloat:** Stripped 124 tracking/revenue-share props, 2 tracking `.rc` files, 26+ telemetry/ad/bloat APKs (`MSA-Global`, `AnalyticsCore`, `MiSightService`, `DebugLoggerUI`, `GoogleFeedback`, Wallpaper Carousel, Mi Glance, etc.), plus Google Dialer / Messages / Contacts.
- **Optional Root:** Verified working with **FolkPatch `115478`** (`KernelPatch 0.14.0 / 0xe00`).

---

## What Doesn't Work / Intentionally Excluded

| Item | Reason |
|---|---|
| **`MiuiCamera`** | Requires missing Xiaomi `mivi` / `campostproc` vendor HALs; removed in Gate 6.5. Use ported **`NTCamera`** (included) or Open Camera / GCam. |
| **CN `MIUIThemeManager` / Super Icons** | `com.xiaomi.discover` auto-overwrote CN `11.6.0.0` (`vc=11600`) with Global `2.15.5.46-global` (`vc=2150546`); restored Global `3.4.1.34-global` (`vc=3040134`) in Gate 7.16 for stability. |
| **Voice Match ("Hey Google")** | Deliberately disabled (`SoundTriggerMiddlewareImpl` returns `[]`) because calling `START_RECOGNITION` on `1c400000.scp` crash-loops the entire SCP coprocessor on `mt6878`, killing audio & sensors. |
| **Super Wallpapers** | Zero `MiuiSuperWallpaper*` APKs ship in any donor ROM (`redmi_global`, `xiaomi17tpro_cn/eea`, `pandora`); Xiaomi serves them via CN Theme Store. |
| **CN Personal Assistant / `MIUIBestPhotos`** | `MIUIPersonalAssistantPhoneOS4` has 4,189 CJK strings + Mi Glance; `MIUIBestPhotos` (`找机位`) is CN-only Baidu Maps. Both excluded for clean English UI. |
| **Hardware-absent toggles** | DC dimming (`hide_flicker_backlight=true`), manual brightness boost, Dolby Vision, spatial audio HAL (not present on CMF Phone 1). |
| **Bootloader re-locking** | Impossible on modified system partitions / disabled AVB — **do not re-lock**. |
| **Weather app warm reopen (`~513 ms`)** | Upstream Flutter Impeller (Vulkan) engine behavior, not a port bug. |

---

## All Changes Made (Summary)

### `system_a` (`services.jar` & `build.prop`)
- **AOD clamp (S2):** Clamped `STATE_DOZE_SUSPEND (4) → STATE_DOZE (3)` with `0.0314f` floor in both `PowerManagerService.setDozeOverrideFromDreamManagerInternal` overloads.
- **Native Richtap haptics (Gate 7.10):** Added `com.android.server.vibrator.RichtapBridge` inside `VintfHalVibrator$DefaultHalVibrator` talking directly to `IVibrator/default.getExtension()` → `IRichtapVibrator` (`RT6010`).
- **SCP crash-loop guard (Gate 7.12):** Short-circuited `SoundTriggerMiddlewareImpl.<init>` to return empty `mModules = new SoundTriggerModule[0]`.
- **Wipe-proof defaults (Gate 7.14):** `pm.dexopt.first-boot` & `post-boot` changed `verify → speed-profile`.
- **Aux camera list (Gate 7.19):** Appended `,com.nothing.camera` to `vendor.camera.aux.packagelist`.

### `system_ext_a` (`MiuiSystemUI.apk`, `Settings.apk`, `miui-services.jar`, `NTCamera.apk`, `Hosfx`, SELinux)
- **`MiuiSystemUI.apk` (`cmf_port2.p12`):** `FOD2–FOD7b` (`NTFingerprintDimLayer` + HBM bridge, `0.93f→0.15f` dim curve, `240 ms` dismiss, `FingerDisplay` `0x10006`, `scanCode=249` screen-off unlock guarded against key-repeat/detached windows/lockscreen Control Center, `AidlUiReadyRunnable` guard with package-private `sPendingUiReadyRunnable`).
- **`miui-services.jar`:** Gate 4.2b `[120, 120]` lock on `is_smart_fps=0`; Gate 7.13/7.15/7.18 `RefreshRatePolicy.isHighFpsCallApp()` PowerKeeper `60 → 120 Hz` override for 12 UI apps + `com.nothing.camera`.
- **`Settings.apk` (`cmf_port2.p12`):** Face unlock completion animation (`NewMultiFaceEnrollFragment`); **Sound effects** redirected to `com.cmf.hosfx/.AudioEffectsActivity`; **all 321 non-signature `META-INF/*` entries preserved** (including `META-INF/services/*` coroutines dispatchers); reverted to `WallpaperSettingsActivity` for Global Theme Manager `3.4.1.34-global`.
- **`NTCamera.apk` (`cmf_port.p12`, `16.1.00.93.20`):** `classes8.dex` framework shims + `NtCameraCompat.finalizeOutputConfigurations`, `NavigationBarHelper` Home gesture fix, `libofflineproc_jni.so` + `libofflineproc_jni_aidl.so`, `nothing-hiddenapi-package-allowlist.xml`, `ExifOutputStream.writeTagValue()` empty-ASCII guard, `TrustedPartners.isTrustedApplication()` self-trust, `NcfBokehMode.configPhysicalCameraIdsByZoom()` bounds guard.
- **`Hosfx` v2.1 (`com.cmf.hosfx`):** Unrooted priv-app with `WRITE_SECURE_SETTINGS`, `MODIFY_DEFAULT_AUDIO_EFFECTS`, 36 toggles, Dirac DSP + 5-band EQ UI, `/metadata/hosfx/` bootloop guard (`45 s` / `5` failed boots).
- **SELinux & touch:** `sys.touch. u:object_r:system_prop:s0`, `TouchWakeUpFeatureManager` unconditional `sys.touch.{single,fod}_en.enable=1`, `cmf_port`/`cmf_port2` mapped to `seinfo=platform` in `system_ext_mac_permissions.xml`.

### `product_a` (Overlays, Apps, Flags, Debloat)
- **Static RROs (`priority=1100–1200`):** `CmfFrameworkResOverlay`, `CmfSystemUIResOverlay` (fixes Control Center blur override over `DevicesOverlay`), `CmfTelephonyResOverlay`, `CmfRoleDefaultsOverlay` (`DIALER=com.android.contacts`, `SMS=com.android.mms`).
- **Auto-granted wipe perms:** `etc/default-permissions/default-permissions-cmf.xml` (`InCallUI` runtime perms).
- **Apps:** Xiaomi Dialer/Contacts/InCallUI (`redmi_cn`), `MiuiMmsGlobal`, `MIUIThemeManagerGlobal` (`3.4.1.34-global`), `MIUISystemUIPlugin` (`u:object_r:system_file:s0`), `MIUIGlobalMinusScreenWidget` (Widgets), `MediaViewer`, promoted `MIUIScreenRecorder`/`MIMediaEditorGlobal`/`MIUIDeskClockGlobal` to `/product/app/`, restored `MIUISystemAppUpdater` + 12 user-requested utility APKs.
- **Flags & visuals:** `Tetris.xml` (`defaultFps=120`, `is_aod_need_grayscale=false`, `support_special_localized_aod_brightness=true`, `support_bluetooth_boost=true`, `warhol`/`pandora` display flags), `computility=6/V2=4`, `advanced_visual_release=6`, `pandora` wallpapers + `MILanProVF.mtz` + boot animation.

---

## Major Bugs Encountered & How They Were Fixed

| Bug | Root Cause | Fix |
|---|---|---|
| Gate 4.1 immediate bootloop | `cp -al` dropped `security.selinux` on 1,357 inodes (`Xattr size: 0`); `CustFeatureResolveHelper` returned `null` to `PeriodicCleanerService.sCleanWhiteList.addAll()` | Copied all xattrs, restored `Collections.emptyList()`, enforced full `follow_symlinks=False` xattr audit + `Xattr size: 16` check before every flash. |
| Invisible Control Center tile/slider borders (Gate 5d) | `malachite` `DevicesOverlay` (`priority=72`) forced `shade_screenshot_blur=true` & `force_shade_low_end_anim=true` → `miBlurOpen=false` | Overrode both to `false` in `CmfSystemUIResOverlay.apk` (`priority=75`). |
| Control Center & Volume bar reverted to A17 (Gate 7.14) | Restoring `MIUISystemUIPlugin.bak` without `--privileged` stripped `security.selinux` on 6 paths | Restored `u:object_r:system_file:s0`, full-tree xattr audit mandatory before every `mkfs.erofs`. |
| `mkfs.erofs 1.9.4` `--file-contexts` wiping xattrs (Gate 7.17) | Passing `--file-contexts` to `mkfs.erofs 1.9.4` yielded `Xattr size: 0` on `/` | Omitted `--file-contexts`, relied on verified inode xattrs + `dump.erofs -S` assertions. |
| Speaker, earpiece, mic, ringtone, proximity, auto-brightness, auto-rotate all died after wipe (Gate 7.12) | Google Voice Match ("Hey Google") calling `START_RECOGNITION` crashed `1c400000.scp` into infinite `SCP_RESET_WQ` loop | Disabled `SoundTriggerMiddlewareImpl` in `services.jar` (`new SoundTriggerModule[0]`). |
| Completely dead vibration (Gate 7.10) | HyperOS routed haptics to dummy `regulator-vibrator` instead of Nothing's `IRichtapVibrator` extension (`ICS RT6010`) | Wrote native `RichtapBridge` in `services.jar`. |
| AOD 10 s green/black bars (S2) | CMF panel rejects `STATE_DOZE_SUSPEND (4)` | Clamped `4 → 3` (`STATE_DOZE`) + `0.0314f` floor in `PowerManagerService`. |
| Stuck lockscreen HBM light + Control Center dim (`FOD6` / `FOD7b`) | `scanCode=249` key-repeat (`repeatCount=1`) set `NTFingerprintDimLayer` `alpha=1.0f` while detached; gesture monitor fired while lockscreen CC was open; `7.17` initial had `private static` `sPendingUiReadyRunnable` (`IllegalAccessError`) | 7-layer guard across `WindowRootView`, `MiuiGxzwManager`, `MiuiGxzwIconView`, `MiuiGxzwHightlightContainer`, `AidlUiReadyRunnable` (package-private field). |
| Settings *Install unknown apps* crash (Gate 7.15) | Repacking `Settings.apk` stripped all 321 non-signature `META-INF/*` entries (`META-INF/services/*` coroutines) | Restored all 321 entries; rule: always keep non-sig `META-INF/*`. |
| Xiaomi Dialer contact cards crashed (`READ_VOICEMAIL`) | Play Store `com.google.android.dialer` hijacked `DIALER` role after wipe (`GmsConfigOverlayComms` `priority=0`) | Added `CmfRoleDefaultsOverlay` (`priority=1200`) forcing `com.android.contacts` / `com.android.mms`. |
| Personalization broke repeatedly (Gate 7.16) | `com.xiaomi.discover` auto-updated CN `MIUIThemeManager` (`vc=11600`) with Global `2.15.5.46-global` (`vc=2150546`) | Restored Global `MIUIThemeManagerGlobal` `3.4.1.34-global` (`vc=3040134`) + matching `Settings.apk`. |
| In-call keypad / Clock / Calendar / `NTCamera` lag (Gate 7.13/7.15/7.18) | PowerKeeper `intl_default.list60` capped apps to `60 Hz` (dropped `NTCamera` to `20 Hz`!) + uncompiled DEX | AOT-compiled to `speed` + `RefreshRatePolicy.isHighFpsCallApp()` override to `120 Hz`. |
| `NTCamera` black viewfinder & broken Home gesture (S3–S3e) | Missing Nothing framework classes + A17 `Deferred config` check + `NavigationBarHelper` hiding nav bar | Added `classes8.dex` shims, hidden-API allowlist, `NtCameraCompat`, and `isGestureNavigationEnabled -> false`. |
| `NTCamera` Motion Photo crash, Portrait freeze & 100 s save timeout (Gate 7.19/7.20) | Missing `libofflineproc_jni*.so`, missing `com.nothing.camera` in `aux.packagelist`, `ExifOutputStream.writeTagValue:721` `ArrayIndexOutOfBoundsException` on empty ASCII tag, `TrustedPartners` `SecurityException` | Added both `.so` libs, appended `aux.packagelist`, guarded `ExifOutputStream`, self-trusted `com.nothing.camera`, bounds-checked `NcfBokehMode`. |

---

## Complete Gate Changelog

- **Gate 0–2:** Unlocked bootloader, backed up stock + NV partitions, inventoried dumps, diffed `CMF-ColorOS17` reference port against stock & NOS 5.
- **Gate 3:** Unmodified `malachite` `OS4.0.2.0` base booted cleanly on `Tetris-C5.0` vendor.
- **Gate 4 (`4.0–4.2b`):** Hardware overlays, 11-point brightness LUT, 5G props, FOD location, `cmf_port`/`cmf_port2` signing keys, `CustFeatureResolveHelper`, `[120, 120]` lock, face unlock animation.
- **Gate 5 (`5a–5d`, `S1–S4`):** `computility=6/V2=4`, stripped 124 tracking props, GLES SystemUI, fixed Control Center blur (`5d`), `sys.touch.*` tap-to-wake (`S1`), AOD `STATE_DOZE` clamp (`S2`), `NTCamera` port (`S3–S3e`), flagship `Tetris.xml` flags (`S4`).
- **Gate 6 (`6.0–6.7`):** Replaced Google Dialer/Messages with Xiaomi Dialer + `MiuiMmsGlobal`, debloated 26+ telemetry/ad/bloat APKs, added `SafetyCenterMiuiOverlay`, `FOD2–FOD4`, removed `MiuiCamera`, added `pandora` wallpapers/`MILanProVF.mtz`/`warhol` flags, restored `MIUISystemAppUpdater` + 12 user-requested APKs.
- **Gate 7 (`7.1–7.20`):**
  - `7.1–7.4`: `Hosfx` v2.0 (36 toggles, `WRITE_SECURE_SETTINGS`), promoted ScreenRecorder/MediaEditor/DeskClock, `MediaViewer` + boot animation, `FOD5` (`FingerDisplay` `0x10006` + dim curve + `240 ms` dismiss).
  - `7.5–7.8`: `Hosfx` v2.1 Dirac DSP + Settings redirect, Widgets restored, `FOD6` unlocked touch-dim guard.
  - `7.10`: Native `ICS RT6010` `RichtapBridge` haptics in `services.jar` (+ KernelSU Next briefly for diagnostics).
  - `7.11`: Experimental Control Center `2×1` ringer pill — built, tested, rolled back per user preference.
  - `7.12`: `SoundTriggerMiddlewareImpl` SCP crash-loop guard (permanently fixed audio & sensors).
  - `7.13–7.15`: PowerKeeper `60 → 120 Hz` overrides, wipe-proof defaults (`CmfRoleDefaultsOverlay`, `default-permissions-cmf.xml`, `defaultFps=120`, `speed-profile`), `MIUISystemUIPlugin` xattr fix, `Settings.apk` `META-INF/*` fix.
  - Root switch: Uninstalled KSUN → APatch `11307` → **FolkPatch `115478`**.
  - `7.16`: Restored Global Theme Manager `3.4.1.34-global` + matching `Settings.apk`.
  - `7.17 / 7.17b`: `FOD7b` stuck lockscreen HBM & lockscreen Control Center dim fix.
  - `7.18–7.20`: `NTCamera` `120 Hz` override + `speed` AOT, `libofflineproc_jni*.so`, `aux.packagelist`, EXIF empty-ASCII save fix, `TrustedPartners` self-trust, `NcfBokehMode` guard.

Full per-build hashes and rollback logs: [`CHANGELOG.md`](./CHANGELOG.md) · [`hyperos4_cmf_phone1_port_brief-v4.md`](./hyperos4_cmf_phone1_port_brief-v4.md) · [`guidetofix.md`](./guidetofix.md) · [`unhidden_settings.md`](./unhidden_settings.md).

---

## Standalone Nothing Camera Module

Available as its own repository and release for users on **other** CMF Phone 1 custom ROMs (AOSP / LineageOS / crDroid / PixelOS / etc. with Nothing's `/vendor` camera HAL):

- **Repository:** [**`https://github.com/maximumchar/NTCamera-CMF-Phone1`**](https://github.com/maximumchar/NTCamera-CMF-Phone1)
- **Download:** [**`v1.0` Release (`NTCamera_CMF_Phone1_v1.0.zip`, `59 MB`)**](https://github.com/maximumchar/NTCamera-CMF-Phone1/releases/tag/v1.0)

---

## Contributors
- **[@maximumchar](https://github.com/maximumchar)** — Project owner, device testing, logs, and direction.
- **Antigravity (Google DeepMind)** — Binary porting, smali/framework patching, SELinux audits, `Hosfx` development, build automation, and documentation.
