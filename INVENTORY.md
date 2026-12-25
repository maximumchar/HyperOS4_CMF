# Gate 1 Inventory — HyperOS 4 Port for CMF Phone 1 (`Tetris` / A015)

Generated: `2026-12-25`  
Status: **Gate 1 Complete — Stopped for review before Gate 2**

---

## 1. ROM Versions, Regions & Roles

| Role | Folder | Device / Board | OS / Android / SDK | Incremental / Display ID | Region | Security Patch | Kernel |
|---|---|---|---|---|---|---|---|
| **Running Base (Vendor/Boot/Firmware)** | `Tetris-C5.0-261203-1421-Official-by-TRS/` + `backups/` | `Tetris` (`mssi_64_64only_ww_armv82` system) | Nothing OS 5 port / Android 17 (SDK `37`) on **Android 14 vendor** (SDK `34`) | `C5.0-261203-1421` (`vendor` `2610281606`) | Global (`ww`) | System `2026-11-01`, Vendor `2026-04-05` | `6.1.162-android14-11-g65896c4edca1-ab15242664` |
| **Stock Recovery** | `nothing_stock/` | `Tetris` (`Tetris_B4.1-261028-1606`) | Nothing OS 4.1 / Android 16 (SDK `36`) on **Android 14 vendor** (SDK `34`) | `B4.1-261028-1606` | Global (`ww`) | System `2026-11-01`, Vendor `2026-04-05` | Identical to NOS5 (`boot.img` SHA-256 `2d4247313e84...`) |
| **Gate 2 Reference** | `CMF-ColorOS17/` | `Tetris` (`A015`) | ColorOS 17 (Android 17) | Kit `manifest.json` | — | — | — |
| **HyperOS 4 Base (`system`, `system_ext`, `product`, `mi_ext`)** | `redmi_global/` | `malachite` (`missi` system) | **HyperOS 4 (`OS4.0`)** / Android 17 (SDK `37`, `CP2A.260605.016`) | `OS4.0.2.0.XOOMIXM` | **Global** (`global`, `XOOMIXM`) | `2026-12-01` | *(not used; CMF kernel kept)* |
| **HyperOS 4 Donor (diffs & selected UI)** | `xiaomi17tpro_cn/` | `warhol` (`missi` system) | **HyperOS 4 (`OS4.0`)** / Android 17 (SDK `37`, `CP2A.260605.016`) | `OS4.0.6.0.XPSCNXM` (`17OS4.0.261118.200853972.MTPECN.S`) | **China** (`cn`, `XPSCNXM`) | `2026-11-01` | *(not used; CMF kernel kept)* |

**HyperOS 4 confirmation:** Both Xiaomi dumps are confirmed **HyperOS 4 (`ro.mi.os.version.name=OS4.0`, `ro.mi.os.version.code=4`, Android `17`, SDK `37`, `ro.llndk.api_level=202604`)**.

---

## 2. Live Phone vs `Tetris-C5.0` vs `nothing_stock` Verification

- **Active slot:** `_a` (`ro.boot.slot_suffix`).
- **Matches (`backups/` == `Tetris-C5.0` == `nothing_stock`):**
  - `boot.img` (`67,108,864` B, `2d4247313e84...`)
  - `vendor_boot.img` (`67,108,864` B, `3875bdb0f69f...`)
  - `dtbo.img` (`8,388,608` B, `5616b6042a1c...`)
  - `vendor_dlkm.img` (`18,743,296` B, `964b427387e4...`)
  - `odm_dlkm.img` (`348,160` B, `5f4af0ade87a...`)
  - `system_dlkm.img` (`7,487,488` B, `594baecc496a...` — identical between `Tetris-C5.0` and `nothing_stock`)
