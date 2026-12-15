# Copyright 2026 CompuLab Ltd.
# Released under the MIT license (see COPYING.MIT for the terms)

SUMMARY = "CompuLab i.MX9 evaluation and production-development image"

require recipes-fsl/images/imx-image-core.bb

# The current WKS builds its boot partition from rootfs /boot; bootimg-partition
# WKS variants instead consume IMAGE_BOOT_FILES from the deploy directory.
IMAGE_INSTALL:append:iot-link = " imx93-boot-update-script"
IMAGE_INSTALL:append:iot-link = " nxp-wireless-init"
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

# The NXP layer adds the Weston launcher to imx-image-full only.
# cl-imx9 derives from imx-image-core and needs its own EVK launcher.
CL_IMX93_GOPOINT = "0"
CL_IMX93_GOPOINT:cl-imx93 = "${@'1' if 'wayland' in (d.getVar('DISTRO_FEATURES') or '').split() and {'imx-demo', 'qt6-layer'} <= set((d.getVar('BBFILE_COLLECTIONS') or '').split()) else '0'}"
IMAGE_INSTALL:append = "${@' packagegroup-imx-gopoint qtwayland qtwayland-plugins wayland-utils' if d.getVar('CL_IMX93_GOPOINT') == '1' else ''}"
ROOTFS_POSTPROCESS_COMMAND:append = "${@' cl_imx93_install_gopoint_launcher;' if d.getVar('CL_IMX93_GOPOINT') == '1' else ''}"

cl_imx93_install_gopoint_launcher() {
    weston_config="${IMAGE_ROOTFS}${sysconfdir}/xdg/weston/weston.ini"
    gopoint_icon="${GPNT_APPS_FOLDER}/icon/icon_demo_launcher.png"
    if [ ! -x "${IMAGE_ROOTFS}${bindir}/demoexperience" ] ||
       [ ! -r "${IMAGE_ROOTFS}$gopoint_icon" ] ||
       [ ! -f "$weston_config" ]; then
        bbfatal "GoPoint launcher requires demoexperience, its icon and the EVK Weston configuration"
    fi
    if ! grep -Fxq "icon=$gopoint_icon" "$weston_config"; then
        printf '\n[launcher]\nicon=%s\npath=QT_QPA_PLATFORM=wayland QMLSCENE_DEVICE=softwarecontext %s/gopoint\n' \
            "$gopoint_icon" "${bindir}" >> "$weston_config"
    fi
}

export IMAGE_BASENAME = "cl-imx9"
