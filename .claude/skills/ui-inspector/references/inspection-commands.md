# ADB Layout-Inspektion: Kommandoer & Analyseværktøjer

Dette dokument er et praktisk opslagsværk over ADB-kommandoer, scripts og teknikker til at trække og analysere layout-træer (`uiautomator dump`) fra Android Jetpack Compose på en tilsluttet enhed.

---

## 1. Miljøopsætning på Windows

På Windows ligger `adb` typisk ikke på systemets standard-PATH.

```bash
# Fra Git Bash:
export ADB="/c/Users/thyge/AppData/Local/Android/Sdk/platform-tools/adb.exe"
# Eller hvis adb er i PATH:
ADB="adb"

# VIGTIGT for Git Bash for at undgå at stier omskrives til Windows-stier:
export MSYS_NO_PATHCONV=1
export MSYS2_ARG_CONV_EXCL='*'
```

---

## 2. Grundlæggende ADB Læse-Kommandoer

Alle nedenstående kommandoer er **100% sikre og read-only**.

### Tjek forbindelse og skærmopløsning
```bash
$ADB devices
# Fysisk skærmopløsning (f.eks. 1080x2400)
$ADB shell wm size
# Skærmens density (f.eks. Physical density: 440)
$ADB shell wm density
```

### Hent UI-hierarki (XML dump)
```bash
# 1. Dump UI-hierarkiet til enhedens lager
$ADB shell uiautomator dump /sdcard/ui_dump.xml

# 2. Hent filen lokalt
$ADB pull /sdcard/ui_dump.xml ./ui_dump.xml

# 3. Ryd op på enheden
$ADB shell rm /sdcard/ui_dump.xml
```

### Tag synkront skærmbillede
```bash
# Kør fra Git Bash (IKKE PowerShell 5.1, da > omskriver binærdata som tekst)
$ADB exec-out screencap -p > ./current_screen.png
```

---

## 3. Python Analyse-Script: `inspect_layout.py`

Brug dette letvægts Python-script til lynhurtigt at analysere et udtrukket `ui_dump.xml`. Scriptet beregner automatisk dp-størrelser, flagger touch-targets under 48×48dp, og identificerer overlap.

Gem som f.eks. `tools/inspect_layout.py` eller kør direkte via Python:

