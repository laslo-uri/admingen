# MBRS — Ideja za timski projekat

> Predaja: **`AdminGen-project-idea.pptx`** (7 slajdova).  
> Regeneracija PPT: `python build_pptx.py`.  
> Implementacija: `../team-project/` (generator + generated app).

---

## 1. Naslov

**AdminGen — model-driven generator full-stack CRUD administracije**
(MagicDraw UML model + Eclipse/MagicDraw plugin sa FreeMarker generatorom)

## 2. Domen i motivacija

Predmet MBRS se bavi brzim razvojem: modeli koje mašina može da pročita, pa generator umesto
ručnog prepisivanja istih slojeva. Timski projekat zato nije „aplikacija biblioteke“ ili „sistem
karata“, nego **jezik + generator**. Domen (biblioteka, služba, događaji) je samo studija slučaja
kojima se dokazuje da je generator nezavisan od posla.

Administrativne (back-office) aplikacije — evidencije, šifarnici, CRUD pregledi sa pretragom i
vezama među entitetima — čine veliki deo poslovnog softvera i pišu se uvek po istoj šemi. Ideja
projekta: poslovni model se crta kao UML dijagram klasa sa stereotipima (laki DSL preko UML
profila), analyzer ga proveri, a šabloni (FreeMarker na vežbama, Jinja na BESSER putu) daju
odmah pokretljivu aplikaciju (backend + frontend). Ručno ostaje samo ono što se u modelu ne
može reći — jedna mala funkcija uz generisani servis, kako predavanja o integraciji koda traže.

## 3. Skica metamodela (UML profil — ključni koncepti)

Profil `AdminGenProfile` nad UML dijagramom klasa:

| Stereotip | Primenjuje se na | Tag definicije (izbor) |
|---|---|---|
| `«Entity»` | Class | `tableName`, `labelSr/labelEn`, `pluralLabel` |
| `«PersistentProperty»` | Property | `columnName`, `unique`, `nullable`, `length` |
| `«Searchable»` | Property | uključuje atribut u pretragu/filtere liste |
| `«DisplayName»` | Property | atribut koji predstavlja entitet u padajućim listama |
| `«Enumeration»` | Enumeration | generiše se kao Java enum + combo box na UI |
| `«OneToMany»` / `«ManyToOne»` / `«ManyToMany»` | Association end | `fetchType`, `cascade` |
| `«CrudPermissions»` | Class | koje operacije (C/R/U/D) su dozvoljene po ulozi |

Statička semantika profila proverava se OCL pravilima (npr. svaki `«Entity»` ima tačno jedan
`«DisplayName»`; `«Searchable»` samo na perzistentnim atributima) — nadovezuje se na Assignment 1.

## 4. Šta se generiše

Iz jednog modela generator proizvodi:

- **Backend (Spring Boot):** JPA entitete, Spring Data repozitorijume, servisni sloj, REST
  kontrolere (CRUD + paginacija + pretraga po `«Searchable»` poljima), DTO klase i mapere,
  `application.properties` i SQL šemu (Liquibase changelog).
- **Frontend (React + TypeScript):** tabelarni pregled po entitetu (paginacija, sortiranje,
  filteri), forme za kreiranje/izmenu sa validacijom iz modela (`nullable`, `length`), padajuće
  liste za `«ManyToOne»` veze (prikaz preko `«DisplayName»`), navigacioni meni po entitetima.
- **Integracija ručno pisanog koda** (tema P06): zaštićeni regioni / bazne i izvedene klase, tako
  da regeneracija ne gazi ručne izmene.

## 5. Tehnološki stek

- **Modelovanje:** MagicDraw (UML dijagram klasa + profil `AdminGenProfile`), OCL za validaciju modela
- **Plugin:** Java, MagicDraw OpenAPI (Eclipse projekat kao na vežbama V2), analiza modela po uzoru
  na `ModelAnalyzer` iz primera
- **Generator:** FreeMarker šabloni (`.ftl`) po artefaktu (entitet, repozitorijum, kontroler,
  React komponenta...)
- **Ciljne tehnologije generisanog koda:** Spring Boot 3 (Java 17), Spring Data JPA, PostgreSQL/H2,
  React 18 + TypeScript + Vite

## 6. Nacrt PPT prezentacije (7 slajdova)

1. **Naslov i tim** — naziv projekta, članovi tima, predmet/školska godina.
2. **Problem i motivacija** — repetitivnost CRUD administracije; zašto MDE pristup.
3. **Pregled rešenja** — pipeline slika: MagicDraw model → plugin (analiza + validacija) →
   FreeMarker → generisana aplikacija.
4. **Metamodel / UML profil** — dijagram profila sa stereotipima i tag definicijama; primer OCL
   pravila statičke semantike.
5. **Šta se generiše** — spisak artefakata (backend, frontend, šema baze) + primer šablona i
   generisanog koda jedan-pored-drugog.
6. **Demo scenario** — mali model (npr. Biblioteka: Knjiga, Autor, Član, Pozajmica) i screenshot
   generisane aplikacije.
7. **Plan rada i podela zadataka** — faze (profil → analiza → šabloni backend → šabloni frontend →
   integracija ručnog koda), ko šta radi, rizici.

*(Po potrebi 8. slajd: pitanja / diskusija.)*

## 7. Zašto je ideja odbranjiva

- Tačno prati arhitekturu sa vežbi (MagicDraw plugin + FreeMarker) — nema tehnološkog rizika.
- Jasna veza sa svim temama kursa: metamodel/profil (P02, P04), OCL (P03), generisanje koda (P05),
  integracija generisanog i ručnog koda (P06).
- Obim se lako skalira: minimalna verzija = backend CRUD; proširenja = frontend, permisije,
  Liquibase, pretraga.
