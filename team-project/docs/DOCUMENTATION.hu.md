# AdminGen: Projektdokumentáció

> A kanonikus szöveg: [`DOCUMENTATION.md`](DOCUMENTATION.md) (EN). Eltérés esetén az angol a mérvadó.

**Tárgy:** MBRS (Műszaki Tudományok Kara, Újvidéki Egyetem), mesterképzés, 1. félév  
**Csapatprojekt:** Modelvezérelt generátor CRUD adminisztrációs alkalmazásokhoz

## Tartalomjegyzék

1. [Motiváció és cél](#1-motiváció-és-cél)
2. [A projekt hatóköre és szerkezete](#2-a-projekt-hatóköre-és-szerkezete)
3. [Generálási pipeline](#3-generálási-pipeline)
4. [Könyvtárszerkezet (`team-project/`)](#4-könyvtárszerkezet-team-project)
5. [UML profil: AdminGenProfile](#5-uml-profil-admingenprofile)
6. [Demonstrációs modell: Biblioteka](#6-demonstrációs-modell-biblioteka)
7. [Generátor](#7-generátor)
8. [A generált és a kézzel írt kód integrációja](#8-a-generált-és-a-kézzel-írt-kód-integrációja)
9. [MagicDraw plugin](#9-magicdraw-plugin)
10. [Futtatás](#10-futtatás)
11. [Sztereotípiák leképezése a generált kódra](#11-sztereotípiák-leképezése-a-generált-kódra)
12. [Elvégzett ellenőrzések](#12-elvégzett-ellenőrzések)
13. [Vázlat a szóbeli vizsgához](#13-vázlat-a-szóbeli-vizsgához)
14. [Útvonalak és környezet tipikus gépen](#14-útvonalak-és-környezet-tipikus-gépen)
15. [Szerkeszthető és újragenerált artefaktumok](#15-szerkeszthető-és-újragenerált-artefaktumok)
16. [BESSER / B-UML út](#16-besser--b-uml-út)

---

## 1. Motiváció és cél

A szokásos CRUD rétegek (entitások, repository-k, controllerek és táblázatos felhasználói felületek) kézi megvalósítása ismétlődő és hibára hajlamos. Az AdminGen ezt úgy oldja meg, hogy a teljes adminisztrációs stacket egy domain modellből vezeti le.

A domain a következő három formában adható meg:

- **MagicDraw** UML modellként, a projekt `AdminGenProfile` profiljával annotálva, vagy
- hordozható **XML** példányként (`models/library.xml`, `student-office.xml`, `event-ticketing.xml`);
- **B-UML** modellként BESSER-ben (`besser/models/*.py`).

A köztes modellreprezentációból FreeMarker (lab) vagy Jinja (BESSER) állítja elő:

- Spring Boot backendet (JPA, REST, H2);
- React és TypeScript frontendot (Vite);
- SQL sémát és kezdeti adatokat.

A demonstrációs domain egy könyvtár (**Biblioteka**), amely Author, Book, Member, Loan elemeket, valamint a MembershipStatus enumerációt tartalmazza.

```mermaid
flowchart LR
  M[UML / XML model] --> A[Analyzer + validate]
  A --> G[FreeMarker Generator]
  G --> B[Spring Boot API]
  G --> F[React Admin UI]
  G --> S[SQL schema]
```

---

## 2. A projekt hatóköre és szerkezete

| Komponens | Helyszín |
|---|---|
| UML profil és Biblioteka `.mdzip` | `metamodel/` |
| XML demonstrációs modellek | `models/library.xml`, `student-office.xml`, `event-ticketing.xml` |
| B-UML + Jinja | `besser/` |
| Statikus validációs szabályok | `ModelParser.validate` |
| Generátor és FreeMarker sablonok | `src/admingen/`, `templates/` |
| Generált alkalmazás | `generated/` |
| Kézzel írt Loan szabály (kódintegráció) | `LoanService` |
| MagicDraw plugin | `plugin/` (telepítés után: MagicDraw `plugins/admingen`) |

A projektötlet prezentáció a szomszédos `../project-idea/` könyvtárban van. Az 1. feladat (OCL) külön tárgyi házi, nem része ennek a repónak.

```mermaid
flowchart TB
  ROOT((AdminGen))
  ROOT --> D3[Metamodel + Profile]
  ROOT --> D4[Biblioteka model]
  ROOT --> D5[FreeMarker generator]
  ROOT --> D6[Spring + React app]
  ROOT --> D7[LoanService kezzel irt]
  ROOT --> D8[MagicDraw plugin]
```

---

## 3. Generálási pipeline

Az architektúra három bemeneti útvonalat (MagicDraw, XML, B-UML) és egy köztes AdminGen modellt biztosít.

```mermaid
flowchart TB
  subgraph INPUT["1. Bemenet"]
    MD["MagicDraw Biblioteka.mdzip + AdminGenProfile"]
    XML["Portable XML models/*.xml"]
    BUML["BESSER B-UML besser/models/*.py"]
  end

  subgraph ANALYSIS["2. Elemzes"]
    OPENAPI["MagicDrawOpenApiAnalyzer to from-magicdraw.xml"]
    PARSER["ModelParser.parse"]
    VAL["ModelParser.validate static rules"]
    IM["admingen.model Model Entity Property Reference"]
  end

  subgraph GEN["3. Generálás"]
    GENR["admingen.Generator"]
    FTL["FreeMarker templates"]
  end

  subgraph OUT["4. Kimenet generated/"]
    BE["backend Spring Boot 3 JPA REST H2"]
    FE["frontend React TypeScript Vite"]
    SQL["sql/schema.sql"]
  end

  MD --> OPENAPI --> PARSER
  XML --> PARSER
  BUML --> PARSER
  PARSER --> VAL --> IM
  IM --> GENR
  FTL --> GENR
  GENR --> BE
  GENR --> FE
  GENR --> SQL
```

A kettős bemenet indoklása:

```mermaid
flowchart LR
  subgraph SamePipeline["Ugyanaz a FreeMarker pipeline"]
    direction TB
    V[validate] --> G[generate.ps1 / Generator]
  end

  MDUI[MagicDraw UI + plugin] -->|export XML| SamePipeline
  FILE[library.xml] --> SamePipeline
  SamePipeline --> APP[generated app]
```

Ez a felépítés összhangban van a V2 laboratóriumi gyakorlattal: az UML profil a front-end DSL-t alkotja, a FreeMarker pedig a kódgenerálást valósítja meg. Az XML útvonal lehetővé teszi, hogy a generátor MagicDraw könyvtárak nélkül is lefordítható és futtatható legyen. A plugin az aktív UML modellt XML-be exportálja, majd meghívja a `generate.ps1`-et.

---

## 4. Könyvtárszerkezet (`team-project/`)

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
├── lib/                    freemarker JAR
├── metamodel/              profilspecifikációk, Biblioteka.mdzip
├── models/                 library.xml
├── src/admingen/           Generator, parser, model
├── templates/              FreeMarker .ftl
├── generated/              Spring + React + SQL
└── plugin/       MagicDraw plugin
```

---

## 5. UML profil: AdminGenProfile

A profil generátor-orientált metadatokat rendel a szokásos UML osztályozókhoz és property-khez.

| Sztereotípia | Alkalmazás | Tag-ek / szerep |
|---|---|---|
| Entity | Class | tableName, labelSr, labelEn, pluralLabel |
| PersistentProperty | Property | columnName, unique, nullable, length |
| Searchable | Property | megjelenés a listaszűrőkben |
| DisplayName | Property | címke táblákban és választóvezérlőkben (pontosan egy entitásonként) |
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

### Statikus ellenőrzések generálás előtt

A teljes OCL-kiértékelés ebben a csapatprojektben nem fut MagicDraw-ban. Az egyenértékű megszorítások a `ModelParser.validate`-ben vannak megvalósítva. A külön OCL feladat az előadás metamodelljét fedi le.

```mermaid
flowchart TD
  V[ModelParser.validate] --> R1[Pontosan egy DisplayName Entity-nkent]
  V --> R2[Egyedi entity nevek es tableName]
  V --> R3[OneToManyhez kell mappedBy]
  V --> R4[Owning ManyToManyhez kell joinTable]
  V --> R5[Property tipusa primitiv vagy letezo enum]
  R1 --> OK{Minden OK?}
  R2 --> OK
  R3 --> OK
  R4 --> OK
  R5 --> OK
  OK -->|igen| GEN[Generálás folytatása]
  OK -->|nem| ERR[IllegalStateException]
```

A sztereotípiák és megszorítások további leírása a `metamodel/` könyvtárban található.

---

## 6. Demonstrációs modell: Biblioteka

### MagicDraw

A `metamodel/Biblioteka.mdzip` megnyitása MagicDraw 17-ben (laboratóriumi gépeken tipikusan a MagicDraw 17 telepítés `mduml.exe` programja).

- Csomag **Biblioteka**: Author, Book, Member, Loan, MembershipStatus  
- Diagram **Biblioteka Domain**  
- Profil **AdminGenProfile** alkalmazva a modellre  

### Kapcsolatok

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

### Hordozható XML reprezentáció

A `models/library.xml` ugyanazt a Biblioteka tartalmat kódolja. A `generate.ps1` argumentum nélkül mindhárom showcase-t generálja.

---

## 7. Generátor

### Indítás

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

| Belépési pont | Viselkedés |
|---|---|
| Terminal | A `.\generate.ps1` lefordítja a `src/`-t és futtatja az `admingen.Generator`-t |
| MagicDraw | AdminGen → Generate exportálja a `models/from-magicdraw.xml`-t, majd ugyanazt a scriptet futtatja |

### Fő Java típusok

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

### Sablonok

A `templates/` könyvtárban körülbelül 23 FreeMarker sablon található.

Backend: `pom.ftl`, `application.ftl`, `application_properties.ftl`, `cors_config.ftl`, `rest_exception_handler.ftl`, `entity.ftl`, `enumeration.ftl`, `repository.ftl`, `service_abstract.ftl`, `service_concrete.ftl`, `controller.ftl`, `schema.ftl`, `data_sql.ftl`.

Frontend: `frontend/package.json.ftl`, valamint Vite, TypeScript, HTML, alkalmazáshéj, API kliens, EntityPage és stílussablonok.

A generált felhasználói felület a **listázás, create és delete** műveleteket támogatja. Az update a REST API-n (`PUT`) érhető el; a React oldalak nem tartalmaznak szerkesztő űrlapot.

### Entitásonként generált artefaktumok

```mermaid
flowchart LR
  E[Entity Book] --> JPA[Book.java]
  E --> REPO[BookRepository]
  E --> ABS[AbstractBookService]
  E --> SVC[BookService]
  E --> CTL[BookController]
  E --> UI[React EntityPage]
```

A közös artefaktumok közé tartozik a Spring Boot alkalmazásosztály, a CORS konfiguráció, a kivételkezelés, az H2 beállítások és az SQL scriptek.

---

## 8. A generált és a kézzel írt kód integrációja

A generált alkalmazás szinte mindig igényel további, kézzel írt logikát is. Ha a modell változik és a generálás megismétlődik, ez a kézzel írt logika nem írható felül. Ez az MBRS szokásos témája: a **generált és a kézzel írt kód integrációja** (két gyakori stratégia: védett régiók ugyanazokban a fájlokban, vagy a fájlok fizikai szétválasztása).

Az AdminGen **fizikai szétválasztást** alkalmaz **kontrollált örökléssel** (Template Method), nem védett régiókat:

1. Az `Abstract{Entity}Service` mindig újragenerálódik (beleértve a `beforeSave` jellegű bővítési pontokat).  
2. A konkrét `{Entity}Service` **csak akkor** jön létre, ha még nem létezik, így az egyedi logika túléli az újragenerálást.  
3. Demonstrációs szabály a `LoanService`-ben: elutasítja a perzisztálást, ha a `dueDate` a `loanDate` előtt van.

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

Hely: `generated/backend/src/main/java/com/ftn/library/service/LoanService.java`

A `generate.ps1` ismételt futtatása jelzi a konkrét service megőrzését, például: `kept ... LoanService.java (hand-written / already present)`.

---

## 9. MagicDraw plugin

A forráskód a `plugin/` könyvtárban található. A `deploy.ps1` futtatása után a plugin a MagicDraw `plugins/admingen` könyvtárába kerül.  
Az `ADMINGEN_HOME` környezeti változónak a `team-project` könyvtárra kell mutatnia, hogy a Generate megtalálja a sablonokat és a `generate.ps1`-et.

### AdminGen menü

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

| Művelet | Hatás |
|---|---|
| Create Demo Biblioteka Model | Felépíti a profilt és a Biblioteka tartalmat, majd elmenti a `.mdzip`-et |
| Show Class Diagram | Újraépíti a **Biblioteka Domain** diagramot |
| Generate AdminGen app | Exportálja az XML-t és elindítja a generálást |

### Pluginosztályok

```mermaid
flowchart LR
  AdminGenPlugin --> MainMenuConfigurator
  AdminGenPlugin --> CreateDemoModelAction
  AdminGenPlugin --> ShowClassDiagramAction
  AdminGenPlugin --> AdminGenGenerateAction
  AdminGenGenerateAction --> MagicDrawOpenApiAnalyzer
  AdminGenGenerateAction --> generate_ps1[generate.ps1]
```

### Telepítő scriptek

```powershell
cd plugin
.\deploy.ps1                 # plugin telepítése MagicDraw-ba; utána MagicDraw újraindítás
.\make-nice-diagram.ps1      # Biblioteka.mdzip és diagram újraépítése
```

Ha a MagicDraw a scriptelt futtatás közben licenc- vagy megállapodás-ablakot jelenít meg, azt Agree / OK gombbal kell megerősíteni.

---

## 10. Futtatás

### Szükséges eszközök

| Eszköz | Cél |
|---|---|
| JDK 17+ (ebben a projektben a generáláshoz JDK 21) | `generate.ps1`, Spring Boot |
| Maven 3.9+ | backend (`mvn` a PATH-on, vagy helyi Maven telepítés) |
| Node.js és npm | frontend |
| MagicDraw 17.0.3 | laboratóriumi modellező eszköz (tipikus mappanév: `MagicDraw1703`) |
| Akadémiai licenc | MagicDraw academic licence key (helye gépenként változhat) |

Az `ADMINGEN_HOME` értékét erre a `team-project` mappára kell állítani, hogy a MagicDraw plugin feloldja a `generate.ps1`-et (ezt a `plugin/deploy.ps1` is beállítja).

### Tipikus futtatási sorrend

```powershell
.\generate.ps1
.\run.ps1
```

Nyisd: **http://127.0.0.1:5100/**. Lapok: Library, Student Office, Event Ticketing. Nyelv EN/SR, sötét téma alapból.

| Felület | URL |
|---|---|
| Hub | http://127.0.0.1:5100/ |
| Library API | :8080 |
| Student office API | :8081 |
| Event ticketing API | :8082 |

### B) Futtatás MagicDraw-ból

```mermaid
flowchart TD
  A[Start MagicDraw] --> B[Open Biblioteka.mdzip]
  B --> C[Open Biblioteka Domain]
  C --> D[AdminGen Generate]
  D --> E[Run backend + frontend]
```

### C) Modell újraépítése MagicDraw-ban

```mermaid
flowchart TD
  N[File New Project] --> C[AdminGen Create Demo Biblioteka Model]
  C --> S[Optional Show Class Diagram]
  S --> G[AdminGen Generate]
```

---

## 11. Sztereotípiák leképezése a generált kódra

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

| Modellelem | Generált artefaktum |
|---|---|
| Entity Book | Book.java, repository, service-ek, controller |
| PersistentProperty title | oszlop és űrlapmező |
| Searchable | szűrő a listán |
| DisplayName | címke táblákban és választóvezérlőkben |
| ManyToOne book a Loan-on | idegen kulcs és dropdown |
| ManyToMany Author-Book | join tábla `book_author` |
| MembershipStatus | Java enumeráció és combo box |

---

## 12. Elvégzett ellenőrzések

Újrafuttatva 2026. szeptember 1-jén:

- `.\generate.ps1` mindhárom FreeMarker showcase-t előállította; a konkrét service-ek `kept`.  
- `besser\generate.py all` mindhárom BESSER showcase-t előállította.  
- `mvn -DskipTests compile` mind a hat backendre sikeres.  
- `.\tests\test-showcases.ps1`: **58 passed, 0 failed**.  
- Hub (`generated/hub/`, `:5100`) a `generate.ps1` / `run.ps1` része.  
- Élő REST ellenőrzés a BESSER hallgatói ügyintézésre (`:8081`).  
- MagicDraw plugin a `plugins/admingen` alatt.  

---

## 13. Vázlat a szóbeli vizsgához

Ajánlott bemutatási sorrend:

```mermaid
flowchart LR
  D1[1. Show MD model] --> D2[2. generate.ps1]
  D2 --> D3[3. LoanService kezzel irt]
  D3 --> D4[4. run.ps1 + hub :5100]
  D4 --> D5[5. Opcionális BESSER]
```

| Kérdés | Rövid válasz |
|---|---|
| Mi alkotja a DSL-t? | UML profil AdminGenProfile vagy B-UML osztálymodell |
| Hol van definiálva a statikus szemantika? | OCL feladat és `ModelParser.validate` / BESSER analyzer |
| Hogyan generálódik a kód? | FreeMarker (lab) vagy Jinja (BESSER) ugyanazon köztes modell felett |
| Hogyan maradnak meg a kézi módosítások? | Az abstract service újragenerálódik; a konkrét service megmarad |
| Miért van XML, MagicDraw és BESSER? | Ugyanaz a generátor; MagicDraw a lab frontend; BESSER az email / vendégelőadás; XML offline |
| Domain-független a generátor? | Igen: csak a modell cserélődik (könyvtár / ügyintézés / események) |

---

## 14. Útvonalak és környezet tipikus gépen

| Elem | Helyszín |
|---|---|
| Csapatprojekt | ez a `team-project/` könyvtár |
| MagicDraw | MagicDraw 17 telepítés a gépen (laboron gyakran `MagicDraw1703`) |
| Telepített plugin | `<MagicDraw>/plugins/admingen` (`deploy.ps1` után) |
| `ADMINGEN_HOME` | abszolút út a `team-project`-re (szükséges a MagicDraw Generate-hez) |
| Maven | Maven 3.9+ `mvn`-nel a PATH-on |
| JDK generáláshoz | JDK 17+ (ebben a projektben Temurin 21) |
| JDK MagicDraw-hoz | MagicDraw saját JRE / Java 8 |

---

## 15. Szerkeszthető és újragenerált artefaktumok

```mermaid
flowchart LR
  subgraph EditOK[Szabadon szerkeszthető]
    XML2[library.xml]
    FTL2[templates ftl files]
    SRC2[src/admingen]
    SVC2[concrete Service.java]
    MD2[Biblioteka.mdzip via UI]
  end
  subgraph Dont[Overwrite generate-nél]
    ENT[generated entities]
    CTL2[controllers]
    ABS2[Abstract Service]
    FE3[most frontend files]
  end
```

Biztonságosan módosítható: a modell XML, a FreeMarker sablonok, a generátor forrásai, a konkrét `*Service.java` osztályok, valamint a MagicDraw projekt a modellező felületen keresztül.

A `generated/` és `generated-besser/` tartalmának nagy része nem szerkesztendő kézzel. Kivétel a `handwritten/` alatti konkrét service (például `LoanService`).

---

## 16. BESSER / B-UML út

A BESSER-nek nincs Spring Boot admin generátora, ezért az AdminGen ad egyet (`GeneratorInterface` + Jinja). Három modell: könyvtár, hallgatói ügyintézés, jegyertekesítés.

```powershell
cd besser
.\generate.ps1 student-office
```

Kimenet: `generated-besser/student-office/`. Részletek: [`besser/README.md`](besser/README.md).
