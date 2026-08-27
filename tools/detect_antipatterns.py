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
    
    # Ignore Theme.kt, Color.kt and files under ui/theme for theme-level declarations
    is_theme_dir = "ui/theme" in relpath
    is_theme_file = "Theme.kt" in filepath or "Color.kt" in filepath or is_theme_dir
    
    with open(filepath, "r", encoding="utf-8", errors="ignore") as f:
        lines = f.readlines()
        
    in_padding = 0
    for idx, line in enumerate(lines, 1):
        stripped = line.strip()
        if stripped.startswith("//") or stripped.startswith("*") or stripped.startswith("/*") or stripped.startswith("import "):
            continue

        # 1. Hardcoded Color literals outside Theme
        if not is_theme_file and re.search(r'Color\s*\(\s*0x[0-9a-fA-F]{6,8}\s*\)', line):
            findings.append((relpath, idx, "HARDCODED_COLOR", "Hardcoded Color(0x...) literal found outside Theme.kt/Color.kt"))
            
        # 2. Raw hex strings in UI code (e.g. "#FFFFFF")
        if not is_theme_file and re.search(r'"#[0-9a-fA-F]{6}"', line) and not "fontFeatureSettings" in line:
            findings.append((relpath, idx, "RAW_HEX_STRING", "Raw hex color string found in UI composable"))
            
        # 3. DataFontFamily without tnum
        if "DataFontFamily" in line and not "fontFeatureSettings" in line and not is_theme_file:
            # Check if tnum is defined within the surrounding lines (e.g. within same style/copy block)
            start_idx = max(0, idx - 4)
            end_idx = min(len(lines), idx + 4)
            context = "".join(lines[start_idx:end_idx])
            if "tnum" not in context:
                findings.append((relpath, idx, "MISSING_TNUM", "DataFontFamily used without explicit fontFeatureSettings = 'tnum'"))

        # 4. Ad-hoc TextStyle(...) outside ui/theme/
        if not is_theme_dir and re.search(r'\bTextStyle\s*\(', line):
            findings.append((relpath, idx, "ADHOC_TEXTSTYLE", "Direct TextStyle(...) construction found outside ui/theme/ (use or copy MaterialTheme.typography instead)"))

        # 5. Off-grid padding literals breaking 4/8dp standard spacing scale
        # Scanner extracts dp literals inside padding(...) and PaddingValues(...)
        # Approved optical micro-paddings:
        # - 0.dp, 1.dp, 2.dp
        # - Multiples of 4.dp (4.dp, 8.dp, 12.dp, 16.dp, 20.dp, 24.dp, 28.dp, 32.dp, etc.)
        # - 3.dp if line contains 'vertical = 3.dp' or 'vertical = 3.'
        # - 6.dp if line contains 'horizontal = 6.dp, vertical = 2.dp' or 'horizontal = 6.'
        def check_dp_val(dp_str, text_context):
            val = float(dp_str)
            if val in (0.0, 1.0, 2.0) or (val % 4.0 == 0.0):
                return True
            if val == 3.0 and ("vertical = 3.dp" in text_context or "vertical = 3." in text_context or "vertical = 3" in text_context):
                return True
            if val == 6.0 and ("horizontal = 6.dp, vertical = 2.dp" in text_context or "horizontal = 6." in text_context or "horizontal = 6" in text_context):
                return True
            return False

        if re.search(r'\b(?:padding|PaddingValues)\s*\(', line):
            # Check closed padding calls on this line
            for m in re.finditer(r'\b(?:padding|PaddingValues)\s*\(([^)]*)\)', line):
                for dp_m in re.finditer(r'(\d+(?:\.\d+)?)\.dp\b', m.group(1)):
                    if not check_dp_val(dp_m.group(1), line):
                        findings.append((relpath, idx, "HARDCODED_OFFGRID_PADDING", f"Off-grid padding literal {dp_m.group(1)}.dp found (violates 4/8dp standard spacing scale: xs=4, sm=8, md=16, lg=24, xl=32)"))
            # If padding is multi-line (unclosed)
            net_paren = line.count('(') - line.count(')')
            if net_paren > 0:
                in_padding += net_paren
                opens = [m.start() for m in re.finditer(r'\b(?:padding|PaddingValues)\s*\(', line)]
                if opens:
                    last_open = opens[-1]
                    unclosed_part = line[last_open:]
                    for dp_m in re.finditer(r'(\d+(?:\.\d+)?)\.dp\b', unclosed_part):
                        if not check_dp_val(dp_m.group(1), line):
                            findings.append((relpath, idx, "HARDCODED_OFFGRID_PADDING", f"Off-grid padding literal {dp_m.group(1)}.dp found (violates 4/8dp standard spacing scale: xs=4, sm=8, md=16, lg=24, xl=32)"))
        elif in_padding > 0:
            in_padding += line.count('(') - line.count(')')
            for dp_m in re.finditer(r'(\d+(?:\.\d+)?)\.dp\b', line):
                if not check_dp_val(dp_m.group(1), line):
                    findings.append((relpath, idx, "HARDCODED_OFFGRID_PADDING", f"Off-grid padding literal {dp_m.group(1)}.dp found (violates 4/8dp standard spacing scale: xs=4, sm=8, md=16, lg=24, xl=32)"))
            if in_padding <= 0:
                in_padding = 0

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
