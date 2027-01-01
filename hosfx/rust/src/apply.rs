use std::fs;
use std::path::Path;

use crate::props::{get_flag, PropStore};
use crate::xml_patch::apply_bool_patches;

pub const META_DIR: &str = "/metadata/hosfx";
pub const FAIL_FILE: &str = "/metadata/hosfx/fail_count";
pub const LOG_FILE: &str = "/metadata/hosfx/last_run.log";
pub const ORIG_XML: &str = "/product/etc/device_features/Tetris.xml";
pub const OUT_XML: &str = "/metadata/hosfx/Tetris.xml";

const SAFE_MODE_THRESHOLD: u32 = 5;

const XML_FLAGS: &[(&str, &str)] = &[
    ("xml_gamemode_hdr", "1"),
    ("xml_travel_comfort", "1"),
    ("xml_gamepad_shortcut", "1"),
    ("xml_night_wakeup", "1"),
    ("xml_night_driving", "1"),
    ("xml_lhdc_offload", "1"),
    ("xml_24bit_record", "1"),
    ("xml_hide_dc_toggle", "1"),
    ("xml_aod_grayscale", "0"),
    ("xml_aod_localized_bright", "1"),
    ("xml_bt_boost", "1"),
    ("xml_voip_record", "1"),
    ("xml_video_toolbox", "1"),
    ("xml_full_size_effect", "1"),
    ("xml_sunlight_mode", "1"),
    ("xml_hdr_enhance", "1"),
    ("xml_audio_share", "1"),
    ("xml_screen_optimize", "1"),
];

const XML_BOOL_MAP: &[(&str, &str, &str)] = &[
    ("support_displayfeature_gamemode_HDR", "xml_gamemode_hdr", "1"),
    ("support_travel_comfort_solution", "xml_travel_comfort", "1"),
    ("support_gamepad_gamebooster_shortcut", "xml_gamepad_shortcut", "1"),
    ("support_night_wakeup_mode", "xml_night_wakeup", "1"),
    ("support_night_wakeup_mode_setting", "xml_night_wakeup", "1"),
    ("support_night_driving_mode", "xml_night_driving", "1"),
    ("support_lhdc_offload", "xml_lhdc_offload", "1"),
    ("support_24bit_record", "xml_24bit_record", "1"),
    ("hide_flicker_backlight", "xml_hide_dc_toggle", "1"),
    ("is_aod_need_grayscale", "xml_aod_grayscale", "0"),
    ("support_special_localized_aod_brightness", "xml_aod_localized_bright", "1"),
    ("support_bluetooth_boost", "xml_bt_boost", "1"),
    ("support_conversation_toolbox_voiprecord", "xml_voip_record", "1"),
    ("is_support_video_tool_box", "xml_video_toolbox", "1"),
    ("is_full_size_effect", "xml_full_size_effect", "1"),
    ("config_sunlight_mode_available", "xml_sunlight_mode", "1"),
    ("support_hdr_enhance", "xml_hdr_enhance", "1"),
    ("support_audio_share", "xml_audio_share", "1"),
    ("support_screen_optimize", "xml_screen_optimize", "1"),
];

pub fn parse_fail_count(raw: &str) -> u32 {
    let trimmed = raw.trim();
    if trimmed.is_empty() || !trimmed.bytes().all(|b| b.is_ascii_digit()) {
        return 0;
    }
    trimmed.parse::<u32>().unwrap_or(0)
}

pub fn next_fail_count(raw_existing: &str, req_safe: &str) -> u32 {
    let mut count = parse_fail_count(raw_existing);
    if req_safe == "0" && count >= SAFE_MODE_THRESHOLD {
        count = 0;
    }
    count.saturating_add(1)
}

pub fn should_enter_safe_mode(next_count: u32, req_safe: &str) -> bool {
    next_count >= SAFE_MODE_THRESHOLD || req_safe == "1"
}

