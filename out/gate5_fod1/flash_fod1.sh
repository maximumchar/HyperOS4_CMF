#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
echo "=== Build FOD1 Flasher (Goodix ui_status + hbm_mode bridge in MiuiSystemUI + SELinux) ==="
if adb get-state >/dev/null 2>&1; then adb reboot bootloader; sleep 4; fi
until fastboot devices | grep -q "fastboot"; do sleep 1; done
slot=$(fastboot getvar current-slot 2>&1 | awk -F': ' '/current-slot:/{print $2}' | tr -d '\r')
[[ "$slot" != "a" ]] && fastboot --set-active=a
fastboot reboot fastboot
i=0
until fastboot getvar is-userspace 2>&1 | grep -q "is-userspace: yes"; do
  sleep 1; i=$((i + 1)); (( i > 60 )) && { echo "ERROR: fastbootd timeout"; exit 1; }
done
fastboot delete-logical-partition "system_ext_a-cow" || true
fastboot delete-logical-partition "system_ext_a" || true
fastboot create-logical-partition system_ext_a 1155502080
fastboot flash system_ext_a out/gate5_fod1/system_ext.img
fastboot --set-active=a
fastboot reboot
