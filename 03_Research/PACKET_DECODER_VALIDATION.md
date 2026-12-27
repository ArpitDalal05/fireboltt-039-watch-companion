# Packet Decoder Validation (`PACKET_DECODER_VALIDATION.md`)

**Decoder:** [PACKET_DECODER.py](file:///D:/SmartwatchProject/03_Research/tools/PACKET_DECODER.py)
**Test Suite:** [PACKET_DECODER_TESTS.py](file:///D:/SmartwatchProject/03_Research/tools/PACKET_DECODER_TESTS.py)

## 1. Static Review & Defect Found
- **Input Format:** Supports Wireshark `btatt` JSON export (`_source.layers.btatt.btatt.handle` + `btatt.value`) and raw hex line files.
- **Defect 1 (Fixed):** Initial `PACKET_DECODER.py` cleared `self.buf` after extracting one frame, discarding any second frame packed into the same notification. Fixed by looping `while self.buf:` in `CrrepaReassembler.feed()`.
- **Defect 2 (Fixed during testing):** Initial `feed()` checked `len(self.buf) < 4` before checking `0xFE 0xEA`, causing 1-byte (`2A19`) and 2-byte (`2A37`) non-CRREPA notifications to be misclassified as `INCOMPLETE`. Fixed by checking `buf[0] != 0xFE or (len >= 2 and buf[1] != 0xEA)` first, emitting `RAW` while preserving original bytes.
- **Raw Data Preservation:** All `CRREPA`, `RAW`, `MALFORMED`, and `INCOMPLETE` outputs retain the exact `raw: bytes`.

## 2. Unit Test Results (`PACKET_DECODER_TESTS.py`)
- Executed `python PACKET_DECODER_TESTS.py`: **12 / 12 tests PASSED in 0.002s** (valid short frame, valid extended-length `0x21` frame, split frame, multi-frame notification, incomplete frame, invalid prefix, invalid length `< 5`, unknown opcode, empty payload, unexpected handle, standard battery `2A19`, standard heart rate `2A37`).

## 3. Live Wireshark Cross-Check
- **Status:** **BLOCKED** (pending `btsnoop_hci.log` / `btatt` JSON export).
