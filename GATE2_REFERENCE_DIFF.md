# Gate 2 Reference Port Diff — ColorOS 17 & NOS5 vs CMF Stock (`B4.1`)

Generated: `2026-12-25`  
Status: **Gate 2 Complete — Stopped for approval of partition plan before Gate 3**

---

## 1. Partition-Level Comparison vs CMF Stock (`nothing_stock` `Tetris_B4.1-261028-1606`)

| Partition | `Tetris-C5.0` (NOS5 Port — Running Base) | `CMF-ColorOS17` (Gate 2 Reference) |
|---|---|---|
| **`boot`** | **Unchanged stock `B4.1`** (`6.1.162-android14-11`) | **Replaced** (`6.1.182-android14-11-gedb4c0ee801a-lufrz` custom kernel) |
| **`init_boot`** | **Unchanged stock `B4.1`** *(user patched with Magisk on device)* | **Replaced** (`dec4963eb104...`) |
| **`dtbo`** | **Unchanged stock `B4.1`** | **Replaced** (`5ac430799f44...`) |
| **`vendor_boot`** | **Unchanged stock `B4.1`** (`v4`, `fstab.mt6878` mounts 8 logical parts, no `my_*` or `mi_ext`) | **Replaced** (patched `fstab.mt6878` adding `my_product`, `my_stock`, `my_region`, `my_manifest`, `my_heytap`, `my_carrier`, `my_bigball`; added `touchpanel_event_notify.ko`; custom bootconfig cmdline) |
| **`vendor_dlkm`** | **Unchanged stock `B4.1`** (`241` `.ko` modules) | **Replaced** (`411` `.ko` modules matching `6.1.182` kernel) |
| **`odm_dlkm` / `system_dlkm`** | **Unchanged stock `B4.1`** | **Replaced** (`system_dlkm` `39.9 MB`; `odm_dlkm` `348 KB`) |
| **`vbmeta` / `vbmeta_system` / `vbmeta_vendor`** | **Modified:** `flags=0x2` (verification disabled) on all 3 | **Modified:** `vbmeta` `flags=0x3` (hashtree + verification disabled); `vbmeta_system` & `vbmeta_vendor` `flags=0x0` |
| **`odm`** | **Trimmed** (`835,584` B): dropped `overlayfs_origin/` factory APKs/bootanimation | **Modified** (`778,240` B): added `etc/init/init.nothing.hw.rc` + `overlay/{NothingFrameworksResTarget,NothingSettingsResTarget,NothingSystemUIResTarget}.apk` |
| **`vendor`** | **Minimal edit** (`1,433,329,664` B): ONLY `vendor/build.prop` changed (`# TRS Props Start`: `Tetris`/`A015` identity, `ro.hardware.egl=mali`, `ro.sf.lcd_density=420`, `ro.control_privapp_permissions=disable`, `ro.surface_flinger.supports_background_blur=1`, `use_content_detection_for_refresh_rate=true`, `persist.vendor.mtk.vonr.enable=3`, green/locked spoof props) | **Full rebuild** (`928,555,008` B, `2302` files vs `3869` stock): `plat_sepolicy_vers=202604`, `ro.board.api_level=202604`, `target-level=8`, custom HALs, 4 `.so` shims, Dolby, Richtap vibrator, Pixel libperfmgr power HAL, Nothing UDFPS HAL |

---

## 2. Detailed Subsystem Diff (`CMF-ColorOS17` vs Stock / NOS5)

### A. Shims (`CMF-ColorOS17` `vendor/lib64/`)
ColorOS 17 needed 4 vendor shims because it rebuilt `/vendor` against Android 17 (`202604` VNDK/SDK) while keeping prebuilt Android 14 MediaTek blobs:
- `libbase_shim.so` ← referenced by `libnvram.so`, `mt6878/libneuralnetworks_sl_driver_mtk_prebuilt.so`
- `libprocessgroup_shim.so` ← referenced by `hwcomposer.mtk_common.so`, `libmtkcam_cputrack.so`, `libmtkcam_request_requlator.so`, `libcam.hal3a*.so`
- `libui_shim.so` ← referenced by `hw/mt6878/vendor.mediatek.hardware.pq_aidl-impl.so`
- `libmtk_cam_shim_Tetris.so` ← referenced by `mt6878/libcameracustom.so`, `mt6878/libcameracustom.imgsensor.core.so`

