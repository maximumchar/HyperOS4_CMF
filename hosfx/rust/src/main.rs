mod apply;
mod governor;
mod props;
mod sysfs;
mod watchdog;
mod xml_patch;

use std::env;
use std::fs;
use std::process::ExitCode;

use crate::apply::{FAIL_FILE, LOG_FILE};
use crate::governor::{decide_profile, GOV_MODE_PROP, GOV_STATE_FILE};
use crate::props::{AndroidProps, PropStore};
use crate::sysfs::{discover_backlight, read_snapshot, ThermalPaths};

fn print_usage() {
    eprintln!(
        "hosfx-rs {} — Native Rust Hosfx boot helper & adaptive glass/FPS governor

USAGE:
  hosfx-rs apply [--dry-run]
  hosfx-rs watchdog [--dry-run]
  hosfx-rs governor [--once] [--dry-run] [--interval SECS]
  hosfx-rs status
",
        env!("CARGO_PKG_VERSION")
    );
}

fn cmd_status() {
    let props = AndroidProps::new(true);
    let thermals = ThermalPaths::discover();
    let backlight = discover_backlight();
    let snap = read_snapshot(&thermals, backlight.as_deref());
    let override_mode = props.get(GOV_MODE_PROP);
    let recommended = decide_profile(&snap, None, &override_mode);

    println!("=== hosfx-rs status ===");
    println!(
        "battery: {}% ({}, temp={})",
        snap.battery_pct.map(|v| v.to_string()).unwrap_or_else(|| "?".into()),
        snap.battery_status,
        snap.battery_temp_c.map(|t| format!("{t:.1}C")).unwrap_or_else(|| "n/a".into()),
    );
    println!(
        "thermals: soc_max={} ap_ntc={} board_ntc={}",
        snap.soc_max_c.map(|t| format!("{t:.1}C")).unwrap_or_else(|| "n/a".into()),
        snap.ap_ntc_c.map(|t| format!("{t:.1}C")).unwrap_or_else(|| "n/a".into()),
        snap.board_ntc_c.map(|t| format!("{t:.1}C")).unwrap_or_else(|| "n/a".into()),
    );
    println!(
        "screen: on={} backlight={}",
        snap.screen_on,
        snap.backlight.map(|v| v.to_string()).unwrap_or_else(|| "n/a".into())
    );
    println!(
        "settings: material_style={} peak_refresh_rate={} is_smart_fps={}",
        props.get_setting("secure", "material_style"),
        props.get_setting("system", "peak_refresh_rate"),
        props.get_setting("system", "is_smart_fps"),
    );
    println!(
        "props: blur={} bionic={} visual_release={} sysui_vk={} gov_mode={}",
        props.get("persist.sys.background_blur_supported"),
        props.get("persist.sys.bionic_material_supported"),
        props.get("persist.sys.advanced_visual_release"),
        props.get("persist.sys.vk.com.android.systemui"),
        if override_mode.is_empty() { "auto" } else { &override_mode },
    );
    println!(
        "recommended: {}",
        recommended
            .map(|p| format!("{} ({})", p.as_str(), p.reason_label()))
            .unwrap_or_else(|| "off".into())
    );
    if let Ok(s) = fs::read_to_string(FAIL_FILE) {
        println!("fail_count: {}", s.trim());
    }
    if let Ok(s) = fs::read_to_string(LOG_FILE) {
        println!("last_run: {}", s.trim());
    }
    if let Ok(s) = fs::read_to_string(GOV_STATE_FILE) {
        println!("governor_state: {}", s.trim());
    }
}

fn main() -> ExitCode {
    let args: Vec<String> = env::args().skip(1).collect();
    let Some(cmd) = args.first().map(String::as_str) else {
        print_usage();
        return ExitCode::from(2);
    };

    let dry_run = args.iter().any(|a| a == "--dry-run");
    let once = args.iter().any(|a| a == "--once");

    let mut interval_secs = 15u64;
    let mut i = 1;
    while i < args.len() {
        if args[i] == "--interval" {
            if let Some(v) = args.get(i + 1).and_then(|s| s.parse::<u64>().ok()) {
                interval_secs = v;
            }
            i += 2;
            continue;
        }
        i += 1;
    }

    let props = AndroidProps::new(dry_run);
    match cmd {
        "apply" => match apply::run(&props, dry_run) {
            Ok(()) => ExitCode::SUCCESS,
            Err(e) => {
                eprintln!("hosfx-rs apply error: {e}");
                ExitCode::FAILURE
            }
        },
        "watchdog" => {
            watchdog::run(&props, dry_run);
            ExitCode::SUCCESS
        }
        "governor" => {
            governor::run(&props, once, interval_secs);
            ExitCode::SUCCESS
        }
        "status" => {
            cmd_status();
            ExitCode::SUCCESS
        }
        "-h" | "--help" | "help" => {
            print_usage();
            ExitCode::SUCCESS
        }
        other => {
            eprintln!("unknown subcommand: {other}");
            print_usage();
            ExitCode::from(2)
        }
    }
}
