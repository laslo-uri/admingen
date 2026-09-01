# AdminGen: Dokumentacija projekta

> Kanonski tekst je [`DOCUMENTATION.md`](DOCUMENTATION.md) (EN). Ako se prevod razlikuje, važi engleska verzija.

**Predmet:** MBRS (Fakultet tehničkih nauka, Univerzitet u Novom Sadu), master studije, 1. semestar  
**Timski projekat:** Model-driven generator CRUD administrativnih aplikacija

## Sadržaj

1. [Motivacija i cilj](#1-motivacija-i-cilj)
2. [Obuhvat i struktura projekta](#2-obuhvat-i-struktura-projekta)
3. [Pipeline generisanja](#3-pipeline-generisanja)
4. [Organizacija direktorijuma (`team-project/`)](#4-organizacija-direktorijuma-team-project)
5. [UML profil: AdminGenProfile](#5-uml-profil-admingenprofile)
6. [Demonstracioni model: Biblioteka](#6-demonstracioni-model-biblioteka)
7. [Generator](#7-generator)
8. [Integracija generisanog i ručno pisanog koda](#8-integracija-generisanog-i-ručno-pisanog-koda)
9. [MagicDraw plugin](#9-magicdraw-plugin)
10. [Izvršavanje](#10-izvršavanje)
11. [Mapiranje stereotipa na generisani kod](#11-mapiranje-stereotipa-na-generisani-kod)
12. [Izvršene provere](#12-izvršene-provere)
13. [Okvir za usmenu odbranu](#13-okvir-za-usmenu-odbranu)
14. [Putanje i okruženje na tipičnom računaru](#14-putanje-i-okruženje-na-tipičnom-računaru)
15. [Artefakti za izmenu i artefakti koji se regenerišu](#15-artefakti-za-izmenu-i-artefakti-koji-se-regenerišu)
16. [BESSER / B-UML put](#16-besser--b-uml-put)

---

## 1. Motivacija i cilj

Ručna implementacija standardnih CRUD slojeva (entiteti, repozitorijumi, kontroleri i tabelarni korisnički interfejsi) je repetitivna i podložna greškama. AdminGen rešava taj problem izvođenjem kompletnog administrativnog steka iz domen modela.

Domen se može specifikovati na jedan od sledećih načina:

- kao **MagicDraw** UML model anotiran projektnim profilom `AdminGenProfile`;
- kao prenosiva **XML** instanca (`models/library.xml`, `student-office.xml`, `event-ticketing.xml`);
- kao **B-UML** model u BESSER-u (`besser/models/*.py`).

Iz međureprezentacije modela FreeMarker (lab) ili Jinja (BESSER) proizvode:

- Spring Boot backend (JPA, REST, H2);
- React i TypeScript frontend (Vite);
- SQL šemu i početne podatke.

Demonstracioni domen je biblioteka (**Biblioteka**), koja obuhvata Author, Book, Member, Loan i enumeraciju MembershipStatus.

```mermaid
flowchart LR
  M[UML / XML model] --> A[Analyzer + validate]
  A --> G[FreeMarker Generator]
  G --> B[Spring Boot API]
  G --> F[React Admin UI]
  G --> S[SQL schema]
```

---

## 2. Obuhvat i struktura projekta

| Komponenta | Lokacija |
|---|---|
| UML profil i Biblioteka `.mdzip` | `metamodel/` |
| XML demonstracioni modeli | `models/library.xml`, `student-office.xml`, `event-ticketing.xml` |
| B-UML modeli + Jinja generator | `besser/` |
| Pravila statičke validacije | `ModelParser.validate` / BESSER analyzer |
| Generator i FreeMarker šabloni | `src/admingen/`, `templates/` |
| Generisane aplikacije | `generated/{showcase}/`, `generated-besser/{showcase}/` |
| Ručna integracija | `handwritten/{showcase}/*Service` |
| MagicDraw plugin | `plugin/` (nakon deploy-a: MagicDraw `plugins/admingen`) |

Prezentacija ideje je u susednom direktorijumu `../project-idea/`. Assignment 1 (OCL) je poseban predmetni zadatak i nije deo ovog repozitorijuma.

```mermaid
flowchart TB
  ROOT((AdminGen))
  ROOT --> D3[Metamodel + Profile]
  ROOT --> D4[Biblioteka model]
  ROOT --> D5[FreeMarker generator]
  ROOT --> D6[Spring + React app]
  ROOT --> D7[LoanService rucno]
  ROOT --> D8[MagicDraw plugin]
```

---

## 3. Pipeline generisanja

Arhitektura obezbeđuje dva ulazna puta i jedinstveni pipeline generisanja.

```mermaid
flowchart TB
  subgraph INPUT["1. Ulaz"]
    MD["MagicDraw Biblioteka.mdzip + AdminGenProfile"]
    XML["Portable XML models/library.xml"]
  end

  subgraph ANALYSIS["2. Analiza"]
    OPENAPI["MagicDrawOpenApiAnalyzer to from-magicdraw.xml"]
    PARSER["ModelParser.parse"]
    VAL["ModelParser.validate static rules"]
    IM["admingen.model Model Entity Property Reference"]
  end

  subgraph GEN["3. Generisanje"]
    GENR["admingen.Generator"]
    FTL["FreeMarker templates"]
  end

  subgraph OUT["4. Izlaz generated/"]
    BE["backend Spring Boot 3 JPA REST H2"]
    FE["frontend React TypeScript Vite"]
    SQL["sql/schema.sql"]
  end

  MD --> OPENAPI --> PARSER
  XML --> PARSER
  PARSER --> VAL --> IM
  IM --> GENR
  FTL --> GENR
  GENR --> BE
  GENR --> FE
  GENR --> SQL
```

Obrazloženje dvostrukog ulaza:

```mermaid
flowchart LR
  subgraph SamePipeline["Isti FreeMarker pipeline"]
    direction TB
    V[validate] --> G[generate.ps1 / Generator]
  end

  MDUI[MagicDraw UI + plugin] -->|export XML| SamePipeline
  FILE[library.xml] --> SamePipeline
  SamePipeline --> APP[generated app]
```

Ovakva organizacija usklađena je sa laboratorijskom vežbom V2: UML profil predstavlja front-end DSL, dok FreeMarker realizuje generisanje koda. XML putanja omogućava kompajliranje i izvršavanje generatora nezavisno od MagicDraw biblioteka na classpath-u. Plugin eksportuje aktivni UML model u XML i poziva `generate.ps1`.

---

## 4. Organizacija direktorijuma (`team-project/`)

```mermaid
flowchart TB
  TP[team-project/]
  TP --> GENPS[generate.ps1]
  TP --> LIB[lib/ freemarker]
  TP --> META[metamodel/]
  TP --> MODELS[models/]
  TP --> SRC[src/admingen/]
  TP --> TPL[templates/]
  TP --> OUTG[generated/]
  TP --> PLG[plugin/]

  META --> MDZIP[Biblioteka.mdzip]
  META --> PROF[AdminGenProfile]
  MODELS --> EX[library.xml]
  SRC --> GENJ[Generator.java]
  SRC --> PAR[ModelParser.java]
  SRC --> MOD[model/]
  OUTG --> BE2[backend/]
  OUTG --> FE2[frontend/]
  OUTG --> SQL2[sql/]
  PLG --> ACT[AdminGen menu actions]
```

```
team-project/
├── generate.ps1
├── run.ps1                 tri API-ja + hub :5100
├── lib/                    freemarker JAR
├── metamodel/              specifikacije profila, Biblioteka.mdzip
├── models/                 library.xml, student-office.xml, event-ticketing.xml
├── src/admingen/           Generator, HubGenerator, parser, model
├── templates/              FreeMarker .ftl + frontend/static + hub/
├── handwritten/            ručni *Service
├── besser/                 B-UML + Jinja
├── generated/              showcase-i + generated/hub/
├── generated-besser/       BESSER izlaz
├── docs/                   DOCUMENTATION.md (EN / SR / HU)
├── tests/                  live API + tsc
└── plugin/                 MagicDraw plugin
```

---

## 5. UML profil: AdminGenProfile

Profil pridružuje generatoru orijentisane metapodatke standardnim UML klasifikatorima i property-jima.

| Stereotip | Primenjuje se na | Tagovi / uloga |
|---|---|---|
| Entity | Class | tableName, labelSr, labelEn, pluralLabel |
| PersistentProperty | Property | columnName, unique, nullable, length |
| Searchable | Property | uključivanje u filtere liste |
| DisplayName | Property | oznaka u tabelama i selekcionim kontrolama (tačno jedan po entitetu) |
| Enumeration | Enumeration | labelSr |
| ManyToOne | Property | fetchType, cascade, joinColumn |
| OneToMany | Property | mappedBy, fetchType, cascade |
| ManyToMany | Property | mappedBy, joinTable, fetchType |

```mermaid
classDiagram
  direction TB
  class Entity_stereotype {
    <<stereotype on Class>>
    tableName
    labelSr
    labelEn
    pluralLabel
  }
  class PersistentProperty {
    <<stereotype on Property>>
    columnName
    unique
    nullable
    length
  }
  class Searchable {
    <<marker>>
  }
  class DisplayName {
    <<marker>>
  }
  class Enumeration_stereotype {
    <<stereotype on Enumeration>>
    labelSr
  }
  class ManyToOne {
    <<stereotype>>
    fetchType
    cascade
    joinColumn
  }
  class OneToMany {
    <<stereotype>>
    mappedBy
    fetchType
  }
  class ManyToMany {
    <<stereotype>>
    mappedBy
    joinTable
  }
```

### Statičke provere pre generisanja

Potpuna OCL evaluacija se u okviru ovog timskog projekta ne izvršava unutar MagicDraw-a. Ekvivalentna ograničenja implementirana su u `ModelParser.validate`. Posebni OCL zadatak odnosi se na metamodel sa predavanja.

```mermaid
flowchart TD
  V[ModelParser.validate] --> R1[Tacno jedan DisplayName po Entity]
  V --> R2[Jedinstvena imena entiteta i tableName]
  V --> R3[OneToMany zahteva mappedBy]
  V --> R4[Owning ManyToMany zahteva joinTable]
  V --> R5[Tip property-ja je primitiv ili postojeci enum]
  R1 --> OK{Sve OK?}
  R2 --> OK
  R3 --> OK
  R4 --> OK
  R5 --> OK
  OK -->|da| GEN[Nastavi generisanje]
  OK -->|ne| ERR[IllegalStateException]
```

Dodatni opis stereotipa i ograničenja nalazi se u direktorijumu `metamodel/`.

---

## 6. Demonstracioni model: Biblioteka

### MagicDraw

Otvoriti `metamodel/Biblioteka.mdzip` u MagicDraw 17 (na laboratorijskim računarima tipično `mduml.exe` unutar instalacije MagicDraw 17).

- Paket **Biblioteka**: Author, Book, Member, Loan, MembershipStatus  
- Dijagram **Biblioteka Domain**  
- Profil **AdminGenProfile** primenjen na model  

### Relacije

```mermaid
erDiagram
  AUTHOR ||--o{ BOOK_AUTHOR : writes
  BOOK ||--o{ BOOK_AUTHOR : written_by
  BOOK ||--o{ LOAN : has
  MEMBER ||--o{ LOAN : borrows
  MEMBER }o--|| MEMBERSHIP_STATUS : status

  AUTHOR {
    string firstName
    string lastName
    int birthYear
  }
  BOOK {
    string title
    string isbn
    int publishedYear
    int pageCount
  }
  MEMBER {
    string cardNumber
    string fullName
    string email
  }
  LOAN {
    date loanDate
    date dueDate
    date returnDate
  }
  MEMBERSHIP_STATUS {
    string ACTIVE
    string EXPIRED
    string BANNED
  }
  BOOK_AUTHOR {
    long book_id
    long author_id
  }
```

```mermaid
classDiagram
  direction LR
  class Author {
    +String firstName
    +String lastName
    +Integer birthYear
  }
  class Book {
    +String title
    +String isbn
    +Integer publishedYear
    +Integer pageCount
  }
  class Member {
    +String cardNumber
    +String fullName
    +String email
    +MembershipStatus status
  }
  class Loan {
    +LocalDate loanDate
    +LocalDate dueDate
    +LocalDate returnDate
  }
  class MembershipStatus {
    <<enumeration>>
    ACTIVE
    EXPIRED
    BANNED
  }
  Author "n" -- "n" Book : authors books
  Book "1" -- "*" Loan : loans
  Member "1" -- "*" Loan : loans
  Member --> MembershipStatus : status
```

### Prenosiva XML reprezentacija

`models/library.xml` kodira isti Biblioteka sadržaj. `generate.ps1` bez argumenata generiše sva tri showcases-a.

---

## 7. Generator

### Pokretanje

```mermaid
flowchart LR
  subgraph CLI["Portable"]
    PS[generate.ps1] --> JC[javac]
    JC --> JV["java admingen.Generator"]
  end
  subgraph MD["MagicDraw"]
    MENU[AdminGen Generate] --> EXP[export XML]
    EXP --> PS2[generate.ps1]
  end
  JV --> OUT[generated/]
  PS2 --> OUT
```

| Ulazna tačka | Ponašanje |
|---|---|
| Terminal | `.\generate.ps1` kompajlira `src/` i izvršava `admingen.Generator` |
| MagicDraw | AdminGen → Generate eksportuje `models/from-magicdraw.xml`, zatim izvršava istu skriptu |

### Glavni Java tipovi

```mermaid
classDiagram
  direction TB
  class Generator {
    +main(args)
    +generate(model, templates, out)
  }
  class ModelParser {
    +parse(file) Model
    +validate(model)
  }
  class Model {
    +name
    +basePackage
    +entities
    +enumerations
  }
  class Entity
  class Property
  class Reference
  class Enumeration
  class ModelSource {
    <<interface>>
    +load() Model
  }
  class XmlModelSource
  class MagicDrawModelAnalyzer

  Generator --> ModelParser : uses
  Generator --> Model : consumes
  ModelParser --> Model : builds
  Model *-- Entity
  Model *-- Enumeration
  Entity *-- Property
  Entity *-- Reference
  ModelSource <|.. XmlModelSource
  ModelSource <|.. MagicDrawModelAnalyzer
  XmlModelSource --> ModelParser
```

### Šabloni

U direktorijumu `templates/` nalazi se oko 23 FreeMarker šablona.

Backend: `pom.ftl`, `application.ftl`, `application_properties.ftl`, `cors_config.ftl`, `rest_exception_handler.ftl`, `entity.ftl`, `enumeration.ftl`, `repository.ftl`, `service_abstract.ftl`, `service_concrete.ftl`, `controller.ftl`, `schema.ftl`, `data_sql.ftl`.

Frontend: `frontend/package.json.ftl`, zajedno sa Vite, TypeScript, HTML, aplikacionim omotačem, API klijentom, EntityPage i stilovima.

Generisani korisnički interfejs podržava operacije **lista, create i delete**. Ažuriranje je dostupno preko REST API-ja (`PUT`); React stranice ne sadrže formu za izmenu.

### Artefakti generisani po entitetu

```mermaid
flowchart LR
  E[Entity Book] --> JPA[Book.java]
  E --> REPO[BookRepository]
  E --> ABS[AbstractBookService]
  E --> SVC[BookService]
  E --> CTL[BookController]
  E --> UI[React EntityPage]
```

Zajednički artefakti obuhvataju Spring Boot aplikacionu klasu, CORS konfiguraciju, obradu izuzetaka, H2 podešavanja i SQL skripte.

---

## 8. Integracija generisanog i ručno pisanog koda

Generisana aplikacija gotovo uvek zahteva i dodatnu ručno napisanu logiku. Kada se model promeni i generisanje ponovi, ta ručna logika ne sme biti pregazena. To je standardna MBRS tema **integracije generisanog i ručno pisanog koda** (dve uobičajene strategije: zaštićene zone u istim datotekama, ili fizičko odvajanje datoteka).

AdminGen koristi **fizičko odvajanje** uz **kontrolisano nasleđivanje** (Template Method), a ne zaštićene zone:

1. `Abstract{Entity}Service` se uvek regeneriše (uključujući tačke proširenja tipa `beforeSave`).  
2. Konkretni `{Entity}Service` se kreira **samo ako već ne postoji**, tako da prilagođena logika preživi regeneraciju.  
3. Demonstraciono pravilo u `LoanService`: odbij perzistenciju kada je `dueDate` pre `loanDate`.

```mermaid
classDiagram
  direction TB
  class AbstractLoanService {
    <<generated always overwritten>>
    #beforeSave(Loan)
    +save(Loan)
  }
  class LoanService {
    <<hand-written kept on regen>>
    #beforeSave(Loan)
  }
  AbstractLoanService <|-- LoanService
```

```mermaid
sequenceDiagram
  participant Gen as Generator
  participant Abs as AbstractLoanService.java
  participant Conc as LoanService.java
  Gen->>Abs: always write / overwrite
  alt file does not exist
    Gen->>Conc: write stub from service_concrete.ftl
  else file already exists
    Gen-->>Conc: KEEP (hand-written)
  end
  Note over Conc: Demo: beforeSave validates dueDate
```

Lokacija: `generated/backend/src/main/java/com/ftn/library/service/LoanService.java`

Naknadno izvršavanje `generate.ps1` prijavljuje zadržavanje konkretnog servisa, na primer `kept ... LoanService.java (hand-written / already present)`.

---

## 9. MagicDraw plugin

Izvorni kod nalazi se u `plugin/`. Posle `deploy.ps1`, plugin se instalira u MagicDraw direktorijum `plugins/admingen`.  
Promenljiva okruženja `ADMINGEN_HOME` mora ukazivati na direktorijum `team-project`, kako bi Generate mogao da pronađe šablone i `generate.ps1`.

### Meni AdminGen

```mermaid
flowchart TB
  AG[AdminGen menu]
  AG --> C[Create Demo Biblioteka Model]
  AG --> S[Show Class Diagram]
  AG --> G[Generate AdminGen app]

  C --> MDZIP[Save metamodel/*.mdzip]
  S --> DIAG[Biblioteka Domain diagram]
  G --> XML[models/from-magicdraw.xml]
  XML --> PS[generate.ps1]
  PS --> APP[generated/]
```

| Akcija | Efekat |
|---|---|
| Create Demo Biblioteka Model | Kreira profil i Biblioteka sadržaj i snima `.mdzip` |
| Show Class Diagram | Ponovo gradi dijagram **Biblioteka Domain** |
| Generate AdminGen app | Eksportuje XML i pokreće generisanje |

### Klase plugina

```mermaid
flowchart LR
  AdminGenPlugin --> MainMenuConfigurator
  AdminGenPlugin --> CreateDemoModelAction
  AdminGenPlugin --> ShowClassDiagramAction
  AdminGenPlugin --> AdminGenGenerateAction
  AdminGenGenerateAction --> MagicDrawOpenApiAnalyzer
  AdminGenGenerateAction --> generate_ps1[generate.ps1]
```

### Skripte za deploy

```powershell
cd plugin
.\deploy.ps1                 # instalacija plugina u MagicDraw; zatim restart MagicDraw-a
.\make-nice-diagram.ps1      # ponovna izgradnja Biblioteka.mdzip i dijagrama
```

Ukoliko MagicDraw tokom skriptovanog izvršavanja prikaže dijalog licence ili saglasnosti, potvrditi sa Agree / OK.

---

## 10. Izvršavanje

### Potrebni alati

| Alat | Namena |
|---|---|
| JDK 17+ (u ovom projektu za generisanje korišćen JDK 21) | `generate.ps1`, Spring Boot |
| Maven 3.9+ | backend (`mvn` na PATH-u ili lokalna Maven instalacija) |
| Node.js i npm | frontend |
| MagicDraw 17.0.3 | laboratorijski alat za modelovanje (tipičan naziv foldera: `MagicDraw1703`) |
| Akademska licenca | MagicDraw academic licence key (lokacija zavisi od računara) |

Postaviti `ADMINGEN_HOME` na apsolutnu putanju ovog `team-project` foldera, kako bi MagicDraw plugin razrešio `generate.ps1` (to takođe konfiguriše `plugin/deploy.ps1`).

### Tipičan redosled izvršavanja

```powershell
.\generate.ps1
.\run.ps1
```

Otvori **http://127.0.0.1:5100/**. Tabovi: Library, Student Office, Event Ticketing. Jezik EN/SR, tamna tema podrazumevano.

| Površina | URL |
|---|---|
| Hub | http://127.0.0.1:5100/ |
| Library API | :8080 |
| Student office API | :8081 |
| Event ticketing API | :8082 |

### B) Izvršavanje iz MagicDraw-a

```mermaid
flowchart TD
  A[Start MagicDraw] --> B[Open Biblioteka.mdzip]
  B --> C[Open Biblioteka Domain]
  C --> D[AdminGen Generate]
  D --> E[Run backend + frontend]
```

### C) Ponovna izgradnja modela unutar MagicDraw-a

```mermaid
flowchart TD
  N[File New Project] --> C[AdminGen Create Demo Biblioteka Model]
  C --> S[Optional Show Class Diagram]
  S --> G[AdminGen Generate]
```

---

## 11. Mapiranje stereotipa na generisani kod

```mermaid
flowchart LR
  subgraph Model
    Ent[Entity stereotype]
    Prop[PersistentProperty]
    Search[Searchable]
    Disp[DisplayName]
    Rel[ManyToOne / ManyToMany]
    Enum[MembershipStatus]
  end
  subgraph Code
    JPA[JPA entity + column]
    Filter[List filters]
    Label[UI labels / selects]
    Assoc[FK / join table + dropdown]
    JavaEnum[Java enum + combo]
  end
  Ent --> JPA
  Prop --> JPA
  Search --> Filter
  Disp --> Label
  Rel --> Assoc
  Enum --> JavaEnum
```

| Element modela | Generisani artefakt |
|---|---|
| Entity Book | Book.java, repozitorijum, servisi, kontroler |
| PersistentProperty title | kolona i polje forme |
| Searchable | filter na listi |
| DisplayName | oznaka u tabelama i selekcionim kontrolama |
| ManyToOne book na Loan | strani ključ i dropdown |
| ManyToMany Author-Book | join tabela `book_author` |
| MembershipStatus | Java enumeracija i combo box |

---

## 12. Izvršene provere

Ponovo pokrenuto 1. septembra 2026:

- `.\generate.ps1` je generisao sva tri FreeMarker showcases-a; konkretni servisi su `kept`.  
- `besser\generate.py all` je generisao sva tri BESSER showcases-a.  
- `mvn -DskipTests compile` je prošao za svih šest backend-ova.  
- `.\tests\test-showcases.ps1`: **58 passed, 0 failed**.  
- Hub (`generated/hub/`, `:5100`) pravi `generate.ps1`, pokreće `run.ps1`.  
- Live REST provera BESSER studentske službe na `:8081`.  
- MagicDraw plugin je pod `plugins/admingen`; `Biblioteka.mdzip` se otvara sa profilom.

---

## 13. Okvir za usmenu odbranu

Preporučeni redosled demonstracije:

```mermaid
flowchart LR
  D1[1. Show MD model] --> D2[2. generate.ps1]
  D2 --> D3[3. LoanService rucno]
  D3 --> D4[4. run.ps1 + hub :5100]
  D4 --> D5[5. Opciono BESSER]
```

| Pitanje | Sažet odgovor |
|---|---|
| Šta čini DSL? | UML profil AdminGenProfile ili B-UML klasni model |
| Gde je definisana statička semantika? | OCL zadatak i `ModelParser.validate` / BESSER analyzer |
| Kako se generiše kod? | FreeMarker (vežbe) ili Jinja (BESSER) nad istim međumodelom |
| Kako se čuvaju ručne izmene? | Abstract service se regeneriše; konkretni service se zadržava |
| Zašto XML, MagicDraw i BESSER? | Isti generator; MagicDraw je lab front-end; BESSER odgovara na mejl; XML radi offline |
| Da li je generator nezavisan od domena? | Da: samo se menja model (biblioteka / služba / događaji) |

---

## 14. Putanje i okruženje na tipičnom računaru

| Stavka | Lokacija |
|---|---|
| Timski projekat | ovaj `team-project/` direktorijum |
| MagicDraw | instalacija MagicDraw 17 na hostu (na lab računarima često `MagicDraw1703`) |
| Deploy-ovani plugin | `<MagicDraw>/plugins/admingen` (nakon `deploy.ps1`) |
| `ADMINGEN_HOME` | apsolutna putanja do `team-project` (neophodno za MagicDraw Generate) |
| Maven | Maven 3.9+ sa `mvn` na PATH-u |
| JDK za generisanje | JDK 17+ (u projektu korišćen Temurin 21) |
| JDK za MagicDraw | ugrađeni MagicDraw JRE / Java 8 |

---

## 15. Artefakti za izmenu i artefakti koji se regenerišu

```mermaid
flowchart LR
  subgraph EditOK[Slobodno menjati]
    XML2[library.xml]
    FTL2[templates ftl files]
    SRC2[src/admingen]
    SVC2[concrete Service.java]
    MD2[Biblioteka.mdzip via UI]
  end
  subgraph Dont[Overwrite na generate]
    ENT[generated entities]
    CTL2[controllers]
    ABS2[Abstract Service]
    FE3[most frontend files]
  end
```

Bezbedno je menjati: model XML, FreeMarker šablone, izvornike generatora, konkretne `*Service.java` klase i MagicDraw projekat preko interfejsa za modelovanje.

Većinu sadržaja u `generated/` i `generated-besser/` ne treba ručno menjati. Izuzetak su konkretne service klase iz `handwritten/` (npr. `LoanService`).

---

## 16. BESSER / B-UML put

BESSER nema Spring Boot admin generator, pa AdminGen donosi svoj (`GeneratorInterface` + Jinja). Tri modela: biblioteka, studentska služba, prodaja karata.

```powershell
cd besser
.\generate.ps1 student-office
```

Izlaz: `generated-besser/student-office/`. Detalji: [`besser/README.md`](besser/README.md).
