#!/usr/bin/env bash
set -euo pipefail
SYS_IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_14_wipe_proof/system.img"
SE_IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_13_incall_fps/system_ext.img"
PR_IMG="/Users/ashishdulapalli/HyperOS4_CMF/out/gate7_14_wipe_proof/product.img"
SYS_SZ=$(stat -f%z "$SYS_IMG")
SE_SZ=$(stat -f%z "$SE_IMG")
PR_SZ=$(stat -f%z "$PR_IMG")
echo "Flashing Gate 7.14 wipe-proof build (preserves userdata + init_boot_a KSUN):"
echo "  system_a     ($SYS_SZ B): SCP guard + RichtapBridge + S2 AOD + pm.dexopt.first-boot/post-boot=speed-profile"
echo "  system_ext_a ($SE_SZ B):  PersonalizeActivity + 120Hz lock + PowerKeeper 60->120 override (InCallUI/Dialer/Recorder)"
echo "  product_a    ($PR_SZ B):  CmfRoleDefaultsOverlay (Xiaomi Dialer/SMS/Contacts) + InCallUI default-permissions + Tetris.xml defaultFps=120"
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
