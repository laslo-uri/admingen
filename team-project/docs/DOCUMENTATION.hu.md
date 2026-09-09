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

### Miről szól a tárgy

Az MBRS (Metodologije brzog razvoja softvera) nem az a tárgy, ahol kézzel megírunk még egy üzleti alkalmazást. Arról szól, hogyan lehet a szoftvert hasznos absztrakciós szinten leírni, majd **előállítani**, hogy az üzleti leírás változása ne jelentse ugyanazoknak a rétegeknek az újbóli megírását.

Az előadások gyakorlati megfigyeléssel kezdődnek: a cégek olyan piacon élnek, amely gyorsabban változik, mint egy tipikus kódbázis. Verseny, új technológia, a munka átszervezése — mind olyan szoftvert követel, amely követni tudja a céget. Ha minden új entitás újabb hét repository-t, controllert, űrlapot és SQL-t jelent, az információs rendszer szűk keresztmetszetté válik. A tárgyban két válaszcsalád jelenik meg. Az egyik az agilis folyamat (rövid ciklusok, visszacsatolás). A másik, és ennek a projektnek a magja, a **modellvezérelt mérnöki munka (MDE)**: a rendszert olyan nyelven írjuk le, amelyet a gép is el tud olvasni, majd a repetitív részt generáljuk.

A modell definíciója az előadásokon szigorúbb, mint „egy ábra a diasorhoz”:

> A modell egy valós rendszer egyszerűsített ábrázolása, meghatározott céllal. Az MDE-ben a rendszernek vagy egy részének leírása, jól definiált nyelven, amely automatikus számítógépes értelmezést támogat.

Ez az utolsó mondat a lényeg. Egy vázlat, amelyet csak emberek értenek, dokumentáció. Egy modell, amelyet a generátor be tud járni, mérnöki artefaktum. Ugyanezek az előadások a **magas absztrakciót** kérik: a problémából jövő egy fogalom (Könyv, Kölcsönzés, Felvétel) egy modell-elem legyen, ne egy rakás Java fájl, amelyet a szerző már előre megírt a fejében. Ha a modell csak felrajzolt kód, semmit sem nyertünk.

Az OMG MDA-ja ennek egy szabványosított útja (CIM / PIM / PSM, aztán kód). Nem állítjuk, hogy teljes MDA-láncot építettünk. A hasznos magot vesszük: platformfüggetlen domain-leírás, és egy generátor, amely platformspecifikus stacket ad (Spring Boot, JPA, REST, React, H2). Stahl és Völter a *Model-Driven Software Development*-ben nyíltan fogalmaznak: a modellek nem melléklet a rendszer mellett; ők **az** artefaktum, amelyből a rendszer származik. Kleppe, Warmer és Bast az *MDA Explained*-ben ugyanerre tesznek: emeld az absztrakciót, tartsd a leírást elég formalizáltnak ahhoz, hogy transzformálható legyen.

### Miért generátort építettünk, nem könyvtárat vagy jegyboltot

Egy back-office CRUD alkalmazás (nyilvántartások, kódtárak, keresés, rekordok közötti kapcsolatok) mindig ugyanolyan alakú. Háromszor megírni keveset tanít. Egy **nyelvet és generátort** építeni, amely ezt az alakot modellből bocsátja ki, pontosan az, amit a gyakorlatok gyakoroltatnak: UML profil mint könnyű DSL, analyzer, amely a MagicDraw-t olvassa, FreeMarker sablonok, és szabály a generált és a kézi kód keverésére.

A konzulens is így olvasta az ötletet. A téma a **kódgenerátor**. A domain (könyvtár, hallgatói ügyintézés, események) csak esettanulmány. Ha ugyanaz a generátor egy hallgatói-ügyintézés modellt kap, és továbbra is Spring Bootot ad, az állítás bizonyított. Azt kértük, ne a félévünket egy üzleti rendszer kézi felépítésére költsük.

Ezért az AdminGen a termék. A három generált alkalmazás a bizonyíték.

### Mit csináltunk valójában

