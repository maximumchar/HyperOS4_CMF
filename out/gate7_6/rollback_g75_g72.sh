#!/usr/bin/env bash
set -euo pipefail
SE_IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_5/system_ext.img"
PR_IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_2/product.img"
SE_SZ=$(stat -f%z "$SE_IMG")
PR_SZ=$(stat -f%z "$PR_IMG")
echo "Rolling back system_ext_a to Gate 7.5 ($SE_SZ bytes) and product_a to Gate 7.2 ($PR_SZ bytes)..."
adb reboot fastboot
sleep 6
for i in $(seq 1 30); do
  if fastboot devices | grep -q "00120647Y003635"; then break; fi
  sleep 1
done
test "$(fastboot getvar is-userspace 2>&1 | awk '/is-userspace:/ {print $2}')" = "yes"
fastboot resize-logical-partition system_ext_a "$SE_SZ"
fastboot flash system_ext_a "$SE_IMG"
fastboot resize-logical-partition product_a "$PR_SZ"
fastboot flash product_a "$PR_IMG"
fastboot reboot
