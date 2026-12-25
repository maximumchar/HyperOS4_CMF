# Unhidden Settings & Unlocked Flagship Features — HyperOS 4 on CMF Phone 1 (`Tetris`)

> This guide lists every hidden setting, visual tier, and flagship HyperOS 4 feature that was **unhidden or unlocked** on your CMF Phone 1 (`Tetris`, A015) across **Gate 4.1**, **Gate 4.2**, **Gate 5 (5a–5d)**, and **Builds S1–S4**.
>
> Flags are sourced from **Xiaomi 17T Pro CN (`warhol`)**, **Xiaomi 17 Pro CN (`pandora`, `OS4.0.10.0.XBLCNXM`)**, and **Nothing OS 5 (`Tetris-C5.0`)**.
>
> *Status (`2026-12-26`):* **Build S4 (`product.img`, `874a506f...`) and Build S3e (`system_ext.img`, `228a6961...` — `NTCamera` live viewfinder, mode switch, & Home gesture pill) are now LIVE & VERIFIED** alongside Build S2 (`system_a`, Fullscreen AOD working). See Section 7 for upcoming CN-exclusive / `IS_INTERNATIONAL_BUILD`-gated items queued next.

---

## 1. Display, Color & Eye Care

| Feature / Setting | Where to Find It | What It Does | Flag / Prop / Overlay That Unhid It |
|---|---|---|---|
| **Material style (Classic vs Soft Light Glass / Bionics)** | Settings → Display & brightness → Material style | Switches Control Center & system panels between Classic translucent glass and Soft Light / Bionic Glass shaders. | `persist.sys.bionic_material_supported=true` (Gate 5a) |
| **Live Background Blur & Real Frosted Control Center** | Settings → Display & brightness → Advanced textures (always on by default) | Replaces the flat/screenshot-blur Control Center fallback with real-time tinted frosted glass cards, borders, media player, and sliders. | `persist.sys.background_blur_supported=true`, `persist.sys.background_blur_status_default=true`, `persist.sys.advanced_visual_release=3`, `persist.sys.vk.com.android.systemui=0` (OpenGL ES), plus `CmfSystemUIResOverlay`: `shade_screenshot_blur=false`, `force_shade_low_end_anim=false` (Gates 5a, 5c, 5d) |
| **Color Scheme / Original Color PRO / Advanced Color** | Settings → Display & brightness → Color scheme | Unlocks flagship color tuning, Vivid/Saturated/Original color modes, and persistent display color profiles across reboots. | `support_screen_optimize=true`, `support_true_color=true`, `support_simplified_colormode=true`, `support_screen_color_persist=true` (Gate 5c & Build S4) |
| **TrueTone / Adaptive Colors** | Settings → Display & brightness → Color scheme → Adaptive colors | Adjusts screen white balance dynamically to ambient light. | `support_truetone=true`, `support_nature_mode=true`, `persist.sys.color_sample_enabled=true` (Gates 5a & 5c) |
| **HDR Enhancement** | Settings → Display & brightness → AI image engine / HDR | Enables software HDR enhancement for supported video/image playback. | `support_hdr_enhance=true` (Build S4) |
| **Sunlight Mode** | Settings → Display & brightness → Brightness level | Boosts legibility automatically when outdoors in bright sunlight (when auto-brightness is off). | `config_sunlight_mode_available=true` (Build S4) |
| **Smart Auto-Brightness & Per-App Brightness** | Settings → Display & brightness (automatic) | Optimizes brightness curves per app category and dims brightness gracefully for specific apps. | `support_autobrightness_optimize=true`, `support_autobrightness_by_application_category=true`, `support_decrease_brightness_spec_app=true` (Build S4) |
| **Qingshan Eye Care / Reading Mode & Rhythmic Eye Care V2** | Settings → Display & brightness → Reading mode | Enables paper texture (`max_texture=30`), OpenGL Qingshan eye care, and time-of-day rhythmic color temperature adjustment. | `support_qingshan_eyecare=true`, `support_qingshan_eyecare_for_gl=true`, `paper_eyecare_max_texture=30`, `is_rhythmic_mode_v2_supported=true` (Gate 5c) |
| **Force Peak Refresh Rate (120 Hz Lock)** | Settings → Developer options → Force peak refresh rate & Display → Refresh rate (Custom 60/120 Hz) | Unhides the AOSP/HyperOS Developer toggle and locks Custom 60 Hz (`[60, 60]`) and Custom 120 Hz (`[120, 120]`) without idling down to 20 Hz / 60 Hz. | `CmfSettingsResOverlay`: `config_show_smooth_display=true` + `DisplayModeDirectorImpl` `[min, max]` lock (Gate 4.2b) |
| **Smart Orientation & Rotation Calibration** | Settings → Display & brightness (automatic / sensor) | Improves portrait/landscape rotation responsiveness and calibration. | `ro.config.miui_smart_orientation_enable=true`, `support_rotate_calibrate=true` (Gates 5a & 5c) |
| **Dark Mode Notification / Per-App Tuning** | Settings → Display & brightness → Dark mode options | Enables enhanced dark mode alerts/controls for apps. | `support_dark_mode_notify=true` (Build S4) |

