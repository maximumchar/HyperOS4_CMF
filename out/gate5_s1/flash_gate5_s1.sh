#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/../.."

echo "=== Build S1 Flasher (Tap-to-Wake sys.touch.* + FOD AIDL Wildcard/Timing Bridge) ==="
echo "Updates system_ext_a only on slot _a (keeps system_a, product_a, and userdata intact)."

if adb get-state >/dev/null 2>&1; then
  echo "[1/4] Rebooting phone from ADB to bootloader..."
  adb reboot bootloader
  sleep 4
fi

echo "[2/4] Waiting for fastboot (bootloader)..."
until fastboot devices | grep -q "fastboot"; do
  sleep 1
done

slot=$(fastboot getvar current-slot 2>&1 | awk -F': ' '/current-slot:/{print $2}' | tr -d '\r')
echo "Current slot: ${slot:-unknown}"
if [[ "$slot" != "a" ]]; then
  fastboot --set-active=a
fi

echo "[3/4] Rebooting to fastbootd..."
fastboot reboot fastboot
i=0
until fastboot getvar is-userspace 2>&1 | grep -q "is-userspace: yes"; do
  sleep 1
  i=$((i + 1))
  if (( i > 60 )); then
    echo "ERROR: Timed out waiting for fastbootd"
    exit 1
  fi
done

echo "[4/4] Resizing and flashing system_ext_a..."
fastboot delete-logical-partition "system_ext_a-cow" || true
fastboot delete-logical-partition "system_ext_a" || true
fastboot create-logical-partition system_ext_a 1066954752
fastboot flash system_ext_a out/gate5_s1/system_ext.img

fastboot --set-active=a
echo "=== Build S1 flashed! Rebooting... ==="
fastboot reboot
