use std::fs;
use std::thread;
use std::time::Duration;

use crate::props::{AndroidProps, PropStore};
use crate::sysfs::{discover_backlight, read_snapshot, DeviceSnapshot, ThermalPaths};

pub const GOV_STATE_FILE: &str = "/metadata/hosfx/governor.state";
pub const GOV_MODE_PROP: &str = "persist.sys.hosfx.gov_mode";

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Profile {
    Flagship,
    Balanced,
    Saver,
}

impl Profile {
    pub fn as_str(self) -> &'static str {
        match self {
            Profile::Flagship => "flagship",
            Profile::Balanced => "balanced",
            Profile::Saver => "saver",
        }
    }

    pub fn material_style(self) -> &'static str {
        match self {
            Profile::Flagship => "1", // Soft Light Glass
            Profile::Balanced => "0", // Classic blur (skips heavy refraction/lighting passes)
            Profile::Saver => "0",
        }
    }

    pub fn peak_refresh_rate(self) -> &'static str {
        match self {
            Profile::Flagship => "120",
            Profile::Balanced => "120",
            Profile::Saver => "60",
        }
    }

    pub fn reason_label(self) -> &'static str {
        match self {
            Profile::Flagship => "Soft Light Glass + 120Hz",
            Profile::Balanced => "Classic Glass + 120Hz",
            Profile::Saver => "Classic Glass + 60Hz",
        }
    }
}

/// Decides the target profile with hysteresis so thresholds never oscillate.
pub fn decide_profile(snap: &DeviceSnapshot, prev: Option<Profile>, override_mode: &str) -> Option<Profile> {
    match override_mode {
        "off" | "disabled" => return None,
        "flagship" => return Some(Profile::Flagship),
        "balanced" => return Some(Profile::Balanced),
        "saver" => return Some(Profile::Saver),
        _ => {}
    }

    let pct = snap.battery_pct.unwrap_or(100);
    let bat_t = snap.battery_temp_c.unwrap_or(30.0);
    let ap_t = snap.ap_ntc_c.unwrap_or(30.0);
    let soc_t = snap.soc_max_c.unwrap_or(40.0);

    // Thermal protection applies even while charging (charging adds heat).
    let hot_enter = ap_t >= 44.0 || soc_t >= 65.0 || bat_t >= 42.0;
    let hot_exit = ap_t < 41.0 && soc_t < 58.0 && bat_t < 39.0;

    let warm_enter = ap_t >= 41.0 || soc_t >= 58.0 || bat_t >= 39.0;
    let warm_exit = ap_t < 38.5 && soc_t < 52.0 && bat_t < 37.0;

    // Battery thresholds only apply when discharging.
    let bat_saver_enter = !snap.charging && pct <= 15;
    let bat_saver_exit = snap.charging || pct >= 19;

    let bat_bal_enter = !snap.charging && pct <= 30;
    let bat_bal_exit = snap.charging || pct >= 34;

    if hot_enter || bat_saver_enter {
        return Some(Profile::Saver);
    }

    if prev == Some(Profile::Saver) && (!hot_exit || !bat_saver_exit) {
        return Some(Profile::Saver);
    }

    if warm_enter || bat_bal_enter {
        return Some(Profile::Balanced);
    }

    if matches!(prev, Some(Profile::Balanced) | Some(Profile::Saver)) && (!warm_exit || !bat_bal_exit) {
        return Some(Profile::Balanced);
    }

    Some(Profile::Flagship)
}

pub fn apply_profile(props: &AndroidProps, profile: Profile, reason: &str) -> Result<(), String> {
    props.set_setting("secure", "material_style", profile.material_style())?;
    props.set_setting("system", "peak_refresh_rate", profile.peak_refresh_rate())?;
    props.set_setting("system", "is_smart_fps", "1")?;

    let state = format!(
        "profile={} material_style={} peak_hz={} reason=\"{}\"\n",
        profile.as_str(),
        profile.material_style(),
        profile.peak_refresh_rate(),
        reason
    );
    if !props.dry_run {
        let _ = fs::create_dir_all("/metadata/hosfx");
        let _ = fs::write(GOV_STATE_FILE, state);
    }
    props.log(
        "HosfxGov",
        &format!(
            "profile={} ({}) reason={}",
            profile.as_str(),
            profile.reason_label(),
            reason
        ),
    );
    Ok(())
}

