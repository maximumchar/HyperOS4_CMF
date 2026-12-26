#!/usr/bin/env bash
set -euo pipefail
INIT_STOCK="/Users/ashishdulapalli/HyperOS4_CMF/working_hyperos4_cmf/init_boot_stock.img"
BOOT_STOCK="/Users/ashishdulapalli/HyperOS4_CMF/nothing_stock/boot.img"
echo "Rolling back init_boot_a and boot_a to 100% stock unrooted Nothing OS 5 images..."
adb reboot bootloader
sleep 5
for i in $(seq 1 30); do
  if fastboot devices | grep -q "00120647Y003635"; then break; fi
  sleep 1
done
fastboot flash init_boot_a "$INIT_STOCK"
fastboot flash boot_a "$BOOT_STOCK"
fastboot reboot
