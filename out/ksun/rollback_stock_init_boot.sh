#!/usr/bin/env bash
set -euo pipefail
IMG="/Users/ashishdulapalli/HyperOS4_CMF/Tetris-C5.0-261203-1421-Official-by-TRS/init_boot.img"
echo "Rolling back init_boot_a to stock Tetris-C5.0..."
adb reboot bootloader
sleep 6
for i in $(seq 1 30); do
  if fastboot devices | grep -q "00120647Y003635"; then break; fi
  sleep 1
done
fastboot flash init_boot_a "$IMG"
fastboot reboot