pub fn run(props: &AndroidProps, once: bool, interval_secs: u64) {
    let thermals = ThermalPaths::discover();
    let backlight = discover_backlight();
    let mut current: Option<Profile> = None;

    props.log(
        "HosfxGov",
        &format!(
            "started (once={once}, dry_run={}, interval={}s)",
            props.dry_run, interval_secs
        ),
    );

    loop {
        let snap = read_snapshot(&thermals, backlight.as_deref());
        let override_mode = props.get(GOV_MODE_PROP);

        // Never wake or churn settings while screen is completely off (unless running --once).
        if snap.screen_on || once {
            if let Some(target) = decide_profile(&snap, current, &override_mode) {
                if current != Some(target) || once {
                    let reason = format!(
                        "bat={}%,chg={},bat_t={:.1}C,ap_t={:.1}C,soc_t={:.1}C,mode={}",
                        snap.battery_pct.map(|v| v.to_string()).unwrap_or_else(|| "?".into()),
                        snap.charging,
                        snap.battery_temp_c.unwrap_or(-1.0),
                        snap.ap_ntc_c.unwrap_or(-1.0),
                        snap.soc_max_c.unwrap_or(-1.0),
                        if override_mode.is_empty() { "auto" } else { &override_mode }
                    );
                    if let Err(e) = apply_profile(props, target, &reason) {
                        props.log("HosfxGov", &format!("apply failed: {e}"));
                    } else {
                        current = Some(target);
                    }
                }
            } else if once {
                println!("governor override=off (no changes applied)");
            }
        }

        if once {
            break;
        }
        thread::sleep(Duration::from_secs(interval_secs.max(3)));
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn snap(pct: u32, charging: bool, bat_t: f32, ap_t: f32, soc_t: f32) -> DeviceSnapshot {
        DeviceSnapshot {
            battery_pct: Some(pct),
            charging,
            battery_status: if charging { "Charging".into() } else { "Discharging".into() },
            battery_temp_c: Some(bat_t),
            soc_max_c: Some(soc_t),
            ap_ntc_c: Some(ap_t),
            board_ntc_c: None,
            backlight: Some(120),
            screen_on: true,
        }
    }

    #[test]
    fn flagship_when_cool_and_healthy() {
        assert_eq!(decide_profile(&snap(70, false, 33.0, 35.0, 42.0), None, "auto"), Some(Profile::Flagship));
        assert_eq!(decide_profile(&snap(10, true, 35.0, 36.0, 44.0), None, "auto"), Some(Profile::Flagship));
    }

    #[test]
    fn balanced_and_saver_battery_hysteresis() {
        assert_eq!(decide_profile(&snap(28, false, 33.0, 35.0, 42.0), Some(Profile::Flagship), "auto"), Some(Profile::Balanced));
        // Stays balanced until >= 34%
        assert_eq!(decide_profile(&snap(32, false, 33.0, 35.0, 42.0), Some(Profile::Balanced), "auto"), Some(Profile::Balanced));
        assert_eq!(decide_profile(&snap(34, false, 33.0, 35.0, 42.0), Some(Profile::Balanced), "auto"), Some(Profile::Flagship));

        assert_eq!(decide_profile(&snap(15, false, 33.0, 35.0, 42.0), Some(Profile::Balanced), "auto"), Some(Profile::Saver));
        // Stays saver until >= 19%
        assert_eq!(decide_profile(&snap(17, false, 33.0, 35.0, 42.0), Some(Profile::Saver), "auto"), Some(Profile::Saver));
        assert_eq!(decide_profile(&snap(19, false, 33.0, 35.0, 42.0), Some(Profile::Saver), "auto"), Some(Profile::Balanced));
    }

    #[test]
    fn thermal_throttle_even_when_charging() {
        assert_eq!(decide_profile(&snap(80, true, 38.0, 41.5, 50.0), Some(Profile::Flagship), "auto"), Some(Profile::Balanced));
        assert_eq!(decide_profile(&snap(80, true, 42.5, 40.0, 50.0), Some(Profile::Balanced), "auto"), Some(Profile::Saver));
        // Hysteresis holds saver until temps drop below exit thresholds
        assert_eq!(decide_profile(&snap(80, true, 40.0, 40.0, 50.0), Some(Profile::Saver), "auto"), Some(Profile::Saver));
        assert_eq!(decide_profile(&snap(80, true, 38.0, 38.0, 50.0), Some(Profile::Saver), "auto"), Some(Profile::Balanced));
    }

    #[test]
    fn override_modes_work() {
        let s = snap(5, false, 50.0, 50.0, 80.0);
        assert_eq!(decide_profile(&s, Some(Profile::Saver), "off"), None);
        assert_eq!(decide_profile(&s, Some(Profile::Saver), "flagship"), Some(Profile::Flagship));
        assert_eq!(decide_profile(&s, Some(Profile::Flagship), "saver"), Some(Profile::Saver));
    }
}
