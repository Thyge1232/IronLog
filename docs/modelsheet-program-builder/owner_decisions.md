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
