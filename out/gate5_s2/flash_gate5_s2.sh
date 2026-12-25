#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
echo "=== Build S2 Flasher (AOD DOZE_SUSPEND Clamp + 0.0314f Brightness Floor) ==="
if adb get-state >/dev/null 2>&1; then adb reboot bootloader; sleep 4; fi
until fastboot devices | grep -q "fastboot"; do sleep 1; done
slot=$(fastboot getvar current-slot 2>&1 | awk -F': ' '/current-slot:/{print $2}' | tr -d '\r')
[[ "$slot" != "a" ]] && fastboot --set-active=a
fastboot reboot fastboot
i=0
until fastboot getvar is-userspace 2>&1 | grep -q "is-userspace: yes"; do
  sleep 1; i=$((i + 1)); (( i > 60 )) && { echo "ERROR: fastbootd timeout"; exit 1; }
done
fastboot delete-logical-partition "system_a-cow" || true
fastboot delete-logical-partition "system_a" || true
fastboot create-logical-partition system_a 1038512128
fastboot flash system_a out/gate5_s2/system.img
fastboot --set-active=a
fastboot reboot
