# Ejer-afgørelser — Modal sheets, Program Builder

Én post pr. afgørelse der ikke kunne træffes af specen alene.

---

## [2026-08-13] MS-06 — Auto-Update Weights-arket fjernet

**Spurgt:** arket holdt én kontakt der duplikerede pillen i rækken der åbnede det, under en
titel og en sætning der begge gentog rækkens label. Beholde, slanke eller fjerne?

**Ejerens svar:** *"Nej fjen arket."* — fjern det.

**Gjort:** `AutoSyncSettingsSheet` slettet (~60 linjer), dens render-blok slettet,
`showAutoSyncSheet` samt `onAutoSyncEditClick()`/`onAutoSyncDismiss()` fjernet fra
ViewModel'en. Rækken toggler nu direkte og bærer `Role.Switch` + `toggleableState`.
Ingen død kode tilbage, heller ikke i tests.

---

## [2026-08-13] MS-06 — undo på den nye kontakt (truffet af builder, ejerens at afvise)

**Baggrund:** QA runde 1 markerede det som RISK. `onToggleAutoSync` kaldte ikke `pushUndo()`,
i modsætning til hver anden persisteret etfelts-redigering i samme ViewModel.

**Hvorfor jeg afgjorde det frem for at spørge:** manglen er ældre end runden, men runden
gjorde den farlig. Arket var det eneste der stod mellem et fejltryk og en autosavet
skrivning, og MS-06 fjernede arket. Rettelsen er én linje og er filens egen konvention —
`setRestDaysPerRotation` gør præcis det samme, med en kommentar der begrunder hvorfor.

**Prisen hvis det er forkert:** undo-stakken får ét trin mere pr. toggle. `UNDO_LIMIT` er
uændret, så et dybt stak-forbrug kan i teorien skubbe et ældre trin ud. Sig til, så ruller
jeg linjen tilbage.

---

## [2026-08-21] MS-07 — Configure Volume får samme fodbjælke som de tre andre ark

- **Handoff-fil:** ingen; kandidatfund i `review-evidence.md:265-269`.
- **Konflikt/Tvetydighed:** `c5ddc28` gav fire fodbjælker `footerTopEdge()` og sprang denne
  over. Revieweren kunne ikke finde en beslutning skrevet ned. Der fandtes en plausibel
  teknisk modgrund: listen scroller i sin egen 450dp-boks, så intet glider ind under
  knapperne.
- **Ejerens afgørelse:** **giv arket samme fodbjælke som de tre andre.** Fravalgt: at beholde
  det som i dag og blot skrive begrundelsen ned.
- **Fravalgte alternativer:** se `implementation_log.md` #MS-07 — `SheetFooterPadding` frem
  for `DialogPadding` (ville bryde flugten med overskriften), og at beholde det 24dp
  mellemrum over bjælken.
- **Begrundelse — modgrunden er efterprøvet og falder:** den er sand, men gælder lige så
  meget for `ProgramBuilderScreen.kt:2151` og `CustomProgressionBottomSheet.kt:206`, som
  **har** bjælken; den første siger det endda ordret i sin egen kommentar. En grund der ikke
  kan skelne dette ark fra dets søskende, er ikke en grund til at behandle det anderledes.
  Bjælken rangordner handlingerne mod indholdet — den er ikke overlap-friplads.
- **Konsekvens:** femte kaldsted for `footerTopEdge()`. Arkets `Theme.kt`-KDoc siger nu
  "fire af disse". Noteret i samme runde (`Theme.kt:518-519`), ikke omskrevet:
  KDoc-sætningen beskriver den tilstand `c5ddc28` fandt, og at rette "fire" til "fem" ville
  ødelægge den historik. Tilføjet som en linje under i stedet, så tallet ikke bliver troet.
- **Status:** `[LUKKET 2026-08-21 — ejerens valg, implementeret som #MS-07]`
