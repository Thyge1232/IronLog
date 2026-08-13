# Settings — QA-rapport

Appendes, aldrig overskrives. En tidligere rundes dom er den bedste forklaring på hvorfor
et ID blev åbnet.

---

## Runde 1 — 2026-08-13

Grundlag: `git diff` fra disk (én fil, +61/−43), koden læst fra disk, `dump-moerkt.xml` mod
`dump-efter-runde1.xml`, og de ni før- og syv efter-captures. Build kørt, ikke kun læst.

**Build:** `./gradlew testDebugUnitTest assembleDebug` → BUILD SUCCESSFUL, 668 tests, 0 fejl.
`docs/baseline.md` uændret på 668, hvilket er korrekt — ingen tests tilføjet eller fjernet.

### Dom pr. acceptkriterium

| AC | Emne | Dom |
| --- | --- | --- |
| AC1 | Navn i kontrollens undertræ | **Opfyldt for pickerne. Opfyldt med forbehold for kontakten** — se nedenfor |
| AC2 | Kontakten beholder rolle og tilstand | Opfyldt — `checkable=true`, `checked` følger |
| AC3 | Data-rækkerne uændrede | Opfyldt — bounds bit-identiske |
| AC4 | Ikonet modsiger ikke værdien | Opfyldt — tre captures, ét per `ThemeMode` |
| AC5 | Rækkebredde eller skrevet begrundelse | Opfyldt |
| AC6 | Tryk midt på labelen udløser handlingen | Opfyldt — to captures |
| AC7 | "IronLog" på samme venstrekant | Opfyldt — x=166 |

### AC1 — forbeholdet, udskrevet

Kontaktens navn sidder på et **barn** af den afkrydselige node, ikke på noden selv:

```
CLICK CHECK t='' d=''                            [849,821][992,953]
    t='' d='Duck music when rest ends'           [849,843][992,931]
```

`Switch` lægger sin `toggleable` uden om den modifier kaldstedet sender ind, så en
`semantics`-modifier fra kaldstedet havner indeni. AC1's ordlyd siger "bærer selv et
content-desc", og det gør den ikke bogstaveligt.

QA lader den stå som opfyldt, fordi kriteriets egen målestok er hvor navnet ligger i
forhold til kontrollen — inde i den, ikke som søskende — og det er opfyldt. Før havde
undertræet ingen tekst overhovedet. Builderen har selv skrevet afvigelsen ned frem for at
glatte den ud, hvilket er den rigtige rækkefølge.

**Grænsen skal med i dommen:** dette er verificeret i tilgængelighedstræet, ikke med
TalkBacks stemme. Hvad der faktisk læses op, er ikke afprøvet. Det kræver TalkBack slået
til på ejerens telefon og er ikke gjort.

### Målt før/efter

| | Før | Efter |
| --- | --- | --- |
| Theme, klikbar bredde | 214 px | 904 px |
| Default rest, klikbar bredde | 213 px | 904 px |
| Duck music, klikbar bredde | 143 px | 143 px (ejerens afgørelse) |
| Backup / AI export | 904 px | 904 px (uændret) |
| "Theme" i kontrollens undertræ | nej | ja |
| Kontaktens undertræ indeholder navnet | nej | ja |
| "IronLog" venstrekant | x=88 | x=166 |
| About-rækkens højde | ca. 33 dp | 48 dp |
| Caret vs. chevron højrekant | 31 px skæv | 2 px |

### Regressioner søgt, ingen fundet

- **Data-rækkerne.** Bounds identiske i begge dumps, inkl. "13 Aug 2026" på
  `[693,1172][915,1218]`. AC3 holder.
- **Kontrast.** Ingen farve er ændret i diffen. Handoffens §2-målinger står derfor
  uændrede; de er ikke målt om, og det er der ikke grund til.
- **Menuernes åbn/luk-cyklus.** `expanded` er hejst til kaldstedet, så lukningen sker nu i
  forælderens `onSelect`/`onDismiss` frem for i pickeren. Kørt fire gange på enheden i
  runden: åbn, vælg, åbn igen, afvis med BACK. Ingen menu hang eller nægtede at genåbne.
- **Ejerens data.** Tema, hviletid og kontakt blev ændret under målingen og er sat tilbage
  til Dark / 3:00 / ON, verificeret på et frisk capture efter sidste mutation — ikke på at
  knapperne blev trykket.

### To ting der ikke er verificeret, og som ikke påstås

- **Ripplens form.** Rækkeklikket giver en rektangulær ripple over hele rækken, hvor
  pickeren før havde en pilleformet. Der er ikke taget et trykket-capture. Det er ikke en
  regression — `Backup & Restore` har haft præcis den ripple hele tiden — men det er heller
  ikke set.
- **Lyst tema efter ændringen er kun set som helhedsbillede**, ikke som dump. Da ingen
  farve eller geometri afhænger af temaet i denne diff, er der ikke hentet et
  `dump-lyst-efter-runde1.xml`.

### Dom

**Runde 1/3 — 0 forskelle tilbage.** Alle fire ID'er lukket, syv af syv acceptkriterier
opfyldt, ét med et forbehold der er skrevet ud frem for gemt.
