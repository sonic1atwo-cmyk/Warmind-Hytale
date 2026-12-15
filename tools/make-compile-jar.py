#!/usr/bin/env python3
"""Make a COMPILE-ONLY copy of HytaleServer.jar that JDK 21's javac can read.

The server is Java 25 bytecode (class version 69); javac 21 refuses it. We rewrite each class header to version 65.
The copy is only ever put on javac's classpath. It is never shipped, run or committed (it is Hypixel's code).
Usage: tools/make-compile-jar.py <path to HytaleServer.jar> <output jar>
"""
import sys, zipfile
src, dst = sys.argv[1], sys.argv[2]
n = 0
with zipfile.ZipFile(src) as zi, zipfile.ZipFile(dst, "w", zipfile.ZIP_STORED) as zo:
    for e in zi.infolist():
        if not e.filename.endswith(".class") or e.filename.startswith("META-INF/versions/"):
            continue
        b = bytearray(zi.read(e))
        if b[:4] == b"\xca\xfe\xba\xbe" and (b[6] << 8 | b[7]) > 65:
            b[6], b[7] = 0, 65
            n += 1
        zo.writestr(e.filename, bytes(b))
print(f"compile jar: {n} classes downgraded -> {dst}")
