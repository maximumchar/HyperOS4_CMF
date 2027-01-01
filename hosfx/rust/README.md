# `hosfx-rs`

Zero-dependency static `aarch64-unknown-linux-musl` Rust replacement for `hosfx_apply.sh` and `hosfx_watchdog.sh`, plus a lightweight adaptive **Soft Light Glass / Refresh-Rate Governor**.

## Subcommands

- `hosfx-rs apply [--dry-run]` — Replaces `hosfx_apply.sh` with direct Linux `mount(MS_BIND)`, native `Tetris.xml` `<bool>` patching, `/metadata/hosfx/fail_count` safe-mode tracking, and identical `persist.sys.*` properties.
- `hosfx-rs watchdog [--dry-run]` — Replaces `hosfx_watchdog.sh` using native `/proc/*/cmdline` scanning for `com.android.systemui` (no `pidof` fork).
- `hosfx-rs governor [--once] [--dry-run] [--interval SECS]` — Polls sysfs (`battery`, `soc_max`, `ap_ntc`, `board_ntc`, `lcd-backlight`) with zero idle forks and switches profiles with hysteresis:
  - **`flagship`** (charging, or battery > 30% & cool): `material_style=1` (Soft Light Glass), `peak_refresh_rate=120`
  - **`balanced`** (discharging 16–30%, or `ap_ntc >= 41°C` / `soc_max >= 58°C` / `bat >= 39°C`): `material_style=0` (Classic blur), `peak_refresh_rate=120`
  - **`saver`** (discharging ≤ 15%, or `ap_ntc >= 44°C` / `soc_max >= 65°C` / `bat >= 42°C`): `material_style=0`, `peak_refresh_rate=60`
  - Override anytime: `setprop persist.sys.hosfx.gov_mode auto|off|flagship|balanced|saver`
- `hosfx-rs status` — Shows live battery, thermals, backlight, current glass/FPS settings, props, and recommended profile.

## Build & Test

```bash
cd hosfx/rust
cargo test
cargo build --release --target aarch64-unknown-linux-musl
```

Output: `target/aarch64-unknown-linux-musl/release/hosfx-rs` (~430 KB, statically linked, stripped).

## ROM Integration (`hosfx.rc`)

To replace the shell helpers in the next `system_ext` build, place `hosfx-rs` at `/system_ext/bin/hosfx-rs` (`0755`) and update `hosfx.rc`:

```rc
service hosfx_apply /system_ext/bin/hosfx-rs apply
    class core
    user root
    group root system
    seclabel u:r:hosfx_helper:s0
    oneshot
    disabled

service hosfx_watchdog /system_ext/bin/hosfx-rs watchdog
    class late_start
    user root
    group root system
    seclabel u:r:hosfx_helper:s0
    oneshot
    disabled
```