pub fn run(props: &dyn PropStore, dry_run: bool) -> Result<(), String> {
    if !dry_run {
        let _ = fs::create_dir_all(META_DIR);
    }

    let raw_count = fs::read_to_string(FAIL_FILE).unwrap_or_default();
    let req_safe = props.get("persist.sys.hosfx.safe_mode");
    let next = next_fail_count(&raw_count, &req_safe);

    if !dry_run {
        fs::write(FAIL_FILE, format!("{next}\n"))
            .map_err(|e| format!("failed to write {FAIL_FILE}: {e}"))?;
    }

    if should_enter_safe_mode(next, &req_safe) {
        for &(k, v) in &[
            ("persist.sys.hosfx.safe_mode", "1"),
            ("persist.sys.background_blur_supported", "false"),
            ("persist.sys.background_blur_status_default", "false"),
            ("persist.sys.advanced_visual_release", "0"),
            ("persist.sys.bionic_material_supported", "false"),
            ("persist.sys.color_sample_enabled", "false"),
            ("persist.sys.hdr_dimmer_supported", "false"),
            ("persist.sys.hdr_dimmer.hight_perf_mode", "false"),
            ("persist.sys.hdr_dimmer_for_video_supported", "false"),
            ("persist.sys.support_ultra_hdr", "false"),
            ("persist.sys.vk.com.android.systemui", "0"),
            ("persist.sys.computility.cpulevel", "3"),
            ("persist.sys.computility.gpulevel", "3"),
            ("persist.sys.computilityV2.cpulevel", "2"),
            ("persist.sys.computilityV2.gpulevel", "2"),
            ("persist.sys.computilityV2.devicelevel", "2"),
        ] {
            props.set(k, v)?;
        }
        let line = format!("SAFE_MODE fail_count={next} xml_bind=SKIPPED");
        if !dry_run {
            let _ = fs::write(LOG_FILE, format!("{line}\n"));
        }
        props.log(
            "Hosfx",
            &format!("SAFE MODE active (fail_count={next}): visuals & XML overrides skipped"),
        );
        return Ok(());
    }

    let blur = get_flag(props, "blur", "1");
    if blur == "1" {
        props.set("persist.sys.background_blur_supported", "true")?;
        props.set("persist.sys.background_blur_status_default", "true")?;
        props.set("persist.sys.advanced_visual_release", "6")?;
    } else {
        props.set("persist.sys.background_blur_supported", "false")?;
        props.set("persist.sys.background_blur_status_default", "false")?;
        props.set("persist.sys.advanced_visual_release", "0")?;
    }

    let bionic = get_flag(props, "bionic_glass", "1");
    props.set(
        "persist.sys.bionic_material_supported",
        if bionic == "1" { "true" } else { "false" },
    )?;

    let colors = get_flag(props, "color_sample", "1");
    props.set(
        "persist.sys.color_sample_enabled",
        if colors == "1" { "true" } else { "false" },
    )?;

    let tier = get_flag(props, "computility_tier", "1");
    if tier == "1" {
        props.set("persist.sys.computility.cpulevel", "6")?;
        props.set("persist.sys.computility.gpulevel", "6")?;
        props.set("persist.sys.computilityV2.cpulevel", "4")?;
        props.set("persist.sys.computilityV2.gpulevel", "4")?;
        props.set("persist.sys.computilityV2.devicelevel", "4")?;
    } else {
        props.set("persist.sys.computility.cpulevel", "3")?;
        props.set("persist.sys.computility.gpulevel", "3")?;
        props.set("persist.sys.computilityV2.cpulevel", "2")?;
        props.set("persist.sys.computilityV2.gpulevel", "2")?;
        props.set("persist.sys.computilityV2.devicelevel", "2")?;
    }

    let hdr = get_flag(props, "hdr_dimmer", "1");
    let hdr_b = if hdr == "1" { "true" } else { "false" };
    props.set("persist.sys.hdr_dimmer_supported", hdr_b)?;
    props.set("persist.sys.hdr_dimmer.hight_perf_mode", hdr_b)?;
    props.set("persist.sys.hdr_dimmer_for_video_supported", hdr_b)?;
    props.set("persist.sys.support_ultra_hdr", hdr_b)?;

    let perf = get_flag(props, "perf_boost", "1");
    let perf_b = if perf == "1" { "true" } else { "false" };
    props.set("persist.sys.turbosched.home_boost", perf_b)?;
    props.set("persist.sys.touch_up_boost.enable", perf_b)?;
    props.set("persist.sys.speedui_boost_start_enable", perf_b)?;
    props.set("persist.sys.smartpower.multitask.sched.support", perf_b)?;

    let keep_rn = get_flag(props, "keep_rendernode", "1");
    props.set(
        "persist.sys.trim_rendernode.enable",
        if keep_rn == "1" { "false" } else { "true" },
    )?;

    let vk = get_flag(props, "sysui_vk", "0");
    props.set(
        "persist.sys.vk.com.android.systemui",
        if vk == "1" { "1" } else { "0" },
    )?;

    // Flash-less Tetris.xml overrides via native bind mount.
    let xml_changed = XML_FLAGS.iter().any(|&(id, def)| {
        let v = props.get(&format!("persist.sys.hosfx.{id}"));
        !v.is_empty() && v != def
    });

    let mut xml_status = "DEFAULT";
    if xml_changed && Path::new(ORIG_XML).is_file() {
        let orig = fs::read_to_string(ORIG_XML)
            .map_err(|e| format!("failed to read {ORIG_XML}: {e}"))?;
        let patches: Vec<(&str, bool)> = XML_BOOL_MAP
            .iter()
            .map(|&(xml_key, prop_id, def)| (xml_key, get_flag(props, prop_id, def) == "1"))
            .collect();
        let (patched, replaced) = apply_bool_patches(&orig, &patches);
        if dry_run {
            props.log("Hosfx", &format!("[dry-run] would bind-mount {OUT_XML} ({replaced} bool tags patched)"));
            xml_status = "DRY_RUN_BIND";
        } else {
            use std::os::unix::fs::PermissionsExt;
            fs::write(OUT_XML, patched)
                .map_err(|e| format!("failed to write {OUT_XML}: {e}"))?;
            let _ = fs::set_permissions(OUT_XML, fs::Permissions::from_mode(0o644));
            xml_status = if bind_mount(OUT_XML, ORIG_XML).is_ok() {
                "BIND_OK"
            } else {
                "BIND_FAIL"
            };
        }
    }

    let summary = format!(
        "APPLIED fail_count={next} xml={xml_status} blur={blur} bionic={bionic} tier={tier} hdr={hdr} perf={perf} keep_rn={keep_rn} vk={vk}"
    );
    if !dry_run {
        let _ = fs::write(LOG_FILE, format!("{summary}\n"));
    }
    props.log(
        "Hosfx",
        &format!(
            "Applied rs (attempt={next}, xml={xml_status}): blur={blur} bionic={bionic} tier={tier} hdr={hdr} perf={perf} keep_rn={keep_rn} vk={vk}"
        ),
    );
    Ok(())
}