---

## 2. Home Screen, Recents & Flagship Visual Tier

| Feature / Setting | Where to Find It | What It Does | Flag / Prop / Overlay That Unhid It |
|---|---|---|---|
| **iOS-Style Stacked Recents ("Stack")** | Settings → Home screen → Arrange items in Recents → **Stack** | Switches recent apps to the overlapping stacked card carousel (previously hidden on Redmi mid-range tier `computility=3`). Note: Global `MiuiHome 8.01.03.339` and Xiaomi 17 Pro CN `8.01.03.338` share the exact same HyperLauncher commit (`31f3d6c0`) with Stack built in. | `ro/persist.sys.computility.{cpulevel,gpulevel}=6`, `ro/persist.sys.computilityV2.{cpulevel,gpulevel,devicelevel}=4` (Gate 5a) |
| **Double Tap to Lock Screen** | Settings → Home screen → Double tap to lock screen *(and Lockscreen empty area)* | Double-tapping empty space on the Home screen or Lockscreen puts the phone to sleep immediately. | Built into `MiuiHome 8.01.03.339` (`preference_gesture_tap_lock`) + Lockscreen `DoubleTapHelper` via `gesture_wakeup=1` |
| **Real Smooth Corners, MiShadow & Full-Size Effects** | System-wide (icons, folders, popups, floating windows, recents) | Activates real GPU rounded corners (`support_{view,window}_smoothcorner=true`), drop shadows (`support_{view,window}_mishadow=true`), and flagship transition curves instead of low/mid-tier fallbacks. | `computility=6/V2=4`, `advanced_visual_release=3`, `is_full_size_effect=true` (Gate 5a & Build S4) |
| **HyperIsland Full Animations & Fling Scroll Optimization** | System-wide (Dynamic Island, scrolling lists) | Turns off `MINIMAL_ANIMATION_ENABLED` on HyperIsland and enables SurfaceFlinger fling scroll smoothing. | `computility=6/V2=4`, `ro.fling.optimize.sf.device=true`, `support_fling_optimize=true` (+ blacklist for `com.miui.home`, `com.tencent.mm`, `com.tencent.mobileqq`, `com.whatsapp`) (Gates 5a & 5c) |

---

## 3. Always-On Display, Lockscreen & Biometrics

| Feature / Setting | Where to Find It | What It Does | Flag / Prop / Overlay That Unhid It |
|---|---|---|---|
| **"Always on" AOD Mode & Fullscreen AOD** | Settings → Always-on display & Lock screen | Unhides the permanent "Always on" radio button and Fullscreen AOD themes, and clamps `STATE_DOZE_SUSPEND (4) -> STATE_DOZE (3)` with a `0.0314f` (~31 nits) brightness floor to eliminate the 10-second green/black bars. **User verified (`2026-12-26`): Fullscreen AOD works completely; normal/standard AOD themes still do not work yet (queued for fix).** | `is_video_screen=false`, `is_only_support_keycode_goto=false`, `support_aod_fullscreen=true`, `CmfSystemUIResOverlay`: `config_support_aod_feature_for_device=true`, `PowerManagerService` doze clamp (Gate 4.1 & Build S2) |
| **Black-Screen Tap-to-Wake** | Settings → Always-on display & Lock screen → Double tap to wake or turn off screen | Fixes SELinux `system_private_prop` denial so `sys.touch.single_en.enable=1` is set unconditionally at boot for `focaltech_tp.ko` (`/proc/touchpanel/gesture_mode`). | `support_gesture_wakeup=true`, `sys.touch. u:object_r:system_prop:s0`, `TouchWakeUpFeatureManager` patch (Build S1) |
| **Under-Display Fingerprint (`FOD`) & Screen-Off FOD** | Settings → Fingerprints, face data, and screen lock | Sets `sys.touch.fod_en.enable=1` at boot, fixes `BiometricScheduler` `0L -> -1L` requestId wildcard, and delays `onUdfpsUiEvent(2)` (`ISession.onUiReady`) by 40 ms so Goodix optical HBM spot captures reliably. | `ro.hardware.fp.fod=true`, `ro.hardware.fp.fod.location=447,2016`, `sys.touch.fod_en.enable=1`, `MiuiGxzwIconView` patch (Gate 4.1 & Build S1) |
| **Face Unlock Flagship Completion Animation** | Settings → Fingerprints, face data, and screen lock → Face unlock | Attaches completion listener to `circle_0` and runs under flagship `computility=6/V2=4` & `advanced_visual_release=3`. | `NewMultiFaceEnrollFragment` patch + `computility=6/4` (Gates 4.1 & 5a) |

---

## 4. Sidebar, Floating Windows, Casting, Audio & Network

