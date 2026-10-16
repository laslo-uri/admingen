<p align="center">
  <img src="docs/images/logo.png" alt="AdminGen" width="96" height="96">
</p>

<h1 align="center">AdminGen</h1>

<p align="center">
  Faculty of Technical Sciences, University of Novi Sad<br>
  <strong>MBRS</strong> · Master, semester 1 · 2025/2026<br>
  Laslo Uri (E2-163/2023) · Denis Dautović (E2-166/2023)
</p>

<p align="center">
  <a href="docs/DOCUMENTATION.md">Documentation</a> ·
  <a href="docs/AdminGen-en.pdf">Dossier (EN)</a> ·
  <a href="docs/AdminGen-sr.pdf">Dosije (SR)</a> ·
  <a href="docs/AdminGen-hu.pdf">Dosszié (HU)</a>
</p>

Model-driven generator of CRUD administration applications. One intermediate
model, three inputs (MagicDraw with a UML profile, portable XML, BESSER /
B-UML), two template engines (FreeMarker, Jinja), three showcases (library,
student office, event ticketing).

The product is the **generator**. A profiled model is validated and emitted as
Spring Boot, React, and SQL. Hand-written logic is one `beforeSave` method per
showcase, integrated through the Generation Gap pattern.

<p align="center">
  <img src="docs/images/desktop-eclipse.png" alt="AdminGen desktop launcher, Eclipse page" width="720">
</p>
<p align="center"><em>Desktop launcher, Eclipse page. MagicDraw holds the model; Eclipse holds the plugin source.</em></p>

<p align="center">
  <img src="docs/images/desktop-besser.png" alt="AdminGen desktop launcher, BESSER page" width="720">
</p>
<p align="center"><em>BESSER page: check models, Generate writes Spring Boot and React.</em></p>

<p align="center">
  <img src="docs/images/ui-student-office-students.png" alt="Generated Student office Students view" width="720">
</p>
<p align="center"><em>Generated React UI, Student office. The same shell serves Library and Event Ticketing.</em></p>

## Layout

```text
.
├── AdminGen.bat          desktop launcher
├── generate.ps1          FreeMarker generation (XML / MagicDraw)
├── run.ps1               XML/MagicDraw APIs + hub :5100
├── run-besser.ps1        BESSER API + Vite UI
├── src/admingen/         Java generator, parser, intermediate model
├── templates/            FreeMarker templates + shared React chrome
├── models/               XML showcase models
├── handwritten/          Generation Gap services (one beforeSave each)
├── metamodel/            AdminGenProfile, Biblioteka.mdzip
├── plugin/               MagicDraw OpenAPI plugin
├── besser/               B-UML models + Jinja generator
├── tests/                showcase test suite
├── docs/                 documentation, dossiers, screenshots
├── project-idea/         idea deck sources
├── legacy/postman/       Postman templates (output: generated/*/postman/)
├── lib/                  FreeMarker JAR
└── tools/                environment checks, launcher
```

`generated/` and `generated-besser/` are created by the scripts and are not committed.

## Requirements

JDK 17+, Maven 3.9+, Node.js. The BESSER path also needs Python 3.

## Launcher

```powershell
.\AdminGen.bat
```

| Button | Effect |
|---|---|
| Open MagicDraw | opens `metamodel/Biblioteka.mdzip` |
| Open Eclipse | opens the plugin and the generated Library sources |
| BESSER page | check models → Generate writes them, then starts Spring Boot and Vite |
| Open React UI | starts the BESSER stack if it is down |

## Generate and run

```powershell
.\generate.ps1
.\run.ps1
```

Hub: http://127.0.0.1:5100/

| Showcase | UI | API |
|---|---|---|
| Hub | :5100 | all three |
| Library | :5173 | :8080 |
| Student office | :5174 | :8081 |
| Event ticketing | :5175 | :8082 |

BESSER path:

```powershell
.\besser\generate.ps1 student-office
.\run-besser.ps1
```

## Tests

```powershell
.\tests\test-showcases.ps1
```

## MagicDraw

1. Open `metamodel/Biblioteka.mdzip` (or use the launcher).
2. **AdminGen → Generate AdminGen app**.
3. Redeploy the plugin after changes: `plugin\deploy.ps1`.

## Documents

| Document | |
|---|---|
| [docs/DOCUMENTATION.md](docs/DOCUMENTATION.md) | Full write-up (EN) |
| [docs/DOCUMENTATION.sr.md](docs/DOCUMENTATION.sr.md) | Srpski |
| [docs/DOCUMENTATION.hu.md](docs/DOCUMENTATION.hu.md) | Magyar |
| [docs/AdminGen-en.pdf](docs/AdminGen-en.pdf) | Print dossier (EN) |
| [docs/AdminGen-sr.pdf](docs/AdminGen-sr.pdf) | Tehnički dosije (SR) |
| [docs/AdminGen-hu.pdf](docs/AdminGen-hu.pdf) | Nyomtatott dosszié (HU) |
| [docs/AdminGen-project-idea.pptx](docs/AdminGen-project-idea.pptx) | Idea deck |
| [LICENSE](LICENSE) | MIT |

## Course map

| Course topic | Where in the project |
|---|---|
| UML profile / DSL | `metamodel/` |
| Static semantics | `src/admingen/parser/ModelParser.java`, `besser/admingen_besser/analyzer.py` |
| Template engines | `templates/` (FreeMarker), `besser/admingen_besser/templates/` (Jinja) |
| MagicDraw OpenAPI | `plugin/` |
| BESSER / B-UML | `besser/` |
| Generated vs. manual code | `handwritten/{showcase}/` |
