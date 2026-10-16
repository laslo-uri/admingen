# BESSER path

Same intermediate model as MagicDraw / XML. Input is a B-UML class model.
Output is Spring Boot + React via Jinja.

```text
B-UML DomainModel → analyzer → AdminGen model → Jinja → Spring Boot + React
```

| Showcase | Model |
|---|---|
| Library | `models/library.py` |
| Student office | `models/student_office.py` |
| Event ticketing | `models/event_ticketing.py` |

Hand-written hooks stay in `handwritten/{slug}/`.

```powershell
cd besser
.\generate.ps1 student-office
```

Or from the desktop window: BESSER, check models, Generate.

Then `..\run-besser.ps1` (or let the window start it).  
Student office: UI http://127.0.0.1:5174/ · API `:8081`.

First run creates `.venv` from `requirements.txt`.

```powershell
.\generate.ps1 library -Backend xml
```

writes AdminGen XML for the FreeMarker path.

Analyzer tests (pytest is not in `requirements.txt`; install it into `.venv` once):

```powershell
.\.venv\Scripts\python.exe -m pip install pytest
.\.venv\Scripts\python.exe -m pytest tests
```

| Path | |
|---|---|
| `models/*.py` | B-UML models |
| `admingen_besser/analyzer.py` | B-UML → intermediate model |
| `admingen_besser/generator.py` | `GeneratorInterface` |
| `admingen_besser/templates/` | Jinja |
| `../templates/frontend/static/` | shared React |
| `tests/` | pytest for the analyzer |
| `../generated-besser/` | output (Postman JSON in `{slug}/postman/`) |
