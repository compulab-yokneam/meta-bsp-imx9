# Fetch the superproject and its pinned CANopenNode submodule in do_fetch.
# The compile task has no network access.
SRC_URI:remove:cl-imx93 = "git://github.com/CANopenNode/CANopenLinux.git;branch=master;protocol=https"
SRC_URI:append:cl-imx93 = " gitsm://github.com/CANopenNode/CANopenLinux.git;branch=master;protocol=https"

do_compile:cl-imx93() {
    oe_runmake -C "${S}"
    oe_runmake -C "${S}/cocomm"
}