**Reusability:** **Not needed** when keeping `nos5` (`Tetris-C5.0`) Android 14 `vendor` intact, because all MediaTek blobs in `nos5` already match their Android 14 vendor libraries (`ro.vndk.version=34`).

### B. Fingerprint (UDFPS) & Face Unlock
- **NOS5 (`nos5_vendor`):** Provides stock `android.hardware.biometrics.fingerprint` AIDL v3 + `vendor.goodix.hardware.biometrics.fingerprint` (`IGoodixFingerprintDaemon/default`) and `android.hardware.biometrics.face` AIDL v3 (`IFace/default`). `nos5_product/overlay/SystemUI_Tetris.apk` defines `nt_default_aod_delay=250`, `nt_default_illumination_delay=5`, `nt_udfps_brightness_range=255`.
- **ColorOS 17 (`cos17`):**
  - Replaced fingerprint HAL with `android.hardware.biometrics.fingerprint-service.nothing` (AIDL v4 + `IGoodixFingerprintDaemon/default`) + `lib64/hw/fingerprint.mt6878.so`.
  - Sets exact hardware coordinates in `vendor/build.prop`:
    - `ro.vendor.fingerprint.sensor_location=540|2109|93`
    - `ro.vendor.fingerprint.type=udfps_optical`
  - Uses `system_ext` bridge `TetrisUdfpsIllumination.apk` + `libtetris_udfps_surface.so` (`vendor.nothing.hardware.udfps` v2 `IIllumination/default`) and init permissions on:
    - `/sys/panel_feature/ui_status`
    - `/sys/panel_feature/hbm_mode`
    - `/sys/devices/platform/soc/1401a000.dsi0/hbm` (and `14017000.dsi/hbm`)
  - Uses `tetris-face-linker64` in `init.tetris-port.rc` to run `/vendor/bin/hw/android.hardware.biometrics.face-service.noth` across linker namespaces.
- **Reusability:** Keep `nos5_vendor` fingerprint/face HALs first; reuse **`540|2109|93`**, `udfps_optical`, HBM/UI-status sysfs nodes, and illumination delays if HyperOS 4's Goodix/UDFPS stack needs coordinates or HBM triggers in Gate 4.

### C. Hardware Overlays (Cutout, Corners, Brightness, 120 Hz, Haptics)
Extracted exact values from `nos5_product/overlay/FrameworksResCommon_Sys_Tetris.apk`, `nos5_product/overlay/SystemUI_Tetris.apk`, `nos5_vendor/overlay/FrameworkResOverlay.apk`, `nos5_vendor/etc/displayconfig/display_id_4627039422300187648.xml`, and `cos17_odm/overlay/Nothing{Frameworks,SystemUI}ResTarget.apk`:
- **Display Cutout & Shape:**
  - `config_mainBuiltInDisplayCutout`: `M540,57.1... @left` (NOS5) / `M540.2,33... @left` (COS17)
  - `config_mainBuiltInDisplayCutoutRectApproximation`: `M454.0, 0.0 h 86.0 v 106 h -86.0 Z @left`
  - `config_mainDisplayShape`: full 1080×2400 contour SVG in `FrameworksResCommon_Sys_Tetris.apk`
  - `rounded_corner_radius`: `96.0px` (NOS5) / `8.0dp` + `rounded_corner_content_padding=70.0px` + `config_rounded_mask_size=156.0px` (COS17)
  - `status_bar_height` / `status_bar_height_portrait`: `106.0px` (NOS5) / `110.0px` (COS17)
- **Refresh Rate (120 Hz):**
  - `config_defaultPeakRefreshRate=121`, `config_defaultRefreshRate=0` (`NothingFrameworksResTarget.apk`)
  - `ro.surface_flinger.use_content_detection_for_refresh_rate=true`, `ro.surface_flinger.set_touch_timer_ms=500`, `ro.surface_flinger.set_idle_timer_ms=3000` (already in `nos5_vendor/build.prop`)
  - Per-app refresh rate config already in `nos5_vendor/etc/display_refresh_rate_config.json`
