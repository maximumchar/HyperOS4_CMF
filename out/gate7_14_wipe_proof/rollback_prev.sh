#!/usr/bin/env bash
set -euo pipefail
SYS_IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_12_scp_fix/system.img"
SE_IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_pers2/system_ext.img"
PR_IMG="/Users/ashishdulapalli/HyperOS4_CMF/working_hyperos4_cmf/product_cn_themes.img"
SYS_SZ=$(stat -f%z "$SYS_IMG")
SE_SZ=$(stat -f%z "$SE_IMG")
PR_SZ=$(stat -f%z "$PR_IMG")
echo "Rolling back to Gate 7.12 system_a + Gate 7 pers2 system_ext_a + Gate 7.7 product_a..."
adb reboot fastboot
sleep 6
for i in $(seq 1 30); do
  if fastboot devices | grep -q "00120647Y003635"; then break; fi
  sleep 1
done
test "$(fastboot getvar is-userspace 2>&1 | awk '/is-userspace:/ {print $2}')" = "yes"
fastboot resize-logical-partition system_a "$SYS_SZ"
fastboot flash system_a "$SYS_IMG"
fastboot resize-logical-partition system_ext_a "$SE_SZ"
fastboot flash system_ext_a "$SE_IMG"
fastboot resize-logical-partition product_a "$PR_SZ"
fastboot flash product_a "$PR_IMG"
fastboot reboot
