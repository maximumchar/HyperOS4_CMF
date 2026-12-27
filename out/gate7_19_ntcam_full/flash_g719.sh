#!/usr/bin/env bash
set -euo pipefail
SYS_IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_19_ntcam_full/system.img"
SE_IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_19_ntcam_full/system_ext.img"
SYS_SZ=$(stat -f%z "$SYS_IMG")
SE_SZ=$(stat -f%z "$SE_IMG")
echo "Flashing Gate 7.19 (libofflineproc_jni*.so + aux.packagelist + NTCam 120Hz + FOD7b):"
echo "  system_a     ($SYS_SZ B)"
echo "  system_ext_a ($SE_SZ B)"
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
fastboot reboot