#[cfg(target_os = "linux")]
fn bind_mount(source: &str, target: &str) -> Result<(), std::io::Error> {
    use std::ffi::CString;
    const MS_BIND: usize = 4096;

    extern "C" {
        fn mount(
            source: *const core::ffi::c_char,
            target: *const core::ffi::c_char,
            filesystemtype: *const core::ffi::c_char,
            mountflags: usize,
            data: *const core::ffi::c_void,
        ) -> i32;
    }

    let src = CString::new(source).map_err(|_| std::io::Error::from_raw_os_error(22))?;
    let dst = CString::new(target).map_err(|_| std::io::Error::from_raw_os_error(22))?;
    let rc = unsafe { mount(src.as_ptr(), dst.as_ptr(), std::ptr::null(), MS_BIND, std::ptr::null()) };
    if rc == 0 {
        Ok(())
    } else {
        Err(std::io::Error::last_os_error())
    }
}

#[cfg(not(target_os = "linux"))]
fn bind_mount(_source: &str, _target: &str) -> Result<(), std::io::Error> {
    Err(std::io::Error::from_raw_os_error(38))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn fail_count_matches_shell_rules() {
        assert_eq!(parse_fail_count(""), 0);
        assert_eq!(parse_fail_count("abc"), 0);
        assert_eq!(parse_fail_count("3\n"), 3);
        assert_eq!(next_fail_count("0", ""), 1);
        assert_eq!(next_fail_count("4", ""), 5);
        assert!(should_enter_safe_mode(5, ""));
        assert!(should_enter_safe_mode(1, "1"));
        assert_eq!(next_fail_count("5", "0"), 1);
        assert!(!should_enter_safe_mode(1, "0"));
    }
}
