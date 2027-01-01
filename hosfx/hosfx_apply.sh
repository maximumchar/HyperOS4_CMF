#!/system/bin/sh
# Blocking post-fs-data helper for Hosfx v2.0 (runs after load_persist_props, before zygote).
# Supports: persist.sys.* props + flash-less dynamic Tetris.xml bind-mount + 3-bootloop safe mode.

META_DIR="/metadata/hosfx"
FAIL_FILE="$META_DIR/fail_count"
LOG_FILE="$META_DIR/last_run.log"
ORIG_XML="/product/etc/device_features/Tetris.xml"
OUT_XML="$META_DIR/Tetris.xml"

mkdir -p "$META_DIR" 2>/dev/null
COUNT=0
if [ -f "$FAIL_FILE" ]; then
    RAW=$(cat "$FAIL_FILE" 2>/dev/null)
    case "$RAW" in
        ''|*[!0-9]*) COUNT=0 ;;
        *) COUNT="$RAW" ;;
    esac
fi

REQ_SAFE=$(getprop persist.sys.hosfx.safe_mode)
if [ "$REQ_SAFE" = "0" ] && [ "$COUNT" -ge 5 ]; then
    COUNT=0
fi

NEXT=$((COUNT + 1))
echo "$NEXT" > "$FAIL_FILE"

if [ "$NEXT" -ge 5 ] || [ "$REQ_SAFE" = "1" ]; then
    setprop persist.sys.hosfx.safe_mode 1
    setprop persist.sys.background_blur_supported false
    setprop persist.sys.background_blur_status_default false
    setprop persist.sys.advanced_visual_release 0
    setprop persist.sys.bionic_material_supported false
    setprop persist.sys.color_sample_enabled false
    setprop persist.sys.hdr_dimmer_supported false
    setprop persist.sys.hdr_dimmer.hight_perf_mode false
    setprop persist.sys.hdr_dimmer_for_video_supported false
    setprop persist.sys.support_ultra_hdr false
    setprop persist.sys.vk.com.android.systemui 0
    setprop persist.sys.computility.cpulevel 3
    setprop persist.sys.computility.gpulevel 3
    setprop persist.sys.computilityV2.cpulevel 2
    setprop persist.sys.computilityV2.gpulevel 2
    setprop persist.sys.computilityV2.devicelevel 2
    echo "SAFE_MODE fail_count=$NEXT xml_bind=SKIPPED" > "$LOG_FILE"
    log -t Hosfx "SAFE MODE active (fail_count=$NEXT): visuals & XML overrides skipped"
    exit 0
fi

get_flag() {
    VAL=$(getprop "persist.sys.hosfx.$1")
    if [ -z "$VAL" ]; then
        echo "$2"
    else
        echo "$VAL"
    fi
}

# --- 1. persist.sys.* props ---
BLUR=$(get_flag blur 1)
if [ "$BLUR" = "1" ]; then
    setprop persist.sys.background_blur_supported true
    setprop persist.sys.background_blur_status_default true
    setprop persist.sys.advanced_visual_release 6
else
    setprop persist.sys.background_blur_supported false
    setprop persist.sys.background_blur_status_default false
    setprop persist.sys.advanced_visual_release 0
fi

BIONIC=$(get_flag bionic_glass 1)
[ "$BIONIC" = "1" ] && setprop persist.sys.bionic_material_supported true || setprop persist.sys.bionic_material_supported false

COLORS=$(get_flag color_sample 1)
[ "$COLORS" = "1" ] && setprop persist.sys.color_sample_enabled true || setprop persist.sys.color_sample_enabled false

TIER=$(get_flag computility_tier 1)
if [ "$TIER" = "1" ]; then
    setprop persist.sys.computility.cpulevel 6
    setprop persist.sys.computility.gpulevel 6
    setprop persist.sys.computilityV2.cpulevel 4
    setprop persist.sys.computilityV2.gpulevel 4
    setprop persist.sys.computilityV2.devicelevel 4
else
    setprop persist.sys.computility.cpulevel 3
    setprop persist.sys.computility.gpulevel 3
    setprop persist.sys.computilityV2.cpulevel 2
    setprop persist.sys.computilityV2.gpulevel 2
    setprop persist.sys.computilityV2.devicelevel 2
