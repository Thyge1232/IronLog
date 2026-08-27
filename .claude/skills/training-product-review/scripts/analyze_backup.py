#!/usr/bin/env python3
"""
analyze_backup.py — Automatiseret analyse af IronLog backup-eksport.

Finder den seneste IronLog backup-fil (eller modtager sti som argument),
parser træningsdata (sæt, sessioner, øvelser), og genererer en færdig
markdown-tabel med udfyldningsgrader (RPE, kropsvægt, noter, wellness).
Håndterer manglende backup yndefuldt med klar vejledning.
"""

import argparse
import datetime
import json
import os
import sys
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

EXCLUDE_DIRS = {"build", ".git", ".gradle", ".idea", "captures", "node_modules"}


def is_valid_backup_file(path: Path) -> bool:
    """Verificerer at JSON-filen rent faktisk er en IronLog backup-eksport."""
    try:
        if path.stat().st_size < 10:
            return False
        with open(path, "r", encoding="utf-8", errors="ignore") as f:
            # Læs første 2KB for at undersøge struktur
            chunk = f.read(2048)
            # En reel backup indeholder enten formatVersion, eller sets/workouts nøgler på rodniveau
            if ("\"sets\"" in chunk or "\"workouts\"" in chunk) and ("\"formatVersion\"" in chunk or "\"exercises\"" in chunk or "\"dbVersion\"" in chunk):
                return True
    except Exception:
        return False
    return False


def find_latest_backup(search_dirs: List[Path]) -> Optional[Path]:
    """Finder den nyeste IronLog backup-JSON i angivne mapper, eksklusive build/git mapper."""
    candidates: List[Tuple[float, Path]] = []

    for sdir in search_dirs:
        if not sdir.exists():
            continue

        for root, dirs, files in os.walk(sdir):
            # Filtrer uønskede mapper væk in-place
            dirs[:] = [d for d in dirs if d not in EXCLUDE_DIRS and not d.startswith(".")]

            for fname in files:
                if not fname.lower().endswith(".json"):
                    continue

                fpath = Path(root) / fname
                name_lower = fname.lower()

                # Prioritér typiske navnemønstre
                if "backup" in name_lower or "ironlog" in name_lower:
                    if is_valid_backup_file(fpath):
                        try:
                            mtime = fpath.stat().st_mtime
                            candidates.append((mtime, fpath))
                        except OSError:
                            continue
                else:
                    # Tjek filindhold hvis navnet ikke umiddelbart matcher
                    if is_valid_backup_file(fpath):
                        try:
                            mtime = fpath.stat().st_mtime
                            candidates.append((mtime, fpath))
                        except OSError:
                            continue

    if not candidates:
        return None

    # Sorter efter nyeste mtime
    candidates.sort(key=lambda x: x[0], reverse=True)
    return candidates[0][1]


def parse_date(date_val: Any) -> Optional[datetime.date]:
    """Parser dato fra ISO-streng eller timestamp."""
    if not date_val:
        return None
    if isinstance(date_val, str):
        try:
            return datetime.date.fromisoformat(date_val.split("T")[0])
        except ValueError:
            pass
    if isinstance(date_val, (int, float)) and date_val > 0:
        try:
            return datetime.datetime.fromtimestamp(date_val / 1000.0, tz=datetime.timezone.utc).date()
        except (ValueError, OSError):
            pass
    return None


