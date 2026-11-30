#!/usr/bin/env python3
"""Audit native libraries in an AAR/APK. A clean scan is necessary, not license proof."""
import hashlib
import pathlib
import re
import subprocess
import sys
import tempfile
import zipfile

pattern = re.compile(r"espeak|piper[-_]phonemize", re.I)

def inspect(path):
    matches = 0
    with zipfile.ZipFile(path) as archive, tempfile.TemporaryDirectory() as tmp:
        native = [i for i in archive.infolist() if i.filename.endswith(".so")]
        if not native:
            raise RuntimeError("No native libraries found in " + str(path))
        print("ARCHIVE", path, "native libraries:", len(native), flush=True)
        for i, entry in enumerate(native):
            target = pathlib.Path(tmp) / (str(i) + ".so")
            target.write_bytes(archive.read(entry))
            print("LIB", entry.filename, hashlib.sha256(target.read_bytes()).hexdigest(), flush=True)
            for command in (["strings", "-a"], ["readelf", "-d", "-Ws"]):
                result = subprocess.run(command + [str(target)], check=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, errors="replace")
                hits = [line for line in result.stdout.splitlines() if pattern.search(line)]
                print(command[0], "matching lines:", len(hits), flush=True)
                for line in hits:
                    print(line[:500])
                matches += len(hits)
    print("TOTAL matching lines:", matches, flush=True)
    return matches

if __name__ == "__main__":
    if len(sys.argv) != 3 or sys.argv[1] not in ("--require-clean", "--expect-indicators"):
        sys.exit("Usage: scan-native-runtime.py --require-clean|--expect-indicators archive")
    count = inspect(sys.argv[2])
    sys.exit(0 if (count == 0 if sys.argv[1] == "--require-clean" else count > 0) else 1)
