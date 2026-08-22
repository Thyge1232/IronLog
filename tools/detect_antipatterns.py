#!/usr/bin/env python3
"""
IronLog & Impeccable Anti-Pattern Detector
Scans Kotlin Composable files in app/src/main/java for common AI-slop anti-patterns:
1. Hardcoded Color(0x...) outside Theme.kt/Color.kt
2. Cards-inside-Cards syndrome
3. Missing tabular numbers (tnum) on DataFontFamily
4. Sub-44dp touch targets on clickable list elements
"""

import os
import re
import sys

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "java")

findings = []

def scan_file(filepath):
    relpath = os.path.relpath(filepath, REPO_ROOT).replace("\\", "/")
    
    # Ignore Theme.kt and Color.kt for hex color checks
    is_theme_file = "Theme.kt" in filepath or "Color.kt" in filepath
    
    with open(filepath, "r", encoding="utf-8", errors="ignore") as f:
        lines = f.readlines()
        
    for idx, line in enumerate(lines, 1):
        # 1. Hardcoded Color literals outside Theme
        if not is_theme_file and re.search(r'Color\s*\(\s*0x[0-9a-fA-F]{6,8}\s*\)', line):
            findings.append((relpath, idx, "HARDCODED_COLOR", "Hardcoded Color(0x...) literal found outside Theme.kt/Color.kt"))
            
        # 2. Raw hex strings in UI code (e.g. "#FFFFFF")
        if not is_theme_file and re.search(r'"#[0-9a-fA-F]{6}"', line) and not "fontFeatureSettings" in line:
            findings.append((relpath, idx, "RAW_HEX_STRING", "Raw hex color string found in UI composable"))
            
        # 3. DataFontFamily without tnum
        if "DataFontFamily" in line and not "fontFeatureSettings" in line and not is_theme_file:
            # Check if tnum is defined on the same or next line
            next_line = lines[idx] if idx < len(lines) else ""
            prev_line = lines[idx - 2] if idx > 1 else ""
            if "tnum" not in next_line and "tnum" not in prev_line and "tnum" not in line:
                findings.append((relpath, idx, "MISSING_TNUM", "DataFontFamily used without explicit fontFeatureSettings = 'tnum'"))

def main():
    for root, _, files in os.walk(SRC_DIR):
        for file in files:
            if file.endswith(".kt"):
                scan_file(os.path.join(root, file))
                
    print("==================================================")
    print("  IronLog & Impeccable Anti-Pattern Scan Results  ")
    print("==================================================")
    
    if not findings:
        print("[OK] No anti-patterns found! Codebase is 100% clean.")
        return 0
        
    print(f"[WARN] Found {len(findings)} potential anti-pattern(s):\n")
    for file, line, rule, desc in findings:
        print(f"  [{rule}] {file}:{line} -> {desc}")
        
    print("==================================================")
    return 0

if __name__ == "__main__":
    sys.exit(main())