- **Auto-Brightness Curve:**
  - `nos5_vendor/etc/displayconfig/display_id_4627039422300187648.xml` (2.0 → 1200.0 nits, HBM at lux ≥ 7500.0) and `ro.vendor.display.array.*` (already in `nos5_vendor`)
  - Framework arrays in `NothingFrameworksResTarget.apk` (`config_autoBrightnessLevels`, `config_autoBrightnessLcdBacklightValues`, `config_autoBrightnessDisplayValuesNits`) + `FrameworksResCommon_Sys_Tetris.apk` (`config_ambientBrighteningThresholds`, `config_ambientDarkeningThresholds`, `config_ambientThresholdLevels`, debounce `1000`/`4000`)
- **Reusability:** **Directly reusable.** Rebuild these into a HyperOS 4 hardware overlay APK + `displayconfig` / framework overlay in Gate 4.

### D. IMS / VoLTE
- **ColorOS 17:** Added `vendor/etc/permissions/android.hardware.telephony.ims.xml`, vendor props (`persist.dbg.volte_avail_ovr=1`, `persist.vendor.ims_support=1`, `persist.vendor.mtk.volte.enable=1`, `persist.vendor.mtk_dynamic_ims_switch=1`, `ro.vendor.md_auto_setup_ims=1`), and `system_ext` MTK/Oplus IMS (`ImsService.apk`, `mediatek-ims-*.jar`, `oplus-ims-ext-mtk.jar`, `libimsma*.so`).
- **HyperOS 4 (`redmi_global` `malachite`):** **Already ships MediaTek IMS** (`system_ext/priv-app/ImsService`, `mediatek-ims-{base,common,extension-plugin}.jar`, `libimsma*.so`), and **`nos5_vendor` already provides** `android.hardware.radio.ims` + `vendor.mediatek.hardware.mtkradioex.ims` + VoLTE/VoNR props (`persist.vendor.mtk.volte.enable=1`, `persist.vendor.mtk.vonr.enable=3`).
- **Reusability:** Reuse `persist.dbg.volte_avail_ovr=1` / `ro.vendor.md_auto_setup_ims=1` and `android.hardware.telephony.ims.xml` only if VoLTE/IMS fails to register in Gate 4.

### E. Vibrator, SELinux & Misc
- **Vibrator:** ColorOS 17 used `android.hardware.vibrator.service.Tetris-richtap` (`/dev/aac_richtap`); `nos5_vendor` already has stock `android.hardware.vibrator` AIDL v2 (`IVibrator` + `IVibratorManager`), so test stock first.
- **SELinux:** ColorOS 17 bumped `plat_sepolicy_vers` to `202604` (only needed because it rebuilt `/vendor`); `nos5_vendor` is `34.0` and `redmi_global` ships `34.0.cil` + `34.0.compat.cil`. Also note `cos17_vendor` added `vendor_file_contexts` entries for `/dev/goodix_fp`, `/dev/socket/volte_ims*`, etc. (already present in `nos5_vendor` stock contexts).

---

## 3. Proposed Partition Plan (Waiting for User Approval Before Gate 3)

1. **Keep 100% unmodified (`Tetris-C5.0` / stock `B4.1`):** `boot`, `init_boot` *(user's Magisk-rooted `init_boot` kept on device for root/hosfx)*, `vendor_boot`, `dtbo`, `vendor_dlkm`, `odm_dlkm`, `system_dlkm`, `vendor`, `odm`.
   - *Why:* Unlike ColorOS 17 (which rebuilt kernel/vendor/dlkm and needed 4 `.so` shims), `Tetris-C5.0` already boots Android 17 cleanly on stock `B4.1` kernel/HALs. We will only propose a minimal `vendor`/`odm` change later if Gate 3 or Gate 4 hits a concrete blocker (e.g., SELinux denial, `android.hardware.telephony.ims.xml`, or display/UDFPS prop).
2. **Keep `vbmeta`, `vbmeta_system`, `vbmeta_vendor` at `flags=0x2` (`Tetris-C5.0` images):** Required so AVB allows modified `system`, `system_ext`, `product` (keep `nothing_stock` `flags=0x0` images untouched for recovery).
3. **Replace inside `super` (Slot `_a`):** `system`, `system_ext`, `product` from `redmi_global` (`malachite` `OS4.0.2.0.XOOMIXM`), with needed `mi_ext` + `mi_product` contents merged (excluding `product/ai` and bloat `data-app`) — **after** deleting leftover ColorOS 17 `my_*_a` logical partitions in `fastbootd`.
