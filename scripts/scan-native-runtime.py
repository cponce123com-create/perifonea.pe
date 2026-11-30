#!/usr/bin/env python3
"""Audit native libraries in an AAR/APK. A clean scan is necessary, not license proof."""
import hashlib
import pathlib
import re
import subprocess
import sys
import tempfile
import zipfile

raw_pattern = re.compile(r"espeak|piper[-_]phonemize", re.I)
# "eSpeaker" occurs in ordinary Sherpa speaker APIs. Do not mistake it for eSpeak.
# Preserve embedded indicators such as libespeak-ng.so and mangled espeak_Initialize.
pattern = re.compile(r"espeak(?!er)|piper[-_]phonemize", re.I)

def classify(line, tool):
    if not pattern.search(line):
        return "speaker-name-collision"
    if tool == "readelf":
        return "elf-reference"
    if line in ("has_espeak", "use_espeak"):
        return "legacy-metadata-name"
    if line.startswith("WARNING: --") and "deprecated" in line and "phonemizer" in line or (
        line.startswith("WARNING: --kokoro-lang is deprecated") and "espeak-ng is no longer used." in line
    ):
        return "deprecation-message"
    return "unclassified-string"


def inspect(path):
    matches = 0
    raw_matches = 0
    counts = {}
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
                hits = [line for line in result.stdout.splitlines() if raw_pattern.search(line)]
                relevant = 0
                for line in hits:
                    category = classify(line, command[0])
                    counts[category] = counts.get(category, 0) + 1
                    if category != "speaker-name-collision":
                        relevant += 1
                        print(category + ": " + line[:500])
                raw_matches += len(hits)
                matches += relevant
                print(command[0], "raw matching lines:", len(hits), "relevant:", relevant, flush=True)
    print("TOTAL raw matching lines:", raw_matches, flush=True)
    for category, count in sorted(counts.items()):
        print("CATEGORY", category, count, flush=True)
    print("TOTAL matching lines:", matches, flush=True)
    return matches

if __name__ == "__main__":
    if len(sys.argv) != 3 or sys.argv[1] not in ("--require-clean", "--expect-indicators"):
        sys.exit("Usage: scan-native-runtime.py --require-clean|--expect-indicators archive")
    try:
        count = inspect(sys.argv[2])
    except Exception as error:
        print("SCAN ERROR:", error, file=sys.stderr)
        sys.exit(2)
    sys.exit(0 if (count == 0 if sys.argv[1] == "--require-clean" else count > 0) else 1)
