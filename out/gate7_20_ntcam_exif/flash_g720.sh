#!/usr/bin/env bash
set -euo pipefail
SER="00120647Y003635"
SE_IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_20_ntcam_exif/system_ext.img"
SE_SZ=$(stat -f%z "$SE_IMG")
echo "Flashing Gate 7.20 (NTCamera ExifOutputStream empty-ASCII fix + TrustedPartners self-trust + NcfBokehMode guard):"
echo "  system_ext_a ($SE_SZ B)"
adb -s "$SER" reboot fastboot
sleep 6
for i in $(seq 1 30); do
  if fastboot devices | grep -q "$SER"; then break; fi
  sleep 1
done
test "$(fastboot -s "$SER" getvar is-userspace 2>&1 | awk '/is-userspace:/ {print $2}')" = "yes"
fastboot -s "$SER" resize-logical-partition system_ext_a "$SE_SZ"
fastboot -s "$SER" flash system_ext_a "$SE_IMG"
fastboot -s "$SER" reboot
