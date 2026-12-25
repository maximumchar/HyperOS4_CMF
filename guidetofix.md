# Fix Guide: "Skipped for Now / Put to Last" Issues — HyperOS 4 Port for CMF Phone 1 (`Tetris`, A015)

> **Purpose:** Step-by-step technical fix guide for Gemini (or any future session) to resolve all 6 deferred items listed under **Section 10 -> "Skipped for Now / Put to Last"** in [`hyperos4_cmf_phone1_port_brief-v4.md`](./hyperos4_cmf_phone1_port_brief-v4.md).
> **When to run:** After **Gates 5, 6 & 7** complete (do **not** bypass staged testing; execute **one change group per test build**).
> **Baseline verified on `2026-12-26`:** Live device `00120647Y003635` running `4.2c` `system_a` + `4.2d` `system_ext_a` + `4.2b` `product_a` (`sys.boot_completed=1`, SELinux `Enforcing`).

---

## 0. Global Rules, Environment & Mandatory Build Safety Checklist

### Hard Rules (from Brief Sections 2 & 7)
- **Phone writes/reboots:** **Ask explicit user permission** before running anything that restarts, wipes, or flashes the phone (`adb reboot`, `fastboot flash`, `fastboot erase`, etc.). Local Mac/Docker and read-only `adb` commands are pre-approved.
- **Never touch:** `preloader`, `nvram`, `nvdata`, `nvcfg`, `protect1`, `protect2`, `persist`.
- **Never modify original dumps:** `redmi_global/`, `xiaomi17tpro_cn/`, `nothing_stock/`, `backups/`, `work/gate1/`.
- **Edit in place:** Use Docker volume `hos4_work` (`/work/current/{system,system_ext,product}`). Do not duplicate APKs/JARs or accumulate redundant intermediate images in `out/` (keep only the active build and last known-good rollback image).
- **One change group per test build:** Record SHA-256 of inputs/outputs, exact edits, and rollback step in `CHANGELOG.md` and update Section 10 of `hyperos4_cmf_phone1_port_brief-v4.md` after every milestone.

### Mandatory Pre-Flash Gates (Learned from Gate 4.1 / 4.2 Bootloops)
Before flashing **any** rebuilt image:
1. **Strip `.DS_Store` files** from APKs and partition trees before signing/repacking (macOS Finder artifacts broke Gate 4.1 APK verification/layout).
2. **Verify bytecode & signatures:**
   - Run `dexdump -c` on every modified DEX/JAR (`rc=0`).
   - Run `apksigner verify` on every re-signed APK. Port keys:
     - `work/gate4_1/keys/cmf_port.p12` (SHA-256 `8E:57:CD:F8:14:E9:28:AD:A3:C0:34:D2:08:57:29:FF:A4:BE:6E:81:33:7F:A6:B7:41:67:90:FE:96:05:58:AE`)
     - `work/gate4_2/keys/cmf_port2.p12` (alias `cmf_port2`, password `cmf_port2`, SHA-256 `64:65:06:4C:...`)
     - Both are mapped to `seinfo=platform` in `system_ext_mac_permissions.xml` and allowed in `services.jar` signature checks (`PackageManagerServiceUtils.verifySignatures`, `MiPermissionManagerServiceImpl.canJoinSharedUserId`, `AppIdPermissionPolicy.shouldGrantPermissionBySignature`, `ComputerEngine.checkSignaturesInternal`).
3. **Validate XMLs & SELinux policy offline:**
   - Run `xmllint --noout` on every edited XML.
   - Compile the full CIL set offline using Android 17 `secilc`:
     ```bash
     chroot /work/current/system /system/bin/secilc -N -m -M true -G -c 30 ...
     ```
     Must exit `0`. (A CIL compile error is fatal before any boot guard runs.)