Egy kis nyelvet definiáltunk adminisztrációs alkalmazásokhoz: Entity, PersistentProperty, Searchable, DisplayName sztereotípiák és a szokásos asszociációs végek. Ez a profilos előadások „könnyű” útja: UML-t igazítunk, ahelyett hogy új nyelvet és új szerkesztőt találnánk ki. A statikus szabályok (pontosan egy megjelenítendő név, konzisztens asszociációk, érvényes seed) az analyzerben élnek. Ugyanolyan jellegű megkötések, mint amelyeket az OCL-előadások a metamodellre tesznek; mi a parserben értékeljük őket, hogy a hordozható út ne függjön a MagicDraw-tól.

Három egyenrangú bemenet táplál egy köztes modellt:

- MagicDraw projekt a profillal (a laboratóriumi út);
- ugyanannak a metamodellnek a hordozható XML példánya (a generátor bármely gépen fut);
- B-UML osztálymodell (a vendégelőadás / BESSER út), Jinja sablonokkal.

Ebből a modellből a generátor azt írja, ami megéri: JPA entitások, repository-k, absztrakt service-ek, REST controllerek (lista, get, create, update, delete, keresés, lapozás), SQL séma és seed, React admin felület, és Postman-gyűjtemény ugyanahhoz az API-hoz. A közös UI egyszer van megírva és másolva; sablon csak az, ami a modelltől függ. Ez az előadások tanácsa: ami minden elemnél ugyanaz, az egy kis frameworkbe kerül; a generátor csak a különbséget gyártja.

A kézi kód a kivétel, nem az alkalmazás. Azért van erről előadás, mert a regenerálás, amely letörli a programozó munkáját, megöli a módszert. **Kontrollált öröklést** használunk (Generation Gap): a generátor mindig felülírja az `Abstract*Service`-t, és soha nem nyúl hozzá egy már létező konkrét `*Service`-hez. Showcase-enként egy szabály elég a csatlakozás megmutatásához: a kölcsönzés nem járhat le a kezdete előtt; a teljesített felvételnek jegye kell; a kifizetett jegynek időbélyege kell, és nem mehet az esemény ára alá. Ez a „egy kis függvény, amely beleillik a generált kódba”.

Három domain (könyvtár, hallgatói ügyintézés, jegyeladás) és egy hub-konzol azt mutatja, hogy a generátor nem tudja és nem érdekli, milyen üzlet van a modellben. Megváltoztatod a modellt, ugyanazokat a scripteket futtatod, másik admin alkalmazást kapsz.

### Miért éri meg

Először **mérnöki** okból: a lényeges döntések (mi az entitás, mi kereshető, hogyan kapcsolódnak a rekordok) egy helyen vannak. A Java és a TypeScript, ami utána jön, következmény. Ha a domain nő, a modellt bővíted és újragenerálsz; nem vadászol controllerekben egy kihagyott oszlopot.

Másodszor **tárgyi munkaként**: a projekt egy szál a metamodellezésen, a profilokon, a megkötéseken, a kódgeneráláson, a MagicDraw OpenAPI-n, a sablonmotorokon és a generált-kézi integráción keresztül. A szóbeli ezt a szálat tudja követni, ahelyett hogy egy kézzel írt jegyrendszert védenénk, amely soha nem volt a feladat.

Harmadszor **őszinteség a hatókörrel**. CRUD adminisztrációt generálunk, nem tetszőleges információs rendszert. A sztereotípiákkal ki nem mondható üzleti szabály a kézi hookban marad. Ez nem a generátor kudarca; ez az a felosztás, amelyet az előadások kérnek. Az MBRS lényege itt az, hogy tudjuk, hol áll meg a gép, és hol kezd a programozó.