- **Differences:**
  - `init_boot.img`: `Tetris-C5.0` and `nothing_stock` share identical stock `init_boot.img` (`8,388,608` B, `d5e526c157ae...`); `backups/init_boot_a.img` (`eb80d48ea644...`) includes user's Magisk root.
  - `vendor.img`: `backups/vendor_a.img` matches `Tetris-C5.0/vendor.img` (`1,433,329,664` B, `f03d13ee4936...`); differs from `nothing_stock/vendor.img` (`1,460,764,672` B, `1886ddef23ac...`).
  - `odm.img`: `backups/odm_a.img` matches `Tetris-C5.0/odm.img` (`835,584` B, `3a2042a25bd8...`); differs from `nothing_stock/odm.img` (`17,338,368` B, `82fd03bfa068...` — `Tetris-C5.0` dropped `overlayfs_origin/` factory APKs/bootanimation).
  - `vbmeta*.img`: `backups/vbmeta*_a.img` are full 8 MiB raw block reads; `Tetris-C5.0` `vbmeta` (`8,192` B), `vbmeta_system` (`4,096` B), `vbmeta_vendor` (`4,096` B) all have AVB flags **`0x2`** (`verification disabled`), whereas `nothing_stock` and both Xiaomi payloads have flags **`0x0`**.

---

## 3. Partition Layouts, Filesystems & `super` Budget

### Filesystem & Compression
- All logical partitions across `Tetris-C5.0`, `nothing_stock`, `redmi_global`, and `xiaomi17tpro_cn` are **EROFS** (`blocksize=4096`, `sb_csum mtime xattr_filter`, `lz4_0padding`).
- The CMF kernel (`6.1.162`) mounts `erofs` (`lz4_0padding`) natively — no filesystem conversion needed.
- `Tetris-C5.0` stripped AVB footers (`AVB_footer=False`) from its modified logical partitions (`system`, `system_ext`, `product`, `vendor`, `odm`) while keeping `vbmeta*` at `flags=0x2`.

### Physical `super` Size & Leftover Partition Warning
- **Observed `super` size:** `9,663,676,416` bytes (**9.00 GiB**) per `CMF-ColorOS17/source/main.go` (`const superSize = 9663676416`). *(Note: `adb` was disconnected during Gate 1; confirm `blockdev --getsize64 /dev/block/by-name/super` on device before Gate 3.)*
- **Leftover partitions currently in phone `super`:** `/dev/block/mapper/` on the live device still shows ColorOS 17 `my_*_a` logical partitions (`my_bigball_a`, `my_carrier_a`, `my_heytap_a`, `my_manifest_a`, `my_product_a`, `my_region_a`, `my_stock_a`, ~3.3 GB in `CMF-ColorOS17/manifest.json`) because `Tetris-C5.0/Flash All Mac.sh` set `junk_logical_partitions="null"`.

### Estimated `super` Budget for HyperOS 4 (Slot A active)
| Partition | Source | Size (bytes) | Size (MiB) |
|---|---|---:|---:|
| `vendor` | `Tetris-C5.0` (NOS5) | `1,433,329,664` | `1,366.9` |
| `vendor_dlkm` | `Tetris-C5.0` / stock | `18,743,296` | `17.9` |
| `odm` | `Tetris-C5.0` (NOS5) | `835,584` | `0.8` |
| `odm_dlkm` | `Tetris-C5.0` / stock | `348,160` | `0.3` |
| `system_dlkm` | `Tetris-C5.0` / stock | `7,487,488` | `7.1` |
| `system` | `redmi_global` 4.0.2 | `956,366,848` | `912.1` |
| `system_ext` | `redmi_global` 4.0.2 | `1,034,727,424` | `986.8` |
| `product` | `redmi_global` 4.0.2 | `3,771,326,464` | `3,596.6` |
| `mi_ext` *(to merge)* | `redmi_global` 4.0.2 | `1,165,258,752` | `1,111.3` |
| `mi_product` *(prop only)* | `redmi_global` 4.0.2 | `348,160` | `0.3` |
| **Total (untrimmed merge)** | | **`8,388,771,840`** | **`~8,000.2 MiB` (~7.81 GiB)** |
| **Available `super`** | CMF Phone 1 | **`9,663,676,416`** | **`9,216.0 MiB` (9.00 GiB)** |

- **Fits inside `super` (~1.19 GiB headroom)** *provided* leftover `my_*_a` partitions are deleted / `super` is wiped, and **better headroom (~1.7 GiB)** if `mi_ext/product/data-app` (`441 MB` unpacked) and `mi_ext/product/ai` (`71 MB` unpacked) are excluded when merging `mi_ext`.

---

## 4. First-Stage `fstab` (`vendor_boot` `first_stage_ramdisk/fstab.mt6878`)

