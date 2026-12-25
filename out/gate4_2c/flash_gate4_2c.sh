#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/../.."

echo "=== Gate 4.2c Flasher (FOD Touch Bridge Fix + cmf_port2 Signing Key Rotation) ==="
echo "Updates system_a and system_ext_a on slot _a (keeps product_a and userdata intact)."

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

echo "[4/4] Resizing and flashing system_a and system_ext_a..."
for p in system system_ext; do
  fastboot delete-logical-partition "${p}_a-cow" || true
  fastboot delete-logical-partition "${p}_a" || true
done

fastboot create-logical-partition system_a 1038512128
fastboot create-logical-partition system_ext_a 1067003904

fastboot flash system_a out/gate4_2c/system.img
fastboot flash system_ext_a out/gate4_2c/system_ext.img

fastboot --set-active=a
echo "=== Gate 4.2c flashed! Rebooting... ==="
fastboot reboot
