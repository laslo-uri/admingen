# AdminGen

Faculty of Technical Sciences, University of Novi Sad  
**MBRS** (Metodologije brzog razvoja softvera), Master, semester 1  
**Team:** Laslo Uri (E2-163/2023), Denis Dautović (E2-166/2023)

Model-driven generator of CRUD admin applications. One intermediate model, three
inputs (MagicDraw, XML, BESSER / B-UML), two template engines (FreeMarker, Jinja),
three case-study domains (library, student office, event ticketing).

The deliverable is the **generator**, not a hand-built domain app. Hand-written
logic is one `beforeSave` hook per showcase (Generation Gap).

## Layout

```text
.
├── README.md
├── LICENSE
├── project-idea/       7-slide idea deck
└── team-project/       generator, plugin, tests, demo window
```

| Folder | Contents |
|---|---|
| [`project-idea/`](project-idea/) | Idea presentation |
| [`team-project/`](team-project/) | AdminGen source |

## Demo

```powershell
cd team-project
.\AdminGen.bat
```

Three buttons: **Eclipse** (plugin + Library Java), **BESSER (Warp) + Postman** (check 1–3 models), **About**.

APIs (if they are not already up):

```powershell
cd team-project
.\generate.ps1
.\run.ps1
```

Open **http://127.0.0.1:5100/** (Library, Student office, Event ticketing).

Needs **JDK 17+**, **Maven 3.9+**, and **Node.js**. BESSER also needs **Python 3**.  
Generated apps (`generated/`, `generated-besser/`) are not in git.

How to walk the demo: [`team-project/docs/DEMO.md`](team-project/docs/DEMO.md)  
BESSER, tests, MagicDraw: [`team-project/README.md`](team-project/README.md)  
Full write-up: [`team-project/docs/DOCUMENTATION.md`](team-project/docs/DOCUMENTATION.md)  
Dossier (SR): [`team-project/docs/dossier.html`](team-project/docs/dossier.html)  
License: [MIT](LICENSE).
