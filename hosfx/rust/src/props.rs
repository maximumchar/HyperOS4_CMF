use std::process::Command;

pub const DEFAULT_GETPROP: &str = "/system/bin/getprop";
pub const DEFAULT_SETPROP: &str = "/system/bin/setprop";
pub const DEFAULT_SETTINGS: &str = "/system/bin/settings";
pub const DEFAULT_LOG: &str = "/system/bin/log";

pub trait PropStore {
    fn get(&self, key: &str) -> String;
    fn set(&self, key: &str, value: &str) -> Result<(), String>;
    fn log(&self, tag: &str, msg: &str);
}

pub struct AndroidProps {
    pub dry_run: bool,
}

impl AndroidProps {
    pub fn new(dry_run: bool) -> Self {
        Self { dry_run }
    }

    pub fn set_setting(&self, namespace: &str, key: &str, value: &str) -> Result<(), String> {
        if self.dry_run {
            println!("[dry-run] settings put {namespace} {key} {value}");
            return Ok(());
        }
        let status = Command::new(DEFAULT_SETTINGS)
            .args(["put", namespace, key, value])
            .status()
            .map_err(|e| format!("failed to exec {DEFAULT_SETTINGS}: {e}"))?;
        if status.success() {
            Ok(())
        } else {
            Err(format!("settings put {namespace} {key} {value} exited {status}"))
        }
    }

    pub fn get_setting(&self, namespace: &str, key: &str) -> String {
        Command::new(DEFAULT_SETTINGS)
            .args(["get", namespace, key])
            .output()
            .ok()
            .filter(|o| o.status.success())
            .map(|o| String::from_utf8_lossy(&o.stdout).trim().to_string())
            .unwrap_or_default()
    }
}

impl PropStore for AndroidProps {
    fn get(&self, key: &str) -> String {
        Command::new(DEFAULT_GETPROP)
            .arg(key)
            .output()
            .ok()
            .filter(|o| o.status.success())
            .map(|o| String::from_utf8_lossy(&o.stdout).trim().to_string())
            .unwrap_or_default()
    }

    fn set(&self, key: &str, value: &str) -> Result<(), String> {
        if self.dry_run {
            println!("[dry-run] setprop {key} {value}");
            return Ok(());
        }
        let status = Command::new(DEFAULT_SETPROP)
            .args([key, value])
            .status()
            .map_err(|e| format!("failed to exec {DEFAULT_SETPROP}: {e}"))?;
        if status.success() {
            Ok(())
        } else {
            Err(format!("setprop {key} {value} exited {status}"))
        }
    }

    fn log(&self, tag: &str, msg: &str) {
        if self.dry_run {
            println!("[{tag}] {msg}");
            return;
        }
        let _ = Command::new(DEFAULT_LOG)
            .args(["-t", tag, msg])
            .status();
        eprintln!("[{tag}] {msg}");
    }
}

pub fn get_flag(props: &dyn PropStore, id: &str, default: &str) -> String {
    let val = props.get(&format!("persist.sys.hosfx.{id}"));
    if val.is_empty() {
        default.to_string()
    } else {
        val
    }
}