```python
import xml.etree.ElementTree as ET
import re
import sys

def parse_bounds(bounds_str):
    # Matcher mønsteret [left,top][right,bottom]
    match = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', bounds_str)
    if match:
        left, top, right, bottom = map(int, match.groups())
        return left, top, right, bottom
    return None

def analyze_ui_dump(xml_path, density=440):
    scale = density / 160.0
    print(f"=== UI Layout Analyse ===")
    print(f"Fil: {xml_path}")
    print(f"Density: {density} (Skalafaktor: {scale:.2f} px/dp)\n")

    try:
        tree = ET.parse(xml_path)
        root = tree.getroot()
    except Exception as e:
        print(f"Fejl ved parsing af XML: {e}")
        return

    nodes = root.findall('.//node')
    clickable_nodes = []
    issues = []

    for node in nodes:
        bounds_str = node.attrib.get('bounds', '')
        coords = parse_bounds(bounds_str)
        if not coords:
            continue

        left, top, right, bottom = coords
        width_px = right - left
        height_px = bottom - top
        width_dp = width_px / scale
        height_dp = height_px / scale

        is_clickable = node.attrib.get('clickable') == 'true'
        text = node.attrib.get('text', '')
        content_desc = node.attrib.get('content-desc', '')
        resource_id = node.attrib.get('resource-id', '')
        node_class = node.attrib.get('class', '')

        identifier = text or content_desc or resource_id or node_class

        if is_clickable:
            clickable_nodes.append({
                'id': identifier,
                'coords': (left, top, right, bottom),
                'w_dp': width_dp,
                'h_dp': height_dp,
                'bounds': bounds_str
            })

            # Tjek M3 touch-target standard (min 48x48 dp)
            if width_dp < 48.0 or height_dp < 48.0:
                issues.append({
                    'type': 'UNDERSIZED_TOUCH_TARGET',
                    'id': identifier,
                    'bounds': bounds_str,
                    'w_dp': width_dp,
                    'h_dp': height_dp,
                    'msg': f"Touch-target kun {width_dp:.1f}x{height_dp:.1f}dp (kræver min 48x48dp)"
                })

    # Tjek for overlap mellem klikbare noder
    for i in range(len(clickable_nodes)):
        for j in range(i + 1, len(clickable_nodes)):
            n1 = clickable_nodes[i]
            n2 = clickable_nodes[j]
            l1, t1, r1, b1 = n1['coords']
            l2, t2, r2, b2 = n2['coords']

            # Er der overlap?
            overlap_x = max(0, min(r1, r2) - max(l1, l2))
            overlap_y = max(0, min(b1, b2) - max(t1, t2))

            if overlap_x > 0 and overlap_y > 0:
                # Hvis den ene ikke er fuldstændig indeholdt i den anden
                if not ((l1 <= l2 and r1 >= r2 and t1 <= t2 and b1 >= b2) or
                        (l2 <= l1 and r2 >= r1 and t2 <= t1 and b2 >= b1)):
                    issues.append({
                        'type': 'CLICKABLE_OVERLAP',
                        'id': f"'{n1['id']}' vs '{n2['id']}'",
                        'bounds': f"{n1['bounds']} og {n2['bounds']}",
                        'w_dp': overlap_x / scale,
                        'h_dp': overlap_y / scale,
                        'msg': f"Uhensigtsmæssigt klik-overlap ({overlap_x / scale:.1f}x{overlap_y / scale:.1f}dp)"
                    })

    # Udskriv opsummering
    print(f"Total noder fundet: {len(nodes)}")
    print(f"Klikbare noder: {len(clickable_nodes)}")
    print(f"Fundne problemer: {len(issues)}\n")

    if issues:
        print("--- FUNDNE PROBLEMER ---")
        for idx, issue in enumerate(issues, 1):
            print(f"[{idx}] {issue['type']}")
            print(f"    Element: {issue['id']}")
            print(f"    Bounds: {issue['bounds']}")
            print(f"    Detalje: {issue['msg']}\n")
    else:
        print("✓ Ingen layout-problemer eller underdimensionerede touch-targets fundet!")

if __name__ == '__main__':
    xml = sys.argv[1] if len(sys.argv) > 1 else 'ui_dump.xml'
    density = int(sys.argv[2]) if len(sys.argv) > 2 else 440
    analyze_ui_dump(xml, density)
```

---

## 4. Hurtige Bash / Grep One-Liners

Hvis du hurtigt vil søge efter elementer i `ui_dump.xml` uden et helt Python-script:

### Find alle noder med specifik tekst
```bash
grep -o '<node[^>]*text="[^"]*"[^>]*bounds="[^"]*"' ui_dump.xml
```

### Find alle klikbare noder og deres bounds
```bash
grep -o '<node[^>]*clickable="true"[^>]*bounds="\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]"' ui_dump.xml
```

### Søg efter specifik tekst (f.eks. "PR" eller "Kg")
```bash
grep -i 'text=".*PR.*"' ui_dump.xml
```

---

## 5. Beregning af Klik-Koordinater (Center af Element)

Når et element skal aktiveres via ADB, skal klikket ramme præcist i midten af node-bounds:

$$\text{X}_{\text{center}} = \text{left} + \frac{\text{right} - \text{left}}{2}$$
$$\text{Y}_{\text{center}} = \text{top} + \frac{\text{bottom} - \text{top}}{2}$$

*Eksempel:*
Hvis en knap har `bounds="[100,500][220,620]"`:
- $\text{X}_{\text{center}} = 100 + (220 - 100) / 2 = 160$
- $\text{Y}_{\text{center}} = 500 + (620 - 500) / 2 = 560$
- Sikker ADB tap kommando:
  ```bash
  $ADB shell input tap 160 560
  ```
- Hvis elementet er en stepper eller gitter-celle (kræver hold-tryk):
  ```bash
  $ADB shell input swipe 160 560 160 560 120
  ```