- Mounts logical partitions: `system`, `system_ext`, `vendor`, `product`, `odm`, `vendor_dlkm`, `odm_dlkm`, `system_dlkm` (each supports both `erofs` and `ext4`, with `wait,slotselect,avb...,logical,first_stage_mount`).
- **Does NOT mount `mi_ext` or `mi_product`.**
- Also mounts `nt_log` (`nofail`), `metadata` (f2fs), `userdata` (f2fs + `inlinecrypt` + `fileencryption=aes-256-xts:aes-256-cts:v2+inlinecrypt_optimized`), `protect1`, `protect2`, `nvdata`, `nvcfg`, `persist`.
- In `redmi_global/mi_ext`, `etc/init/init.miui.mi_ext.rc` expects `/mnt/vendor/mi_ext` overlay mounts on `product/usr`, `product/etc/precust_theme`, `system_ext/app`, `system_ext/priv-app`, while `mi_ext` also contains `/etc`, `/system`, `/product` (`app`, `priv-app`, `data-app`, `overlay`, `etc`, `framework`, `ai`), and `/vendor`.

---

## 5. VNDK, Vendor API Level & SELinux

| Property / File | `Tetris-C5.0` Vendor (`nos5`) | `nothing_stock` Vendor (`B4.1`) | `redmi_global` System (`4.0.2`) | `xiaomi17tpro_cn` System (`4.0.6`) |
|---|---|---|---|---|
| `ro.product.first_api_level` / `ro.board.first_api_level` | `34` (Android 14) | `34` (Android 14) | — | — |
| `ro.vndk.version` | `34` | `34` | — | — |
| `ro.llndk.api_level` | `202604` | `202504` | **`202604`** | **`202604`** |
| `plat_sepolicy_vers.txt` | **`34.0`** | **`34.0`** | — | — |
| Framework SELinux mappings (`mapping/*.cil`) | Includes `34.0.cil` + `34.0.compat.cil` | Includes `34.0.cil` | Includes **`34.0.cil` + `34.0.compat.cil`** | Includes **`34.0.cil` + `34.0.compat.cil`** |
| Vendor VINTF `target-level` | **`8`** | **`8`** | Provides `compatibility_matrix.8.xml` | Provides `compatibility_matrix.8.xml` |

- **Good alignment:** Both `nos5_system` and `redmi_global` / `xiaomi17tpro_cn` run Android 17 (`SDK 37`, `ro.llndk.api_level=202604`), and Xiaomi HyperOS 4 includes both **`34.0.cil`/`34.0.compat.cil`** SELinux mappings and **`compatibility_matrix.8.xml`** matching CMF's Android 14 (`target-level="8"`, `vndk=34`, `plat_sepolicy_vers=34.0`) vendor!
- **SELinux warning:** `nos5_odm/etc/selinux/precompiled_sepolicy` includes SHA-256 hashes of `plat_sepolicy` and `system_ext_sepolicy` (`precompiled_sepolicy.plat_sepolicy_and_mapping.sha256`, `precompiled_sepolicy.system_ext_sepolicy_and_mapping.sha256`). Replacing `system` / `system_ext` invalidates `odm`'s precompiled sepolicy cache, forcing `init` to recompile CIL on boot (expected, unless vendor/odm CIL conflicts with Xiaomi CIL rules — must be verified in Gate 2/3).

---

## 6. VINTF Manifests & Compatibility Matrices

- **Vendor -> Framework (`nos5_vendor/etc/vintf/compatibility_matrix.xml` vs `redmi_global`):**
  - **0 missing required HALs** (`android.frameworks.sensorservice@1.0`, `android.hidl.allocator@1.0`, `android.hidl.manager@1.0`, `android.hidl.memory@1.0`, `android.hidl.token@1.0` are all satisfied; `mtksf_ext` and `mbrainj` are optional).
  - `<vendor-ndk><version>34</version></vendor-ndk>` matches `nos5` vendor.
