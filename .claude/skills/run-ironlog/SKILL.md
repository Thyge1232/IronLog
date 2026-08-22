---
name: run-ironlog
description: Build, install and drive IronLog on the connected physical POCO F5 phone (serial mba6skkfrwgi4tqw), and capture live screenshots and UI-dumps. Use whenever a change needs to be seen or verified in the real running app. Covers ADB specifics (steppers that require press duration, left-margin scrolling, coordinate scaling). Do NOT use for claims that can be settled by reading tokens or running unit tests.
---

# Running IronLog on the Physical Device (POCO F5)

> [!CAUTION]
> **NEVER run `connectedAndroidTest` or `connectedDebugAndroidTest` on the physical phone.**
> AGP installs the instrumentation APK, runs the suite, and **uninstalls the app and wipes the database** on exit.
> The phone holds the user's real training history (7,700+ sets, 460+ sessions). See `AGENTS.md` §Telefonen.

The target is the user's **physical phone holding their real training history**. Not an emulator, and not disposable data.

---

## 1. Enhedsopkobling & Forberedelse

`adb` ligger ikke på system PATH i Windows. Brug den fulde sti:

```bash
ADB="C:\Users\thyge\AppData\Local\Android\Sdk\platform-tools\adb.exe -s mba6skkfrwgi4tqw"
$ADB devices
```

- Hvis ingen enhed er listet: Bed brugeren om at tilslutte telefonen.
- **Installation:** Kør `./gradlew installDebug` (eller `adb install -r`). Brug ALDRIG `adb uninstall` ved signaturkonflikter, da det sletter træningsdatabasen.

---

## 2. Vækning og Start af Appen

```bash
$ADB shell input keyevent KEYCODE_WAKEUP
$ADB shell cmd statusbar collapse
$ADB shell monkey -p com.example.ironlog -c android.intent.category.LAUNCHER 1
```

- Skærmen går hurtigt i dvale. Hvis et screenshot er sort, var den i dvale — væk den og prøv igen.
- `KEYCODE_WAKEUP` låser ikke en låst skærm op. Er låseskærmen aktiv, så bed brugeren om at låse op i stedet for at swipe i blinde.

---

## 3. Optagelse af Screenshots & UI Dumps

### Screenshot direkte til disk:
```bash
$ADB exec-out screencap -p > docs/<skærmnavn>/screenshots/<navn>.png
```

### UI-hierarki (XML Dump):
```bash
$ADB shell uiautomator dump /sdcard/d.xml
$ADB pull /sdcard/d.xml docs/<skærmnavn>/dump-<tilstand>.xml
$ADB shell rm /sdcard/d.xml
```

> **Husk:** Screenshots er tunge i tokens. Tag dem for at besvare specifikke spørgsmål eller dokumentere en handoff, ikke til tilfældig kiggen omkring.

---

## 4. Touch-Koordinater, Steppere og Sikker Gestus

### Koordinater (1,2× Skalering):
- Et capture er 1080×2400, men præsenteres ofte i 900×2000. **Koordinater aflæst fra billedet skal ganges med 1,2**, før de sendes til `input tap X Y`.
- Aflæs altid positionen fra det *nyeste* screenshot for at undgå at ramme forskudte elementer.

### Tryk og Steppere:
- **Almindelig navigation (faner, rækker, knapper):**
  ```bash
  $ADB shell input tap X Y
  ```
- **Steppere (`+`/`−`) og talceller:** Ignorerer et øjeblikkeligt tryk. De kræver et swipe med varighed:
  ```bash
  $ADB shell input swipe X Y X Y 120
  ```

### Sikker Scrolling (Uden utilsigtet redigering):
- Celler i programbyggeren bruger drag-gestures. Scroll altid fra **venstre margen (`x=300`)**:
  ```bash
  $ADB shell input swipe 300 1800 300 600 400
  ```
- Scroll aldrig ned gennem midten af skærmen eller gennem talkolonnerne.

---

## 5. Verifikation af Ændringer på Enheden

1. **En gemt værdi er først bekræftet, når den er genindlæst:**
   - Luk bundskuffen/skærmen, åbn den igen, og læs værdien fra et nyt screenshot.
2. **Efterlad altid telefonen pæn:**
   - Scroll tilbage til toppen, når testen er færdig:
     ```bash
     $ADB shell input swipe 300 600 300 1800 300
     ```
