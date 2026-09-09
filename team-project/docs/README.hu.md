# AdminGen

MBRS csapatprojekt - CRUD admin generátor UML/XML/B-UML modellből.

Hosszabb leírás: [`DOCUMENTATION.hu.md`](DOCUMENTATION.hu.md)  
Dosszié (szerb): [`dossier.html`](dossier.html)  
Demo: [`DEMO.md`](DEMO.md)  
Angol (kanonikus): [`../README.md`](../README.md) | Szerb: [`README.sr.md`](README.sr.md)

## Ötlet

Domain modellezés AdminGenProfile-lal (vagy B-UML-lel BESSER-ben), majd Spring Boot + React + SQL. Három bemenet: MagicDraw, XML, BESSER. Három esettanulmány (könyvtár, hallgatói ügyintézés, események) mutatja, hogy a generátor domain-független.

## Demo ablak

```powershell
.\AdminGen.bat
```

Eclipse (plugin + Library), BESSER Warpban (1–3 modell), majd Postman. A student office alapból be van kapcsolva.

## Gyors start (API)

```powershell
.\generate.ps1
.\run.ps1
```

Nyisd: **http://127.0.0.1:5100/** (Library | Student Office | Event Ticketing). Alapértelmezett a sötét téma; nyelv EN / SR.

JDK 17+ és Maven 3.9+ kell. Kimenet: `generated/{showcase}/` és `generated/hub/`.

## BESSER (B-UML)

```powershell
cd besser
.\generate.ps1 student-office
```

Kimenet: `generated-besser/`. Részletek: [`besser/README.md`](besser/README.md).

## Tesztek

```powershell
.\tests\test-showcases.ps1
```

Utolsó futtatás: **58 passed, 0 failed**.

## MagicDraw

1. MagicDraw 17 (`mduml.exe`)  
2. `metamodel\Biblioteka.mdzip`  
3. **AdminGen → Generate AdminGen app**

## Architektúra

```mermaid
flowchart TB
  XML[models/*.xml]
  MD[MagicDraw]
  BUML[BESSER B-UML]
  XML --> P[AdminGen modell]
  MD --> P
  BUML --> P
  P --> G[FreeMarker vagy Jinja]
  G --> BE[Spring Boot]
  G --> FE[React]
```

## Generált és kézzel írt kód

- `Abstract{Entity}Service` mindig újragenerálódik.  
- A konkrét `{Entity}Service` megmarad (`handwritten/{showcase}/`).  
- Példák: `LoanService`, `EnrollmentService`, `TicketService`.
