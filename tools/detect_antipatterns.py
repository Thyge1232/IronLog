#!/usr/bin/env python3
"""
IronLog Anti-Pattern & Prose Comment Scanner.
Brug:
  python tools/detect_antipatterns.py                  # Scanner hele app/src/main/java
  python tools/detect_antipatterns.py <fil1.kt> ...    # Scanner angivne filer inkl. >3-linjers kommentarblokke
"""

import os
import re
import sys

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "java")
MAX_COMMENT_LINES = 3

findings = []

def check_dp_val(dp_str, text_context):
    val = float(dp_str)
    if val in (0.0, 1.0, 2.0) or (val % 4.0 == 0.0):
        return True
    if val == 3.0 and ("vertical = 3.dp" in text_context or "vertical = 3." in text_context or "vertical = 3" in text_context):
        return True
    if val == 6.0 and ("horizontal = 6.dp, vertical = 2.dp" in text_context or "horizontal = 6." in text_context or "horizontal = 6" in text_context):
        return True
    return False

def scan_file(filepath, check_comments=False):
    relpath = os.path.relpath(filepath, REPO_ROOT).replace("\\", "/")
    is_theme_dir = "ui/theme" in relpath
    is_theme_file = "Theme.kt" in filepath or "Color.kt" in filepath or is_theme_dir

    with open(filepath, "r", encoding="utf-8", errors="ignore") as f:
        lines = f.readlines()

    # 0. Check contiguous comment blocks > MAX_COMMENT_LINES (3 lines)
    if check_comments:
        c_start = None
        for idx, line in enumerate(lines, 1):
            s = line.strip()
            is_comment = s.startswith("//") or s.startswith("/*") or s.startswith("*") or s.endswith("*/")
            if is_comment:
                if c_start is None:
                    c_start = idx
            else:
                if c_start is not None:
                    c_len = idx - c_start
                    if c_len > MAX_COMMENT_LINES:
                        findings.append((
                            relpath,
                            c_start,
                            "PROSE_COMMENT_BLOCK",
                            f"Kommentarblok på {c_len} linjer (linje {c_start}-{idx-1}, max {MAX_COMMENT_LINES} tilladt — slet eller forkort til 0-3 linjer)"
                        ))
                    c_start = None
        if c_start is not None and (len(lines) + 1 - c_start) > MAX_COMMENT_LINES:
            c_len = len(lines) + 1 - c_start
            findings.append((
                relpath,
                c_start,
                "PROSE_COMMENT_BLOCK",
                f"Kommentarblok på {c_len} linjer (linje {c_start}-{len(lines)}, max {MAX_COMMENT_LINES} tilladt)"
            ))

    in_padding = 0
    for idx, line in enumerate(lines, 1):
        stripped = line.strip()
        if stripped.startswith("//") or stripped.startswith("*") or stripped.startswith("/*") or stripped.startswith("import "):
            continue

        if not is_theme_file and re.search(r'Color\s*\(\s*0x[0-9a-fA-F]{6,8}\s*\)', line):
            findings.append((relpath, idx, "HARDCODED_COLOR", "Hardcoded Color(0x...) uden for ui/theme/"))

        if not is_theme_file and re.search(r'"#[0-9a-fA-F]{6}"', line) and "fontFeatureSettings" not in line:
            findings.append((relpath, idx, "RAW_HEX_STRING", "Rå hex-farvestreng i UI-composable"))

        if "DataFontFamily" in line and "fontFeatureSettings" not in line and not is_theme_file:
            start_idx = max(0, idx - 4)
            end_idx = min(len(lines), idx + 4)
            if "tnum" not in "".join(lines[start_idx:end_idx]):
                findings.append((relpath, idx, "MISSING_TNUM", "DataFontFamily uden fontFeatureSettings = 'tnum'"))

        if not is_theme_dir and re.search(r'\bTextStyle\s*\(', line):
            findings.append((relpath, idx, "ADHOC_TEXTSTYLE", "Direkte TextStyle(...) uden for ui/theme/"))

        if re.search(r'\b(?:padding|PaddingValues)\s*\(', line):
            for m in re.finditer(r'\b(?:padding|PaddingValues)\s*\(([^)]*)\)', line):
                for dp_m in re.finditer(r'(\d+(?:\.\d+)?)\.dp\b', m.group(1)):
                    if not check_dp_val(dp_m.group(1), line):
                        findings.append((relpath, idx, "HARDCODED_OFFGRID_PADDING", f"Off-grid padding {dp_m.group(1)}.dp (brug 4/8dp skala)"))
            net_paren = line.count('(') - line.count(')')
            if net_paren > 0:
                in_padding += net_paren
                opens = [m.start() for m in re.finditer(r'\b(?:padding|PaddingValues)\s*\(', line)]
                if opens:
                    for dp_m in re.finditer(r'(\d+(?:\.\d+)?)\.dp\b', line[opens[-1]:]):
                        if not check_dp_val(dp_m.group(1), line):
                            findings.append((relpath, idx, "HARDCODED_OFFGRID_PADDING", f"Off-grid padding {dp_m.group(1)}.dp (brug 4/8dp skala)"))
        elif in_padding > 0:
            in_padding += line.count('(') - line.count(')')
            for dp_m in re.finditer(r'(\d+(?:\.\d+)?)\.dp\b', line):
                if not check_dp_val(dp_m.group(1), line):
                    findings.append((relpath, idx, "HARDCODED_OFFGRID_PADDING", f"Off-grid padding {dp_m.group(1)}.dp (brug 4/8dp skala)"))
            if in_padding <= 0:
                in_padding = 0

def main():
    args = [a for a in sys.argv[1:] if not a.startswith("-")]
    check_comments = "--comments" in sys.argv[1:] or len(args) > 0

    if args:
        for arg in args:
            full = arg if os.path.isabs(arg) else os.path.join(REPO_ROOT, arg)
            if os.path.isfile(full):
                scan_file(full, check_comments=True)
    else:
        for root, _, files in os.walk(SRC_DIR):
            for file in files:
                if file.endswith(".kt"):
                    scan_file(os.path.join(root, file), check_comments=check_comments)

    if not findings:
        print("[OK] 0 anti-patterns og 0 kommentarblokke > 3 linjer.")
        return 0

    print(f"[WARN] Fandt {len(findings)} fund:\n")
    for file, line, rule, desc in findings:
        print(f"  [{rule}] {file}:{line} -> {desc}")
    return 1 if args else 0

if __name__ == "__main__":
    sys.exit(main())
