#!/usr/bin/env bash
set -euo pipefail
INIT_STOCK="/Users/ashishdulapalli/HyperOS4_CMF/working_hyperos4_cmf/init_boot_stock.img"
BOOT_APATCH="/Users/ashishdulapalli/HyperOS4_CMF/out/apatch/boot_apatch_11307.img"
echo "Removing KernelSU Next (flashing stock init_boot_a) and installing APatch 11307 (flashing patched boot_a)..."
adb reboot bootloader
sleep 5
for i in $(seq 1 30); do
  if fastboot devices | grep -q "00120647Y003635"; then break; fi
  sleep 1
done
fastboot flash init_boot_a "$INIT_STOCK"
fastboot flash boot_a "$BOOT_APATCH"
fastboot reboot
