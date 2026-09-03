# AdminGen

Model-driven generator of CRUD administration apps.

**Docs:** [`docs/DOCUMENTATION.md`](docs/DOCUMENTATION.md) |
[Srpski](docs/README.sr.md) |
[Magyar](docs/README.hu.md)

## Idea

Draw a domain (profiled UML, XML, or B-UML). AdminGen validates it and emits
Spring Boot + React + SQL. Three showcases prove the generator is domain-independent:
library, student office, event ticketing.

## Layout

```text
team-project/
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
├── docs/                 DOCUMENTATION.md (EN / SR / HU), Postman import notes
├── lib/                  FreeMarker JAR
└── tools/                admingen-env.ps1 + optional PDF export
```

`generated/` and `generated-besser/` appear after you run a generator. They are gitignored.

## Quick start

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

```powershell
cd besser
.\generate.ps1 student-office
```

Output: `generated-besser/`. See [`besser/README.md`](besser/README.md).

## Tests

```powershell
.\tests\test-showcases.ps1
```

Last full run: **58 passed, 0 failed** (six apps: lists, search, invalid 400, valid create, `tsc`). Parser checks run first (`.\tests\test-parser.ps1`). Hub console is started with `.\run.ps1`, not by this suite.

## Postman

`.\generate.ps1` writes a collection per showcase under `generated/{showcase}/postman/`. Import notes: [`docs/postman/README.md`](docs/postman/README.md).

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