```mermaid
flowchart LR
  M[UML / XML / B-UML] --> A[Analyzer + validate]
  A --> G[FreeMarker or Jinja]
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
| B-UML modellek + Jinja generátor | `besser/` |
| Statikus validációs szabályok | `ModelParser.validate` / `admingen_besser.analyzer.validate` |
| Generátor és FreeMarker sablonok | `src/admingen/`, `templates/` |
| Generált alkalmazások | `generated/{showcase}/`, `generated-besser/{showcase}/` (benne `postman/`) |
| Kézi integráció | `handwritten/{showcase}/*Service` (Loan, Enrollment, Ticket) |
| MagicDraw plugin | `plugin/` (telepítés után: MagicDraw `plugins/admingen`) |

A projektötlet prezentáció a szomszédos `../project-idea/` könyvtárban van. Az 1. feladat (OCL) külön tárgyi házi, nem része ennek a repónak.

```mermaid
flowchart TB
  ROOT((AdminGen))
  ROOT --> D3[Metamodel + Profile]
  ROOT --> D4[Case study models]
  ROOT --> D5[FreeMarker + Jinja]
  ROOT --> D6[Spring + React app]
  ROOT --> D7[Hand-written services]
  ROOT --> D8[MagicDraw + BESSER]
```

---

## 3. Generálási pipeline

Az architektúra három bemeneti útvonalat és egy köztes AdminGen modellt biztosít.

```mermaid
flowchart TB
  subgraph INPUT["1. Bemenet"]
    MD["MagicDraw Biblioteka.mdzip + AdminGenProfile"]
    XML["Portable XML models/*.xml"]
    BUML["BESSER B-UML besser/models/*.py"]
  end

  subgraph ANALYSIS["2. Elemzés"]
    OPENAPI["MagicDrawOpenApiAnalyzer to from-magicdraw.xml"]
    PARSER["ModelParser.parse"]
    BAN["admingen_besser.analyzer"]
    VAL["statikus validáció"]
    IM["AdminGen model"]
  end

  subgraph GEN["3. Generálás"]
    FTL["FreeMarker templates"]
    JINJA["Jinja templates"]
  end

  subgraph OUT["4. Kimenet"]
    BE["backend Spring Boot 3 JPA REST H2"]
    FE["frontend React TypeScript Vite"]
    SQL["sql/schema.sql"]
  end

  MD --> OPENAPI --> PARSER
  XML --> PARSER
  BUML --> BAN
  PARSER --> VAL --> IM
  BAN --> VAL
  IM --> FTL
  IM --> JINJA
  FTL --> BE
  JINJA --> BE
  FTL --> FE
  JINJA --> FE
  FTL --> SQL
  JINJA --> SQL
```

Ez a felépítés összhangban van a V2 laboratóriumi gyakorlattal: az UML profil a front-end DSL, a FreeMarker a kódgenerálást valósítja meg. Az XML út MagicDraw nélkül fut. A BESSER út ugyanaz a generátor egy B-UML osztálymodell felett (a vendégelőadás és a konzulens email front-endje).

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
  TP --> BES[besser/]
  TP --> MAN[handwritten/]
  TP --> PLG[plugin/]

  META --> MDZIP[Biblioteka.mdzip]
  META --> PROF[AdminGenProfile]
  MODELS --> EX[library.xml + other showcases]
  SRC --> GENJ[Generator.java]
  SRC --> PAR[ModelParser.java]
  SRC --> MOD[model/]
  BES --> BUML2[B-UML models]
  BES --> JIN[Jinja generator]
  OUTG --> BE2[library / student-office / event-ticketing]
  PLG --> ACT[AdminGen menu actions]
```

```
team-project/
├── AdminGen.bat            demo ablak (Eclipse / BESSER / About)
├── generate.ps1
├── run.ps1                 három API + hub konzol
├── lib/                    freemarker JAR
├── metamodel/              profilspecifikációk, Biblioteka.mdzip
├── models/                 library.xml, student-office.xml, event-ticketing.xml
├── src/admingen/           Generator, HubGenerator, parser, model
├── templates/              FreeMarker .ftl + frontend/static + hub/
├── handwritten/            kézzel írt *Service showcase-enként
├── besser/                 B-UML modellek + Jinja generátor
├── generated/              FreeMarker showcase-ek + generated/hub/
├── generated-besser/       BESSER / Jinja kimenet showcase-enként
├── docs/                   DOCUMENTATION (EN / SR / HU), DEMO.md, dossier.html, postman/
├── tests/                  élő API + tsc runner
├── tools/                  env, launcher, Warp
└── plugin/                 MagicDraw plugin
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

A `models/library.xml` ugyanazt a Biblioteka tartalmat kódolja. A `generate.ps1` argumentum nélkül mindhárom showcase-t generálja (`library`, `student-office`, `event-ticketing`). A B-UML párja: `besser/models/library.py`.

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
  JV --> OUT[generated/showcase]
  PS2 --> OUT
```

| Belépési pont | Viselkedés |
|---|---|
| Terminal | `.\generate.ps1 [library\|student-office\|event-ticketing\|all]` lefordítja a `src/`-t és futtatja az `admingen.Generator`-t |
| MagicDraw | AdminGen → Generate exportálja a `models/from-magicdraw.xml`-t, majd ugyanazt a scriptet futtatja |
| BESSER | `besser\generate.ps1 [showcase]` futtatja az `AdminGenSpringBootGenerator`-t (Jinja) a `generated-besser/`-be |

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

Frontend: `frontend/package.json.ftl`, valamint Vite, TypeScript, HTML, alkalmazáshéj, API kliens, EntityPage és stílussablonok. A közös chrome a `templates/frontend/static/` alatt van (másolódik, nem domain-generált): nyelv **EN / SR**, **sötét** téma alapból Light opcióval, és hamburger-fiók keskeny viewporton.

A `HubGenerator` a `models/*.xml` fájlokat olvassa, és a `generated/hub/`-ot írja: egy konzol tabokkal minden showcase-hez.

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

A kézzel írt források a `handwritten/{showcase}/` alatt vannak, és csak akkor másolódnak a kimenetbe, ha a célfájl még hiányzik:

- Library: `LoanService` (`dueDate` nem előzheti a `loanDate`-et)
- Student office: `EnrollmentService` (teljesített felvételhez jegy kell, 6–10)
- Event ticketing: `TicketService` (kifizetett jegynek kell `purchasedAt`; az ár nem mehet az esemény alapára alá)

A következő generálás ezt jelzi: `kept ... (hand-written / already present)`.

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
| Python 3.12 + `besser` csomag | B-UML út (`besser/.venv`, lásd `besser/requirements.txt`) |
| Akadémiai licenc | MagicDraw academic licence key (helye gépenként változhat) |
| Eclipse IDE for Java | plugin forrás + generált Library (opcionális) |
| Warp | BESSER fül, az `AdminGen.bat` nyitja |
| Postman | generált collectionök |

Az `ADMINGEN_HOME` értékét ennek az AdminGen gyökérnek az abszolút útjára kell állítani, hogy a MagicDraw plugin feloldja a `generate.ps1`-et (ezt a `plugin/deploy.ps1` is beállítja).

### A0) Demo ablak

```powershell
cd path\to\team-project
.\AdminGen.bat
```

| Gomb | Hatás |
|---|---|
| Eclipse | `MainMenuConfigurator`, `AdminGenGenerateAction`, Library `Book` / `LoanService`, `student_office.py` |
| BESSER (Warp) + Postman | 1–3 modell. A Warp a `tools/warp/generate-besser.ps1`-et futtatja. A Postman megnyitja a collectiont. |
| About | Mire való az ablak |

A student office alapból be van jelölve. Az Eclipse nem indítja az API-kat. Ha nincs Warp, a generate PowerShell ablakban fut. Menet: [`DEMO.md`](DEMO.md).

### Tipikus futtatási sorrend

```mermaid
sequenceDiagram
  actor You
  participant Gen as generate.ps1
  participant Run as run.ps1
  participant Hub as Vite hub :5100
  participant API as Spring Boot 8080-8082

  You->>Gen: .\generate.ps1
  Gen-->>You: generated/* + generated/hub
  You->>Run: .\run.ps1
  Run->>API: three backends
  Run->>Hub: AdminGen console
  Hub->>API: /library/api /student-office/api /event-ticketing/api
  Hub-->>You: tabs + CRUD UI
```

### A) Egyparancsos demo (ajánlott)

```powershell
cd path\to\team-project
.\generate.ps1
.\run.ps1
```

Nyisd: **http://127.0.0.1:5100/**. Library, Student Office, Event Ticketing; nyelv EN/SR; sötét téma alapból.

| Felület | URL |
|---|---|
| AdminGen hub | http://127.0.0.1:5100/ |
| Library API | http://127.0.0.1:8080/api/… |
| Student office API | http://127.0.0.1:8081/api/… |
| Event ticketing API | http://127.0.0.1:8082/api/… |
| Library standalone UI | http://127.0.0.1:5173/ (`.\run.ps1 library`) |
| Student office standalone UI | http://127.0.0.1:5174/ |
| Event ticketing standalone UI | http://127.0.0.1:5175/ |

A JDK 17+ és a Maven 3.9+ a `JAVA_HOME` / PATH-ból jön (vagy `ADMINGEN_JAVA_HOME` / `ADMINGEN_MAVEN`). Lásd `tools/admingen-env.ps1`.

### A2) Futtatás BESSER-ből (Jinja)

```powershell
cd path\to\team-project\besser
.\generate.ps1 student-office

cd ..\generated-besser\student-office\backend
mvn spring-boot:run
```

Student-office API (BESSER, ugyanazok a portok, mint a FreeMarker úton): `http://127.0.0.1:8081/api/student` (ugyanígy `/course`, `/enrollment`, `/department`, `/professor`).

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
- `besser\generate.py all --backend native` mindhárom BESSER showcase-t előállította; ugyanaz a `kept` szabály.  
- `mvn -DskipTests compile` mind a hat backendre sikeres (`generated/*` és `generated-besser/*`).  
- `.\tests\test-showcases.ps1`: **58 passed, 0 failed** (lista, keresés, érvénytelen 400, érvényes create, `tsc` mind a hat frontendön).  
- Élő REST ellenőrzés a BESSER hallgatói ügyintézésre (`:8081`): `/api/student`, `/api/course`, `/api/enrollment` seed sorokat adott.  
- Hub konzol (`generated/hub/`, `:5100`) a `generate.ps1` állítja elő, a `run.ps1` indítja.  
- MagicDraw plugin a `plugins/admingen` alatt; a `Biblioteka.mdzip` profillal és a **Biblioteka Domain** diagrammal nyílik.  

---

## 13. Vázlat a szóbeli vizsgához

Ajánlott sorrend (`.\AdminGen.bat`, API már `:8080`–`:8082`):

```mermaid
flowchart LR
  D1[1. Eclipse plugin + LoanService] --> D2[2. BESSER gomb]
  D2 --> D3[3. Postman 200 / 400]
  D3 --> D4[4. Opcionális hub :5100]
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
| `ADMINGEN_HOME` | abszolút út ehhez az AdminGen gyökérhez (szükséges a MagicDraw Generate-hez) |
| Maven | Maven 3.9+ `mvn`-nel a PATH-on |
| JDK generáláshoz | JDK 17+ (ebben a projektben Temurin 21) |
| JDK MagicDraw-hoz | MagicDraw saját JRE / Java 8 |

---

## 15. Szerkeszthető és újragenerált artefaktumok

```mermaid
flowchart LR
  subgraph EditOK[Szabadon szerkeszthető]
    XML2[models/*.xml]
    BUML3[besser/models/*.py]
    FTL2[templates ftl / jinja]
    SRC2[src/admingen and besser/]
    SVC2[handwritten/* Service.java]
    MD2[Biblioteka.mdzip via UI]
  end
  subgraph Dont[Overwrite generate-nél]
    ENT[generated entities]
    CTL2[controllers]
    ABS2[Abstract Service]
    FE3[most frontend files]
  end
```

Biztonságosan módosítható: a modell XML, a B-UML Python modellek, a FreeMarker és Jinja sablonok, a generátor forrásai, a `handwritten/` fájlok, valamint a MagicDraw projekt a modellező felületen keresztül.

A `generated/` és `generated-besser/` tartalmának nagy része nem szerkesztendő kézzel. Kivétel a `handwritten/` alatti konkrét service (például `LoanService`).

---

## 16. BESSER / B-UML út

A BESSER-nek nincs Spring Boot admin generátora, ezért az AdminGen ad egyet (`besser/admingen_besser/generator.py` implementálja a `GeneratorInterface`-t). Az analyzer a B-UML `DomainModel`-t ugyanarra a köztes modellre képezi, amelyet a FreeMarker használ.

| Showcase | B-UML fájl | Konzulensi relevencia |
|---|---|---|
| Library | `besser/models/library.py` | ugyanaz a demo, mint MagicDraw-ban |
| Student office | `besser/models/student_office.py` | „if you modeled a student office in BESSER..." |
| Event ticketing | `besser/models/event_ticketing.py` | az eredeti idea-PDF domain |

```powershell
cd besser
.\generate.ps1 student-office
```

Kimenet: `generated-besser/student-office/`. Részletek: [`besser/README.md`](besser/README.md).
