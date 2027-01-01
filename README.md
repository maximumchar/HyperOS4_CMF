# HyperOS 4 for CMF Phone 1 (`Tetris` / `A015`)

Binary port of **Xiaomi HyperOS 4 (Android 17, SDK 37)** on the **CMF Phone 1** (`mt6878`), using the Nothing OS 5 (`Tetris-C5.0`) vendor, kernel, and boot chain.

> **Do NOT re-lock the bootloader.** Back up your data and NV partitions first. No proprietary images, APKs, keys, or SuperKeys are stored in this repo.

---

## Quick Install

Download all 4 split parts from [**`v1.1-gate7.21` Release**](https://github.com/maximumchar/HyperOS4_CMF/releases/tag/v1.1-gate7.21) *(split under GitHub's `2 GiB` asset limit)* into one folder.

**1. Reassemble & unzip**

```bash
# macOS / Linux
cat HyperOS4_CMF_v1.1_Public.zip.* > HyperOS4_CMF_v1.1_Public.zip
unzip HyperOS4_CMF_v1.1_Public.zip && cd HyperOS4_CMF_v1.1
```

```bat
:: Windows (CMD) — then right-click → Extract All
copy /b HyperOS4_CMF_v1.1_Public.zip.000+HyperOS4_CMF_v1.1_Public.zip.001+HyperOS4_CMF_v1.1_Public.zip.002+HyperOS4_CMF_v1.1_Public.zip.003 HyperOS4_CMF_v1.1_Public.zip
```

**2. Flash** *(bootloader unlocked, `fastboot` in `PATH`)*

Boot into bootloader mode (`adb reboot bootloader`), then run:

- **macOS / Linux:** `./flash_mac_linux.sh` *(flags: `--keep-data`, `--with-firmware`, `--skip-verify`, `--no-reboot`)*
- **Windows:** `flash_windows.bat`

First boot takes ~1–2 min. Scripts run `snapshot-update cancel`, clear `-cow` snapshots, shrink slot `_b`/`_a` before resizing `_a`, set slot `_a`, and never touch `preloader`, `nvram`, `nvdata`, `nvcfg`, `protect1`, `protect2`, or `persist`.

**3. Optional root (FolkPatch `115478`)**

The public zip ships **stock unrooted `boot_stock.img`**. To root, install `apks/FolkPatch_115478_93ffffc9_on_main-release.apk`, patch `images/boot_stock.img` in-app with your own SuperKey, and run `fastboot flash boot_a <patched.img>`.

> **Just want Nothing Camera on another CMF Phone 1 custom ROM?**
> Grab the standalone root module: [**`maximumchar/NTCamera-CMF-Phone1`**](https://github.com/maximumchar/NTCamera-CMF-Phone1) ([`v1.0` Release](https://github.com/maximumchar/NTCamera-CMF-Phone1/releases/tag/v1.0)).

---

## Status

### Working
- **Calls, 5G & SMS:** `Jio True5G NR_SA`, Xiaomi Dialer/Contacts/InCallUI (English), `MiuiMmsGlobal` (defaults survive wipes)
- **Audio & Sensors:** Speaker, earpiece, mic (calls + Recorder), ringtone, ringback, proximity, auto-brightness, auto-rotate
- **Haptics:** Native zero-root `ICS RT6010` AAC Richtap LRA (`RichtapBridge`)
- **Fingerprint (`FOD7b`):** Enrollment, unlock, direct screen-off unlock, `FingerDisplay` wake ring, adaptive dim, no stuck HBM or Control Center dim
- **Display & AOD:** `120 Hz` default + PowerKeeper overrides, Fullscreen & Standard AOD with native proximity/pocket auto-off (`MIUIAod_pocket.apk` wired to `ltr569_ps` `type 8`, 500 ms response, `mIsFingerprintPressed` FOD guard — **confirmed working physically**)
- **UI & Visuals:** Live HyperOS 4 Control Center & Volume Bar, blur / Soft Light Glass (`vendor.debug.sf.cpupolicy=1`, `disable_backpressure=0`, `enable_gl_backpressure=1`, `debug.skia.enable_reuse_scratch_textures=true`), Stacked Recents, Widgets, `pandora` wallpapers, `MILanProVF.mtz`, all 6 Super Wallpapers sideloadable (`Earth`, `Mars`, `Saturn`, `Moon`, `Geometry`, `Snow Mountain`)
- **Camera (`NTCamera`):** Photo (`4096×3072`, ~1.5 s, valid EXIF), Portrait (`[0, 2]` bokeh), 50 MP, Motion Photo, Watermark, `1080p60`, Home gesture
- **Apps & Settings:** Global Theme Manager `3.4.1.34-global`, Personalization, *Install unknown apps*, `Hosfx` v2.1 (36 toggles + Dirac DSP / 5-band EQ)
- **Privacy:** Telemetry, ads, and bloat stripped (`MSA`, `AnalyticsCore`, `MiSight`, 124 tracking props)
- **Display / Glass Pacing (Gate 7.22–7.25):** Permanent `product/etc/build.prop` MT6878 120 Hz SF timings (`mWorkDuration=11.60 ms`, `mReadyDuration=12.30 ms`), `vendor.debug.sf.cpupolicy=1`, `debug.sf.disable_backpressure=0`, `debug.sf.mi_asynchronous_re.enable=false`, `debug.skia.enable_reuse_scratch_textures=true`, `persist.sys.gradient_blur_perf=true`, `persist.sys.hwui.clipshader_merge=true`, `persist.sys.background_blur_scale=0.5`, and `persist.log.tag.OomAdjuster=S` — Advanced Textures & Frosted Glass 100% ON, live verified smooth + `MIUIAod_pocket.apk` wired to `ltr569_ps` (`type 8`)
- **GPS & Bluetooth (Gate 7.21):** Google SUPL (`supl.google.com:7275`, replacing China `supl.qxwz.com`), `gnssRtk=OFF`, full-tracking GNSS & `30 s` background throttle defaults, `bluetooth_halfon_enable=0`, `bluetooth_support_xiao_ai_scan=0`, `IDMEnableBluetoothRestricte=false`
- **Stability & SELinux (Gate 7.21):** `iorapd` disabled (no `/dev/iorap_dev` crash-loop), `xring_extm` disabled, launcher power-save allowlist, 7 silenced error log tags, 6 minimal scoped SELinux read rules (`Enforcing`)
- **Boot & Root:** SELinux `Enforcing`, FolkPatch `115478` verified

### Not Working / Excluded
| Item | Reason |
|---|---|
| `MiuiCamera` | Missing Xiaomi `mivi` / `campostproc` vendor HALs — use included `NTCamera` |
| CN Theme Manager / Super Icons | `com.xiaomi.discover` auto-downgraded CN `11.6.0.0`; Global `3.4.1.34-global` restored |
| Voice Match ("Hey Google") | Disabled to prevent `1c400000.scp` crash-loop (kills audio & sensors) |
| Super Wallpapers | Not shipped in any donor ROM (CN Theme Store downloads only) |
| CN Personal Assistant / `MIUIBestPhotos` | CN-only (CJK strings / Baidu Maps) |
| DC dimming / Dolby Vision / spatial audio | Hardware/HAL absent on CMF Phone 1 |
| Bootloader re-locking | Not supported on modified partitions — do not re-lock |

---

## Technical Details

<details>
<summary><b>Active Build Hashes (Gate 7.25)</b></summary>

| Partition | Build | Size (bytes) | SHA-256 |
|---|---|---:|---|
| `system_a` | Gate 7.22 | `990,482,432` | `b441e4e289cd356b8eb6a1a48eb7a0e10eb1767ce1b5449175219a0a7f3eb591` |
| `system_ext_a` | Gate 7.21 | `1,078,210,560` | `72d841f7d84481f24f21295bf89c4fa66fa9ded1b82b08653b48de473eac65f4` |
| `product_a` | Gate 7.25 | `3,608,698,880` | `64ec5c1a6a6ccdfd43bc91f614e5358f1de02a6069c7e7502a18469d573dcb34` |
| `boot_a` (public) | Stock unrooted | `67,108,864` | `2d4247313e8442fefe19ec0f51c0d60ce25addcec38eef096eab7226e54a4711` |
| Vendor/ODM/boot/vbmeta | `Tetris-C5.0-261203-1421` | — | Verified in `SHA256SUMS.txt` |

Logical total: **`6.648 GiB` / `8.996 GiB`** (`nothing_dynamic_partitions_a`, `2.348 GiB` headroom).

</details>

<details>
<summary><b>ROMs & Sources Used</b></summary>

| Role | Build | Version |
|---|---|---|
| Vendor, kernel, ODM, boot, firmware | Nothing OS 5 CMF Phone 1 port | `Tetris-C5.0-261203-1421-Official-by-TRS` (`6.1.162-android14-11`) |
| HyperOS 4 base | Redmi Note 14 Pro 5G Global (`malachite`) | `OS4.0.2.0.XOOMIXM` |
| Dialer / Contacts / InCallUI | Redmi Note 14 Pro 5G CN (`malachite`) | `OS4.0.3.0.XOOCNXM` |
| Display/HDR flags & diffs | Xiaomi 17T Pro CN (`warhol`) | `OS4.0.6.0.XPSCNXM` |
| Privacy & `SafetyCenterMiuiOverlay` | Xiaomi 17T Pro EEA (`warhol`) | `OS4.0.1.0.XPSEUXM` |
| Wallpapers, font, `MediaViewer`, boot anim | Xiaomi 17 Pro CN (`pandora`) | `OS4.0.10.0.XBLCNXM` |
| Reference diff (Gate 2) | ColorOS 17 CMF Phone 1 port | Reference only |

</details>

<details>
<summary><b>All Changes Made</b></summary>

- **`system_a`:** `GnssCollectDataStub` (`supl.google.com`), `SystemSettingsHelper` defaults (`enable_gnss_raw_meas_full_tracking=true`, `30 s` throttle), AOD `STATE_DOZE_SUSPEND → STATE_DOZE` + `0.0314f` floor (`PowerManagerService`), `RichtapBridge` (`ICS RT6010` in `services.jar`), `SoundTriggerMiddlewareImpl` SCP guard, `pm.dexopt.first-boot/post-boot=speed-profile`, `com.nothing.camera` in `vendor.camera.aux.packagelist`.
- **`system_ext_a`:** `GnssCollectDataImpl` (`supl.google.com`, `gnssRtk=OFF`), `iorapd` disabled, `init.cmf_fixes.rc`/`cmf_boot_tune.sh` (BT/GNSS global defaults at boot), `com.miui.home` power-save allowlist, 6 minimal scoped SELinux read rules, `MiuiSystemUI.apk` (`FOD2–FOD7b`), `miui-services.jar` (`[120, 120]` lock + PowerKeeper `60 → 120 Hz` overrides for 12 UI apps & `NTCamera`), `Settings.apk` (Face unlock anim, Sound effects → `Hosfx`, `META-INF/services/*` intact, Global Theme Manager intent), `NTCamera.apk` (A17 shims, Home gesture, `libofflineproc_jni*.so`, hidden-API allowlist, EXIF empty-ASCII guard, `TrustedPartners` self-trust, `NcfBokehMode` guard), `Hosfx` v2.1, `sys.touch.*` SELinux fix.
- **`product_a`:** `PrereadEnable=false`, `xring_extm.enable=false`, `supl.google.com:7275`, `gnssRtk=OFF`, `IDMEnableBluetoothRestricte=false`, `swappiness_on_launcher=40`/`on_start=60`, 7 silenced error log tags (`persist.log.tag.*=S`), Static RROs (`CmfFrameworkResOverlay`, `CmfSystemUIResOverlay`, `CmfTelephonyResOverlay`, `CmfRoleDefaultsOverlay`), `default-permissions-cmf.xml`, Xiaomi Dialer/InCallUI + `MiuiMmsGlobal`, Global Theme Manager `3.4.1.34-global`, `MIUISystemUIPlugin` (`u:object_r:system_file:s0`), Widgets, `MediaViewer`, promoted ScreenRecorder/MediaEditor/DeskClock, `Tetris.xml` (`defaultFps=120` + AOD/BT/display flags), `pandora` wallpapers + `MILanProVF.mtz`, full telemetry/ad debloat.

</details>

<details>
<summary><b>Major Bugs Encountered & Fixes</b></summary>

| Bug | Root Cause | Fix |
|---|---|---|
| Gate 4.1 bootloop | Missing `security.selinux` (`Xattr size: 0`) + `CustFeatureResolveHelper` NPE | Restored xattrs + `Collections.emptyList()`; mandatory xattr audit before repack |
| Invisible Control Center borders (`5d`) | `DevicesOverlay` forced `shade_screenshot_blur=true` / low-end anim | Overrode both to `false` in `CmfSystemUIResOverlay` (`priority=75`) |
| CC / Volume bar reverted to A17 (`7.14`) | Restoring `MIUISystemUIPlugin` without `--privileged` stripped labels | Restored `u:object_r:system_file:s0` + full-tree audit |
| `mkfs.erofs --file-contexts` wiping xattrs | `erofs-utils 1.9.4` zeroed `/` xattr size | Omit `--file-contexts`; assert `Xattr size: 16` |
| Audio + all sensors died after wipe (`7.12`) | Voice Match `START_RECOGNITION` crashed `1c400000.scp` in `3–39 ms` | Disabled `SoundTriggerMiddlewareImpl` (`new SoundTriggerModule[0]`) |
| Dead vibration (`7.10`) | Routed to dummy `regulator-vibrator` instead of `IRichtapVibrator` | Native `RichtapBridge` in `services.jar` |
| AOD 10 s green/black bars (`S2`) | Panel rejects `STATE_DOZE_SUSPEND (4)` | Clamped `4 → 3` + `0.0314f` floor |
| Stuck FOD HBM + CC dim (`FOD6/7b`) | Detached `scanCode=249` key-repeat + lockscreen CC gesture monitor | 7-layer guard across SystemUI FOD classes |
| *Install unknown apps* crash (`7.15`) | Repacking `Settings.apk` stripped 321 non-sig `META-INF/*` entries | Restored all 321 entries |
| Dialer contact card crash (`READ_VOICEMAIL`) | Google Dialer hijacked `DIALER` role after wipe | `CmfRoleDefaultsOverlay` (`priority=1200`) |
| Personalization broke (`7.16`) | `com.xiaomi.discover` overwrote CN Theme Manager `11.6.0.0` | Restored Global `3.4.1.34-global` (`vc=3040134`) |
| Keypad / Clock / Calendar / `NTCamera` lag | PowerKeeper `list60` cap (`NTCamera` dropped to `20 Hz`) | `speed` AOT + `RefreshRatePolicy` `120 Hz` override |
| `NTCamera` black preview / broken gesture | Missing Nothing classes + A17 `Deferred config` + nav hide | `classes8.dex` shims + `NtCameraCompat` + `NavigationBarHelper` patch |
| `NTCamera` crash / Portrait / 100 s timeout | Missing `libofflineproc_jni*.so`, `aux.packagelist`, empty ASCII EXIF `-1`, `TrustedPartners` `SecurityException` | Added libs + `aux.packagelist`, guarded EXIF & `NcfBokehMode`, self-trusted `com.nothing.camera` |
| China SUPL / RTK lag & GNSS duty-cycling (`7.21`) | HyperOS defaulted to `supl.qxwz.com` (~283 ms), `gnssRtk=ON`, duty-cycled GNSS, 30 min bg throttle | Patched `GnssCollectDataImpl`/`GnssCollectDataStub`/`SystemSettingsHelper` + `build.prop` (`supl.google.com:7275`, `OFF`, full tracking, `30 s`) |
| Half-on BT, XiaoAI scan & `iorapd` crash-loop (`7.21`) | `bluetooth_halfon_enable`, XiaoAI BLE scan, `IDMEnableBluetoothRestricte`, missing `/dev/iorap_dev` | Disabled in `build.prop`, `init.launch_boost.rc`, and `cmf_boot_tune.sh` (per-device PowerKeeper Sleep Mode UI / `nvcfg` mag cal remain device-side) |

</details>

<details>
<summary><b>Full Gate Changelog (Gate 0 → 7.25)</b></summary>

- **Gate 0–2:** Unlocked bootloader, backed up stock + NV, inventoried dumps, diffed `CMF-ColorOS17`.
- **Gate 3:** Booted unmodified `malachite` `OS4.0.2.0` on `Tetris-C5.0` vendor.
- **Gate 4 (`4.0–4.2b`):** Hardware overlays, 11-point brightness LUT, 5G, FOD, signing keys, `[120, 120]` lock, face unlock anim.
- **Gate 5 (`5a–5d`, `S1–S4`):** `computility=6/V2=4`, stripped 124 tracking props, GLES SystemUI, CC blur (`5d`), tap-to-wake (`S1`), AOD clamp (`S2`), `NTCamera` (`S3–S3e`), flagship flags (`S4`).
- **Gate 6 (`6.0–6.7`):** Xiaomi Dialer + `MiuiMmsGlobal`, debloated 26+ APKs, `SafetyCenterMiuiOverlay`, `FOD2–FOD4`, removed `MiuiCamera`, `pandora` wallpapers/`MILanProVF.mtz`/`warhol` flags.
- **Gate 7 (`7.1–7.25`):** `Hosfx` v2.0/v2.1 + Dirac DSP (`7.1–7.6`), `FOD5/6` (`7.4/7.8`), `RichtapBridge` (`7.10`), ringer pill trial & rollback (`7.11`), SCP guard (`7.12`), `120 Hz` overrides + wipe-proof defaults + `MIUISystemUIPlugin` xattr fix + `Settings.apk` `META-INF/*` (`7.13–7.15`), KSUN → APatch → FolkPatch `115478`, Global Theme Manager (`7.16`), `FOD7b` (`7.17b`), `NTCamera` `120 Hz` + `libofflineproc_jni*.so` + `aux.packagelist` + EXIF/trust/Portrait (`7.18–7.20`), core-ROM GPS/BT/`iorapd`/`xring_extm`/log-storm/power-save/SELinux fixes (`7.21`), permanent 120 Hz glass/blur frame-pacing & `OomAdjuster` log-storm fix (`7.22–7.25`), native AOD pocket/hand-cover auto-off via `ltr569_ps` (`7.25`).

</details>

---

## Docs & Source
[`CHANGELOG.md`](./CHANGELOG.md) · [`hyperos4_cmf_phone1_port_brief-v4.md`](./hyperos4_cmf_phone1_port_brief-v4.md) · [`guidetofix.md`](./guidetofix.md) · [`unhidden_settings.md`](./unhidden_settings.md) · [`hosfx/`](./hosfx/)

## Credits & Contributors
- **[@maximumchar](https://github.com/maximumchar)** — Project owner, device testing, logs, and direction.
- **Kashi (`@kashis_cringey_stuffs`)** — Original author of **`iOS27_plugin_mod_v1.2`** (and `ColorOS_plugin_mod_V4.1`) Control Center plugin mods AND **`HyperOS 4 Launcher Mod (Rust/Flutter)` `v1.6`** (`MiuiHome.apk` + `HyperLauncherExt`), integrated & patched for HyperOS 4 / Android 17 (`CMF Phone 1`).
- **Antigravity (Google DeepMind)** — Binary porting, smali/framework patching, SELinux audits, `Hosfx` (`v3`) development, `iOS27` plugin fixes & UI unification (`v1`–`v21`), build automation, and documentation.

> **Latest ROM build — Gate 7.26 (flashed & verified):** Bundles **Kashi's `iOS27` Control Center plugin (`v21`)**, **`HyperOS 4 Rust Launcher` `v1.6`**, **App Vault**, and **Screen Recorder** cleanly re-signed with `cmf_port2.p12` (allowlisted in `services.jar` + `miui-services.jar`, zero `DisableApkVerification` needed), plus redesigned categorized **`Hosfx v3`**.
