# Copyright 2026 CompuLab Ltd.
# Released under the MIT license (see COPYING.MIT for the terms)

SUMMARY = "CompuLab i.MX9 evaluation and production-development image"

require recipes-fsl/images/imx-image-core.bb

# The current WKS builds its boot partition from rootfs /boot; bootimg-partition
# WKS variants instead consume IMAGE_BOOT_FILES from the deploy directory.
IMAGE_INSTALL:append:iot-link = " imx93-boot-update-script"
IMAGE_INSTALL:append:iot-link = " nxp-wireless-init nxp-wireless-init-sleep pciutils"
IMAGE_INSTALL:append:cl-imx93 = " gstreamer1.0-plugins-bad-waylandsink nxp-wireless-init-sleep"
IMAGE_BOOT_FILES:append:compulab-mx93 = " imx-boot"
IMAGE_BOOT_FILES:append:iot-link = " boot.scr"
WKS_FILE_DEPENDS:append:iot-link = " imx93-boot-update-script"

# The vendor 6.18 kernel's perf sources currently do not build with this
# release's userspace tooling. Functional validation does not depend on perf.
IMAGE_FEATURES:remove = "tools-profile"

IMAGE_INSTALL:append = " \
    kernel-image \
    kernel-modules \
    kernel-devicetree \
    kernel-module-nxp-wlan \
    firmware-nxp-wifi-nxp-common \
    wireless-regdb-static \
    e2fsprogs-tune2fs \
    openssh \
    openssh-sshd \
    libnss-myhostname \
    cl-uboot \
    cl-deploy \
    serial-console-config \
    docker \
    nfs-utils \
    packagegroup-fsl-optee-imx \
    imx-ele-app \
    packagegroup-imx-ml \
    v4l-utils \
    media-ctl \
    gstreamer1.0 \
    gstreamer1.0-plugins-base \
    gstreamer1.0-plugins-good \
    cl-growfs-rootfs \
    libubootenv-bin u-boot-compulab-env \
    htop iotop tmux iperf3 \
    bluez5 eeprom-util usbutils \
    wpa-supplicant \
    networkmanager modemmanager \
    tpm2-tools \
"

export IMAGE_BASENAME = "cl-imx9"
