# AdminGen

Model-driven generator of CRUD administration apps.

**Docs:** [`docs/DOCUMENTATION.md`](docs/DOCUMENTATION.md) |
[Demo](docs/DEMO.md) |
[Dossier (SR)](docs/dossier.html) |
[Srpski](docs/README.sr.md) |
[Magyar](docs/README.hu.md)

## Idea

Draw a domain (profiled UML, XML, or B-UML). AdminGen validates it and emits
Spring Boot + React + SQL. Three showcases prove the generator is domain-independent:
library, student office, event ticketing.

## Layout

```text
team-project/
├── AdminGen.bat          demo window (Eclipse / BESSER / About)
├── generate.ps1          FreeMarker path (XML / MagicDraw)
├── run.ps1               three APIs + hub http://127.0.0.1:5100/
├── src/admingen/         Java generator + parser + hub
├── templates/            FreeMarker + shared React static files
├── models/               XML showcases
├── handwritten/          Generation Gap services (one per showcase)
├── metamodel/            AdminGenProfile + Biblioteka.mdzip
├── plugin/               MagicDraw OpenAPI plugin
├── besser/               B-UML models + Jinja generator
├── tests/                live API + tsc runner
├── docs/                 DOCUMENTATION (EN / SR / HU), DEMO, dossier
├── lib/                  FreeMarker JAR
└── tools/                env, launcher, Warp helpers, PDF export
```

`generated/` and `generated-besser/` appear after you run a generator. They are gitignored.

## Demo window

```powershell
.\AdminGen.bat
```

| Button | Role |
|---|---|
| Eclipse | MagicDraw plugin + generated Library Java |
| BESSER (Warp) + Postman | Check 1–3 models. Warp runs the B-UML generator. Postman opens. |
| About | What the window is for |

Student office is on by default. Eclipse does not run BESSER. Details: [`docs/DEMO.md`](docs/DEMO.md).

## Generate and run

```powershell
.\generate.ps1
.\run.ps1
```

Open **http://127.0.0.1:5100/**. One console with tabs for Library, Student office, and Event ticketing. Dark theme by default; language EN / SR.

| Showcase | Standalone UI | API |
|---|---|---|
| AdminGen hub | http://127.0.0.1:5100/ | proxies all three |
| Library | http://127.0.0.1:5173/ | 8080 |
| Student office | http://127.0.0.1:5174/ | 8081 |
| Event ticketing | http://127.0.0.1:5175/ | 8082 |

JDK 17+ for the generator. Output: `generated/{showcase}/` plus `generated/hub/`.

## BESSER

From the window, or:

```powershell
cd besser
.\generate.ps1 student-office
```

Output: `generated-besser/`. See [`besser/README.md`](besser/README.md).

## Tests

```powershell
.\tests\test-showcases.ps1
```

Parser checks, headless MagicDraw Generate (export XML + seed merge + `generate.ps1`), then live REST + `tsc` on FreeMarker, BESSER, and the MagicDraw-path Library app.

## Postman

`.\generate.ps1` writes a collection per showcase under `generated/{showcase}/postman/`.  
BESSER: `generated-besser/{showcase}/postman/`.  
Import notes: [`docs/postman/README.md`](docs/postman/README.md).

## MagicDraw

1. Start MagicDraw 17.
2. Open `metamodel/Biblioteka.mdzip`.
3. **AdminGen → Generate AdminGen app**.

Redeploy: `plugin\deploy.ps1`.

## Course mapping

| Requirement | Where |
|---|---|
| Metamodel / profile | `metamodel/` |
| Static semantics | `src/admingen/parser/ModelParser.java` |
| FreeMarker generator | `templates/` + `generate.ps1` |
| MagicDraw plugin | `plugin/` |
| BESSER / B-UML | `besser/` |
| Hand-written integration | `handwritten/{showcase}/` |
| Idea PPT | `../project-idea/` |
