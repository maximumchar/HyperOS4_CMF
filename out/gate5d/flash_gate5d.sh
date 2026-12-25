#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/../.."

echo "=== Gate 5d Flasher (Control Center shade_screenshot_blur=false Overlay Fix) ==="
echo "Updates product_a only on slot _a (keeps system_a, system_ext_a and userdata intact)."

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

echo "[4/4] Resizing and flashing product_a..."
fastboot delete-logical-partition product_a-cow || true
fastboot delete-logical-partition product_a || true
fastboot create-logical-partition product_a 5018828800
fastboot flash product_a out/gate5d/product.img

fastboot --set-active=a
echo "=== Gate 5d flashed! Rebooting... ==="
fastboot reboot
