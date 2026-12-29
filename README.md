# CompuLab i.MX93 Yocto Linux BSP

The Wrynose 1.0 BSP uses Yocto 6.0 and NXP BSP 6.18.20-2.0.0.

| Product | BitBake machine | External installation media |
|---|---|---|
| [UCM-i.MX93 EVK](https://mediawiki.compulab.com/w/index.php?title=UCM-iMX93_NXP_iMX93_Linux_Resources) | `cl-imx93` | microSD |
| [MCM-i.MX93 EVK](https://mediawiki.compulab.com/w/index.php?title=MCM-iMX93_NXP_iMX93_Linux_Resources) | `cl-imx93` | microSD |
| [IOT-LINK](https://mediawiki.compulab.com/w/index.php?title=IOT-LINK_Yocto_Linux) | `iot-link` | USB storage |

The EVKs share one image. U-Boot detects the platform and selects the board DT.
IOT-LINK uses its own image with the PREEMPT_RT kernel.

## Build host

Use an Ubuntu 22.04 build host or the [CompuLab Yocker environment](https://github.com/compulab-yokneam/yocker).
Install Git, Google repo and Zstandard on the host.

## Fetch and build

Use the Wrynose manifest in a fresh checkout for this release.

```sh
mkdir compulab-wrynose
cd compulab-wrynose
repo init -u https://github.com/compulab-yokneam/meta-bsp-imx9.git -b release/wrynose-1.0 -m scripts/wrynose-1.0.xml
repo sync
repo manifest -r -o release-source-lock.xml

export MACHINE=cl-imx93   # Use iot-link for IOT-LINK.
source compulab-setup-env "build-${MACHINE}"
bitbake cl-imx9
IMAGE="$PWD/tmp/deploy/images/${MACHINE}/cl-imx9-${MACHINE}.rootfs.wic.zst"
sha256sum "$IMAGE"
```

Use a separate build directory per machine. Retain the source lock and checksum
with the artifacts. See the matching product release notes for feature coverage.

## Install from removable media

Select the whole removable disk with `lsblk`, back up its contents, and unmount
its partitions. The command below overwrites that disk. Run it in Bash and
replace `/dev/sdX` with the verified device.

```bash
set -o pipefail
zstd -dc -- "$IMAGE" | sudo dd of=/dev/sdX bs=4M conv=fsync status=progress
```

- For an EVK, insert the microSD card and follow its ALT.BOOT procedure to start
  the card's U-Boot. Use the product's eMMC installation guide for persistent
  installation with `cl-uboot` and `cl-deploy`.
- For IOT-LINK, boot with the prepared USB drive attached. U-Boot starts from
  eMMC. The release's USB boot partition includes a matching `boot.scr` and raw
  `imx-boot`. Keep the pair together. The updater may write eMMC boot0 and reset
  before Linux boots. Keep power connected until the update completes.

Use `findmnt -nro SOURCE /` to confirm the Linux root device.

### Program eMMC via serial download

Use the board's serial download procedure and [NXP UUU](https://github.com/nxp-imx/mfgtools/releases).
This operation overwrites eMMC. From the deploy directory, pass the matching
`imx-boot.tagged` and the decompressed WIC image to `uuu`. Use a temporary file
with space for the complete decompressed image.

```sh
cd "$(dirname "$IMAGE")"
zstd -d -- "$IMAGE" -o "cl-imx9-${MACHINE}.wic"
sudo uuu -v -b emmc_all imx-boot.tagged "cl-imx9-${MACHINE}.wic"
```

For a bootloader-only build, run `bitbake imx-boot`. The deploy directory
contains the raw `imx-boot` and the serial-download `imx-boot.tagged`. Follow the
product recovery guide for the appropriate artifact.

## Suspend and RTC wake

The `cl-imx9` image includes the NXP wireless suspend workaround for all three
products. Use `systemctl suspend` so systemd can unload the active wireless
drivers before suspend and reload them after wake. Expect a temporary wireless
disconnect. Use the serial console for testing.

To wake with an RTC alarm, identify the wake-capable RTC using the product
guide, then use `rtcwake -d /dev/rtcX -s 30 -m no && systemctl suspend` as root.
The `-m no` option sets the alarm, and systemd runs the wireless hook when it
enters suspend. After wake, verify Wi-Fi traffic and Bluetooth recovery on
configurations that include those interfaces.
