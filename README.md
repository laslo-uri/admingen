<p align="center">
  <img src="team-project/docs/images/logo.png" alt="AdminGen" width="96" height="96">
</p>

<h1 align="center">AdminGen</h1>

<p align="center">
  Faculty of Technical Sciences, University of Novi Sad<br>
  <strong>MBRS</strong> · Master, semester 1 · 2025/2026<br>
  Laslo Uri (E2-163/2023) · Denis Dautović (E2-166/2023)
</p>

Model-driven generator of CRUD administration applications. One intermediate
model, three inputs (MagicDraw, XML, BESSER / B-UML), two template engines
(FreeMarker, Jinja), three showcases (library, student office, event ticketing).

The product is the **generator**. Hand-written logic is one `beforeSave` per
showcase (Generation Gap).

<p align="center">
  <img src="team-project/docs/images/desktop-eclipse.png" alt="AdminGen desktop, Eclipse page" width="720">
</p>
<p align="center"><em>Desktop launcher — Eclipse page. MagicDraw holds the model. Eclipse holds the plugin source.</em></p>

<p align="center">
  <img src="team-project/docs/images/desktop-besser.png" alt="AdminGen desktop, BESSER page" width="720">
</p>
<p align="center"><em>BESSER page — check models, Generate writes Spring Boot and React.</em></p>

<p align="center">
  <img src="team-project/docs/images/ui-student-office-students.png" alt="Generated Student office Students view" width="720">
</p>
<p align="center"><em>Generated React UI — Student office, Students. Same chrome for Library and Event Ticketing.</em></p>

```text
.
├── README.md
├── LICENSE
├── project-idea/     idea presentation
└── team-project/     generator, plugin, tests, launcher
```

## Run

```powershell
cd team-project
.\AdminGen.bat
```

```powershell
cd team-project
.\generate.ps1
.\run.ps1
```

Hub: http://127.0.0.1:5100/

Requires JDK 17+, Maven 3.9+, Node.js. BESSER also needs Python 3.
`generated/` and `generated-besser/` are not committed.

| Document | |
|---|---|
| [team-project/README.md](team-project/README.md) | How to generate, test, and open MagicDraw |
| [Documentation (EN)](team-project/docs/DOCUMENTATION.md) | Full write-up |
| [Dokumentacija (SR)](team-project/docs/DOCUMENTATION.sr.md) | Srpski |
| [Dokumentáció (HU)](team-project/docs/DOCUMENTATION.hu.md) | Magyar |
| [AdminGen-en.pdf](team-project/docs/AdminGen-en.pdf) | Print dossier (EN) |
| [AdminGen-sr.pdf](team-project/docs/AdminGen-sr.pdf) | Tehnički dosije (SR) |
| [AdminGen-hu.pdf](team-project/docs/AdminGen-hu.pdf) | Nyomtatott dosszié (HU) |
| [LICENSE](LICENSE) | MIT |
