#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/../.."

echo "=== Rollback to Gate 4.2d system_ext_a ==="
if adb get-state >/dev/null 2>&1; then
  adb reboot bootloader
  sleep 4
fi
until fastboot devices | grep -q "fastboot"; do sleep 1; done
fastboot reboot fastboot
i=0
until fastboot getvar is-userspace 2>&1 | grep -q "is-userspace: yes"; do
  sleep 1
  i=$((i + 1))
  (( i > 60 )) && { echo "ERROR: Timed out waiting for fastbootd"; exit 1; }
done
fastboot delete-logical-partition "system_ext_a-cow" || true
fastboot delete-logical-partition "system_ext_a" || true
fastboot create-logical-partition system_ext_a 1067003904
fastboot flash system_ext_a out/gate4_2d/system_ext.img
fastboot --set-active=a
fastboot reboot