fi

HDR=$(get_flag hdr_dimmer 1)
if [ "$HDR" = "1" ]; then
    setprop persist.sys.hdr_dimmer_supported true
    setprop persist.sys.hdr_dimmer.hight_perf_mode true
    setprop persist.sys.hdr_dimmer_for_video_supported true
    setprop persist.sys.support_ultra_hdr true
else
    setprop persist.sys.hdr_dimmer_supported false
    setprop persist.sys.hdr_dimmer.hight_perf_mode false
    setprop persist.sys.hdr_dimmer_for_video_supported false
    setprop persist.sys.support_ultra_hdr false
fi

PERF=$(get_flag perf_boost 1)
if [ "$PERF" = "1" ]; then
    setprop persist.sys.turbosched.home_boost true
    setprop persist.sys.touch_up_boost.enable true
    setprop persist.sys.speedui_boost_start_enable true
    setprop persist.sys.smartpower.multitask.sched.support true
else
    setprop persist.sys.turbosched.home_boost false
    setprop persist.sys.touch_up_boost.enable false
    setprop persist.sys.speedui_boost_start_enable false
    setprop persist.sys.smartpower.multitask.sched.support false
fi

KEEP_RN=$(get_flag keep_rendernode 1)
[ "$KEEP_RN" = "1" ] && setprop persist.sys.trim_rendernode.enable false || setprop persist.sys.trim_rendernode.enable true

VK=$(get_flag sysui_vk 0)
[ "$VK" = "1" ] && setprop persist.sys.vk.com.android.systemui 1 || setprop persist.sys.vk.com.android.systemui 0

# Blur smoothness tuning (Option 1 + Option 5 fallback for Instagram Reels / heavy video)
BLUR_LITE=$(get_flag blur_lite_fallback 0)
BLUR_REELS=$(get_flag blur_reels_smooth 1)
if [ "$BLUR_LITE" = "1" ]; then
    setprop persist.sys.background_blur_interval 33
    setprop persist.sys.background_blur_scale 0.33
elif [ "$BLUR_REELS" = "1" ]; then
    setprop persist.sys.background_blur_interval 16
    setprop persist.sys.background_blur_scale 0.4
else
    setprop persist.sys.background_blur_interval 0
    setprop persist.sys.background_blur_scale 0.5
fi

# Inbuilt iOS 27 Control Center plugin bind-mount (no root module required; credit: @kashis_cringey_stuffs)
IOS27_CC=$(get_flag ios27_cc 1)
IOS27_SRC="/system_ext/etc/hosfx/plugins/MIUISystemUIPlugin_iOS27.apk"
CC_DST="/product/app/MIUISystemUIPlugin/MIUISystemUIPlugin.apk"
CC_STATUS="STOCK"
if [ "$IOS27_CC" = "1" ] && [ -f "$IOS27_SRC" ] && [ -f "$CC_DST" ]; then
    if mount -o bind "$IOS27_SRC" "$CC_DST" 2>/dev/null; then
        CC_STATUS="IOS27_BIND_OK"
    else
        CC_STATUS="IOS27_BIND_FAIL"
    fi
fi

# Inbuilt HyperOS 4 Rust/Flutter Launcher Mod bind-mount (credit: @kashis_cringey_stuffs)
RUST_HOME=$(get_flag rust_launcher 1)
RUST_HOME_SRC="/system_ext/etc/hosfx/plugins/MiuiHome_Rust.apk"
HOME_DST="/product/priv-app/MiuiHome/MiuiHome.apk"
HOME_STATUS="STOCK"
if [ "$RUST_HOME" = "1" ] && [ -f "$RUST_HOME_SRC" ] && [ -f "$HOME_DST" ]; then
    if mount -o bind "$RUST_HOME_SRC" "$HOME_DST" 2>/dev/null; then
        HOME_STATUS="RUST_BIND_OK"
    else
        HOME_STATUS="RUST_BIND_FAIL"
    fi
fi

