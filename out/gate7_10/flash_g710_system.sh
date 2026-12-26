#!/usr/bin/env bash
set -euo pipefail
SYS_IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_10/system.img"
SYS_SZ=$(stat -f%z "$SYS_IMG")
echo "Flashing Gate 7.10 system_a (DefaultHalVibrator -> RichtapBridge RT6010, $SYS_SZ bytes)..."
adb reboot fastboot
sleep 6
for i in $(seq 1 30); do
  if fastboot devices | grep -q "00120647Y003635"; then break; fi
  sleep 1
done
test "$(fastboot getvar is-userspace 2>&1 | awk '/is-userspace:/ {print $2}')" = "yes"
fastboot resize-logical-partition system_a "$SYS_SZ"
fastboot flash system_a "$SYS_IMG"
fastboot reboot
