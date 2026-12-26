#!/usr/bin/env bash
set -euo pipefail
PR_IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_5/product.img"
PR_SZ=$(stat -f%z "$PR_IMG")
echo "Flashing Gate 7.5 product_a (restored MIUIGlobalMinusScreenWidget, $PR_SZ bytes)..."
adb reboot fastboot
sleep 6
for i in $(seq 1 30); do
  if fastboot devices | grep -q "00120647Y003635"; then break; fi
  sleep 1
done
test "$(fastboot getvar is-userspace 2>&1 | awk '/is-userspace:/ {print $2}')" = "yes"
fastboot resize-logical-partition product_a "$PR_SZ"
fastboot flash product_a "$PR_IMG"
fastboot reboot
