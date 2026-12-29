SUMMARY = "Initialize IOT-LINK Bluetooth after WLAN combo firmware is ready"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

SRC_URI = "file://nxp-wireless-init file://nxp-wireless-init.service file://btnxpuart.conf file://nxp-wireless-sleep"
S = "${UNPACKDIR}"

inherit systemd

SYSTEMD_SERVICE:${PN} = "nxp-wireless-init.service"
PACKAGES =+ "${PN}-sleep"
RDEPENDS:${PN} = "kmod"
RDEPENDS:${PN}-sleep = "kmod iproute2"

do_install() {
    install -Dm0755 ${UNPACKDIR}/nxp-wireless-sleep ${D}${systemd_unitdir}/system-sleep/nxp-wireless-sleep
    sed -i 's|@LIBEXECDIR@|${libexecdir}|g' ${D}${systemd_unitdir}/system-sleep/nxp-wireless-sleep
    install -Dm0755 ${UNPACKDIR}/nxp-wireless-init ${D}${libexecdir}/nxp-wireless-init
    install -Dm0644 ${UNPACKDIR}/btnxpuart.conf ${D}${sysconfdir}/modprobe.d/btnxpuart.conf
    install -Dm0644 ${UNPACKDIR}/nxp-wireless-init.service ${D}${systemd_system_unitdir}/nxp-wireless-init.service
    sed -i -e 's|@LIBEXECDIR@|${libexecdir}|g' ${D}${systemd_system_unitdir}/nxp-wireless-init.service
}

FILES:${PN} += "${systemd_system_unitdir}/nxp-wireless-init.service"
FILES:${PN}-sleep = "${systemd_unitdir}/system-sleep/nxp-wireless-sleep"
