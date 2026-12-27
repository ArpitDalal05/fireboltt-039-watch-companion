#!/usr/bin/env python3
"""
Fast regex source search across D:\SmartwatchProject\03_try\sources.
Usage: python search_sources.py <pattern> [subdir]
"""
import os
import re
import sys

SOURCES_DIR = r"D:\SmartwatchProject\03_try\sources"

def main():
    if len(sys.argv) < 2:
        print("Usage: python search_sources.py <regex> [relative_subdir]")
        sys.exit(1)
    pat = re.compile(sys.argv[1])
    base = os.path.join(SOURCES_DIR, sys.argv[2]) if len(sys.argv) > 2 else SOURCES_DIR
    count = 0
    for root, _, files in os.walk(base):
        for f in files:
            if not f.endswith(".java"):
                continue
            p = os.path.join(root, f)
            with open(p, "r", encoding="utf-8", errors="ignore") as fh:
                for lineno, line in enumerate(fh, 1):
                    if pat.search(line):
                        print(f"{os.path.relpath(p, SOURCES_DIR)}:{lineno}: {line.strip()[:180]}")
                        count += 1
                        if count >= 200:
                            print("--- TRUNCATED AT 200 MATCHES ---")
                            return

if __name__ == "__main__":
    main()
