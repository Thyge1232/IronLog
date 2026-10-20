import os
import sys
import re
import argparse
from pathlib import Path
from collections import defaultdict
from datetime import datetime

# ═══════════════════════════════════════════════════════════
# 1. KONFIGURATION OG LAYER BESKRIVELSER
# ═══════════════════════════════════════════════════════════
LAYER_DESCRIPTIONS = {
    "data/local": "Room DAO'er, AppDatabase, TypeConverters. Direkte DB-adgang. Ingen forretningslogik.",
    "data/repository": "Repository pattern. Bro mellem DAO og ViewModel. Transaktions-håndtering, copy-strategier, optimistic UI persistence.",
    "data/models": "Entity-klasser og data-modeller for Room. SSOT for DB-skema.",
    "domain": "Ren forretningslogik. ProgressionEngine, calculators, TimerManager. Ingen Android-dependencies.",
    "ui/screens": "Compose screens og ViewModels. MVI state-håndtering, ghost set lifecycle, optimistic UI.",
    "ui/components": "Genbrugelige Compose UI-komponenter. Numpad, set rows, chips.",
    "services": "Foreground services. WorkoutTimerService med audio focus og notification.",
    "nav": "Navigation graph, scaffold, bottom bar. ViewModel-scoping via NavBackStackEntry.",
    "di": "Hilt dependency injection moduler. Json-parser, database, repository bindings."
}

def get_layer_description(mappe_sti):
    """Finder den mest specifikke beskrivelse via longest prefix match."""
    normalized = str(mappe_sti).replace("\\", "/")
    best_match = ""
    best_desc = "(ingen beskrivelse — tilføj i LAYER_DESCRIPTIONS)"
    for key, desc in LAYER_DESCRIPTIONS.items():
        if normalized.startswith(key) and len(key) > len(best_match):
            best_match = key
            best_desc = desc
    return best_desc

def get_internal_dependencies(raw_content):
    """Ekstraherer KUN interne projekt-dependencies (com.example.mymenuapp.*)."""
    if not raw_content:
        return ""
    deps = []
    for line in raw_content.splitlines():
        match = re.match(r'^\s*import\s+(com\.example\.mymenuapp\.[\w\.]+)', line)
        if match:
            deps.append(match.group(1))
    
    deps = sorted(list(set(deps)))
    return ", ".join(deps)

def is_test_file(path):
    """Tjekker om filen er en testfil."""
    path_str = str(path).replace("\\", "/").lower()
    
    # Tjek om stien indeholder test-mapper (src/test, src/androidTest)
    if "/test/" in path_str or "/androidtest/" in path_str:
        return True
    
    # Tjek om filnavnet matcher test-mønstre
    filename = path.name.lower()
    if filename.endswith("test.kt") or filename.startswith("test"):
        return True
    
    return False

def write_file_entry(writer, file_path, project_root, keep_imports_in_body):
    """Skriver én fil med header + dependency-spor + valgfri import-bevarelse."""
    try:
        # Sanitér sti relativt til projekt-roden
        rel = os.path.relpath(file_path, project_root).replace("\\", "/")
        rel = rel.replace("\r", "").replace("\n", "").strip()
        
        # Læs filen eksplicit som UTF-8
        with open(file_path, 'r', encoding='utf-8') as f:
            raw_content = f.read()
            
        internal_deps = get_internal_dependencies(raw_content)
        
        writer.write("=" * 80 + "\n")
        writer.write(f"FIL: {rel}\n")
        if internal_deps:
            writer.write(f"DEPENDENCIES: {internal_deps}\n")
        writer.write("=" * 80 + "\n")
        
        if raw_content:
            if keep_imports_in_body:
                writer.write(raw_content)
            else:
                # Fjern import-linjer
                clean_lines = [line for line in raw_content.splitlines() if not re.match(r'^\s*import\s+', line)]
                writer.write("\n".join(clean_lines))
        writer.write("\n")
        return True
    except Exception as e:
        print(f"Advarsel: Kunne ikke læse filen: {file_path} ({e})", file=sys.stderr)
        return False

