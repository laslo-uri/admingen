# AdminGen

MBRS timski projekat - generator CRUD admin aplikacija iz UML/XML/B-UML modela.

Duža verzija: [`DOCUMENTATION.sr.md`](DOCUMENTATION.sr.md)  
Dosije: [`dossier.html`](dossier.html)  
Demo: [`DEMO.md`](DEMO.md)  
Engleski (kanonski): [`../README.md`](../README.md) | Madžarski: [`README.hu.md`](README.hu.md)

## Ideja

Modeluješ domen AdminGenProfile-om (ili B-UML u BESSER-u), pa generator da Spring Boot + React + SQL. Tri ulaza: MagicDraw, XML, BESSER. Tri studije slučaja (biblioteka, studentska služba, događaji) pokazuju da je generator domenski nezavisan.

## Demo prozor

```powershell
.\AdminGen.bat
```

Eclipse (plugin + Library), BESSER u Warpu (1–3 modela), pa Postman. Student office je uključen podrazumevano.

## Brzi start (API)

```powershell
.\generate.ps1
.\run.ps1
```

Otvori **http://127.0.0.1:5100/** (Library | Student Office | Event Ticketing). Tamna tema je podrazumevana; jezik EN / SR.

Treba JDK 17+ i Maven 3.9+. Izlaz: `generated/{showcase}/` i `generated/hub/`.

## BESSER (B-UML)

```powershell
cd besser
.\generate.ps1 student-office
```

Izlaz: `generated-besser/`. Detalji: [`besser/README.md`](besser/README.md).

## Testovi

```powershell
.\tests\test-showcases.ps1
```

Poslednji run: **58 passed, 0 failed**.

## MagicDraw

1. Pokreni MagicDraw 17 (`mduml.exe`)  
2. Otvori `metamodel\Biblioteka.mdzip`  
3. **AdminGen → Generate AdminGen app**

## Arhitektura

```mermaid
flowchart TB
  XML[models/*.xml]
  MD[MagicDraw]
  BUML[BESSER B-UML]
  XML --> P[AdminGen model]
  MD --> P
  BUML --> P
  P --> G[FreeMarker ili Jinja]
  G --> BE[Spring Boot]
  G --> FE[React]
```

## Generisani i ručno pisani kod

- `Abstract{Entity}Service` se uvek regeneriše.  
- Konkretni `{Entity}Service` ostaje (`handwritten/{showcase}/`).  
- Primeri: `LoanService`, `EnrollmentService`, `TicketService`.

## Raspored

| Putanja | Sadržaj |
|---|---|
| `models/` | XML modeli |
| `besser/` | B-UML + Jinja |
| `handwritten/` | ručni *Service |
| `generated/` | FreeMarker izlaz |
| `generated-besser/` | BESSER izlaz |
