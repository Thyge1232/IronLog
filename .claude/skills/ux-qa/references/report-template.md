# QA Report Template

Append to `docs/<skærmnavn>/qa-report.md`:

```markdown
# QA Rapport: <Skærmnavn> (Runde X/3)
**Dato:** YYYY-MM-DD
**Status:** `PASS` | `FAIL` | `PARTIAL`
**Build & Test:** `tests=XXX failures=0 errors=0 suites=YY generated=just now`

---

## 1. Evidens & Input-Status
- Handoff: `docs/<skærmnavn>/handoffs/<skærmnavn>-handoff.md`
- Evidensfiler: `<skærm>-<tilstand>-foer.png` og `<skærm>-<tilstand>-efter-<fase>.png`

---

## 2. Vurdering per ID

### #<ID> - [PASS | FAIL | RISK | CANNOT VERIFY]
- **Evidens:** `filnavn:linje` eller målt værdi mod token.
- **Kriterium opfyldt:** Ja / Nej.
- **Evt. Fejlbeskrivelse (Input til FIX):** Beskrivelse af hvad der skal rettes (uden kode).

---

## 3. Nummereret Forskelsliste (Til Builder)
1. **[ID]** Beskrivelse af fejl 1.
2. **[ID]** Beskrivelse af fejl 2.

---

## 4. Opsummeringstabel

| ID | QA-Status | Severity | Problem | Næste Handling |
| :--- | :--- | :--- | :--- | :--- |
| **#<ID>** | PASS / FAIL | Minor / Major / Critical | Problembeskrivelse | Godkendt / FIX [#ID] |
```
