#!/usr/bin/env python3
"""
Extract all command opcodes (C2696q.a(cmd, ...)) from M4/ and com/crrepa/.
"""
import os
import re
import json

SRC = r"D:\SmartwatchProject\03_try\sources"
CMD_PAT = re.compile(r'C2696q\.a\(\s*(-?\d+)\s*,')

def scan_dir(rel_dir):
    results = []
    base = os.path.join(SRC, rel_dir)
    if not os.path.exists(base):
        return results
    for root, _, files in os.walk(base):
        for f in sorted(files):
            if not f.endswith(".java"):
                continue
            fp = os.path.join(root, f)
            with open(fp, encoding="utf-8", errors="ignore") as fh:
                lines = fh.readlines()
            for i, line in enumerate(lines, 1):
                for m in CMD_PAT.finditer(line):
                    val = int(m.group(1))
                    u8 = val & 0xFF
                    results.append({
                        "file": os.path.relpath(fp, SRC),
                        "line": i,
                        "signed": val,
                        "hex": f"0x{u8:02X}",
                        "code": line.strip()[:160]
                    })
    return results

def main():
    hits = scan_dir("M4") + scan_dir(os.path.join("com", "crrepa"))
    by_hex = {}
    for h in hits:
        by_hex.setdefault(h["hex"], []).append(h)
    print(f"Total C2696q.a() calls: {len(hits)}, Unique opcodes: {len(by_hex)}")
    for hx in sorted(by_hex.keys()):
        items = by_hex[hx]
        print(f"\nOpcode {hx} (signed {items[0]['signed']}) - {len(items)} calls:")
        for it in items[:5]:
            print(f"  {it['file']}:{it['line']} -> {it['code']}")
        if len(items) > 5:
            print(f"  ... +{len(items)-5} more")
    out = r"D:\SmartwatchProject\03_Research\tools\opcodes_raw.json"
    with open(out, "w", encoding="utf-8") as fh:
        json.dump(by_hex, fh, indent=2)
    print(f"\nSaved to {out}")

if __name__ == "__main__":
    main()
