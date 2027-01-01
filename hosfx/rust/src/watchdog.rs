use std::fs;
use std::thread;
use std::time::Duration;

use crate::apply::FAIL_FILE;
use crate::props::PropStore;

const BOOT_POLL_INTERVAL: Duration = Duration::from_secs(5);
const BOOT_MAX_ATTEMPTS: u32 = 120; // 600s
const STABLE_WAIT: Duration = Duration::from_secs(45);
const TARGET_PROC: &str = "com.android.systemui";

/// Pure-Rust replacement for `pidof com.android.systemui` (zero process forks).
pub fn find_pid_by_cmdline(target: &str) -> Option<u32> {
    let entries = fs::read_dir("/proc").ok()?;
    for entry in entries.flatten() {
        let name = entry.file_name();
        let Some(name_str) = name.to_str() else {
            continue;
        };
        if !name_str.bytes().all(|b| b.is_ascii_digit()) {
            continue;
        }
        let Ok(pid) = name_str.parse::<u32>() else {
            continue;
        };
        let Ok(raw) = fs::read(entry.path().join("cmdline")) else {
            continue;
        };
        let first_arg = raw.split(|&b| b == 0).next().unwrap_or(&[]);
        if let Ok(cmd) = std::str::from_utf8(first_arg) {
            if cmd == target {
                return Some(pid);
            }
        }
    }
    None
}

pub fn run(props: &dyn PropStore, dry_run: bool) {
    let mut booted = false;
    for _ in 0..BOOT_MAX_ATTEMPTS {
        if props.get("sys.boot_completed") == "1" {
            booted = true;
            break;
        }
        thread::sleep(BOOT_POLL_INTERVAL);
    }

    if !booted {
        props.log(
            "Hosfx",
            "Watchdog timeout (600s): rebooting to advance boot-loop counter",
        );
        let _ = props.set("sys.powerctl", "reboot,hosfx_watchdog");
        return;
    }

    if !dry_run {
        thread::sleep(STABLE_WAIT);
    }

    let sysui_pid = find_pid_by_cmdline(TARGET_PROC);
    let safe = props.get("persist.sys.hosfx.safe_mode");

    match (sysui_pid, safe.as_str()) {
        (pid_opt, "1") => {
            props.log(
                "Hosfx",
                &format!("Safe mode active (SystemUI PID={pid_opt:?}); keeping fail_count until user clears safe mode"),
            );
        }
        (Some(pid), _) => {
            if !dry_run {
                let _ = fs::write(FAIL_FILE, "0\n");
            }
            props.log(
                "Hosfx",
                &format!("Stable boot confirmed (SystemUI PID={pid}): fail_count reset to 0"),
            );
        }
        (None, _) => {
            props.log("Hosfx", "SystemUI not running at +45s; keeping fail_count");
        }
    }
}