- **Framework -> Vendor (`redmi_global` matrices vs `nos5_vendor` + `nos5_odm` providing 91 HALs):**
  - `compatibility_matrix.8.xml`: 36 standard/optional-in-practice AOSP HAL entries lack `optional="true"` (nearly identical to `nos5_system`'s own `compatibility_matrix.8.xml` which also has 36 unmatched entries against `nos5_vendor`).
  - `redmi_system/etc/vintf/compatibility_matrix.device.xml`: **246** entries unmatched on `nos5_vendor` (compared to 155 total / 98 unmatched on `nos5_system`), heavily composed of `vendor.xiaomi.*` (`touchfeature`, `uniperf`, `upsd`, `videoservice`, `citsensorservice`, `wifi.*`, `minet`, `miwill`, `seccam`, `soterservice`, `swap`, etc.), `vendor.dolby.*`, `com.fingerprints.*`, and Xiaomi MediaTek extensions.
  - `redmi_product/etc/vintf/compatibility_matrix.xml`: **10** unmatched entries (`interfaces.customNvService`, `interfaces.factoryAta`, `interfaces.factoryInterface`, `vendor.xiaomi.hardware.otrpagent` / `otrpagent2`).
  - `warhol_product/etc/vintf/compatibility_matrix.xml`: **5** unmatched entries (`vendor.novatek.hardware.visdisplaysrv`, `otrpagent`/`otrpagent2`, `vendor.xiaomi.hardware.soterservice`).
- **CMF/Nothing-specific HALs in `nos5_vendor`:**
  - `android.hardware.biometrics.fingerprint` (AIDL v3) + `vendor.goodix.hardware.biometrics.fingerprint` (`IGoodixFingerprintDaemon/default`)
  - `android.hardware.biometrics.face` (AIDL v3, `IFace/default`)
  - `android.hardware.vibrator` (AIDL v2, `IVibrator/default`, `IVibratorManager/default`)
  - `vendor.noth.hardware.camera`, `vendor.noth.hardware.charge`, `vendor.noth.hardware.sensor.sensor_extension`, `vendor.noth.hardware.stability`, `vendor.noth.hardware.wifi.supplicant`

---

## 7. Incompatibilities & Blockers Identified

1. **`mi_ext` & `mi_product` not in `fstab.mt6878` (Blocker if unaddressed):** `vendor_boot`'s first-stage `fstab` will not mount `mi_ext` (`1.16 GB` on `redmi_global`) or `mi_product`. Must merge needed `mi_ext` contents (excluding `data-app` bloat and `ai` per brief) + `mi_product` props into `product`/`system`/`system_ext`, or patch `fstab` + `super`.
2. **Leftover `my_*_a` partitions in `super` (Blocker for flashing):** Currently ~3.3 GB of ColorOS `my_*_a` partitions occupy `super` on the phone. Must delete `my_*` (or wipe `super` metadata) in `fastbootd` before flashing HyperOS 4 partitions, otherwise `super` (`9.00 GiB`) will overflow.
3. **Hardware overlays lost on `product`/`system_ext` swap:** Replacing `product` and `system_ext` drops Nothing's display cutout, rounded corners, brightness curve, 120 Hz, and UDFPS sensor position overlays; must extract from `nos5` (`Tetris-C5.0`) and `CMF-ColorOS17` in Gate 2/4.
4. **Xiaomi vs Nothing/Goodix vendor HAL mismatch:** Xiaomi framework/SystemUI/Settings expect `vendor.xiaomi.*` and `com.fingerprints.*` HALs while CMF vendor provides `vendor.goodix.hardware.biometrics.fingerprint` + `vendor.noth.hardware.*`. Under-display fingerprint, auto-brightness, vibration, and IMS/VoLTE need careful glue/overlays (check ColorOS 17 approach in Gate 2).
5. **SELinux policy compilation:** Xiaomi `system`/`system_ext`/`product` CIL policies combined with Nothing/MTK `vendor`/`odm` CIL (`34.0` mapping) may trigger `secilc` errors or boot denials; must test/inspect SELinux compilation and `pstore`/logcat in Gate 2–3.
6. **AVB:** `vbmeta`, `vbmeta_system`, `vbmeta_vendor` must retain `flags=0x2` (already present in `Tetris-C5.0`, must keep `nothing_stock` `flags=0x0` images for stock recovery).
7. **Live `super` size check:** Phone was disconnected during Gate 1; verify `blockdev --getsize64 /dev/block/by-name/super == 9663676416` on device when reconnected.
8. **Extracted partition SHA-256s:** Recorded in `work/gate1/SHA256SUMS.txt` (both Xiaomi payloads passed `payload-dumper-go` internal verification).