def find_package_root(java_root):
    """Finder automatisk pakkeroden ved at dykke ned så længe der kun er 1 undermappe og 0 kt-filer."""
    current = Path(java_root)
    while True:
        if not current.exists() or not current.is_dir():
            return None
            
        sub_dirs = [d for d in current.iterdir() if d.is_dir()]
        kt_files = [f for f in current.iterdir() if f.is_file() and f.suffix == ".kt"]
        
        if len(sub_dirs) == 1 and len(kt_files) == 0:
            current = sub_dirs[0]
        else:
            return current

def main():
    # Håndter parametre (svarer til PowerShell param())
    parser = argparse.ArgumentParser(description="Auto-discover ALLE mapper, find .kt-filer, eksportér pr. undermappe.")
    parser.add_argument('--keep-imports', action='store_true', help="Behold ALLE import-linjer i body")
    parser.add_argument('--no-index', action='store_true', help="Spring export_index.txt over")
    args = parser.parse_args()

    project_root = Path(os.getcwd())
    java_root = project_root / "app" / "src" / "main" / "java"

    if not java_root.exists():
        print(f"Fejl: Kan ikke finde: {java_root}", file=sys.stderr)
        print("Kør scriptet fra projektets rodmappe (der hvor 'app/' ligger).", file=sys.stderr)
        sys.exit(1)

    # ═══════════════════════════════════════════════════════════
    # 2. OPRET OUTPUT-MAPPE
    # ═══════════════════════════════════════════════════════════
    output_dir = project_root / "export_output"
    output_dir.mkdir(exist_ok=True)
    print(f"\033[96mOutput-mappe: {output_dir}\033[0m\n")

    # 3. FIND PAKKERODEN AUTOMATISK
    package_root = find_package_root(java_root)
    if not package_root:
        print(f"Fejl: Kunne ikke automatisk finde pakkeroden under {java_root}", file=sys.stderr)
        sys.exit(1)

    print(f"\033[96mPakkerod fundet: {package_root}\033[0m\n")

    # 4. SCAN ALLE .kt-FILER (ekskluder testfiler)
    print("\033[96mScanner alle .kt-filer (ekskluderer testfiler)...\033[0m")
    all_kt_files = []
    test_files_skipped = 0
    
    for path in package_root.rglob("*.kt"):
        if "build" not in path.parts:
            if is_test_file(path):
                test_files_skipped += 1
            else:
                all_kt_files.append(path)
            
    print(f"\033[92mFundet {len(all_kt_files)} .kt-filer.\033[0m")
    print(f"\033[93mSprunget over {test_files_skipped} testfiler.\033[0m\n")

    # 5. GRUPPÉR EFTER RELATIV MAPPESTI
    groups = defaultdict(list)
    for fil in all_kt_files:
        try:
            rel_dir = fil.parent.relative_to(package_root)
            rel_dir_str = str(rel_dir).replace("\\", "/")
            if rel_dir_str == ".":
                rel_dir_str = "root"
            groups[rel_dir_str].append(fil)
        except ValueError:
            continue

    print(f"\033[92mFundet {len(groups)} unikke mapper med .kt-filer.\033[0m\n")

    # 6. EKSPORTÉR ÉN TXT PR. MAPPE
    print("\033[96mEksporterer:\033[0m")
    summary = []

    for mappe_sti in sorted(groups.keys()):
        filer = sorted(groups[mappe_sti], key=lambda f: f.name)
        desc = get_layer_description(mappe_sti)

        txt_navn = "export_" + mappe_sti.replace("/", "_").replace("\\", "_") + ".txt"
        out_path = output_dir / txt_navn  # Brug output_dir i stedet for project_root

        with open(out_path, 'w', encoding='utf-8') as sw:
            sw.write("#" * 80 + "\n")
            sw.write(f"# MAPPE: {mappe_sti}\n")
            sw.write(f"# BESKRIVELSE: {desc}\n")
            sw.write(f"# FILER: {len(filer)}\n")
            sw.write("#" * 80 + "\n\n")

            fundne = 0
            for fil in filer:
                if write_file_entry(sw, str(fil), str(project_root), args.keep_imports):
                    fundne += 1

        size_kb = out_path.stat().st_size / 1024
        print(f"  [{txt_navn}] -- {fundne} filer, {size_kb:.1f} KB")
        summary.append({"Fil": txt_navn, "Mapper": mappe_sti, "Filer": fundne, "KB": round(size_kb, 1)})

    # 7. KONFIG-FILER
    config_filer = [
        "app/src/main/AndroidManifest.xml",
        "build.gradle.kts",
        "app/build.gradle.kts"
    ]
    config_path = output_dir / "export_config.txt"  # Brug output_dir
    with open(config_path, 'w', encoding='utf-8') as sw:
        sw.write("#" * 80 + "\n")
        sw.write("# KONFIGURATION: Manifest, build scripts\n")
        sw.write("#" * 80 + "\n\n")

        config_fundne = 0
        for rel_fil in config_filer:
            # Konverter skråstreger til det aktuelle OS's separator for at finde filen
            fuld_sti = project_root / rel_fil.replace("/", os.sep)
            if fuld_sti.exists():
                if write_file_entry(sw, str(fuld_sti), str(project_root), False):
                    config_fundne += 1

    config_size_kb = config_path.stat().st_size / 1024
    print(f"  [export_config.txt] -- {config_fundne} filer, {config_size_kb:.1f} KB")
    summary.append({"Fil": "export_config.txt", "Mapper": "(konfiguration)", "Filer": config_fundne, "KB": round(config_size_kb, 1)})

    # 8. INDEX-FIL MED DEPENDENCY-GRAPH
    if not args.no_index:
        print("\n\033[96mGenererer dependency-index...\033[0m")
        index_path = output_dir / "export_index.txt"  # Brug output_dir
        with open(index_path, 'w', encoding='utf-8') as sw:
            sw.write("=" * 80 + "\n")
            sw.write("IRONLOG PROJECT INDEX — DEPENDENCY GRAPH\n")
            sw.write(f"Generated: {datetime.now().strftime('%Y-%m-%d %H:%M')}\n")
            sw.write(f"Total .kt files: {len(all_kt_files)}\n")
            sw.write(f"Total mapper: {len(groups)}\n")
            sw.write(f"Test files skipped: {test_files_skipped}\n")
            sw.write("=" * 80 + "\n\n")

            for mappe_sti in sorted(groups.keys()):
                filer = sorted(groups[mappe_sti], key=lambda f: f.name)
                desc = get_layer_description(mappe_sti)

                sw.write(f"MAPPE: {mappe_sti}\n")
                sw.write(f"  Beskrivelse: {desc}\n")
                sw.write(f"  Filer ({len(filer)}):\n")

                for fil in filer:
                    with open(fil, 'r', encoding='utf-8') as f:
                        raw_content = f.read()
                    deps = get_internal_dependencies(raw_content)
                    dep_str = f" -> [{deps}]" if deps else " -> (ingen interne deps)"
                    sw.write(f"    - {fil.name}{dep_str}\n")
                sw.write("\n")

        index_size_kb = index_path.stat().st_size / 1024
        print(f"  [export_index.txt] -- {index_size_kb:.1f} KB")
        summary.append({"Fil": "export_index.txt", "Mapper": "(index)", "Filer": len(all_kt_files), "KB": round(index_size_kb, 1)})

    # 9. OPSUMMERING
    print("\n\033[92m════════════════════════════════════════════\033[0m")
    print("\033[92m  OPSUMMERING\033[0m")
    print("\033[92m════════════════════════════════════════════\033[0m")

    total_filer = sum(s["Filer"] for s in summary)
    total_kb = sum(s["KB"] for s in summary)

    # Print pæn tabel
    print(f"{'Fil':<30} | {'Mapper':<30} | {'Filer':>5} | {'KB':>8}")
    print("-" * 80)
    for s in summary:
        print(f"{s['Fil']:<30} | {s['Mapper']:<30} | {s['Filer']:>5} | {s['KB']:>8.1f}")

    print(f"\n\033[92m  I alt: {total_filer} filer, {total_kb:.1f} KB\033[0m")
    print(f"\033[92m  Eksporteret til: {output_dir}\033[0m")
    print("\n\033[92mFærdig!\033[0m")

if __name__ == "__main__":
    main()