# --- 2. Flash-less dynamic Tetris.xml overrides via bind-mount ---
XML_CHANGED=0
check_xml_flag() {
    FVAL=$(getprop "persist.sys.hosfx.$1")
    if [ -n "$FVAL" ] && [ "$FVAL" != "$2" ]; then
        XML_CHANGED=1
    fi
}

check_xml_flag xml_gamemode_hdr 1
check_xml_flag xml_travel_comfort 1
check_xml_flag xml_gamepad_shortcut 1
check_xml_flag xml_night_wakeup 1
check_xml_flag xml_night_driving 1
check_xml_flag xml_lhdc_offload 1
check_xml_flag xml_24bit_record 1
check_xml_flag xml_hide_dc_toggle 1
check_xml_flag xml_aod_grayscale 0
check_xml_flag xml_aod_localized_bright 1
check_xml_flag xml_bt_boost 1
check_xml_flag xml_voip_record 1
check_xml_flag xml_video_toolbox 1
check_xml_flag xml_full_size_effect 1
check_xml_flag xml_sunlight_mode 1
check_xml_flag xml_hdr_enhance 1
check_xml_flag xml_audio_share 1
check_xml_flag xml_screen_optimize 1

XML_STATUS="DEFAULT"
if [ "$XML_CHANGED" = "1" ] && [ -f "$ORIG_XML" ]; then
    cp "$ORIG_XML" "$OUT_XML"
    patch_bool() {
        KEY="$1"
        PROP_ID="$2"
        DEF="$3"
        V=$(get_flag "$PROP_ID" "$DEF")
        BOOL="false"
        [ "$V" = "1" ] && BOOL="true"
        sed -i "s|<bool name=\"$KEY\">[^<]*</bool>|<bool name=\"$KEY\">$BOOL</bool>|g" "$OUT_XML"
    }
    patch_bool support_displayfeature_gamemode_HDR xml_gamemode_hdr 1
    patch_bool support_travel_comfort_solution xml_travel_comfort 1
    patch_bool support_gamepad_gamebooster_shortcut xml_gamepad_shortcut 1
    patch_bool support_night_wakeup_mode xml_night_wakeup 1
    patch_bool support_night_wakeup_mode_setting xml_night_wakeup 1
    patch_bool support_night_driving_mode xml_night_driving 1
    patch_bool support_lhdc_offload xml_lhdc_offload 1
    patch_bool support_24bit_record xml_24bit_record 1
    patch_bool hide_flicker_backlight xml_hide_dc_toggle 1
    patch_bool is_aod_need_grayscale xml_aod_grayscale 0
    patch_bool support_special_localized_aod_brightness xml_aod_localized_bright 1
    patch_bool support_bluetooth_boost xml_bt_boost 1
    patch_bool support_conversation_toolbox_voiprecord xml_voip_record 1
    patch_bool is_support_video_tool_box xml_video_toolbox 1
    patch_bool is_full_size_effect xml_full_size_effect 1
    patch_bool config_sunlight_mode_available xml_sunlight_mode 1
    patch_bool support_hdr_enhance xml_hdr_enhance 1
    patch_bool support_audio_share xml_audio_share 1
    patch_bool support_screen_optimize xml_screen_optimize 1
    chmod 0644 "$OUT_XML"
    if mount -o bind "$OUT_XML" "$ORIG_XML" 2>/dev/null; then
        XML_STATUS="BIND_OK"
    else
        XML_STATUS="BIND_FAIL"
    fi
fi

echo "APPLIED fail_count=$NEXT xml=$XML_STATUS cc=$CC_STATUS home=$HOME_STATUS blur=$BLUR reels=$BLUR_REELS lite=$BLUR_LITE bionic=$BIONIC tier=$TIER hdr=$HDR perf=$PERF keep_rn=$KEEP_RN vk=$VK" > "$LOG_FILE"
log -t Hosfx "Applied v2 (attempt=$NEXT, xml=$XML_STATUS, cc=$CC_STATUS, home=$HOME_STATUS): blur=$BLUR reels=$BLUR_REELS lite=$BLUR_LITE bionic=$BIONIC tier=$TIER hdr=$HDR perf=$PERF keep_rn=$KEEP_RN vk=$VK"
