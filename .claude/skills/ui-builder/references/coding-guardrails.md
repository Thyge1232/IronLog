# Kotlin, Compose & Material 3 Coding Guardrails for IronLog

## 1. Design System & Tokens
- **Font & Numerics:** Numeric data (Kg, Reps, RPE, 1RM, timers) MUST use `fontFamily = DataFontFamily` with `fontFeatureSettings = "tnum"`.
- **Colors & Theme:** Never hardcode hex colors. Use `MaterialTheme.colorScheme` or `signalPalette()`.
- **Sheet Headers:** Modal bottom sheets must use `IronLogSheetHeader(onClose = onDismiss)` with uppercase `onSurface` bold titles.
- **Card Styling:** Use `IndustrialSectionCard` or `AnalyticsCard` with 1dp `outlineVariant` border and `MaterialTheme.shapes.medium`.
- **Haptic Feedback:** Use `haptic.perform(TouchRole.TICK)` on all user confirmations (set toggle, keypad press, stepper, bottom sheet action).
- **Zero Layout-Jank:** Apply `defaultMinSize(minHeight = 44.dp)` on interactive rows and `tnum` on numbers to eliminate jitter.
- **Anti-Nesting:** Never build cards-inside-cards. Use 8-16dp spacing and `DividerHairline`.
- **UI Hardening:** Guard all text displays with `maxLines` and `overflow = TextOverflow.Ellipsis`. Ensure layouts scale cleanly up to `1.3f` font scaling without clipping data.
- **Distill & Optical Clarity:** Style values with bold `DataFontFamily` and mute units (`kg`, `min`, `reps`) with `onSurfaceVariant`.

## 2. Architecture & State Management
- **Single Source of Truth:** Never duplicate ViewModel state locally in Composable state.
- **Coroutines & Dispatchers:** Always inject dispatchers (`@Named("io_dispatcher")`, `@Named("default_dispatcher")`, `@Named("main_dispatcher")`). Never hardcode `Dispatchers.IO`.
- **Localization:** Format all numbers and dates explicitly with `Locale.US` or `Locale.ENGLISH`.

## 3. The 3 Required Gates
After modifying production code, run all 3 gates:
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew verifyDesign
```
