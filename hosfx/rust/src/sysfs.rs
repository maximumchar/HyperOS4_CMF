use std::fs;
use std::path::{Path, PathBuf};

#[derive(Debug, Clone, Default)]
pub struct DeviceSnapshot {
    pub battery_pct: Option<u32>,
    pub charging: bool,
    pub battery_status: String,
    pub battery_temp_c: Option<f32>,
    pub soc_max_c: Option<f32>,
    pub ap_ntc_c: Option<f32>,
    pub board_ntc_c: Option<f32>,
    pub backlight: Option<u32>,
    pub screen_on: bool,
}

#[derive(Debug, Clone)]
pub struct ThermalPaths {
    pub soc_max: Option<PathBuf>,
    pub ap_ntc: Option<PathBuf>,
    pub board_ntc: Option<PathBuf>,
    pub battery: Option<PathBuf>,
}

impl ThermalPaths {
    pub fn discover() -> Self {
        let mut paths = Self {
            soc_max: None,
            ap_ntc: None,
            board_ntc: None,
            battery: None,
        };
        let Ok(entries) = fs::read_dir("/sys/class/thermal") else {
            return paths;
        };
        for entry in entries.flatten() {
            let dir = entry.path();
            let Some(name) = dir.file_name().and_then(|n| n.to_str()) else {
                continue;
            };
            if !name.starts_with("thermal_zone") {
                continue;
            }
            let zone_type = read_trimmed(&dir.join("type"));
            let temp_path = dir.join("temp");
            match zone_type.as_deref() {
                Some("soc_max") => paths.soc_max = Some(temp_path),
                Some("ap_ntc") => paths.ap_ntc = Some(temp_path),
                Some("board_ntc") => paths.board_ntc = Some(temp_path),
                Some("battery") => paths.battery = Some(temp_path),
                _ => {}
            }
        }
        paths
    }
}

pub fn discover_backlight() -> Option<PathBuf> {
    let candidates = [
        "/sys/class/leds/lcd-backlight/brightness",
        "/sys/class/backlight/panel0-backlight/brightness",
    ];
    for c in candidates {
        let p = PathBuf::from(c);
        if p.exists() {
            return Some(p);
        }
    }
    if let Ok(entries) = fs::read_dir("/sys/class/backlight") {
        for entry in entries.flatten() {
            let p = entry.path().join("brightness");
            if p.exists() {
                return Some(p);
            }
        }
    }
    None
}

pub fn read_snapshot(thermals: &ThermalPaths, backlight_path: Option<&Path>) -> DeviceSnapshot {
    let battery_pct = read_i64(Path::new("/sys/class/power_supply/battery/capacity"))
        .and_then(|v| (0..=100).contains(&v).then_some(v as u32));

    let battery_status = read_trimmed(Path::new("/sys/class/power_supply/battery/status"))
        .unwrap_or_else(|| "Unknown".to_string());
    let usb_online = read_i64(Path::new("/sys/class/power_supply/usb/online")).unwrap_or(0) > 0;
    let charging = matches!(battery_status.as_str(), "Charging" | "Full") || usb_online;

    let battery_temp_c = read_valid_temp_c(
        Path::new("/sys/class/power_supply/battery/temp"),
        10.0,
    )
    .or_else(|| thermals.battery.as_deref().and_then(|p| read_valid_temp_c(p, 1000.0)));

    let soc_max_c = thermals.soc_max.as_deref().and_then(|p| read_valid_temp_c(p, 1000.0));
    let ap_ntc_c = thermals.ap_ntc.as_deref().and_then(|p| read_valid_temp_c(p, 1000.0));
    let board_ntc_c = thermals.board_ntc.as_deref().and_then(|p| read_valid_temp_c(p, 1000.0));

    let backlight = backlight_path
        .and_then(read_i64)
        .and_then(|v| (v >= 0).then_some(v as u32));
    // If backlight path is unavailable, assume screen is on so status still works safely.
    let screen_on = backlight.map(|b| b > 0).unwrap_or(true);

    DeviceSnapshot {
        battery_pct,
        charging,
        battery_status,
        battery_temp_c,
        soc_max_c,
        ap_ntc_c,
        board_ntc_c,
        backlight,
        screen_on,
    }
}

pub fn read_trimmed(path: &Path) -> Option<String> {
    fs::read_to_string(path).ok().map(|s| s.trim().to_string())
}

fn read_i64(path: &Path) -> Option<i64> {
    read_trimmed(path)?.parse::<i64>().ok()
}

/// Reads a thermal sensor and filters out disconnected/sentinel readings (e.g. `0` or `-274000`).
fn read_valid_temp_c(path: &Path, divisor: f32) -> Option<f32> {
    let raw = read_i64(path)?;
    let c = raw as f32 / divisor;
    if (5.0..=120.0).contains(&c) {
        Some(c)
    } else {
        None
    }
}
