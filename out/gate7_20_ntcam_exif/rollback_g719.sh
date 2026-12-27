#!/bin/bash
set -euo pipefail
SER="00120647Y003635"
IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_19_ntcam_full/system_ext.img"
echo "=== Rollback to Gate 7.19 system_ext_a ==="
adb -s "$SER" reboot fastboot || true
sleep 8
fastboot -s "$SER" flash system_ext_a "$IMG"
fastboot -s "$SER" reboot
