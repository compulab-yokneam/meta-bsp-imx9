FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

SRC_URI += " \
    file://moal.modprobe.conf \
"

PACKAGES += "${PN}-cfg"

FILES:${PN}-cfg += "/etc/modprobe.d/*"

do_install:append() {
	install -dm 0755 ${D}/${sysconfdir}/modprobe.d
	install -m 0644 ${WORKDIR}/sources/moal.modprobe.conf ${D}/etc/modprobe.d/moal.conf
}

RDEPENDS:${PN} += "${PN}-cfg"

PV = "1.0+git${SRCPV}"

EXTRA_OEMAKE = "KERNELDIR=${STAGING_KERNEL_BUILDDIR} -C ${STAGING_KERNEL_BUILDDIR} M=${S}"

# The 6.18 vendor branch dropped SD8997 (AW-CM276NF) support. Use the
# 8997-capable vendor baseline for the UCM/MCM production image. The optional
# certification layer retains its independent pin and Labtool packaging.
SRCBRANCH:cl-imx93 = "lf-6.12.49_2.2.0"
SRCREV:cl-imx93 = "84ca65c9ff935d7f2999af100a82531c22c65234"
# The independently versioned certification layer already supplies this patch.
SRC_URI:append:cl-imx93 = " \
    ${@bb.utils.contains('BBFILE_COLLECTIONS', 'compulab-certification', '', 'file://0001-moal-export-sdio-device-table.patch', d)} \
    file://moal-sd8997.modprobe.conf \
    file://compulab-sd8997.conf \
"
RDEPENDS:${PN}-cfg:append:cl-imx93 = " linux-firmware-sd8997"
FILES:${PN}-cfg:append:cl-imx93 = " ${nonarch_base_libdir}/firmware/nxp/compulab-sd8997.conf"

do_install:append:cl-imx93() {
    install -m 0644 ${UNPACKDIR}/moal-sd8997.modprobe.conf ${D}${sysconfdir}/modprobe.d/moal.conf
    install -Dm0644 ${UNPACKDIR}/compulab-sd8997.conf \
        ${D}${nonarch_base_libdir}/firmware/nxp/compulab-sd8997.conf
}
