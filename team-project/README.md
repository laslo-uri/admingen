<p align="center">
  <img src="docs/images/logo.png" alt="AdminGen" width="88" height="88">
</p>

<h1 align="center">AdminGen</h1>

<p align="center">
  Generator for CRUD administration apps ·
  <a href="docs/DOCUMENTATION.md">Documentation</a> ·
  <a href="docs/DOCUMENTATION.sr.md">Srpski</a> ·
  <a href="docs/DOCUMENTATION.hu.md">Magyar</a> ·
  <a href="docs/AdminGen-en.pdf">PDF</a>
</p>

A profiled UML, XML, or B-UML model is validated and emitted as Spring Boot,
React, and SQL. Three showcases (library, student office, event ticketing)
show the generator does not know the domain.

<p align="center">
  <img src="docs/images/desktop-eclipse.png" alt="Desktop launcher, Eclipse page" width="680">
</p>
<p align="center"><em>Eclipse page — MagicDraw and plugin source. Neither starts the APIs.</em></p>

<p align="center">
  <img src="docs/images/desktop-besser.png" alt="Desktop launcher, BESSER page" width="680">
</p>
<p align="center"><em>BESSER page — check models, then Generate.</em></p>

<p align="center">
  <img src="docs/images/ui-student-office-students.png" alt="Generated Student office UI" width="680">
</p>
<p align="center"><em>Generated React UI — Student office, Students. Seed is the team.</em></p>

```text
team-project/
├── AdminGen.bat          desktop launcher
├── generate.ps1          FreeMarker (XML / MagicDraw)
├── run.ps1               XML/MagicDraw APIs + hub :5100
├── run-besser.ps1        BESSER API + Vite UI
├── src/admingen/         Java generator and parser
├── templates/            FreeMarker + shared React
├── models/               XML showcases
├── handwritten/          Generation Gap services
├── metamodel/            AdminGenProfile, Biblioteka.mdzip
├── plugin/               MagicDraw OpenAPI plugin
├── besser/               B-UML models + Jinja
├── tests/
├── docs/
├── legacy/postman/       optional REST collections
├── lib/                  FreeMarker JAR
└── tools/                env, launcher, helpers
```

`generated/` and `generated-besser/` are created by the scripts and are gitignored.

## Launcher

```powershell
.\AdminGen.bat
```

| | |
|---|---|
| Open MagicDraw | `metamodel/Biblioteka.mdzip` |
| Open Eclipse | plugin + generated Library Java |
| BESSER | check models → Generate writes them, then starts Spring Boot and Vite |
| Open React UI | starts the BESSER stack if it is down |

Generate runs in **PowerShell**. Warp is optional.

## Generate and run

```powershell
.\generate.ps1
.\run.ps1
```

http://127.0.0.1:5100/

| Showcase | UI | API |
|---|---|---|
| Hub | :5100 | all three |
| Library | :5173 | :8080 |
| Student office | :5174 | :8081 |
| Event ticketing | :5175 | :8082 |

BESSER:

```powershell
cd besser
.\generate.ps1 student-office
cd ..
.\run-besser.ps1
```

## Tests

```powershell
.\tests\test-showcases.ps1
```

## MagicDraw

1. Open `metamodel/Biblioteka.mdzip` (or use the launcher).
2. **AdminGen → Generate AdminGen app**.
3. Redeploy: `plugin\deploy.ps1`.

## Course map

| | |
|---|---|
| Profile | `metamodel/` |
| Validation | `src/admingen/parser/ModelParser.java` |
| FreeMarker | `templates/` + `generate.ps1` |
| Plugin | `plugin/` |
| BESSER | `besser/` |
| Hand-written | `handwritten/{showcase}/` |
| Idea deck | `../project-idea/` |
