# CompuLab i.MX93 — Yocto 6 / Wrynose migration
Status: release candidate notes. These notes cover the migration to wrynose
beginning with `ace86bf` (2026-09-03) through `130e8dc` and the matching
kernel and U-Boot revisions below.

## Software baseline
| Component | Baseline / source snapshot |
| --- | --- |
| Yocto / NXP manifest | Wrynose; `imx-linux-wrynose`, `imx-6.18.20-2.0.0.xml` |
| BSP layer | `meta-bsp-imx9`, branch `release/wrynose-1.0` |
| Linux | 6.18.20; `linux-compulab_v6.18.20` |
| U-Boot | 2026.04; `u-boot-compulab_v2026.04` |

## Images and platforms
- Added `cl-imx9`, based on `imx-image-core`, as the common image recipe for
  evaluation and production development.
- Added `MACHINE=cl-imx93`: unified image for UCM-i.MX93 and MCM-i.MX93 EVKs.
  U-Boot chooses the platform at runtime. This replaces the standalone
  `ucm-imx93` and `mcm-imx93` machine configurations; setup and packaging
  helpers now default to `cl-imx93`.
- `MACHINE=iot-link` is separate: it uses PREEMPT_RT and an IOT-LINK bootloader
  controls DT and FIT configuration.
- Moved shared image packages into the image recipe

## Kernel configuration and hardware integration
- Upgraded the kernel recipe to 6.18.20 and replaced the old RT patch
  with the RT support already present in the new kernel.
- Reused common i.MX93 DT includes across UCM, MCM and IOT-LINK; kept carrier,
  camera, display and optional ML definitions separate.
- Replaced custom configuration overwrites with `kernel-yocto` and SCC features.
  The baseline is `compulab_v8_defconfig`, followed by `compulab_add.config`,
  `compulab_rem.config`, `cl-imx93-prune.cfg`, and the optional RT policy.
  Customer fragments appended through a `.bbappend` are processed after the
  CompuLab policy; dependency resolution still applies.
- IOT-LINK configuration fails the build unless `CONFIG_PREEMPT_RT=y` and
  `CONFIG_RT_GROUP_SCHED` is disabled. `cl-imx93` omits the RT feature.
- IOT-LINK FIT generation uses the kernel's `make fitImage` target
  and in-tree `fitimage-imx93.config` settings. Yocto packages it as
  `kernel-fitimage` and copies the regular `fitImage` file into the WIC boot
  partition.
- Added IOT-LINK FIT integration and EEPROM-selected CAN/RS-485 overlays for
  `FARS4`, `FACAN`, `FBRS4` and `FBCAN` options.
- Updated WLAN firmware

## Boot and deployment
- Ported i.MX93 to the NXP 2026.04 EVK base with CompuLab board and defconfig on top.
  Added runtime platform detection, EEPROM metadata, MAC handling,
  platform hostname handoff.
- Default OS search order is USB, SD (skipped on IOT-LINK), then eMMC;
  Fallback from missing `fitImage` to `Image` with standalone DT boot.
- Passed the detected platform name as `systemd.hostname=`. Added local hostname
  resolution
- Added an automatic updater: matching `boot.scr` and raw `imx-boot` are installed
  on the FAT boot partition. It checks board identity, image size and CRC,
  compares eMMC boot0, writes only when different and only once, verifies and resets.
  Preserves the environment at boot0 offset `0x300000`.
- Added a completion marker named `<image-crc>.OK` on the partition supplying
  the matching container. A valid marker prevents replay of that release's BL
  update, including after an environment reset. Removing the marker or replacing
  the partition permits replay
- Added golden eMMC capture scripts under `scripts/capture-emmc-golden-image/`.

## Migration requirements and limitations
- Deploy the kernel, modules, DTs/FIT and bootloader from a matching build.
  Copying a kernel alone can leave required drivers unavailable due to module
  version mismatch.
- The updater preserves the saved U-Boot environment. U-Boot now detects the
  legacy CompuLab `bootlist`/`ulimage` dispatcher before boot commands execute
  and restores the BSP boot helpers and load addresses from compiled defaults
  in RAM. This selects `bootm` for FIT and `source ${loadaddr}` for scripts,
  with `loadaddr=0x98000000`. EEPROM platform/overlay selection runs afterward.
  The migration does not save or erase the environment. It is reapplied while
  the saved dispatcher remains legacy; an explicit later `saveenv` persists it.
  MACs, IP settings, identity and customer variables remain. Custom top-level
  `bootcmd` and custom BSP dispatchers are preserved; those custom boot flows
  remain responsible for loading/booting the appropriate image format.
  Existing BSP helper customizations are replaced when the legacy vendor
  dispatcher is detected. No manual environment reset is required for the
  standard legacy BSP upgrade.
- Unknown or unprogrammed module EEPROMs default to UCM. For an unprovisioned
  MCM, explicitly select `platform=mcm-imx93` before deployment/validation.
- Keep `boot.scr` paired with its raw `imx-boot`; the tagged image serves UUU.
  Edit the recipe's `boot.script.in` template and rebuild, rather than editing the
  generated binary `boot.scr`. FAT write support is enabled in the new U-Boot;
- A failed marker write leaves replay protection inactive. CRCs detect accidental
  mismatch/corruption; they do not authenticate a release. Secure boot provisioning
  and signed update policy require separate qualification.
- ML uses optional DT variants and firmware.
- `tools-profile` is removed from this image because the vendor kernel's perf
  sources do not currently build with this userspace toolchain.
- Camera/ML operation, all optional I/O combinations, RT latency under the product
  workload, and update interruption/recovery still need release-specific test
  results. Existing i.MX91 metadata is not evidence of qualification in this effort.
