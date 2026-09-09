# AdminGen on BESSER

Same generator, different modeling front-end. MagicDraw uses a UML profile; here the
input is a **B-UML** class model built with the BESSER Python API (the path from the
guest lecture and the supervisor email).

```text
B-UML DomainModel  ->  analyzer  ->  AdminGen model  ->  Jinja  ->  Spring Boot + React
                                              \->  XML  ->  existing FreeMarker generator
```

The three showcase models prove the generator is domain-independent:

| Showcase | B-UML file | Why this model |
|---|---|---|
| Library | `models/library.py` | same demo as MagicDraw / XML |
| Student office | `models/student_office.py` | "if you modeled a student office in BESSER..." |
| Event ticketing | `models/event_ticketing.py` | original project-idea domain |

Hand-written integration is still one function per showcase (`handwritten/{slug}/`).

## Run

From the demo window (`.\AdminGen.bat` in `team-project/`): check the models, press **BESSER (Warp) + Postman**. Warp runs this same script.

```powershell
cd besser
.\generate.ps1
# or one model:
.\generate.ps1 student-office

cd ..\generated-besser\student-office\backend
mvn spring-boot:run
```

API: `http://127.0.0.1:8081/api/…` (library `:8080`, event-ticketing `:8082`). Same ports as `generate.ps1` / `run.ps1`.  
Postman: `generated-besser/{showcase}/postman/{showcase}.postman_collection.json`.

First run creates `.venv` and installs `besser` from `requirements.txt`.

```powershell
# only export AdminGen XML (bridge to FreeMarker)
.\generate.ps1 library --Backend xml
```

## Layout

| Path | Role |
|---|---|
| `models/*.py` | B-UML class models + AdminGen profile (tags B-UML does not carry) |
| `admingen_besser/analyzer.py` | B-UML -> intermediate AdminGen model |
| `admingen_besser/generator.py` | `GeneratorInterface` (BESSER extension point) |
| `admingen_besser/templates/` | Jinja M2T templates |
| `admingen_besser/xml_writer.py` | optional bridge to `models/*.xml` |
| `../templates/frontend/static/` | shared React files (same as FreeMarker) |
| `../generated-besser/` | output |

BESSER has no Spring Boot admin generator, so we wrote one: inherit `GeneratorInterface`,
walk the B-UML class model, render Jinja. Swap the model (library / student office /
events) and the same generator produces a different CRUD app.