| Feature / Setting | Where to Find It | What It Does | Flag / Prop / Overlay That Unhid It |
|---|---|---|---|
| **Video Toolbox (Sidebar)** | Settings → Additional settings → Floating windows → Sidebar / Video toolbox | Unhides the slide-out sidebar overlay while watching videos for quick tools, cast, and screen off playback. | `is_support_video_tool_box=true` (Build S4) |
| **Conversation Toolbox / VoIP Call Recording** | Sidebar while in supported voice/VoIP call apps | Unhides the call/conversation toolbox hook. | `support_conversation_toolbox_voiprecord=true` (Build S4) |
| **Floating Window Blur Cover** | System-wide (floating/mini windows) | Enables smooth translucent cover styling when resizing/minimizing small windows. | `support_small_win_cover=true` (Build S4) |
| **Bluetooth Audio Sharing & Fast Connect** | Settings → Bluetooth / Connected devices | Unhides dual-Bluetooth audio sharing and quick accessory pairing UI. | `support_audio_share=true`, `support_bluetooth_fast_connect=true` (Build S4) |
| **Private Cast (Hide Notifications While Casting)** | Control Center / Settings → Connection & sharing → Cast | Hides private notifications and incoming calls on external displays while casting. | `support_miplay_cast_privacy=true` (Build S4) |
| **Preferred Network Type (5G / 4G / 3G / 2G)** | Settings → Mobile networks → SIM card → Preferred network type | Restores the full 5G/4G/3G/2G selector menu that was previously empty. | `CustFeatureResolveHelper` `/product/` path fix + `cust_features.xml` entries (Gate 4.2a) |
| **Disable Full-Screen Notification Pop-Up** | System-wide (full-screen apps/games) | Suppresses intrusive full-screen system notification pop-ups. | `ro.display.disable_notify_pop_up=true` (Gate 5a) |

---

## 5. Gallery, Utilities & Device Identity

| Feature / Setting | Where to Find It | What It Does | Flag / Prop / Overlay That Unhid It |
|---|---|---|---|
| **Gallery Built-In Video Compression** | Gallery → Open video → Edit / More → Compress | Enables in-app video size compression. | `gallery_support_video_compress=true` (Build S4) |
| **Gallery Print & Screenshots v1** | Gallery → Share / Print | Enables direct printing and updated screenshot integration inside Gallery. | `gallery_support_print=true`, `gallery_screenshots_version=1` (Gate 5c) |
| **QR Code Auto-Brightness Limit** | System-wide (scanning/displaying QR codes) | Prevents blinding full-nit brightness jumps when showing QR codes in dark environments. | `support_limit_QRCode_brightness=true` (Gate 5c) |
| **Flagship Xiaomi Identity Flag** | Internal feature gates across MIUI/HyperOS apps | Unlocks Xiaomi-exclusive software UI gates otherwise hidden when `is_xiaomi=false` (Redmi/POCO mode). | `is_xiaomi=true` (Build S4) |

---

## 6. Intentionally NOT Enabled *(Hardware Absent on CMF Phone 1)*

To prevent broken menus, battery drain, or crashes, hardware-only flags from `pandora.xml` (Xiaomi 17 Pro CN) were **intentionally kept off**:

- **Camera / Optical hardware:** `support_leica`, telephoto/macro/periscope/OIS/laser/ToF flags *(Nothing Camera `NTCamera` handles CMF's exact MTK sensors instead)*
- **Missing radios & sensors:** NFC, IR Blaster (`support_ir`), Wireless Charging, UWB, Satellite, Hall Sensor (`support_hall_sensor`), Dual-Frequency GPS (`support_dual_gps`)
- **Missing display hardware:** Secondary/Rear Display (`support_rear_*`), Foldable/Flip dual-screen (`is_foldable`, `is_flip`), 144 Hz (`support_max_fps=144`), 2K/WQHD, LTPO, 12-bit backlight (`support_12bit_backlight`), Ultrasonic FP, Round-corner cutout mask (`support_round_corner`)
- **SoC-mismatched / China-AI-only:** Qualcomm Audio (`support_qcom_sound`), `support_lhdc_offload`, `support_aod_aon` / `support_owner_faces_aon` (always-on gaze camera), `support_main_xiaoai` (XiaoAI), `gallery_use_mace`

---

## 7. Queued / Not Yet Audited *(CN Xiaomi 17 Pro `pandora` & `IS_INTERNATIONAL_BUILD`-Gated Extras)*

These classic MIUI/HyperOS CN customization features are **queued for the next pass / Gate 6** (kept in English UI):

- **Different charging animations settings** (charging animation style picker hidden/missing on Global)
- **Full `IS_INTERNATIONAL_BUILD` / CN `pandora` audit** across `Settings`, `MIUIAod`, `MiuiSystemUI`, `SecurityCenter`, `Gallery`, and `MiuiHome` (battery/charging controls, local personalization, etc.)
- **Standard (non-fullscreen) AOD themes fix** (Fullscreen AOD already verified working)
- **Super Wallpapers & local customization** (preventing unwanted Theme Store redirects; evaluate `pandora` `ai_wallpaper`, `MIUIThemeManager`, and sideloadable `MiuiSuperWallpaper*` APKs)