def calculate_metrics(payload: Dict[str, Any]) -> Dict[str, Any]:
    """Beregner udfyldningsgrader og totaler for hele historikken og de seneste 8 uger."""
    format_version = payload.get("formatVersion", "N/A")
    db_version = payload.get("dbVersion", "N/A")
    exported_at_ms = payload.get("exportedAtMillis", 0)

    export_time_str = "Ukendt"
    ref_date = datetime.date.today()
    if isinstance(exported_at_ms, (int, float)) and exported_at_ms > 0:
        try:
            dt = datetime.datetime.fromtimestamp(exported_at_ms / 1000.0, tz=datetime.timezone.utc)
            export_time_str = dt.strftime("%Y-%m-%d %H:%M:%S UTC")
            ref_date = dt.date()
        except (ValueError, OSError):
            pass

    workouts: List[Dict[str, Any]] = payload.get("workouts", [])
    planned_exercises: List[Dict[str, Any]] = payload.get("plannedExercises", [])
    sets: List[Dict[str, Any]] = payload.get("sets", [])
    exercises: List[Dict[str, Any]] = payload.get("exercises", [])
    programs: List[Dict[str, Any]] = payload.get("programs", [])

    # Find seneste træningsdato hvis eksport-tidspunkt ikke findes
    all_dates = [parse_date(w.get("scheduledDate")) for w in workouts if parse_date(w.get("scheduledDate"))]
    if all_dates:
        latest_workout_date = max(all_dates)
        if exported_at_ms <= 0:
            ref_date = latest_workout_date

    # Afskæring for seneste 8 uger (56 dage)
    cutoff_8w = ref_date - datetime.timedelta(days=56)

    # 1. Workouts
    completed_workouts_all = [w for w in workouts if w.get("isCompleted", True)]
    if not completed_workouts_all and workouts:
        completed_workouts_all = workouts

    completed_workouts_8w: List[Dict[str, Any]] = []
    workout_ids_8w = set()
    for w in completed_workouts_all:
        w_date = parse_date(w.get("scheduledDate"))
        w_id = w.get("id")
        if w_date and w_date >= cutoff_8w:
            completed_workouts_8w.append(w)
            if w_id is not None:
                workout_ids_8w.add(w_id)

    # 2. Planned Exercises
    pe_ids_8w = set()
    pe_8w: List[Dict[str, Any]] = []
    for pe in planned_exercises:
        pe_id = pe.get("id")
        w_id = pe.get("workoutId")
        if w_id in workout_ids_8w:
            pe_8w.append(pe)
            if pe_id is not None:
                pe_ids_8w.add(pe_id)

    # 3. Sets
    completed_sets_all = [s for s in sets if s.get("isCompleted", True)]
    if not completed_sets_all and sets:
        completed_sets_all = sets

    completed_sets_8w: List[Dict[str, Any]] = []
    for s in completed_sets_all:
        pe_id = s.get("plannedExerciseId")
        created_at = s.get("createdAt")
        s_date = parse_date(created_at) if created_at else None

        # Match via pe_id eller tidsstempel
        if (pe_id in pe_ids_8w) or (s_date and s_date >= cutoff_8w):
            completed_sets_8w.append(s)

    # Beregn metrikker:
    # A. Sætantal
    total_sets_all = len(completed_sets_all)
    total_sets_8w = len(completed_sets_8w)

    # B. RPE / RIR
    rpe_count_all = sum(1 for s in completed_sets_all if s.get("rpe") is not None and float(s.get("rpe", 0)) > 0)
    rpe_pct_all = (rpe_count_all / total_sets_all * 100.0) if total_sets_all > 0 else 0.0

    rpe_count_8w = sum(1 for s in completed_sets_8w if s.get("rpe") is not None and float(s.get("rpe", 0)) > 0)
    rpe_pct_8w = (rpe_count_8w / total_sets_8w * 100.0) if total_sets_8w > 0 else 0.0

    # C. Kropsvægt
    total_wo_all = len(completed_workouts_all)
    total_wo_8w = len(completed_workouts_8w)

    bw_count_all = sum(1 for w in completed_workouts_all if w.get("bodyweightKg") is not None and float(w.get("bodyweightKg", 0)) > 0)
    bw_pct_all = (bw_count_all / total_wo_all * 100.0) if total_wo_all > 0 else 0.0

    bw_count_8w = sum(1 for w in completed_workouts_8w if w.get("bodyweightKg") is not None and float(w.get("bodyweightKg", 0)) > 0)
    bw_pct_8w = (bw_count_8w / total_wo_8w * 100.0) if total_wo_8w > 0 else 0.0

    # D. Noter i øvelser
    total_pe_all = len(planned_exercises)
    total_pe_8w = len(pe_8w)

    notes_count_all = sum(1 for pe in planned_exercises if pe.get("notes") and str(pe.get("notes", "")).strip())
    notes_pct_all = (notes_count_all / total_pe_all * 100.0) if total_pe_all > 0 else 0.0

    notes_count_8w = sum(1 for pe in pe_8w if pe.get("notes") and str(pe.get("notes", "")).strip())
    notes_pct_8w = (notes_count_8w / total_pe_8w * 100.0) if total_pe_8w > 0 else 0.0

    # E. Wellness / Søvn / Stress
    wellness_count_all = sum(1 for w in completed_workouts_all if w.get("sleepQuality") is not None or w.get("sessionFatigueRating") is not None)
    wellness_pct_all = (wellness_count_all / total_wo_all * 100.0) if total_wo_all > 0 else 0.0

    wellness_count_8w = sum(1 for w in completed_workouts_8w if w.get("sleepQuality") is not None or w.get("sessionFatigueRating") is not None)
    wellness_pct_8w = (wellness_count_8w / total_wo_8w * 100.0) if total_wo_8w > 0 else 0.0

    return {
        "format_version": format_version,
        "db_version": db_version,
        "export_time": export_time_str,
        "cutoff_8w": cutoff_8w.isoformat(),
        "total_exercises": len(exercises),
        "total_programs": len(programs),
        "workouts_all": total_wo_all,
        "workouts_8w": total_wo_8w,
        "sets_all": total_sets_all,
        "sets_8w": total_sets_8w,
        "total_pe_all": total_pe_all,
        "total_pe_8w": total_pe_8w,
        "rpe_count_all": rpe_count_all,
        "rpe_pct_all": rpe_pct_all,
        "rpe_count_8w": rpe_count_8w,
        "rpe_pct_8w": rpe_pct_8w,
        "bw_count_all": bw_count_all,
        "bw_pct_all": bw_pct_all,
        "bw_count_8w": bw_count_8w,
        "bw_pct_8w": bw_pct_8w,
        "notes_count_all": notes_count_all,
        "notes_pct_all": notes_pct_all,
        "notes_count_8w": notes_count_8w,
        "notes_pct_8w": notes_pct_8w,
        "wellness_count_all": wellness_count_all,
        "wellness_pct_all": wellness_pct_all,
        "wellness_count_8w": wellness_count_8w,
        "wellness_pct_8w": wellness_pct_8w,
    }


