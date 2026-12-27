#!/usr/bin/env python3
"""
UUID Extractor for Da Fit decompiled Java sources.
Searches for 128-bit UUID strings, UUID.fromString calls, and BluetoothGattCharacteristic/Service UUIDs.
"""
import os
import re
import json

SOURCES_DIR = r"D:\SmartwatchProject\03_try\sources"
UUID_REGEX = re.compile(r'[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}')

TARGET_ROOTS = [
    os.path.join(SOURCES_DIR, "com", "crrepa"),
    os.path.join(SOURCES_DIR, "com", "realsil"),
    os.path.join(SOURCES_DIR, "com", "realtek"),
    os.path.join(SOURCES_DIR, "com", "jieli"),
    os.path.join(SOURCES_DIR, "com", "sifli"),
    os.path.join(SOURCES_DIR, "com", "moyoung"),
]

def scan_dir(base_dir):
    results = []
    if not os.path.exists(base_dir):
        return results
    for root, _, files in os.walk(base_dir):
        for f in files:
            if not f.endswith(".java"):
                continue
            path = os.path.join(root, f)
            with open(path, "r", encoding="utf-8", errors="ignore") as fh:
                for lineno, line in enumerate(fh, 1):
                    matches = UUID_REGEX.findall(line)
                    for m in matches:
                        results.append({
                            "uuid": m.lower(),
                            "file": os.path.relpath(path, SOURCES_DIR),
                            "line": lineno,
                            "code": line.strip()[:200]
                        })
    return results

def main():
    all_hits = []
    for d in TARGET_ROOTS:
        all_hits.extend(scan_dir(d))

    # Also scan top-level obfuscated packages for UUID.fromString or BluetoothGatt
    obf_hits = []
    for entry in os.listdir(SOURCES_DIR):
        if entry in ("com", "androidx", "android", "kotlin", "kotlinx", "okhttp3", "retrofit2", "com"):
            continue
        p = os.path.join(SOURCES_DIR, entry)
        if os.path.isdir(p):
            for root, _, files in os.walk(p):
                for f in files:
                    if not f.endswith(".java"):
                        continue
                    path = os.path.join(root, f)
                    with open(path, "r", encoding="utf-8", errors="ignore") as fh:
                        txt = fh.read()
                    if "UUID" in txt or "BluetoothGatt" in txt:
                        for lineno, line in enumerate(txt.splitlines(), 1):
                            for m in UUID_REGEX.findall(line):
                                obf_hits.append({
                                    "uuid": m.lower(),
                                    "file": os.path.relpath(path, SOURCES_DIR),
                                    "line": lineno,
                                    "code": line.strip()[:200]
                                })

    print(f"Found {len(all_hits)} UUID occurrences in named vendor packages.")
    print(f"Found {len(obf_hits)} UUID occurrences in obfuscated packages.")
    combined = all_hits + obf_hits
    by_uuid = {}
    for h in combined:
        by_uuid.setdefault(h["uuid"], []).append(h)

    print(f"Unique UUIDs: {len(by_uuid)}")
    for u, items in sorted(by_uuid.items()):
        print(f"\nUUID: {u} ({len(items)} refs)")
        for it in items[:8]:
            print(f"  {it['file']}:{it['line']} -> {it['code']}")
        if len(items) > 8:
            print(f"  ... and {len(items) - 8} more")

    out_path = r"D:\SmartwatchProject\03_Research\tools\uuids_raw.json"
    with open(out_path, "w", encoding="utf-8") as fh:
        json.dump(by_uuid, fh, indent=2)
    print(f"\nSaved raw UUID dump to {out_path}")

if __name__ == "__main__":
    main()
