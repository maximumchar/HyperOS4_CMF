#!/usr/bin/env bash
set -euo pipefail
IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_hosfx/system_ext.img"
SZ=$(stat -f%z "$IMG")
adb reboot fastboot
sleep 6
for i in $(seq 1 30); do
  if fastboot devices | grep -q "00120647Y003635"; then break; fi
  sleep 1
done
test "$(fastboot getvar is-userspace 2>&1 | awk '/is-userspace:/ {print $2}')" = "yes"
fastboot resize-logical-partition system_ext_a "$SZ"
fastboot flash system_ext_a "$IMG"
fastboot reboot