4. **Preserve `security.selinux` xattrs on every directory, file, and symlink:**
   - Never copy trees with plain `cp -al` without copying `security.selinux` xattrs (missing xattrs on `/` caused Gate 4.1's immediate pre-`adbd` bootloop).
   - Audit for `0` missing xattrs across all modified trees.
5. **Repack & verify EROFS images:**
   - `mkfs.erofs 1.9.4` with `-b 4096 -zlz4 -T 1230768000` and the partition's original UUID.
   - Verify with `fsck.erofs`.
   - Verify `dump.erofs -S --path=/ <img>` reports **`Xattr size: 16`** on `/`.
   - Confirm total slot `_a` logical size `< 9,663,676,416 B` (`9.000 GiB` `super`).
6. **Safe flashing & rollback:**
   - Preserve `userdata` when flashing via `fastbootd`.
   - Always generate both `flash_<build>.sh` and `rollback_<prev>.sh`, plus `SHA256SUMS.txt`.

### Recommended Execution Order
1. **Issue 3 — Black-Screen Tap-to-Wake** (`sys.touch.*` SELinux fix + boot init): smallest, lowest-risk, and its `sys.touch. u:object_r:system_prop:s0` mapping is also required by FOD (`sys.touch.fod_en.enable`).
2. **Issue 2 — AOD 10s Bars & Dark Standard Themes**: isolated to `STATE_DOZE_SUSPEND` clamping + doze brightness floor.
3. **Issue 1 — Under-Display Fingerprint (`FOD`)**: depends on clean AIDL `onPointerDown` / `onUdfpsUiEvent(2)` dispatch + `/sys/panel_feature/hbm_mode` + `sys.touch.fod_en.enable`.
4. **Issue 4 — Double-Tap to Lock**: verify existing lockscreen `DoubleTapHelper` first, then handle homescreen gesture.
5. **Issue 5 — Face Unlock Enrollment Completion Animation**: re-test first after Gate 5 Group 5a (`computility=6/4`), since raw Lottie/MP4 assets are already byte-identical across donors.
6. **Issue 6 — Camera (`NTCamera` / `MiuiCamera` / GCam)**: standalone `priv-app` integration at the very end.

---

## Issue 1 — Under-Display Fingerprint (`FOD`) Illumination & Enrollment Registration (Build 4.2c)

### Observed Symptoms
- Fingerprint icon lights only at normal screen brightness (no localized 100% HBM spot).
- Enrollment fails/times out. In `work/gate4_2/fod_42c2_diag.log`:
  - `23:36:02.036`: `FingerprintServiceInjectorStubImpl: recordAcquiredInfo, acquiredInfo:6, vendorCode:2` (finger down)
  - `23:36:02.057`: `MiuiGxzwViewIcon: turnOnScreen mDozing=false;state=2, mTurnOnScreenFired=false` -> `MiuiGxzwHightlightContainer: show highlight view`
  - `23:36:02.499` (~442 ms later): `acquiredInfo:5, vendorCode:0` (`Wait ui ready timeout.` / `GF_ERROR_UI_READY_TIMEOUT, errno=1143`)
  - `23:36:02.623`: `acquiredInfo:6, vendorCode:3` (finger up) -> `dismiss highlight view`
  - `23:36:03.209`: `E FingerprintServiceStub: [JAVA] Getting vendor.xiaomi.hardware.fingerprintextension.IXiaomiFingerprint/default service daemon binder failed!`
  - `23:36:03.214`: `FodFingerprintServiceStubImpl: notifySurfaceFlinger msg: 31111, value: 2, packageType: 0` (`cmdSendToTouch:0`, `writeRes:false`)
- Earlier `fp.log` (`22:00:50.825` -> `22:00:51.289`) confirms `EVENT_FINGER_DOWN` reaches `[GF_HAL]`, `ACTION_DOWN` reaches `gxzw_touch` & `[Gesture Monitor] miui-touch-fod`, and `scanCode=249` reaches `NewFingerprintInternalActivity`, followed 450 ms later by `Wait ui ready timeout.` / `GF_ERROR_UI_READY_TIMEOUT, errno=1143`.

### Verified Facts & Root Causes
1. **Hardware HBM architecture on CMF Phone 1 (`Tetris`):**
   - `Tetris-C5.0` does **not** have `/sys/devices/platform/soc/1401a000.dsi0/hbm` (ColorOS 17 custom kernel only) or Xiaomi's `MI-SF` `hbm_overlay` / `IXiaomiFingerprint` HAL.
   - Instead, Nothing's `fingerprint.default.so` (`work/gate4_2/nos5_ref/fingerprint.default.so`) implements `gf_hal_set_hbm_cyan_status`, which directly opens **`/sys/panel_feature/hbm_mode`** (`0666`) **after** receiving AIDL `ISession.onUiReady()` from `vendor.nothing.hardware.biometrics.fingerprint-service` (`onPointerDown` -> `onUiReady` -> `onUiReadyImpl`), logging `"HBM and Green spot ready"`.
   - Because `/sys/panel_feature/hbm_mode` pushes the whole panel to global HBM brightness, stock NOS5's `NTUdfpsIlluminationController` + `NTUdfpsDimLayerController` (`work/gate4_2/nos5_sysui_all/smali_classes16/com/nothing/systemui/biometrics/`) dim the rest of the display with a full-screen dim layer while rendering a solid `#FFFFFFFF` (`setARGB(255, 255, 255, 255)`) circle over the sensor.
   - MIUI already draws an equivalent dim layer (`MiuiGxzwOverlayView`, logged `alpha = 0.657`) underneath `MiuiGxzwHightlightContainer` / `MiuiGxzwHighlightView`.
2. **Critical bug in Build 4.2c's `MiuiGxzwIconView.notifyAidlFodPointer(Z)`:**
   - File: `work/gate4_2/MiuiSystemUI_42c_d/smali_classes3/com/miui/keyguard/biometrics/fod/MiuiGxzwIconView.smali` (lines `72`–`140`, called from `onTouchDown()` at line `905` and `onTouchUp(Z)` at line `1016`).
   - It reads `UdfpsController$UdfpsOverlayController.sActiveRequestId` (static `long`, default **`0L`**) and passes it to `FingerprintManager.onPointerDown(requestId, sensorId, x, y, minor, major)` and `FingerprintManager.onUdfpsUiEvent(2, requestId, sensorId)`.
   - However, `services.jar` `BiometricScheduler.lambda$getCurrentClientIfMatches$0` (`work/gate4_1/decoded/services/smali/com/android/server/biometrics/sensors/BiometricScheduler.smali:629`) only treats **`requestId == -1L` (`-0x1`)** as a wildcard (`:cond_match`).
   - Whenever `showUdfpsOverlay()` hasn't populated `sActiveRequestId` (so it remains `0L`), `isMatchingRequestId(0L)` returns `false`, and `BiometricScheduler` passes `null` to `FingerprintProvider.lambda$onPointerDown$16` / `lambda$onUdfpsUiEvent$18` — **silently dropping both `onPointerDown` and `ISession.onUiReady()`**.
   - Live `dumpsys fingerprint` confirms `sensorId: 0` (`FingerprintProvider/default`, `HAL deaths since last reboot: 0`).
3. **Timing & frame-commit gap:**
   - `notifyAidlFodPointer(true)` is invoked synchronously inside `onTouchDown()` (line `905`) **before** `MiuiGxzwHightlightContainer` has committed a visible frame to SurfaceFlinger.
   - `NTUdfpsIlluminationController` ensures the bright circle surface is drawn/shown before sending `onUdfpsUiEvent(2)` (`UDFPS_UI_READY`).
4. **Screen-off FOD touch detection & SELinux:**
   - `/vendor/etc/init/hw/init.mt6878.rc:1376` triggers `write /proc/touchpanel/fod_mode ${sys.touch.fod_en.enable}`.
   - Stock NOS5 `NtGestureHelper.j()` (`work/gate4_2/nos5_nt_services/smali/com/nothing/server/ex/NtGestureHelper.smali`) sets `sys.touch.fod_en.enable=1` whenever `getEnrolledFingerprints(userId).size() > 0`.
   - Stock NOS5 `work/gate1/inspect/nos5_system_ext/system_ext_property_contexts:419` maps `sys.touch. u:object_r:system_prop:s0`.
   - In `work/gate4_2/nos5_ref/selinux/vendor_sepolicy.cil`, `hal_fingerprint_default` is allowed `sysfs_panel_feature (file (read write open))`, **but** `/panel_feature/hbm_mode` is not explicitly listed in `genfscon` alongside `fp_status` / `panel_id1..3` (`vendor_sysfs_nt_display` covers `brightness_sync` and `ui_status`). Check for live AVC denials on `hbm_mode` once `onUiReady` actually reaches the HAL!
5. **Known live props (already present):**
   - `ro.hardware.fp.fod=true`
   - `ro.hardware.fp.fod.location=447,2016`
   - `persist.vendor.sys.fp.fod.location.X_Y=447,2016`
   - `persist.vendor.sys.fp.fod.size.width_height=186,186`
   - `ro.hardware.fp.fod.touch.ctl.version=2.0`
   - `persist.vendor.sys.fp.vendor=goodix_fod`

### Diagnostic Pre-Check (Read-Only ADB, Before Building)
Capture unfiltered logcat during one enrollment touch:
```bash
adb logcat -c && adb logcat -v time | grep -iE "GF_HAL|Noth-Aidl|FingerprintProvider|FingerprintEnrollClient|BiometricScheduler|MiuiGxzw|Udfps|avc:.*fingerprint|avc:.*panel_feature|hbm"
```
Confirm:
- Does `MiuiGxzwViewIcon: onTouchDown` fire?
- Does `FingerprintProvider` log `onPointerDown received during client: null` or throw `SecurityException`?
- Does `[GF_HAL]` log `gf_hal_set_hbm_cyan_status` / `hbm fd : open failed` or still `Wait ui ready timeout`?

### Ranked Fix Steps
1. **Step 1A — Fix `requestId` wildcard, timing, and logging in `MiuiGxzwIconView.notifyAidlFodPointer(Z)` (`MiuiSystemUI.apk`):**
   - File: `work/gate4_2/MiuiSystemUI_42c_d/smali_classes3/com/miui/keyguard/biometrics/fod/MiuiGxzwIconView.smali`
   - If `sActiveRequestId == 0L`, fall back to **`-1L`** (`const-wide/16 v3, -0x1`) so `BiometricScheduler.lambda$getCurrentClientIfMatches$0` matches `:cond_match`.
   - Confirm `sActiveSensorId` is `0` (matches live `dumpsys fingerprint`).
   - Add `Log.i("MiuiGxzwViewIcon", ...)` logging `requestId`, `sensorId`, `down`, and any caught `Throwable` (so a `SecurityException` for missing `USE_BIOMETRIC_INTERNAL` / `MANAGE_FINGERPRINT` on `cmf_port2` is immediately visible).
   - Call `FingerprintManager.onPointerDown(...)` immediately on touch down, then post `FingerprintManager.onUdfpsUiEvent(2, reqId, sensorId)` (`onUiReady`) via `mMainHandler.postDelayed(..., 40L)` (or after `mHighlightView` commits a frame via `ViewTreeObserver` / choreographer) so the bright circle is on-screen before capture. On `onTouchUp(Z)`, cancel any pending `onUiReady` runnable and call `onPointerUp(reqId, sensorId)`.
   - Verify `MiuiGxzwIconView$2.onPointerEvent(MotionEvent)` (`work/gate4_2/MiuiSystemUI_42c_d/smali_classes3/com/miui/keyguard/biometrics/fod/MiuiGxzwIconView$2.smali:165`) does **not** drop `ACTION_DOWN` during Settings enrollment (unlocked state where `(getStrongAuthForUser(0) & 1) == 0`).
   - Re-sign `MiuiSystemUI.apk` with `cmf_port2.p12` (strip `.DS_Store` first!).
2. **Step 1B — Verify/fix `services.jar` `FingerprintService` & `FingerprintEnrollClient`:**
   - Check `FingerprintService$1.onPointerDown` and `onUdfpsUiEvent` in `work/gate4_1/decoded/services/` for caller permission checks (`USE_BIOMETRIC_INTERNAL`) and ensure `com.android.systemui` passes.
   - Confirm `FingerprintEnrollClient.onPointerDown` (`work/gate4_1/decoded/services/smali/com/android/server/biometrics/sensors/fingerprint/aidl/FingerprintEnrollClient.smali:917`) and `onUdfpsUiEvent` (line `1121`: `ISession.onUiReady()`) invoke the AIDL session without throwing.
   - If `hal_fingerprint_default` logs `hbm fd : open failed!` or an AVC denial on `/sys/panel_feature/hbm_mode` (e.g., labeled `sysfs` instead of `sysfs_panel_feature`), add a targeted allow rule in `system_ext_sepolicy.cil` matching the exact `tcontext=` reported by `auditd` (and verify with `secilc -N`). If root is available temporarily, check `ls -Z /sys/panel_feature/hbm_mode`.
3. **Step 1C — Highlight circle color/alpha & dim layer polish:**
   - Inspect `MiuiGxzwHighlightView.smali` and `MiuiGxzwOverlayView.smali`. Ensure the highlight circle renders solid `#FFFFFFFF` (or `#FF00FF00` if Goodix calibration prefers cyan/green — check `[GF_HAL]` image quality / `acquiredInfo`). Verify `MiuiGxzwOverlayView` dim alpha keeps surrounding UI dim while HBM is active.
4. **Step 1D — Enable screen-off FOD touch (`sys.touch.fod_en.enable`):**
   - Requires `sys.touch. u:object_r:system_prop:s0` in `system_ext_property_contexts` (shared with Issue 3).
   - Set `sys.touch.fod_en.enable` to `"1"` when enrolled fingerprints > 0 (e.g., in `FodFingerprintServiceStubImpl` inside `miui-services.jar` or `MiuiGxzwManager` on enroll/boot/unlock, mirroring `NtGestureHelper.j()`).

### Verification & Pass Criteria
- Logcat shows `[GF_HAL]` receiving `onUiReady`, `gf_hal_set_hbm_cyan_status set hbm`, and `HBM and Green spot ready` with **zero** `GF_ERROR_UI_READY_TIMEOUT` (`errno=1143`).
- Localized bright HBM spot illuminates over the sensor while the rest of the screen dims.
- Enrollment reaches `100%` and saves a fingerprint; unlock works from lockscreen and AOD.

### 2026-12-26 Update — Build FOD1 Live Findings & Exact Remaining Root Cause (PAUSED)
- **Live Build FOD1 (`out/gate5_fod1/system_ext.img`, `307b5ffd...`) proved:**
  - `MiuiGxzwIconView.notifyAidlFodPointer` works end-to-end (`onPointerDown`, `onUdfpsUiEvent(2)`).
  - `FakeFingerprintEngine::onUiReadyImpl()` in `vendor.nothing.hardware.biometrics.fingerprint-service` (`0xc2c0`) is a **NO-OP** (only `ALOGD("onUiReadyImpl")`).
  - NOS5 `/system/bin/surfaceflinger` (`0x271194`, `0x528918`) watches `"NTUdfpsIllumination"` and writes 1-byte `"1"`/`"0"` to `/sys/panel_feature/ui_status` (`0660 system:system`, `vendor_sysfs_nt_display`).
  - Build FOD1 added `writeFodSysfs` in `MiuiGxzwIconView$AidlUiReadyRunnable` + SELinux rules for `system_app` on `vendor_sysfs_nt_display` & `sysfs`. **Both writes succeeded with zero AVCs**, and the **entire screen jumped to full HBM brightness**, yet `GF_ERROR_UI_READY_TIMEOUT (1143)` remained.
- **Exact remaining kernel/HWC root cause (disassembled from `vendor_boot.img` & `vendor.img`):**
  1. `goodix_fp.ko` `gf_fb_notifier_callback` (`0x1080–0x10bc`) only sends netlink `9` (`FP_UI_READY #^_^#`) when `mtk_disp_notifier_call_chain(2 /* FP_NOTIFIER_EVENT_UI */, {hbm_status, ui_status})` delivers **`hbm_status == 1 && ui_status == 1`**.
  2. `panel-samsung-s6e8fc3x02.ko` `ui_status_store` (`/sys/panel_feature/ui_status`) calls `mtk_panel_proc_ui_status(val)` (sets `g_lcm_ui_status = 1`).
  3. **`hbm_mode_store` (`/sys/panel_feature/hbm_mode`) sends raw DSI commands (`0xE053`, `0x0551`, `0x0BF7`) WITHOUT calling `mtk_panel_proc_hbm(1)`**, so **`g_lcm_hbm_status` stays `0`**!
  4. Only **`panel_set_hbm_pack`** (`0x23f0`, called by `mediatek-drm.ko` `mtk_drm_crtc_set_panel_hbm()`) calls `mtk_panel_proc_hbm(1)`, driven by DRM CRTC property **`HBM_ENABLE = 1`** from `hwcomposer.mtk_common.so` (`DrmModeCrtc` @ `0x1891dc`, `is_hbm` in `DrmDevice::triggerOverlaySession`).
  5. `HWCLayer::setupPrivateHandle()` (`0x128f1c–0x128f60`) checks for layer name **`"NTFingerprintDimLayer"`** and sets `[layer+3520] |= 0x1` and `[layer+360] |= 0x10000`.
- **When resuming (Build FOD2):** Find what sets `is_hbm` (`[x24+1]`) in `hwcomposer.mtk_common.so` (`triggerOverlaySession` / `HWCDisplay`), trigger `HBM_ENABLE = 1` instead of raw `/sys/panel_feature/hbm_mode`, and verify `EVENT_UI_READY` fires.

### 2026-12-26 03:07 Update — Build FOD2 **SOLVED & ENROLLING!**
- **Fix applied in Build `FOD2` (`out/gate5_fod2/system_ext.img`, `1,147,559,936 B`, SHA-256 `0913581b5f75cf000e3a64863de3fd90f62bdd016ad269b52fb7697cf62ea950`, rollback `out/gate5_fod2/rollback_fod1.sh`):**
  - Renamed `MiuiGxzwHightlightContainer` window title `"gxzw_icon"` → **`"NTFingerprintDimLayer"`** (`MiuiGxzwManager.smali:607`).
  - Removed raw `/sys/panel_feature/hbm_mode` writes from `MiuiGxzwIconView.smali` and `AidlUiReadyRunnable.smali`.
  - Kept `/sys/panel_feature/ui_status` writes (`"1"` / `"0"`) and bumped `AidlUiReadyRunnable` delay `40ms` → **`80ms`**.
- **Verified live (`03:07:34–03:07:35`):**
  - `VRI[NTFingerprintDimLayer]` → `hwcomposer` → `mediatek-drm` → `panel_set_hbm_pack` → `mtk_panel_proc_hbm(1)` → **`EVENT_UI_DISAPPEAR hbm_status:1 ui_status:0`** (`+38ms` after `onTouchDown`!).
  - `+80ms`: `writeFodSysfs /sys/panel_feature/ui_status=1 OK` → `onUdfpsUiEvent(2)` → **fingerprint capture & enrollment succeeded!**
  - `onEnrollResult: -1816001775, 16` (`image_quality=23`, `valid_area=100`, `raw_mean=653`, `key_point_num=380`, `get_raw_data_time=56ms`, `preprocess_time=12ms`).
  - Zero SELinux denials. Also confirmed standard (non-fullscreen) AOD themes work (`"yep 2 works."`).
- **User confirmed (`03:10`):** Both **fingerprint enrollment AND unlock work!**
- **Build `FOD3` (`out/gate5_fod3/system_ext.img`, `1,147,559,936 B`, SHA-256 `c9b2e82caf1f6993fde7bd2410a2ca10444a4853f72c2d4168516345200fbca7`, rollback `out/gate5_fod3/rollback_fod2.sh`):**
  - CMF Phone 1's Samsung `S6E8FC3X02` panel uses **Global HBM** (not Local HBM). Added full-screen `0.82f` black dim overlay (`MiuiGxzwOverlayView.onCollectStateChange`, Layer `34`) **under** the bright white `NTFingerprintDimLayer` circle (Layer `35`) while finger is pressed, clearing to `0.0f` + removing immediately on finger lift.
- **Build `FOD4` (`out/gate5_fod4/system_ext.img`, `1,147,564,032 B`, SHA-256 `c6ebefc0431159cac4670c9824a4f2521672e373b4bb9607234e43e8d973afe3`, rollback `out/gate5_fod4/rollback_fod3.sh`):**
  - *Screen-off / black-screen direct unlock fix:* Hooked `KeyEvent(scanCode=249, ACTION_DOWN/UP)` at the top of `WindowRootView.dispatchKeyEvent()` (`classes2.dex`) → `MiuiFingerPrintFactory.getFingerPrintManager().onFpsPointerDown()/Up()`, and cleared `MiuiGxzwManager.startDozing()`'s premature `0.657f` overlay alpha → `0.0f`.

---

## Issue 2 — AOD 10-Second Green/Black Bars & Dark Standard AOD Themes (Build 4.2e)

### Observed Symptoms
- On Always-On AOD, after ~6–10 seconds the display switches to `DOZE_SUSPEND`, drops to 60 Hz, and shows horizontal green/black bars (even with **Force peak refresh rate** enabled).
- Non-fullscreen (standard) AOD themes stay dark/invisible.
- Fallback 10-second AOD works.

### Verified Facts & Root Causes
1. **Why Gate 4's `CmfSystemUIResOverlay` (`doze_suspend_display_state_supported=false`) did NOT stop `DOZE_SUSPEND`:**
   - HyperOS 4 runs AOD via `/product/priv-app/MIUIAod/MIUIAod.apk` (`com.miui.aod.doze.*`, loaded as a SystemUI plugin via `DozeServicePluginImpl`), **not** AOSP `com.android.systemui.doze.DozeService`.
   - `MIUIAod` ignores `com.android.systemui`'s `doze_suspend_display_state_supported` and directly calls `DreamServiceUtils.setDozeScreenState(mDreamService, 4)` (`Display.STATE_DOZE_SUSPEND = 4`) from:
     - `work/gate4_2/fw_check/miuiaod_c1_d/smali/com/miui/aod/doze/DozeService.smali` (`setDozeScreenState(I)` around line `880`, and `$r8$lambda$DVYuEAAL2P214UKnYuiPPQLTxRY` line `66`)
     - `work/gate4_2/fw_check/miuiaod_c1_d/smali/com/miui/aod/doze/DozeScreenState.smali` (`applyScreenState(I)` line `291`)
     - `work/gate4_2/fw_check/miuiaod_c1_d/smali/com/miui/aod/doze/DozeService$1.smali` (line `122`)
     - `work/gate4_2/fw_check/miuiaod_c1_d/smali/com/miui/aod/doze/DozeService$DisplayFoldListener.smali` (line `229`)
   - Confirmed in `aod_display.txt`: every transition into `state=DOZE_SUSPEND` (`4`) occurs right after `DRAW_WAKE_LOCK` (`state=DOZE`) expires (~4–10s), coinciding with the green/black bars because CMF Phone 1's panel has no true `DOZE_SUSPEND` hardware mode.
   - Stock NOS5 (`work/gate4_2/nos5_sysui_tetris/res/values/bools.xml:3`) explicitly sets:
     `<bool name="doze_suspend_display_state_supported">false</bool>`.
2. **Why standard (non-fullscreen) AOD themes stay dark:**
   - `MIUIAod` `DozeService.setDozeScreenBrightness(I)` (`DozeService.smali:750`) explicitly skips setting brightness when `dozeHost.isFullAod() == true` (`"setDozeScreenBrightness: skip for full aod ... "`), leaving `DozeBrightnessStrategyImpl` at `~30–31 nits` (`brt=0.03099817`, seen in `aod_display.txt`).
   - For standard (non-fullscreen) AOD themes, `MiuiDozeScreenBrightnessController` (`work/gate4_2/fw_check/miuiaod_c1_d/smali/com/miui/aod/doze/MiuiDozeScreenBrightnessController.smali`) references Xiaomi's private sensor type `0x1fa2655` (absent on CMF) and/or sends a low integer brightness `p1` to `DreamServiceUtils.setDozeScreenBrightness(mDreamService, p1)`, or calls `onOffTimeout()` / pauses AOD (`DOZE_AOD_PAUSED`).
   - Stock NOS5 values for reference:
     - `work/gate4_2/nos5_sysui_tetris/res/values/dimens.xml`: `doze_brightness_ratio_0=0.004`, `doze_brightness_ratio_1=0.0314`, `doze_brightness_ratio_2=0.0628`
     - `work/gate4_2/nos5_fw_tetris/res/values/dimens.xml`: `config_screenBrightnessDozeFloat=0.01`
3. **Note on `ro.vendor.display.set_doze_fps_modeid`:**
   - Live `getprop ro.vendor.display.set_doze_fps_modeid` returned empty from ADB shell (unreadable vendor prop context), though `vendor/build.prop` sets it to `0` (`60 Hz`).

### Diagnostic Pre-Check (Read-Only ADB, Before Building)
Switch AOD to a **standard (non-fullscreen)** theme, lock the screen, wait 15 seconds, wake, and run:
```bash
adb logcat -d | grep -iE "DozeService|DozeScreenState|MiuiDozeScreenBrightness|MiuiDozeBrightnessTimeout|DisplayPowerController.*DOZE"
adb shell dumpsys display | grep -iE "BrightnessEvent|mDozeScreenState|state=DOZE" | tail -30
```
Record:
- The exact `p1` integer sent to `Doze setDozeScreenBrightness:<p1>`.
- Whether `MiuiDozeScreenBrightnessController` logs `pausing AOD` / `DOZE_AOD_PAUSED`.
- Confirm `state=DOZE_SUSPEND` matches the exact moment bars appear.

### Ranked Fix Steps
1. **Step 2A — Stop 10s green/black bars:**
   - **Option A (PREFERRED — clamp `DOZE_SUSPEND` in `services.jar`, no `MIUIAod.apk` re-signing):**
     - In `work/gate4_1/decoded/services/`, locate `DisplayPowerController` / `DreamManagerService.setDozeScreenState(IBinder, int)` / `PowerManagerService.setDozeOverrideFromDreamManagerInternal(int, int)`.
     - Whenever `screenState == 4` (`Display.STATE_DOZE_SUSPEND`), clamp it to **`3`** (`Display.STATE_DOZE`).
     - Advantage: zero APK signature/plugin-loader risks, and guarantees **no** component (`MIUIAod` or `SystemUI`) can ever put CMF's panel into `STATE_DOZE_SUSPEND (4)`.
   - **Option B (alternative/supplement in `MIUIAod.apk`):**
     - In `com/miui/aod/doze/DozeService.setDozeScreenState(I)`, clamp `if (p1 == 4) p1 = 3`. Only use if Option A is unsuitable (requires re-signing `MIUIAod.apk` with `cmf_port` and checking SystemUI's plugin loader signature verification).
2. **Step 2B — Fix dark standard (non-fullscreen) AOD themes:**
   - In `CmfFrameworkResOverlay` (`product/overlay/CmfFrameworkResOverlay.apk`), set `config_screenBrightnessDozeFloat` to **`0.0314`** (NOS5 `doze_brightness_ratio_1`, ~31 nits — clearly visible indoors/outdoors).
   - Based on the diagnostic log from above:
     - If `setDozeScreenBrightness(p1)` passes a tiny integer (e.g., `1`–`5` on a 255/4095 scale -> near 0 nits on CMF's LUT): clamp non-zero doze brightness in `services.jar` (`PowerManagerService.setDozeOverrideFromDreamManagerInternal` or `DozeBrightnessStrategyImpl`) so it never drops below `0.0314f` (or `brightnessInt >= 8`).
     - If `MiuiDozeScreenBrightnessController` pauses AOD because sensor `0x1fa2655` is missing/returns `0`: patch `MiuiDozeScreenBrightnessController` (Option B) or prevent pause in `DozeBrightnessStrategyImpl` (Option A).
3. **Step 2C — Refresh rate check (only if bars persist in `STATE_DOZE`):**
   - If bars disappear once `STATE_DOZE_SUSPEND` is clamped to `STATE_DOZE`, **stop there** (60 Hz in `STATE_DOZE` saves battery).
   - Only if bars still appear in `STATE_DOZE` at 60 Hz, inspect `DisplayModeDirectorImpl` / `DisplayPowerController` to check whether forcing `120 Hz` during `STATE_DOZE` eliminates them.

### Verification & Pass Criteria
- Always-On AOD stays clean past 30–60 seconds with **zero** green/black bars in both Fullscreen and Standard AOD themes.
- Standard AOD themes are clearly visible (~30 nits, not black).
- `adb shell dumpsys display | grep BrightnessEvent | tail -20` shows `state=DOZE` and **never** `state=DOZE_SUSPEND`.

---

## Issue 3 — Black-Screen Tap-to-Wake (`sys.touch.*` & `focaltech_tp.ko`) (Build 4.2d remaining)

### Observed Symptoms
- Build 4.2d wakes during the 10s AOD screen, but does **not** wake when the screen is completely black/off.
- Live `adb shell settings get system gesture_wakeup` == `1`, `settings get secure double_tap_to_wake` == `1`.
- Live `adb shell getprop sys.touch.single_en.enable` returns **empty**!

### Verified Facts & Root Causes (2 Concrete Bugs + 1 Potential Gap)
1. **BUG #1 — Wrong SELinux property label in `system_ext_property_contexts`:**
   - Build 4.2d (`work/gate4_2/files/system_ext_property_contexts:989`) mapped:
     `sys.touch.single_en.enable             u:object_r:system_private_prop:s0`
   - Stock NOS5 (`work/gate1/inspect/nos5_system_ext/system_ext_property_contexts:418-419`) maps the **entire prefix**:
     ```
     #neil.hsu@SystemUI, 2026/06/02, sys.touch.* signaled by SystemUI to vendor touch driver init triggers
     sys.touch.                         u:object_r:system_prop:s0
     ```
   - `/vendor/etc/init/hw/init.mt6878.rc:1378-1379` runs `on property:sys.touch.single_en.enable=* -> write /proc/touchpanel/gesture_mode ${sys.touch.single_en.enable}`.
2. **BUG #2 — Suspend timing & boot initialization in `TouchWakeUpFeatureManager` (`miui-services.jar`):**
   - Verified symbols/strings inside `nothing_stock/vendor_dlkm.img` `/lib/modules/focaltech_tp.ko`:
     - `fts_gesture_store` writes `/proc/touchpanel/gesture_mode` (`dev_attr_fts_gesture_mode` also exists in sysfs, and `DozeFileNodeNotifyHelper` references `/sys/bus/spi/devices/spi0.0/fts_gesture_mode`).
     - Writing while already suspended fails with: `"[FTS_TS/I]%s:In suspend,not operation gesture mode!"`.
     - It **must** be set to `"1"` **while the screen is ON** (at boot / `onSystemBooted` / `onUserSwitch` / toggle) **before** `fts_ts_suspend` runs so `fts_gesture_suspend` logs `"Enter into gesture(suspend) successfully"`.
   - Build 4.2d only wrote `sys.touch.single_en.enable` inside the `:cond_1` branch of `TouchWakeUpFeatureManager.onGestureWakeupSettingsChanged(Z)` (`work/gate4_2/live_miui_services_d/smali/com/android/server/input/TouchWakeUpFeatureManager.smali:274`).
   - Also check whether `TouchWakeUpFeatureManager` is actually instantiated/registered at boot (`grep TouchWakeUpFeatureManager` in `live_miui_services_d` only showed `MiuiInputManagerService.dump()` — verify `SettingsObserver` registration and boot trigger!).
3. **Potential Gap #3 — Keycode dispatch when screen is completely off:**
   - `focaltech_tp.ko` reports a wake event (`fts_gesture_report` / `Gesture Code=%d` / `gesture_id:0x%x`) on tap in suspend. When completely black/off, `PhoneWindowManager` / `MiuiPhoneWindowManager` must map that exact `EV_KEY` keycode/scanCode (e.g., `KEY_WAKEUP` `143` vs `KEYCODE_GOTO` `254` vs custom scanCode) to `wakeUp()`.

### Diagnostic Pre-Check (Read-Only ADB, Before Building)
1. Toggle "Double tap to wake" OFF then ON in Settings and check:
   ```bash
   adb logcat -d | grep -iE "TouchWakeUp|avc:.*touch|sys\.touch|ITouchFeature"
   adb shell getprop sys.touch.single_en.enable
   ```
   Confirm whether `TouchWakeUpFeatureManager` logs `"On gesture wakeup settings changed"` on boot vs only on toggle.
2. With AOD off / screen completely black, capture raw input events while tapping:
   ```bash
   adb shell getevent -lt
   ```
   - **Zero events** from touchscreen `event*` -> `/proc/touchpanel/gesture_mode` was not enabled before suspend (Bugs #1 & #2).
   - **`EV_KEY` events appear** -> record exact keycode/scanCode and fix keylayout / `MiuiPhoneWindowManager` (Gap #3).

### Ranked Fix Steps
1. **Step 3A — Fix `system_ext_property_contexts`:**
   - Replace `sys.touch.single_en.enable u:object_r:system_private_prop:s0` with NOS5's exact rule:
     `sys.touch. u:object_r:system_prop:s0`
   - Verify `system_server` can set `system_prop` (or check `system_ext_sepolicy.cil` / `neverallow`s). If `system_server` is denied `system_prop:property_service set`, check how NOS5 allows it in `work/gate1/inspect/nos5_system_ext/` or define a dedicated `nt_touch_prop` / `exported_system_prop` verified with `secilc -N`.
2. **Step 3B — Set `sys.touch.single_en.enable` unconditionally & at boot (`miui-services.jar`):**
   - In `TouchWakeUpFeatureManager.onGestureWakeupSettingsChanged(Z)`, set `sys.touch.single_en.enable` (`"1"`/`"0"`) **unconditionally** (before the `hasDoubleTapWakeUpSupport()` branch), wrapped in `try/catch`.
   - Ensure `TouchWakeUpFeatureManager` runs `refreshAllSettingsInternal()` on boot (`onSystemBooted` / `MiuiInputManagerService` startup) while the screen is awake so `gesture_wakeup=1` sets `sys.touch.single_en.enable=1` automatically without toggling (mirroring NOS5 `NtGestureHelper.j()`).
   - Check `auditd` for any `init` denial writing `/proc/touchpanel/gesture_mode` (`proc_touchpanel`) when `init.mt6878.rc:1379` fires. Note `vendor_sepolicy.cil` already allows `vendor_init_34_0 proc_touchpanel (file (read write open))`; if `init` (not `vendor_init`) is denied, add `(allow <init_type> proc_touchpanel (dir (search)))` and `(allow <init_type> proc_touchpanel (file (read write open)))` using the exact versioned type from `system_ext_sepolicy.cil`, verified via `secilc -N`.
3. **Step 3C — Map wake keycode if `getevent -lt` emits a non-`KEY_WAKEUP` event:**
   - If black-screen taps produce `EV_KEY` events in `getevent -lt` without waking the screen, map that scanCode in `/system/usr/keylayout/` (or handle it in `MiuiPhoneWindowManager.interceptKeyBeforeQueueing`).
   - Note: `focaltech_tp.ko` `gesture_mode=1` may wake on single tap (Nothing's default) or double tap depending on firmware `bmode` (`fts_gesture_bm`). Document the observed tap count and adjust only if requested.

### Verification & Pass Criteria
- After a reboot (without touching Settings), `adb shell getprop sys.touch.single_en.enable` == `1`.
- Zero `avc: denied` on `proc_touchpanel` or `sys.touch`.
- Tapping a completely black screen (AOD off or past 10s timeout) reliably wakes the display.

---

## Issue 4 — Double-Tap to Lock

### Verified Facts
HyperOS splits this into **two distinct features**:
1. **Lockscreen double-tap to sleep — ALREADY implemented in `MiuiSystemUI.apk`:**
   - `work/gate4_2/MiuiSystemUI_42c_d/smali/com/android/keyguard/panel/KeyguardPanelViewController.smali:10171` creates `DoubleTapHelper` and wires it to `KeyguardPanelViewInjector$bindView$2.onDoubleTap()` (`work/gate4_2/MiuiSystemUI_42c_d/smali/com/android/keyguard/injector/KeyguardPanelViewInjector$bindView$2.smali`), which calls `PowerManager.goToSleep(uptimeMillis())`.
   - On phones, it shares the combined `gesture_wakeup` toggle (`work/gate4_1/decoded/Settings/res/values/strings.xml:1412`: `"Double-tap on lock screen or AOD to wake/sleep the screen. A combined toggle on phones."`).
   - `work/gate5/device_features/Tetris_live.xml` already sets `<bool name="support_gesture_wakeup">true</bool>`.
2. **Homescreen (launcher) double-tap to lock — owned by `MiuiHome.apk`:**
   - `/product/priv-app/MiuiHome/MiuiHome.apk` in `redmi_global` had **zero** `double_tap` / `double_click` lock methods in a DEX string scan. (Check `xiaomi17tpro_cn` / `pandora` donors during Gate 6.)

### Diagnostic Pre-Check (Read-Only ADB)
1. Double-tap an empty area of the **Lockscreen** with `gesture_wakeup=1`, and inspect:
   ```bash
   adb shell dumpsys activity service com.android.systemui/.SystemUIService | grep -E "mActivated=|SUPPORT_GESTURE_WAKEUP|doubleTap"
   ```
2. Check donor `MiuiHome.apk` in `work/gate1/xiaomi17tpro_cn/product.img` and `work/gate1/pandora/product.img` (path `/priv-app/MiuiHome/MiuiHome.apk`) for native `double_tap` / lockscreen-sleep strings or Home screen settings toggles.

### Ranked Fix Steps
1. **Step 4A — Lockscreen double-tap to sleep:**
   - If empty-area lockscreen double-tap does not sleep, inspect `KeyguardPanelViewInjector.smali` (`wakeObserver`, `doubleTapExcludeRect`, `KeyguardCommonSettingObserver.isDoubleTapToSleep()`) to find the gate returning `false` and fix it.
2. **Step 4B — Homescreen (or status bar) double-tap to lock:**
   - First check if Gate 6's donor `MiuiHome.apk` (`xiaomi17tpro_cn` or `pandora`) natively ships "Double tap to lock screen" — if yes, enable via Gate 6 swap (zero custom smali).
   - If HyperOS 4 `MiuiHome` still omits it natively, **ask the user which option they prefer**:
     - *(a)* Patch `Workspace` / `DragLayer` `GestureDetector.SimpleOnGestureListener.onDoubleTap` in `MiuiHome.apk` to call `PowerManager.goToSleep()` / `KeyEvent(KEYCODE_SLEEP)` (requires `DEVICE_POWER` privapp permission on `MiuiHome` + re-signing `MiuiHome.apk`).
     - *(b)* Add double-tap-to-sleep on the **status bar** in `MiuiSystemUI.apk` (`PhoneStatusBarView` -> `PowerManager.goToSleep()`), which already holds `DEVICE_POWER` and avoids touching `MiuiHome.apk`.

### Verification & Pass Criteria
- Double-tapping an empty lockscreen area puts the phone to sleep immediately.
- Homescreen (or status bar, per user preference) double-tap locks cleanly without breaking icon taps, folders, or swipes.

---

## Issue 5 — Face Unlock Enrollment Completion Animation (`Settings.apk`)

### Verified Facts
- **Raw animation assets inside `Settings.apk` are 100% byte-identical** across `redmi_global`, `xiaomi17tpro_cn`, and `pandora` (`OS4.0.10.0.XBLCNXM` flagship CN):
  - `res/raw/miui_face_input_success_animate.json` — `78,129 B`, SHA-256 prefix `bf5ae7ea77963e52`
  - `res/raw/miui_facea_input_success.mp4` — `180,734 B`, SHA-256 prefix `7cd6ef3609bb0787`
  - `res/raw/miui_face_input_progress_0.json` — `77,489 B`, SHA-256 prefix `63fe0eada6975131`
- Inside `work/gate4_1/decoded/Settings/smali_classes3/com/android/settings/faceunlock/MiuiNormalCameraMultiFaceInput$NewMultiFaceEnrollFragment.smali`:
  - `<clinit>` (line `626`) reads `persist.vendor.miface.info.enroll_version` (default `1` -> `FACE_INPUT_MULTI_STEP = 5`; `!= 1` -> `9` steps using `miui_face_input_progress_8_1..8.json`).
  - `startFaceInputSuccessAnimation()` (line `2776`) already loads `miui_face_input_success_animate` into `mFaceInputSuccess` (`LottieAnimationView`) and runs a `miuix.animation.Folme` `mFaceInputCameraPreviewScale` (`cubicOut(500ms)`) animation.
- AOSP `res/layout/face_enroll_finish.xml` and legacy `MiuiFaceDataInput.smali` also exist in `Settings.apk`.
- Gate 4.1 patched `NewMultiFaceEnrollFragment.initProgressView()` (line `1640`) to attach animator listener `$15` (`MiuiNormalCameraMultiFaceInput$NewMultiFaceEnrollFragment$15.smali`) to `circle_0` (which triggers `startFaceInputSuccessAnimation()` when `mFaceEnrollSucceed` is `true`).

### Diagnostic Pre-Check (Run AFTER Gate 5 Group 5a Raises `computility=6/4`)
1. Re-test Face Unlock enrollment after Gate 5 Group 5a (`ro/persist.sys.computility=6`, `V2=4`, `advanced_visual_release=3`).
2. During enrollment, verify the exact Activity/Fragment running:
   ```bash
   adb shell dumpsys activity top | grep -iE "ACTIVITY|Face|Enroll"
   adb logcat -d | grep -iE "NewMultiFaceEnroll|MiuiFaceDataInput|FaceEnroll|startFaceInputSuccess"
   ```
3. Diff `NewMultiFaceEnrollFragment.smali` and `KeyguardSettingsFaceUnlockUtils.smali` between `work/gate4_1/decoded/Settings`, `xiaomi17tpro_cn`, and `pandora` `Settings.apk` (`work/gate1/{xiaomi17tpro_cn,pandora}/system_ext.img`). Also check `persist.vendor.miface.info.enroll_version` inside `work/gate5/props/`.

### Ranked Fix Steps
1. **Step 5A:** Verify whether Gate 5 Group 5a's flagship `computility` tier already upgrades the completion animation. If `pandora` / `warhol` sets `persist.vendor.miface.info.enroll_version=2`, test setting it to `2` (enabling the 9-step Lottie flow) and confirm it works with CMF's face unlock backend.
2. **Step 5B:** If `Settings` launches legacy `MiuiFaceDataInput` or AOSP `face_enroll_finish.xml` instead of `NewMultiFaceEnrollFragment`, inspect `KeyguardSettingsFaceUnlockUtils.smali` (`support_multi_face_input` / `support_multi_face_input_global` / region checks) and route to `NewMultiFaceEnrollFragment`.
3. **Step 5C:** If `pandora`/`warhol` `Settings.apk` has newer `NewMultiFaceEnrollFragment` smali or layout resources (`res/layout/miui_face_enroll.xml`), port only that diff cleanly. Also check that Gate 4.1's `circle_0` `$15` listener does not short-circuit multi-ring progress animation before `startFaceInputSuccessAnimation()`.

### Verification & Pass Criteria
- Face Unlock enrollment finishes with the smooth HyperOS flagship Lottie + Folme completion animation (no bare static checkmark popup), zero crashes, and enrolled face unlocks cleanly on lockscreen.

---

## Issue 6 — Camera (`NTCamera` / `MiuiCamera` / GCam)

### Verified Facts
- Live `dumpsys media.camera` confirms Nothing's `nos5` camera HAL exposes **MediaTek (`com.mediatek.*`)** vendor tags (HDR, MFNR, multi-cam, EIS, AOV, Video AINR) and **zero `com.xiaomi.*` vendor tags**.
- Open Camera already launches fast after Gate 4's `cameraserver` SELinux fixes (`mtk_hal_atms_service`, `vendor_default_prop`, `vendor_turbosched_prop`).
- **`NTCamera.apk` (`work/gate4_2/nos5_ref/NTCamera/NTCamera.apk`, `139 MB`) is self-contained and strongly viable:**
  - Package: `com.nothing.camera` (compiled SDK `36`).
  - **No `sharedUserId`**.
  - **No required `<uses-library>`** (`androidx.window.extensions` and `androidx.window.sidecar` are `required="false"`).
  - All `<uses-native-library>` entries are `required="false"`.
  - Bundles its own `arm64-v8a` JNI/algo `.so` libs (`libarcsoft_*`, `libRawDeepDenoise*`, `libdualCamBokeh*`, etc.).
  - Stock `Tetris-C5.0` privapp whitelist already exists at `/etc/permissions/privapp-permissions-NTCamera.xml` in `Tetris-C5.0/system_ext.img` (lists 17 permissions including `SYSTEM_CAMERA`, `mediatek.permission.ACCESS_APU_SYS`, `WRITE_SECURE_SETTINGS`, `CONTROL_DISPLAY_BRIGHTNESS`, `DEVICE_POWER`, `STATUS_BAR_SERVICE`, `STATUS_BAR`).
  - DEX references to check before integrating: `com.nothing.algolib.cameraufs.INtCamService` (optional/vendor?), `com.nothing.gallery` (thumbnail view; `NTGallery.apk` `86 MB` and `NTGalleryMediaProxy.apk` `2.1 MB` are available in `work/gate4_2/nos5_ref/`), and any non-bundled `com.nothing.os.*` / `CustomPropInterface.jar` framework calls.
- **`MiuiCamera.apk` (`/product/priv-app/MiuiCamera/MiuiCamera.apk`, v`6.7.000710.0`) is already installed** on the phone, but expects Xiaomi HAL3 vendor tags (`com.xiaomi.camera.*`) and `malachite` sensor/camera configs in `Tetris.xml` that CMF's Nothing MTK HAL does not provide.

### Ranked Fix Steps
1. **Option A (RECOMMENDED — Port `NTCamera` into `/work/current/system_ext/priv-app/NTCamera/`):**
   - Pre-check DEX imports of `NTCamera.apk` against HyperOS `framework.jar` for any missing `com.nothing.*` / `android.os.*` APIs, and check `adb shell service list | grep -iE "ntcam|camera"` for `INtCamService`.
   - Copy `work/gate4_2/nos5_ref/NTCamera/NTCamera.apk` (omit `oat/` so Android 17 ART compiles fresh) to `/work/current/system_ext/priv-app/NTCamera/NTCamera.apk` (`0644`, `u:object_r:system_file:s0`).
   - Extract `/etc/permissions/privapp-permissions-NTCamera.xml` from `Tetris-C5.0/system_ext.img` into `/work/current/system_ext/etc/permissions/privapp-permissions-NTCamera.xml` (`0644`, `u:object_r:system_file:s0`).
   - **Bootloop check:** Audit every permission listed in `privapp-permissions-NTCamera.xml` (especially `android.permission.STATUS_BAR_SERVICE` and `mediatek.permission.ACCESS_APU_SYS`) against HyperOS `system_ext/etc/permissions/` & `framework-res.apk` to avoid a `PackageManager` privapp-whitelist enforcement bootloop. Remove any undefined custom permission if strict enforcement rejects it.
   - Repack `system_ext.img` (confirming `super` headroom; `NTCamera.apk` adds ~139 MB vs ~1,000 MiB free headroom), flash, launch `NTCamera`, and capture `logcat` for any `ClassNotFoundException`, `UnsatisfiedLinkError`, missing privapp permission, or SELinux AVC denials (`priv_app` -> `vendor_nt_*` / `vendor_camera_*`).
   - Test back/front photo, portrait/bokeh, HDR, night mode, video (1080p/4K), and thumbnail launch (if thumbnail click requires `NTGallery`, either patch intent to MIUI Gallery or optionally add `NTGalleryMediaProxy.apk`).
2. **Option B (Diagnostic check on existing `MiuiCamera` — secondary):**
   - Run `adb shell am start -n com.android.camera/.Camera` and capture `logcat` to document exact HAL/vendor-tag crashes (`com.xiaomi.camera.*`, `Tetris.xml` camera IDs). Only attempt `MiuiCamera` patching if `NTCamera` hits an unfixable blocker **and** the user specifically requests `MiuiCamera`.
3. **Option C (GCam Port — zero-risk fallback):**
   - User-installed GCam port (e.g., BSG/LMC/AGC for Dimensity/MTK Camera2) alongside Open Camera requires zero system partition changes and keeps the build unrooted.

### Verification & Pass Criteria
- `NTCamera` opens cleanly with a fast viewfinder, captures back/front photos, portrait, HDR, and video with audio without crashes or SELinux denials, and saves/opens media in Gallery.
