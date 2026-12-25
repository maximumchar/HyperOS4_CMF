#!/usr/bin/env bash
set -euo pipefail
IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate5_fod1/system_ext.img"
echo "Flashing rollback FOD1 system_ext_a: $IMG"
adb reboot fastboot
fastboot wait-for-device || true
test "$(fastboot getvar is-userspace 2>&1 | awk '/is-userspace:/ {print $2}')" = "yes"
fastboot flash system_ext_a "$IMG"
fastboot reboot
