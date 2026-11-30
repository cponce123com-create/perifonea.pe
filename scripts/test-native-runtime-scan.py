#!/usr/bin/env python3
import importlib.util
from pathlib import Path
import unittest

spec = importlib.util.spec_from_file_location("scan", Path(__file__).with_name("scan-native-runtime.py"))
scan = importlib.util.module_from_spec(spec)
spec.loader.exec_module(scan)

class NativeScanTest(unittest.TestCase):
    def test_speaker_collision(self):
        for line in ("SherpaOnnxCreateSpeakerEmbeddingExtractor", "OfflineSpeakerDiarization", "WeSpeaker"):
            self.assertTrue(scan.raw_pattern.search(line))
            self.assertFalse(scan.pattern.search(line))
            self.assertEqual(scan.classify(line, "readelf"), "speaker-name-collision")

    def test_real_symbols_never_ignored(self):
        for line in ("espeak_Initialize", "libespeak-ng.so.1", "NEEDED [libespeak.so]", "_Z12espeak_Synthv", "piper_phonemize"):
            self.assertTrue(scan.pattern.search(line))
            self.assertEqual(scan.classify(line, "readelf"), "elf-reference")

    def test_text_references_remain_blocking(self):
        for line in ("has_espeak", "use_espeak", "WARNING: --vits-data-dir is deprecated. Use external phonemizer piper_phonemize", "wespeakeH3"):
            self.assertTrue(scan.pattern.search(line))
            self.assertNotEqual(scan.classify(line, "strings"), "speaker-name-collision")

if __name__ == "__main__":
    unittest.main()
