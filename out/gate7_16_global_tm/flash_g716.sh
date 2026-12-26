#!/usr/bin/env bash
set -euo pipefail
SE_IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_16_global_tm/system_ext.img"
PR_IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_16_global_tm/product.img"
SE_SZ=$(stat -f%z "$SE_IMG")
PR_SZ=$(stat -f%z "$PR_IMG")
echo "Flashing Gate 7.16 Global ThemeManager (3.4.1.34-global) + matching Settings.apk:"
echo "  system_ext_a ($SE_SZ B)"
echo "  product_a    ($PR_SZ B)"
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
