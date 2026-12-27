#!/usr/bin/env python3
"""
Extract specific class disassemblies from dexdump output.
"""
import sys

DUMP = sys.argv[1] if len(sys.argv) > 1 else r"C:\Users\Arpit\.gemini\antigravity\brain\b38516e2-cbe3-4211-90f0-539d1c65eb24\scratch\classes8.dump.txt"
OUT = sys.argv[2] if len(sys.argv) > 2 else r"C:\Users\Arpit\.gemini\antigravity\brain\b38516e2-cbe3-4211-90f0-539d1c65eb24\scratch\recovered_classes.txt"

TARGETS = (
    "'LS4/",
    "'Lcom/crrepa/ble/conn/CRPBleDevice;'",
    "'Lcom/crrepa/band/my/ble/band/connect/BandConnectService;'",
    "'Lcom/crrepa/band/my/ble/band/connect/j;'",
)

def main():
    keep = False
    count = 0
    with open(DUMP, "r", encoding="utf-16", errors="ignore") as fin, open(OUT, "w", encoding="utf-8") as fout:
        for line in fin:
            if line.startswith("Class #"):
                keep = False
            if "Class descriptor" in line:
                if any(t in line for t in TARGETS):
                    keep = True
                    count += 1
                    fout.write("========================================\n")
                    print("Found:", line.strip())
            if keep:
                fout.write(line)
    print(f"Extracted {count} classes to {OUT}")

if __name__ == "__main__":
    main()