def format_status(pct: float) -> str:
    """Returnerer en kort vurdering baseret på 50% og 80% tærsklerne."""
    if pct >= 80.0:
        return "Solidt fundament (>=80%)"
    elif pct >= 50.0:
        return "Brugbart med forbehold (>=50%)"
    elif pct > 0.0:
        return "Utilstrækkeligt (<50%, kr. [UVERIFICERET])"
    else:
        return "Ikke udfyldt (0%, kr. [UVERIFICERET])"


def generate_markdown(backup_path: Path, metrics: Dict[str, Any]) -> str:
    """Genererer en læsbar markdown-rapport med tabellen til indlejring i produktreviewet."""
    md = []
    md.append("### Datatilgængelighed & Udfyldningsgrad (Fase 2 Backup-Analyse)")
    md.append("")
    md.append(f"**Kilde:** `{backup_path.name}` (Format v{metrics['format_version']} / DB v{metrics['db_version']})")
    md.append(f"**Eksport-tidspunkt:** {metrics['export_time']} | **8-ugers afskæring:** {metrics['cutoff_8w']}")
    md.append(f"**Grunddata:** {metrics['workouts_all']} sessioner ({metrics['workouts_8w']} seneste 8 uger), {metrics['total_exercises']} øvelser, {metrics['total_programs']} programmer.")
    md.append("")
    md.append("| Metrik | Samlet historik (Total / %) | Seneste 8 uger (Total / %) | Datagrundlag & Status |")
    md.append("| :--- | :--- | :--- | :--- |")

    # Sætantal
    md.append(f"| **Gennemførte sæt** | {metrics['sets_all']} sæt | {metrics['sets_8w']} sæt | Basis for volumen & progression |")

    # RPE/RIR
    rpe_stat = format_status(metrics['rpe_pct_8w'])
    md.append(f"| **RPE / RIR** | {metrics['rpe_count_all']} / {metrics['sets_all']} ({metrics['rpe_pct_all']:.1f}%) | {metrics['rpe_count_8w']} / {metrics['sets_8w']} ({metrics['rpe_pct_8w']:.1f}%) | {rpe_stat} |")

    # Kropsvægt
    bw_stat = format_status(metrics['bw_pct_8w'])
    md.append(f"| **Kropsvægt (BW)** | {metrics['bw_count_all']} / {metrics['workouts_all']} ({metrics['bw_pct_all']:.1f}%) | {metrics['bw_count_8w']} / {metrics['workouts_8w']} ({metrics['bw_pct_8w']:.1f}%) | {bw_stat} |")

    # Noter
    notes_stat = format_status(metrics['notes_pct_8w'])
    pe_all = metrics.get('total_pe_all', 0)
    pe_8w = metrics.get('total_pe_8w', 0)
    md.append(f"| **Noter i øvelser** | {metrics['notes_count_all']} / {pe_all} ({metrics['notes_pct_all']:.1f}%) | {metrics['notes_count_8w']} / {pe_8w} ({metrics['notes_pct_8w']:.1f}%) | {notes_stat} |")

    # Wellness / Søvn
    well_stat = format_status(metrics['wellness_pct_8w'])
    md.append(f"| **Wellness / Søvn** | {metrics['wellness_count_all']} / {metrics['workouts_all']} ({metrics['wellness_pct_all']:.1f}%) | {metrics['wellness_count_8w']} / {metrics['workouts_8w']} ({metrics['wellness_pct_8w']:.1f}%) | {well_stat} |")

    md.append("")
    md.append("> [!NOTE]")
    md.append("> **Regel for anbefalinger:** Et felt under ~50% udfyldt kan ikke bære nye forretningskrav.")
    md.append("> Anbefalinger der forudsætter felter under 50% skal enten afvises eller omformuleres til at få feltet udfyldt,")
    md.append("> og markeres med `[UVERIFICERET]` i rapporten.")

    return "\n".join(md)


