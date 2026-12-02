#!/usr/bin/env python3
"""Align stored APK entries to 4 bytes without the Android zipalign binary.

The build script uses this after adding classes.dex and before signing. It
rewrites the archive deterministically: every entry gets the fixed ZIP time
1980-01-01, stored entries get the standard zipalign extra field (0xD935),
and the entry order is preserved. Deflated entries need no alignment.
"""
import struct
import sys
import zipfile

ALIGN_EXTRA_ID = 0xD935
FIXED_TIME = (1980, 1, 1, 0, 0, 0)


def align(src, dst):
    with zipfile.ZipFile(src, "r") as zin, zipfile.ZipFile(dst, "w") as zout:
        for zi in zin.infolist():
            data = zin.read(zi.filename)
            out = zipfile.ZipInfo(zi.filename, FIXED_TIME)
            out.compress_type = zi.compress_type
            out.external_attr = zi.external_attr
            out.create_system = 3
            extra = zi.extra
            if zi.compress_type == zipfile.ZIP_STORED:
                offset = zout.fp.tell()
                name_len = len(zi.filename.encode("utf-8"))
                base = offset + 30 + name_len + len(extra)
                pad = ((4 - (base % 4)) % 4) + 4
                payload = pad - 4
                extra = (extra + struct.pack("<HH", ALIGN_EXTRA_ID, payload)
                         + b"\0" * payload)
            out.extra = extra
            zout.writestr(out, data)


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit("usage: align_apk.py <input.apk> <output.apk>")
    align(sys.argv[1], sys.argv[2])
