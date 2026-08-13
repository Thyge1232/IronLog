# Settings — evidenskrav

Revieweren ejer denne fil. Builderen må læse den, aldrig skrive den.

Alle stier er relative til `docs/settings/`. En runde der lukker uden at hver fil herunder
findes, er ikke lukket.

## Hentet i runde 1 (før)

| Fil | Tilstand |
| --- | --- |
| `screenshots/settings-moerkt-foer.png` | Dark, hele skærmen |
| `screenshots/settings-lyst-foer.png` | Light, hele skærmen |
| `screenshots/settings-tema-menu-foer.png` | Dark, tema-menu åben |
| `screenshots/settings-tema-menu-lyst-foer.png` | Light, tema-menu åben |
| `screenshots/settings-rest-menu-foer.png` | Dark, rest-menu åben (alle seks valg) |
| `dump-moerkt.xml` | Dark, hele skærmen |
| `dump-lyst.xml` | Light, hele skærmen |
| `dump-tema-menu.xml` | Dark, tema-menu åben |
| `dump-rest-menu.xml` | Dark, rest-menu åben |

## Kræves efter implementering

**`dump-efter-runde1.xml`** — Dark, hele skærmen, intet åbent. Bærer AC1, AC2, AC3, AC5 og
AC7. Fire af de syv acceptkriterier kan kun afgøres i tilgængelighedstræet, ikke på et
billede, og det er derfor dumpet står først her.

**`screenshots/settings-moerkt-efter-runde1.png`** — Dark, hele skærmen. Regressionsanker
mod `settings-moerkt-foer.png`.

**`screenshots/settings-lyst-efter-runde1.png`** — Light, hele skærmen. Bærer AC4's
Light-anker og er samtidig det eneste sted S2's symptom er synligt.

**AC4 kræver ét screenshot per `ThemeMode`**, ikke ét samlet — ikonet er hele pointen og det
skal ses i hvert af de tre valg:

| Fil | Tilstand |
| --- | --- |
| `screenshots/settings-tema-system-efter-runde1.png` | Theme = System |
| `screenshots/settings-tema-light-efter-runde1.png` | Theme = Light |
| `screenshots/settings-tema-dark-efter-runde1.png` | Theme = Dark |

**AC6 kræver ét screenshot per ændret række**, taget efter et tryk i labelens midte — altså
i den flade der i dag er død. Ét billede af én række beviser ikke de andre:

| Fil | Beviser |
| --- | --- |
| `screenshots/settings-tryk-theme-efter-runde1.png` | tema-menuen åbnede af et tryk på ordet "Theme" |
| `screenshots/settings-tryk-rest-efter-runde1.png` | rest-menuen åbnede af et tryk på "Default rest" |

**Kontakten er undtaget** ved ejerens afgørelse 2026-08-13 (handoffens §5): den beholder kun
selve kontakten som trykflade. Der kræves derfor ingen `settings-tryk-duck-*.png`, og AC5
lukkes for den række på den skrevne begrundelse i koden.

## Leveret — runde 1, 2026-08-13

Kontrolleret at hver krævet fil findes og er ikke-tom, **før** qa fik lov at køre. Alle otte:

| Fil | Status |
| --- | --- |
| `dump-efter-runde1.xml` | leveret |
| `screenshots/settings-moerkt-efter-runde1.png` | leveret |
| `screenshots/settings-lyst-efter-runde1.png` | leveret |
| `screenshots/settings-tema-system-efter-runde1.png` | leveret |
| `screenshots/settings-tema-light-efter-runde1.png` | leveret |
| `screenshots/settings-tema-dark-efter-runde1.png` | leveret |
| `screenshots/settings-tryk-theme-efter-runde1.png` | leveret |
| `screenshots/settings-tryk-rest-efter-runde1.png` | leveret |

Ingen `CANNOT VERIFY`. Dommen står i `qa-report.md`.

To ting om leverancen der ikke er huller, men som skal være skrevet ned frem for opdaget:

- **`settings-lyst-efter-runde1.png` og `settings-tema-light-efter-runde1.png` er samme
  optagelse.** Light-temaet og `ThemeMode.LIGHT` er den samme tilstand på denne skærm, så to
  captures ville have været det samme billede taget to gange. De ligger under begge navne
  fordi de bærer hver sit acceptkriterium, og et navn der mangler er værre at opdage om en
  måned end en fil for meget.
- **`settings-moerkt-efter-runde1.png` blev taget om.** Det første forsøg ramte LOG-fanen:
  appen starter der efter en installation, ikke på den fane den blev lukket på. Filen på
  disken er den anden optagelse, taget efter navigation til SETTINGS.

**Ikke hentet, og ikke krævet:** `dump-lyst-efter-runde1.xml`. Ingen farve eller geometri i
rundens diff afhænger af temaet, så et lyst dump ville have været identisk med det mørke på
alt det acceptkriterierne måler.

## Gælder for al evidens

- **Captures hentes friske fra enheden** med `adb exec-out screencap -p`. Konverterede
  billeder tæller ikke; se `docs/START-HER.md` punkt 6.
- **Ejerens tilstand sættes tilbage** efter hver måling der ændrer den (tema, hviletid,
  kontakt), og tilbagestillingen verificeres på et frisk capture — ikke på at knappen blev
  trykket. Ved runde 1's optagelse var tilstanden Dark, 3:00, duck ON.
- **"Never"-tilstanden for backup-datoen kræves ikke.** Den kan ikke nås uden at slette
  ejerens tidsstempel. Den er lukket på token-måling i handoffens §2.
