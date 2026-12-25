#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/../.."

echo "=== Rollback Gate 4.2c -> Gate 4.2b (system_a & system_ext_a, preserves userdata) ==="

if adb get-state >/dev/null 2>&1; then
  adb reboot bootloader
  sleep 4
fi

until fastboot devices | grep -q "fastboot"; do
  sleep 1
done

fastboot --set-active=a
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

for p in system system_ext; do
  fastboot delete-logical-partition "${p}_a-cow" || true
  fastboot delete-logical-partition "${p}_a" || true
done

fastboot create-logical-partition system_a 1038512128
fastboot create-logical-partition system_ext_a 1066946560

fastboot flash system_a out/gate4_1/system.img
fastboot flash system_ext_a out/gate4_2b/system_ext.img

fastboot --set-active=a
echo "=== Rolled back to Gate 4.2b! Rebooting... ==="
fastboot reboot