def generate_missing_notice() -> str:
    """Genererer en hjælpsom og tydelig besked når der ikke findes en backup-fil."""
    lines = [
        "> [!WARNING]",
        "> **Ingen IronLog backup-fil fundet**",
        "> Der blev søgt i `docs/` og projektmappen efter en gyldig IronLog backup-eksport (`ironlog-backup-*.json`).",
        ">",
        "> **Handling for at opnå faktiske data:**",
        "> 1. Åbn IronLog på telefonen/emulatoren → Gå til Settings → Backup → Tryk \"BACK UP\".",
        "> 2. Gem eksportfilen i `docs/` (f.eks. `docs/ironlog-backup-seneste.json`).",
        "> 3. Kør scriptet igen: `py .agents/skills/training-product-review/scripts/analyze_backup.py`",
        ">",
        "> *Alle anbefalinger i produktrapporten, som beror på brugerdata (RPE, BW, noter), skal markeres med `[UVERIFICERET]`.*"
    ]
    return "\n".join(lines)


def main():
    parser = argparse.ArgumentParser(
        description="Analyser IronLog backup-eksport for udfyldningsgrad af datafelter (RPE, kropsvægt, noter, sæt)."
    )
    parser.add_argument(
        "-p", "--path",
        type=str,
        help="Direkte sti til IronLog backup-JSON fil."
    )
    parser.add_argument(
        "-d", "--dir",
        type=str,
        default="docs",
        help="Mappe der gennemsøges for backup-filer (standard: 'docs')."
    )
    parser.add_argument(
        "--json",
        action="store_true",
        help="Udskriv resultater som rå JSON i stedet for Markdown."
    )

    args = parser.parse_args()

    backup_file: Optional[Path] = None

    if args.path:
        p = Path(args.path)
        if p.exists() and p.is_file():
            backup_file = p
        else:
            print(f"Fejl: Angivet fil findes ikke: {args.path}", file=sys.stderr)
            sys.exit(1)
    else:
        search_dirs = [
            Path(args.dir),
            Path("docs"),
            Path("."),
        ]
        backup_file = find_latest_backup(search_dirs)

    if not backup_file:
        if args.json:
            print(json.dumps({"error": "No backup file found", "status": "MISSING"}))
        else:
            print(generate_missing_notice())
        sys.exit(0)

    try:
        with open(backup_file, "r", encoding="utf-8") as f:
            payload = json.load(f)
    except Exception as e:
        print(f"Fejl under indlæsning af backup-fil ({backup_file}): {e}", file=sys.stderr)
        sys.exit(1)

    metrics = calculate_metrics(payload)

    if args.json:
        print(json.dumps(metrics, indent=2))
    else:
        print(generate_markdown(backup_file, metrics))


if __name__ == "__main__":
    main()
