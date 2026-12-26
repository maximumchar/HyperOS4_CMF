#!/usr/bin/env bash
set -euo pipefail
IMG="/tmp/ksun/out/init_boot_ksun_v342.img"
echo "Flashing KernelSU Next v3.4.2 to init_boot_a..."
adb reboot bootloader
sleep 6
for i in $(seq 1 30); do
  if fastboot devices | grep -q "00120647Y003635"; then break; fi
  sleep 1
done
fastboot flash init_boot_a "$IMG"
fastboot reboot
