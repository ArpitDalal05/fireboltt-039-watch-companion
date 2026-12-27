#!/usr/bin/env python3
"""
Workspace & Source Inventory Script for Da Fit (com.crrepa.band.dafit)
Read-only analysis of D:\SmartwatchProject\03_try\sources and 01_APK.
"""
import os
import glob
import zipfile
from collections import Counter

BASE_DIR = r"D:\SmartwatchProject"
SOURCES_DIR = os.path.join(BASE_DIR, "03_try", "sources")
APK_DIR = os.path.join(BASE_DIR, "01_APK")

def main():
    print("=== APK INVENTORY ===")
    for apk in sorted(glob.glob(os.path.join(APK_DIR, "*.apk"))):
        size_mb = os.path.getsize(apk) / (1024 * 1024)
        with zipfile.ZipFile(apk) as z:
            names = z.namelist()
            dex = [n for n in names if n.endswith(".dex")]
            so = [n for n in names if n.endswith(".so")]
            print(f"{os.path.basename(apk)} ({size_mb:.2f} MB): {len(names)} entries, {len(dex)} dex, {len(so)} .so")

    print("\n=== SOURCE FILE INVENTORY ===")
    total_java = 0
    top_pkg_counts = Counter()
    crrepa_pkg_counts = Counter()
    jadx_errors = 0
    jadx_warns = 0

    for root, _, files in os.walk(SOURCES_DIR):
        java_files = [f for f in files if f.endswith(".java")]
        if not java_files:
            continue
        rel = os.path.relpath(root, SOURCES_DIR)
        parts = rel.split(os.sep)
        top = parts[0] if len(parts) == 1 else os.sep.join(parts[:2])
        top_pkg_counts[top] += len(java_files)
        if rel.startswith("com" + os.sep + "crrepa"):
            sub = os.sep.join(parts[:4]) if len(parts) >= 4 else rel
            crrepa_pkg_counts[sub] += len(java_files)
        total_java += len(java_files)
        for f in java_files:
            p = os.path.join(root, f)
            try:
                with open(p, "r", encoding="utf-8", errors="ignore") as fh:
                    txt = fh.read()
                if "JADX ERROR" in txt or "Code decompiled incorrectly" in txt or "Method dump skipped" in txt:
                    jadx_errors += 1
                if "JADX WARN" in txt:
                    jadx_warns += 1
            except Exception:
                pass

    print(f"Total .java files: {total_java}")
    print(f"Files with JADX ERROR / dump skipped: {jadx_errors}")
    print(f"Files with JADX WARN: {jadx_warns}")
    print("\nTop 25 package prefixes by file count:")
    for pkg, cnt in top_pkg_counts.most_common(25):
        print(f"  {pkg}: {cnt}")
    print("\ncom.crrepa subpackages:")
    for pkg, cnt in sorted(crrepa_pkg_counts.items()):
        print(f"  {pkg}: {cnt}")

if __name__ == "__main__":
    main()
