#!/usr/bin/env python3
"""
Unit & regression tests for PACKET_DECODER.py (Phase G Task H).
Covers all 12 required edge cases without fabricating live capture traffic.
"""
import unittest
from PACKET_DECODER import CrrepaReassembler, calc_total_len


class TestPacketDecoder(unittest.TestCase):
    def test_01_valid_short_frame(self):
        # FE EA 10 06 31 01 (len=6, opcode=0x31, payload=0x01)
        r = CrrepaReassembler("fee3")
        pkts = r.feed(bytes.fromhex("FE EA 10 06 31 01"))
        self.assertEqual(len(pkts), 1)
        self.assertEqual(pkts[0].kind, "CRREPA")
        self.assertEqual(pkts[0].opcode, 0x31)
        self.assertEqual(pkts[0].payload, b"\x01")

    def test_02_valid_extended_length_frame(self):
        # hdr2 = 0x21, lenByte = 0x04 -> ((0x21 & 1) << 8) | 0x04 = 260 bytes
        payload = bytes(range(255))
        frame = bytes([0xFE, 0xEA, 0x21, 0x04, 0x47]) + payload
        self.assertEqual(len(frame), 260)
        r = CrrepaReassembler("fee3")
        pkts = r.feed(frame)
        self.assertEqual(len(pkts), 1)
        self.assertEqual(pkts[0].kind, "CRREPA")
        self.assertEqual(pkts[0].opcode, 0x47)
        self.assertEqual(len(pkts[0].payload), 255)

    def test_03_split_frame(self):
        frame = bytes.fromhex("FE EA 10 09 32 AA BB CC DD")
        r = CrrepaReassembler("fee3")
        self.assertEqual(r.feed(frame[:5]), [])
        pkts = r.feed(frame[5:])
        self.assertEqual(len(pkts), 1)
        self.assertEqual(pkts[0].opcode, 0x32)
        self.assertEqual(pkts[0].payload, bytes.fromhex("AA BB CC DD"))

    def test_04_multiple_frames_in_one_notification(self):
        f1 = bytes.fromhex("FE EA 10 05 32")
        f2 = bytes.fromhex("FE EA 10 06 33 02")
        r = CrrepaReassembler("fee3")
        pkts = r.feed(f1 + f2)
        self.assertEqual(len(pkts), 2)
        self.assertEqual(pkts[0].opcode, 0x32)
        self.assertEqual(pkts[1].opcode, 0x33)
        self.assertEqual(pkts[1].payload, b"\x02")

    def test_05_incomplete_frame(self):
        r = CrrepaReassembler("fee3")
        self.assertEqual(r.feed(bytes.fromhex("FE EA 10 0A 32 01")), [])
        rem = r.flush_incomplete()
        self.assertIsNotNone(rem)
        self.assertEqual(rem.kind, "INCOMPLETE")
        self.assertEqual(rem.raw, bytes.fromhex("FE EA 10 0A 32 01"))

    def test_06_invalid_frame_prefix(self):
        r = CrrepaReassembler("fee3")
        pkts = r.feed(bytes.fromhex("AA BB CC DD EE"))
        self.assertEqual(len(pkts), 1)
        self.assertEqual(pkts[0].kind, "RAW")
        self.assertEqual(pkts[0].raw, bytes.fromhex("AA BB CC DD EE"))

    def test_07_invalid_declared_length(self):
        r = CrrepaReassembler("fee3")
        pkts = r.feed(bytes.fromhex("FE EA 10 03 32"))
        self.assertEqual(len(pkts), 1)
        self.assertEqual(pkts[0].kind, "MALFORMED")
        self.assertEqual(pkts[0].raw, bytes.fromhex("FE EA 10 03 32"))

    def test_08_unknown_opcode(self):
        r = CrrepaReassembler("fee3")
        pkts = r.feed(bytes.fromhex("FE EA 10 06 FF 99"))
        self.assertEqual(len(pkts), 1)
        self.assertEqual(pkts[0].kind, "CRREPA")
        self.assertEqual(pkts[0].opcode, 0xFF)

    def test_09_empty_payload(self):
        r = CrrepaReassembler("fee3")
        pkts = r.feed(bytes.fromhex("FE EA 10 05 32"))
        self.assertEqual(len(pkts), 1)
        self.assertEqual(pkts[0].payload, b"")

    def test_10_unexpected_characteristic_handle(self):
        r = CrrepaReassembler("handle=0x9999")
        pkts = r.feed(bytes.fromhex("01 02 03 04"))
        self.assertEqual(pkts[0].label, "handle=0x9999")
        self.assertEqual(pkts[0].kind, "RAW")

    def test_11_standard_battery_notification(self):
        r = CrrepaReassembler("2a19")
        pkts = r.feed(bytes.fromhex("55"))  # 85%
        self.assertEqual(pkts[0].kind, "RAW")
        self.assertEqual(pkts[0].raw[0], 0x55)

    def test_12_standard_heart_rate_notification(self):
        r = CrrepaReassembler("2a37")
        pkts = r.feed(bytes.fromhex("00 48"))  # flags=0x00, HR=72 bpm
        self.assertEqual(pkts[0].kind, "RAW")
        self.assertEqual(pkts[0].raw[1], 72)


if __name__ == "__main__":
    unittest.main(verbosity=2)
