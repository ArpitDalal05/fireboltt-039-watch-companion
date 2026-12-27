#!/usr/bin/env python3
"""
CRREPA / Da Fit BLE Packet Reassembler & Decoder (Phase F / G).
Reads Wireshark JSON export (btatt) or raw hex lines and reconstructs fragmented 0xFE 0xEA frames
using the exact length formula recovered from f5.b.a(BB)I and M4.C2696q.a().

Preserves raw bytes for all packets including malformed/incomplete/non-CRREPA frames.
"""
import json
import sys
from dataclasses import dataclass
from typing import List, Optional, Tuple


def calc_total_len(b2: int, b3: int) -> int:
    if b2 == 0x10:
        return b3 & 0xFF
    return ((b2 & 0x01) << 8) | (b3 & 0xFF)


@dataclass
class DecodedPacket:
    kind: str          # "CRREPA", "RAW", "MALFORMED", "INCOMPLETE"
    label: str
    raw: bytes
    opcode: Optional[int] = None
    payload: Optional[bytes] = None
    hdr2: Optional[int] = None
    reason: Optional[str] = None


class CrrepaReassembler:
    def __init__(self, label: str):
        self.label = label
        self.buf = bytearray()
        self.expected = 0

    def feed(self, chunk: bytes) -> List[DecodedPacket]:
        results: List[DecodedPacket] = []
        if not chunk:
            results.append(DecodedPacket("MALFORMED", self.label, b"", reason="empty chunk"))
            return results

        if not self.buf:
            self.buf.extend(chunk)
        else:
            self.buf.extend(chunk)

        while self.buf:
            if self.expected == 0:
                if self.buf[0] != 0xFE or (len(self.buf) >= 2 and self.buf[1] != 0xEA):
                    raw_out = bytes(self.buf)
                    self.buf.clear()
                    results.append(DecodedPacket("RAW", self.label, raw_out, reason="non-FE-EA prefix"))
                    break
                if len(self.buf) < 4:
                    results.append(DecodedPacket("INCOMPLETE", self.label, bytes(self.buf), reason="packet header < 4 bytes"))
                    break
                self.expected = calc_total_len(self.buf[2], self.buf[3])
                if self.expected < 5:
                    raw_out = bytes(self.buf)
                    self.buf.clear()
                    bad_len = self.expected
                    self.expected = 0
                    results.append(DecodedPacket("MALFORMED", self.label, raw_out, reason=f"invalid declared length {bad_len} < 5"))
                    break

            if len(self.buf) < self.expected:
                # Waiting for remaining fragments
                break

            frame = bytes(self.buf[:self.expected])
            del self.buf[:self.expected]
            self.expected = 0
            results.append(
                DecodedPacket(
                    kind="CRREPA",
                    label=self.label,
                    raw=frame,
                    opcode=frame[4],
                    payload=frame[5:],
                    hdr2=frame[2],
                )
            )
        return results

    def flush_incomplete(self) -> Optional[DecodedPacket]:
        if not self.buf:
            return None
        raw_out = bytes(self.buf)
        self.buf.clear()
        self.expected = 0
        return DecodedPacket("INCOMPLETE", self.label, raw_out, reason="stream ended before expected length")


def format_packet(pkt: DecodedPacket) -> str:
    if pkt.kind == "CRREPA":
        return (
            f"[{pkt.label}] FRAME len={len(pkt.raw)} hdr2=0x{pkt.hdr2:02X} "
            f"opcode=0x{pkt.opcode:02X} ({pkt.opcode}) payload={pkt.payload.hex(' ')}"
        )
    return f"[{pkt.label}] {pkt.kind} ({len(pkt.raw)}B, {pkt.reason}): {pkt.raw.hex(' ')}"


def main():
    if len(sys.argv) < 2:
        print("Usage: python PACKET_DECODER.py <wireshark_btatt.json | hex_lines.txt>")
        sys.exit(1)
    path = sys.argv[1]
    streams = {}

    if path.lower().endswith(".json"):
        with open(path, "r", encoding="utf-8", errors="ignore") as fh:
            pkts = json.load(fh)
        for p in pkts:
            layers = p.get("_source", {}).get("layers", {})
            btatt = layers.get("btatt")
            if not btatt:
                continue
            handle = btatt.get("btatt.handle", "unknown")
            val_hex = btatt.get("btatt.value", "")
            if not val_hex:
                continue
            raw = bytes.fromhex(val_hex.replace(":", "").replace(" ", ""))
            r = streams.setdefault(handle, CrrepaReassembler(f"handle={handle}"))
            for pkt in r.feed(raw):
                print(format_packet(pkt))
        for r in streams.values():
            rem = r.flush_incomplete()
            if rem:
                print(format_packet(rem))
    else:
        r = CrrepaReassembler("hex")
        with open(path, "r", encoding="utf-8") as fh:
            for line in fh:
                s = line.strip().replace(":", "").replace(" ", "")
                if not s:
                    continue
                for pkt in r.feed(bytes.fromhex(s)):
                    print(format_packet(pkt))
        rem = r.flush_incomplete()
        if rem:
            print(format_packet(rem))


if __name__ == "__main__":
    main()
