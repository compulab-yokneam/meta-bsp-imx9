# NetworkManager starts dnsmasq for each shared IPv4 connection.
# The standalone service's wildcard DNS listener prevents those instances from binding.
SYSTEMD_AUTO_ENABLE:cl-imx93 = "disable"
PACKAGE_ARCH:cl-imx93 = "${MACHINE_ARCH}"
SYSTEMD_AUTO_ENABLE:iot-link = "disable"
PACKAGE_ARCH:iot-link = "${MACHINE_ARCH}"
