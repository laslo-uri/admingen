# Demo

Oral crib sheets stay on the machine (`docs/konsultacije/`). This page is what the repository documents.

## Window

From `team-project/`:

```powershell
.\AdminGen.bat
```

Or `tools\launcher\AdminGen.bat`. First run puts **AdminGen** on the Desktop.

| Button | What it does |
|---|---|
| Eclipse | Plugin + generated Library Java + `student_office.py` |
| BESSER (Warp) + Postman | Checked models (1–3). Warp runs `besser\generate.ps1`. Postman opens the collection. |
| About | Same text as below |

Student office is checked by default. Uncheck / check Library and Event ticketing as needed.

Eclipse does not start APIs and does not run BESSER.

## APIs

```powershell
.\generate.ps1
.\run.ps1
```

| Surface | URL |
|---|---|
| Hub | http://127.0.0.1:5100/ |
| Library | http://127.0.0.1:8080 |
| Student office | http://127.0.0.1:8081 |
| Event ticketing | http://127.0.0.1:8082 |

If Warp is missing, the BESSER button opens a PowerShell window and still generates.

## What to show

1. **Eclipse** — `MainMenuConfigurator`, `AdminGenGenerateAction`, `AbstractLoanService`, `LoanService.beforeSave`
2. **BESSER** — check Student office, press the button, Warp runs the Jinja generator
3. **Postman** — GET `/api/book` on `:8080`; bad loan POST → 400; student list on `:8081` if they ask
4. **Hub** — `:5100` if there is time

Collections after generate: `generated/{showcase}/postman/` and `generated-besser/{showcase}/postman/`.

Full write-up: [DOCUMENTATION.md](DOCUMENTATION.md). Dossier (SR): [dossier.html](dossier.html).
