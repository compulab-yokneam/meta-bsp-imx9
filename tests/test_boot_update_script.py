"""Exercise the real recipe compiler across rebuilds; requires host mkimage.

Run: python3 -m unittest discover -s tests -v
"""
import binascii
from pathlib import Path
import re
import shutil
import struct
import tempfile
import textwrap
import types
import unittest


LAYER = Path(__file__).resolve().parents[1]
RECIPE = LAYER / "recipes-bsp/u-boot/imx93-boot-update-script.bb"
MKIMAGE = shutil.which("mkimage")


def fatal(message):
    raise RuntimeError(message)


@unittest.skipUnless(MKIMAGE, "mkimage is required (u-boot-tools)")
class BootUpdateGenerationTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory(prefix="boot-update-test-")
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.metadata = RECIPE.read_text()
        self.values = {
            "WORKDIR": str(self.root),
            "UNPACKDIR": str(self.root / "sources"),
            "DEPLOY_DIR_IMAGE": str(self.root / "deploy"),
            "STAGING_BINDIR_NATIVE": str(Path(MKIMAGE).parent),
            "MACHINE": "iot-link",
        }
        # Resolve the recipe's actual S/B assignments, including the default
        # B=S. Hardcoding separate directories would conceal the original bug.
        for name, default in (("S", "${WORKDIR}"), ("B", "${S}")):
            assignment = re.search(rf'^{name} = "([^"]+)"$', self.metadata, re.M)
            value = assignment[1] if assignment else default
            self.values[name] = re.sub(r"\$\{([^}]+)\}",
                                      lambda m: self.values[m[1]], value)
        self.data = types.SimpleNamespace(getVar=self.values.get)
        for name in ("UNPACKDIR", "DEPLOY_DIR_IMAGE"):
            Path(self.values[name]).mkdir()
        template = re.search(r'SRC_URI = "file://([^" ]+)"', self.metadata)[1]
        self.source = Path(self.values["UNPACKDIR"]) / template
        shutil.copyfile(RECIPE.parent / "files" / template, self.source)
        self.original = self.source.read_bytes()
        body = self.metadata.split("python do_compile() {\n", 1)[1].split("\n}\n", 1)[0]
        namespace = {"bb": types.SimpleNamespace(fatal=fatal)}
        exec("def compile_recipe(d):\n" + textwrap.indent(textwrap.dedent(body), "    "),
             namespace)
        self.compile = namespace["compile_recipe"]

    def test_rebuild_tracks_changed_bootloader_without_modifying_template(self):
        for data in (b"first bootloader" * 64, b"replacement bootloader" * 96):
            with self.subTest(size=len(data)):
                (Path(self.values["DEPLOY_DIR_IMAGE"]) / "imx-boot").write_bytes(data)
                self.compile(self.data)
                output = Path(self.values["B"])
                script = (output / "boot.script").read_bytes()
                crc = binascii.crc32(data) & 0xffffffff
                self.assertIn(f'itest ${{filesize}} == 0x{len(data):x}'.encode(), script)
                self.assertIn(f' {crc:08x};'.encode(), script)
                self.assertIn(f'setenv cl_update_marker {crc:08x}.OK'.encode(), script)
                self.assertEqual(self.source.read_bytes(), self.original)
                # Legacy script image: 64-byte header, two-word script table.
                image = (output / "boot.scr").read_bytes()
                self.assertEqual(image[72:], script)
                self.assertEqual(struct.unpack_from(">I", image, 24)[0],
                                 binascii.crc32(image[64:]) & 0xffffffff)

    def test_rejects_preexpanded_template(self):
        (Path(self.values["DEPLOY_DIR_IMAGE"]) / "imx-boot").write_bytes(b"bootloader")
        self.source.write_bytes(self.original.replace(b"@IMAGE_SIZE@", b"0x226000"))
        with self.assertRaisesRegex(RuntimeError, "missing @IMAGE_SIZE@"):
            self.compile(self.data)


if __name__ == "__main__":
    unittest.main()
