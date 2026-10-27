# AdminGen: Dokumentacija projekta

> Kanonski tekst je [`DOCUMENTATION.md`](DOCUMENTATION.md) (EN). Ako se prevod razlikuje, važi engleska verzija.

**Predmet:** MBRS (Fakultet tehničkih nauka, Univerzitet u Novom Sadu), master studije, 1. semestar  
**Timski projekat:** Model-driven generator CRUD administrativnih aplikacija

## Sadržaj

1. [Motivacija i cilj](#1-motivacija-i-cilj)
2. [Obuhvat i struktura projekta](#2-obuhvat-i-struktura-projekta)
3. [Pipeline generisanja](#3-pipeline-generisanja)
4. [Organizacija direktorijuma](#4-organizacija-direktorijuma)
5. [UML profil: AdminGenProfile](#5-uml-profil-admingenprofile)
6. [Demonstracioni model: Biblioteka](#6-demonstracioni-model-biblioteka)
7. [Generator](#7-generator)
8. [Integracija generisanog i ručno pisanog koda](#8-integracija-generisanog-i-ručno-pisanog-koda)
9. [MagicDraw plugin](#9-magicdraw-plugin)
10. [Izvršavanje](#10-izvršavanje)
11. [Mapiranje stereotipa na generisani kod](#11-mapiranje-stereotipa-na-generisani-kod)
12. [Izvršene provere](#12-izvršene-provere)
13. [Postupak demonstracije](#13-postupak-demonstracije)
14. [Putanje i okruženje na tipičnom računaru](#14-putanje-i-okruženje-na-tipičnom-računaru)
15. [Artefakti za izmenu i artefakti koji se regenerišu](#15-artefakti-za-izmenu-i-artefakti-koji-se-regenerišu)
16. [BESSER / B-UML put](#16-besser--b-uml-put)

---

## 1. Motivacija i cilj

### Čemu služi predmet

MBRS (Metodologije brzog razvoja softvera) nije predmet u kome se ručno piše još jedna poslovna aplikacija. Bavi se načinima da se softver opiše na korisnom nivou apstrakcije i zatim **izvede**, tako da promena opisa posla ne znači ponovo pisanje istih slojeva.

Predavanja kreću od praktične činjenice: preduzeća rade na tržištu koje se menja brže od tipičnog koda. Konkurencija, nova tehnologija i promena načina rada traže softver koji može da prati firmu. Ako svaki novi entitet znači još jednu nedelju repozitorijuma, kontrolera, formi i SQL-a, informacioni sistem postaje usko grlo. Na predmetu se javljaju dve porodice odgovora. Jedna je agilni proces (kratki ciklusi, povratna sprega). Druga, i težište ovog projekta, jeste **inženjerstvo vođeno modelima (MDE)**: sistem se opiše jezikom koji mašina može da pročita, pa se repetitivni deo generiše.

Definicija modela na predavanjima je stroža od „dijagram za slajd“:

> Model je pojednostavljena predstava realnog sistema, napravljena sa određenim ciljem. U MDE-u to je opis sistema, ili dela sistema, zapisan dobro definisanim jezikom koji podržava automatsku interpretaciju od strane računara.

Poslednja rečenica je suština. Skica koju razumeju samo ljudi jeste dokumentacija. Model koji generator može da prođe jeste inženjerski artefakt. Ista predavanja insistiraju na **visokoj apstrakciji**: jedan pojam iz problema (Knjiga, Pozajmica, Upis) treba da bude jedan element modela, ne gomila Java fajlova koje je autor već imao u glavi. Ako je model samo nacrtani kod, nismo ništa dobili.

MDA (OMG) je jedan standardizovan način da se to uradi (CIM / PIM / PSM, pa kod). Mi ne tvrdimo da smo napravili pun MDA lanac. Uzimamo korisno jezgro: opis domena nezavisan od platforme i generator koji daje stek vezan za platformu (Spring Boot, JPA, REST, React, H2). Stahl i Völter u *Model-Driven Software Development* kažu otvoreno: modeli nisu dodatak pored sistema; oni su **artefakt iz koga se sistem dobija**. Kleppe, Warmer i Bast u *MDA Explained* prave isti ulog: podigni apstrakciju, zadrži opis dovoljno formalnim da se može transformisati.

### Zašto generator, a ne biblioteka ili prodaja karata

Administrativna CRUD aplikacija (evidencije, šifarnici, pretraga, veze među zapisima) uvek ima isti oblik. Napisati je tri puta malo uči. Napraviti **jezik i generator** koji taj oblik emituju iz modela jeste tačno ono što vežbe uvežbavaju: UML profil kao laki DSL, analyzer koji čita MagicDraw, FreeMarker šabloni, i pravilo kako se meša generisani i ručni kod.

Tema je **generator koda**. Domen (biblioteka, studentska služba, događaji) je samo studija slučaja. Ako isti generator uzme model studentske službe i i dalje da Spring Boot, tvrdnja je dokazana.

Zato je AdminGen proizvod. Tri generisane aplikacije su dokaz.

### Šta smo stvarno uradili

Definisan je mali jezik za administrativne aplikacije: stereotipi Entity, PersistentProperty, Searchable, DisplayName i uobičajeni krajevi asocijacija. To je „laki“ put sa predavanja o profilima: prilagoditi UML umesto da se izmišlja novi jezik i novi editor. Statička pravila (tačno jedno display ime, dosledne asocijacije, ispravan seed) žive u analyzeru. Iste su vrste ograničenja koja se na predavanjima o OCL-u stavljaju na metamodel; mi ih proveravamo u parseru da prenosivi put ne zavisi od MagicDraw-a.

Tri ravnopravna ulaza idu u jedan međumodel:

- MagicDraw projekat sa profilom (put sa vežbi);
- prenosiva XML instanca istog metamodela (generator radi na bilo kom računaru);
- B-UML model klasa (BESSER put), renderovan Jinja šablonima.

Iz tog modela generator piše ono što se isplati: JPA entitete, repozitorijume, apstraktne servise, REST kontrolere (lista, get, create, update, delete, pretraga, paginacija), SQL šemu i seed, i React administraciju. Opcione Postman kolekcije idu u `postman/` unutar svakog izlaznog foldera (šablon: `legacy/postman/templates/`). Zajednički UI se napiše jednom i kopira; šablonima idu samo delovi koji zavise od modela. To je savet sa predavanja: što je isto za svaki element, ide u mali framework; generator pravi samo ono što se razlikuje.

Ručni kod je izuzetak, ne aplikacija. Predavanja o tome postoje zato što regeneracija koja obriše programerov rad ubija metodu. Koristimo **kontrolisano nasleđivanje** (Generation Gap): generator uvek prepisuje `Abstract*Service`; konkretni `*Service` se pri svakom pokretanju kopira iz `handwritten/`, a samo entiteti bez ručne klase dobijaju generisani stub, koji se više ne prepisuje kad jednom postoji. Jedno pravilo po showcase-u je dovoljno da se vidi spoj: pozajmica ne može da dospe pre nego što je uzeta; položen upis mora da ima ocenu; plaćena karta mora da ima vreme kupovine i ne sme da ide ispod cene događaja. To je „jedna mala funkcija koja se uklapa u generisani kod“.

Tri domena (biblioteka, studentska služba, prodaja karata) i jedna konzola-hab postoje da pokažu da generator ne zna i ne mari koji je posao u modelu. Promeniš model, pokreneš iste skripte, dobiješ drugu admin aplikaciju.

### Zašto ovo ima smisla

Prvo kao **inženjerstvo**: bitne odluke (šta je entitet, šta se pretražuje, kako se zapisi vezuju) stoje na jednom mestu. Java i TypeScript koji sledi jesu posledica. Kad domen poraste, proširiš model i regenerišeš; ne juriš po kontrolerima propuštenu kolonu.

Drugo kao **rad na predmetu**: projekat je jedna nit kroz metamodeliranje, profile, ograničenja, generisanje koda, MagicDraw OpenAPI, šablone i spajanje generisanog i ručnog koda. Svako poglavlje ovog dokumenta mapira se na jednu od tih tema predmeta.

Treće kao **iskrenost o obimu**. Generišemo CRUD administraciju, ne proizvoljan informacioni sistem. Pravila koja se stereotipima ne mogu reći ostaju u ručnoj kuki. To nije pad generatora; to je podela koju predavanja traže. Poenta MBRS-a ovde je da se zna gde mašina staje, a gde programer počinje.

```mermaid
flowchart LR
  M[UML / XML / B-UML] --> A[Analyzer + validate]
  A --> G[FreeMarker or Jinja]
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
| Pravila statičke validacije | `ModelParser.validate` / `admingen_besser.analyzer.validate` |
| Generator i FreeMarker šabloni | `src/admingen/`, `templates/` |
| Generisane aplikacije | `generated/{showcase}/`, `generated-besser/{showcase}/` |
| Ručna integracija | `handwritten/{showcase}/*Service` (Loan, Enrollment, Ticket) |
| MagicDraw plugin | `plugin/` (nakon deploy-a: MagicDraw `plugins/admingen`) |

Prezentacija ideje je u susednom direktorijumu `../project-idea/`. Assignment 1 (OCL, pravila R01–R20) je u ovom repozitorijumu, u `ocl-assignment/`.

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

## 3. Pipeline generisanja

Arhitektura obezbeđuje tri ulazna puta i jedan međumodel AdminGen.

```mermaid
flowchart TB
  subgraph INPUT["1. Ulaz"]
    MD["MagicDraw Biblioteka.mdzip + AdminGenProfile"]
    XML["Portable XML models/*.xml"]
    BUML["BESSER B-UML besser/models/*.py"]
  end

  subgraph ANALYSIS["2. Analiza"]
    OPENAPI["MagicDrawOpenApiAnalyzer to from-magicdraw.xml"]
    PARSER["ModelParser.parse"]
    BAN["admingen_besser.analyzer"]
    VAL["statička validacija"]
    IM["AdminGen model"]
  end

  subgraph GEN["3. Generisanje"]
    FTL["FreeMarker templates"]
    JINJA["Jinja templates"]
  end

  subgraph OUT["4. Izlaz"]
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

Ovakva organizacija usklađena je sa laboratorijskom vežbom V2: UML profil je front-end DSL, FreeMarker realizuje generisanje koda. XML putanja radi bez MagicDraw-a. BESSER putanja je isti generator nad B-UML klasnim modelom.

---

## 4. Organizacija direktorijuma

```mermaid
flowchart TB
  TP[koren repozitorijuma]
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
.
├── AdminGen.bat            demo prozor (Eclipse / BESSER / About)
├── generate.ps1
├── run.ps1                 tri API-ja + hub konzola
├── lib/                    freemarker JAR
├── metamodel/              specifikacije profila, Biblioteka.mdzip
├── models/                 library.xml, student-office.xml, event-ticketing.xml
├── src/admingen/           Generator, HubGenerator, parser, model
├── templates/              FreeMarker .ftl + frontend/static + hub/
├── handwritten/            ručni *Service po showcase-u
├── besser/                 B-UML modeli + Jinja generator
├── generated/              FreeMarker showcase-i + generated/hub/
├── generated-besser/       BESSER / Jinja izlaz po showcase-u
├── docs/                   DOCUMENTATION (EN / SR / HU), DEMO.md, dossier.html
├── legacy/postman/         Postman šabloni (izlaz: <out>/postman/)
├── tests/                  live API + tsc runner
├── tools/                  env helper, desktop launcher, BESSER konzolne skripte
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

Osam invarijanti iz `metamodel/metamodel.md` (poglavlje 2) zapisano je i u prenosivom profilu `metamodel/AdminGenProfile.profile.uml`, kao `uml:Constraint` čija je specifikacija `OpaqueExpression` sa jezikom `OCL`; tekst je identičan onom u `metamodel.md`. To je specifikacija, ne izvršna provera: nijedan alat ne učitava taj fajl (MagicDraw profil u `AdminGenProfile.mdzip` pravi plugin i on nema ograničenja), a OCL je pisan nad klasama metamodela, ne nad stereotipima. Model sa greškom i dalje odbijaju `ModelParser.validate` i BESSER analyzer, a svako pravilo ima negativan test.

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

Ista vrsta invarijanti, zapisana kao na predavanjima o OCL-u:

```
context Entity inv oneDisplayName:
  self.properties->select(displayName)->size() = 1

context Reference inv targetExists:
  self.model.entities->includes(self.target)

context Reference inv oneToManyInverse:
  self.kind = RefKind::OneToMany implies self.mappedBy <> null

context Model inv uniqueNames:
  self.entities->isUnique(name) and self.entities->isUnique(tableName)

context Property inv validType:
  primitiveTypes->includes(self.type)
  or self.model.enumerations->exists(e | e.name = self.type)
```

Vlasnički ManyToMany zahteva i `joinTable`. Seed sme da referiše samo postojeće identifikatore. BESSER analyzer radi istu proveru pre Jinja rendera.

Dodatni opis stereotipa i ograničenja nalazi se u direktorijumu `metamodel/`.

Međumodel koji parser izgradi (i u koji MagicDraw, XML i B-UML svi završe):

| Međumodel | UML profil |
|---|---|
| `Model` (`name`, `basePackage`, entities, enumerations) | modelovani paket |
| `Entity` | `«Entity»` na Class |
| `Property` | `«PersistentProperty»` plus opciono `«Searchable»` / `«DisplayName»` |
| `Reference.kind` | `«ManyToOne»` / `«OneToMany»` / `«ManyToMany»` |
| `Enumeration` | `«Enumeration»` na UML Enumeration |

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

`models/library.xml` kodira isti Biblioteka sadržaj. `generate.ps1` bez argumenata generiše sva tri showcase-a (`library`, `student-office`, `event-ticketing`). B-UML parnjak je `besser/models/library.py`.

Seed putuje sa modelom (Orwell, Le Guin, Calvino; članovi; dve pozajmice). Isti redovi se pojave u H2, u React UI i u `GET /api/book`. To je deo modela, da demo ne počinje praznom bazom.

![Library, Authors. Orwell, Le Guin, Calvino sa godinom rođenja.](images/ui-library-authors.png)

*Authors - `lastName` je `«DisplayName»`. Many-to-many sa Book.*

![Library, Books. Nineteen Eighty-Four, The Dispossessed, Invisible Cities.](images/ui-library-books.png)

*Books - `title` je `«DisplayName»`, `isbn` je unique. Isti seed kao `GET /api/book`.*

![Library, Members. LIB-001 Anna Peterson ACTIVE, LIB-003 Elena Nikolic EXPIRED.](images/ui-library-members.png)

*Members - broj kartice, ime, opcioni email, `MembershipStatus` kao combo.*

![Library, Loans. Otvorena pozajmica Nineteen Eighty-Four; vraćen Dispossessed.](images/ui-library-loans.png)

*Loans - datumi plus `«ManyToOne»` na Book i Member. `LoanService` odbija rok pre datuma pozajmice.*

### Studentska služba

Ovo je primer mentorke: ako službu modelujemo u BESSER-u, da li isti generator i dalje daje Spring Boot. Da. Generator se ne menja. Menja se model.

Entiteti: Department, Professor, Course, Student, Enrollment. Status: ENROLLED, PASSED, FAILED, WITHDRAWN. Professor pripada Department-u. Course ima predavača i many-to-many asistente. Enrollment pokazuje na Student i Course.

`EnrollmentService` (kept): PASSED traži ocenu 6-10; ENROLLED ili WITHDRAWN mora biti bez ocene. API na `:8081`.

![Student office, Departments. Computing and Control (E2), Power Engineering (E1).](images/ui-student-office-departments.png)

*Departments - `name` je `«DisplayName»`, `code` je unique.*

![Student office, Students. Seed nosi E2-163/2023 Laslo Uri i E2-166/2023 Denis Dautovic.](images/ui-student-office-students.png)

*Students - pretraživ `indexNumber`, `fullName` je display ime. Seed je tim.*

![Student office, Professors. Predavači vezani za Department.](images/ui-student-office-professors.png)

*Professors - `lastName` je `«DisplayName»`. Department je `«ManyToOne»`.*

![Student office, Courses. MBRS (6 ESPB) je u seedu.](images/ui-student-office-courses.png)

*Courses - naslov, unique kod, ESPB, predavač.*

![Student office, Enrollments. Datum, opciona ocena, status, student, predmet.](images/ui-student-office-enrollments.png)

*Enrollments - validacija: PASSED bez ocene se odbija sa 400; PASSED sa ocenom 8 se prihvata.*

### Prodaja karata

Domen iz predloga ideje. I dalje je studija slučaja, ne ručno građen sistem događaja.

Entiteti: Venue, Artist, Event, Customer, Ticket. Status: RESERVED, PAID, CANCELLED, USED. Event pripada Venue-u i ima many-to-many izvođače (`event_performer`). Ticket pokazuje na Event i Customer.

`TicketService` (kept): PAID traži `purchasedAt`; cena ne sme ispod `Event.basePrice`. API na `:8082`.

![Event ticketing, Venues. Spens Hall i Studio M, Novi Sad.](images/ui-event-venues.png)

*Venues - `name` je `«DisplayName»`. Seed je lokalni.*

![Event ticketing, Artists. Nova Quartet, Signal Loss, City Choir.](images/ui-event-artists.png)

*Artists - display ime plus opcioni žanr. Many-to-many sa Event.*

![Event ticketing, Customers. Petar Vasic, Sara Kovac.](images/ui-event-customers.png)

*Customers - `fullName` je `«DisplayName»`, email je unique, telefon je opcion.*

![Event ticketing, Events. Winter Jazz Night, Electronic Sessions, New Year Concert.](images/ui-event-events.png)

*Events - naslov, `startsAt`, `basePrice`, prostor. Cena karte ne sme ispod te baze.*

![Event ticketing, Tickets. A-12 PAID, B-03 RESERVED, A-13 CANCELLED.](images/ui-event-tickets.png)

*Tickets - sedište, cena, status enum, opciono `purchasedAt`. PAID bez vremena, ili cena ispod `basePrice`, odbija se sa 400.*

| Showcase | Entiteti | Port | Ručna kuka |
|---|---|---|---|
| Library | 4 + enum | 8080 | `LoanService` |
| Student office | 5 + enum | 8081 | `EnrollmentService` |
| Event ticketing | 5 + enum | 8082 | `TicketService` |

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
  JV --> OUT[generated/showcase]
  PS2 --> OUT
```

| Ulazna tačka | Ponašanje |
|---|---|
| Terminal | `.\generate.ps1 [library\|student-office\|event-ticketing\|all]` kompajlira `src/` i izvršava `admingen.Generator` |
| MagicDraw | AdminGen → Generate eksportuje `models/from-magicdraw.xml`, zatim izvršava istu skriptu |
| BESSER | `besser\generate.ps1 [showcase]` pokreće `AdminGenSpringBootGenerator` (Jinja) u `generated-besser/` |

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

  Generator --> ModelParser : uses
  Generator --> Model : consumes
  ModelParser --> Model : builds
  Model *-- Entity
  Model *-- Enumeration
  Entity *-- Property
  Entity *-- Reference
  ModelSource <|.. XmlModelSource
  XmlModelSource --> ModelParser
```

### Šabloni

U direktorijumu `templates/` nalazi se oko 23 FreeMarker šablona.

Backend: `pom.ftl`, `application.ftl`, `application_properties.ftl`, `cors_config.ftl`, `rest_exception_handler.ftl`, `entity.ftl`, `enumeration.ftl`, `repository.ftl`, `service_abstract.ftl`, `service_concrete.ftl`, `controller.ftl`, `schema.ftl`, `data_sql.ftl`.

Frontend: `frontend/package.json.ftl`, zajedno sa Vite, TypeScript, HTML, aplikacionim omotačem, API klijentom, EntityPage i stilovima. Zajednički chrome je u `templates/frontend/static/` (kopira se, nije domen-generisan): jezik **EN / SR**, **tamna** tema podrazumevano sa opcijom Light, i hamburger-fioka na uskim viewportima.

`HubGenerator` skenira `models/*.xml` i emituje `generated/hub/`: jedna konzola sa tabovima za svaki showcase.

Generisani korisnički interfejs podržava **listu, pretragu, create, edit i delete**. Iste operacije postoje na REST-u (`GET`, `POST`, `PUT`, `DELETE`, plus pretraga po svakom Searchable polju).

### REST koji šablon napiše

| Metod | Putanja | Napomena |
|---|---|---|
| GET | `/api/{table}?page=&size=` | lista, paginacija |
| GET | `/api/{table}/{id}` | jedan zapis |
| GET | `/api/{table}/search/by-{column}?value=` | Searchable |
| POST | `/api/{table}` | create; `beforeSave` |
| PUT | `/api/{table}/{id}` | update; `beforeSave`; React edit forma |
| DELETE | `/api/{table}/{id}` | `beforeDelete` / `afterDelete` |

`basePackage` ide u Java pakete. `tableName` ide u URL i SQL. Labele idu u UI. Ništa se ne kuca dvaput. `RestExceptionHandler` mapira Bean Validation i `IllegalArgumentException` iz `beforeSave` na HTTP 400.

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
2. Konkretni `{Entity}Service` ima dva izvora. Ako `handwritten/{showcase}/` sadrži klasu, ona se kopira u izlaz pri **svakom** pokretanju i prepisuje ono što je tamo (`REPLACE_EXISTING`), pa je `handwritten/` jedini izvor istine. Inače se stub iz `service_concrete.ftl` piše **samo ako fajl još ne postoji** (`overwrite=false`), pa izmene napravljene na licu mesta preživljavaju regeneraciju.  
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
  alt handwritten/ has this service
    Gen->>Conc: copy with REPLACE_EXISTING
  else file does not exist
    Gen->>Conc: write stub from service_concrete.ftl
  else file already exists
    Gen-->>Conc: KEEP generated stub
  end
  Note over Conc: Demo: beforeSave validates dueDate
```

Ručni izvori su u `handwritten/{showcase}/` i kopiraju se u izlaz pri svakom pokretanju sa `REPLACE_EXISTING` (`Generator.copyHandwrittenSources`). Fajl koji je već u izlazu prepisuje se kopijom iz `handwritten/`.

- Library: `LoanService` (`dueDate` ne sme da bude pre `loanDate`)
- Student office: `EnrollmentService` (položen upis zahteva ocenu 6–10)
- Event ticketing: `TicketService` (plaćena karta mora da ima `purchasedAt`; cena ne sme da bude ispod osnovne cene događaja)

Generisani stubovi konkretnih servisa (entiteti bez ručne klase) pišu se samo kada ciljni fajl još ne postoji (`overwrite=false`); naknadno generisanje za njih prijavljuje `kept ... (hand-written / already present)`.

Pre renderovanja generator briše zastarele fajlove iz foldera koje sam piše (`backend/src`, `sql`, `postman`, `frontend/src`, `frontend/public`), pa preimenovan ili obrisan entitet ne ostavlja klase bez vlasnika. Konkretni `service/{Entity}Service.java` za entitete koji su i dalje u modelu ostaju; `node_modules`, `target`, `dist` i lock fajlovi se ne diraju.

Komentari `// ADMIN_GEN_MANUAL_BEGIN` / `// ADMIN_GEN_MANUAL_END` u stubu i u `handwritten/` su **samo vizuelni markeri**. Generator ih ne parsira i ne spaja zaštićene zone; očuvanje koda dolazi isključivo iz pravila na nivou fajla iznad.

---

## 9. MagicDraw plugin

Izvorni kod nalazi se u `plugin/`. Posle `deploy.ps1`, plugin se instalira u MagicDraw direktorijum `plugins/admingen`.  
Promenljiva okruženja `ADMINGEN_HOME` mora ukazivati na koren repozitorijuma, kako bi Generate mogao da pronađe šablone i `generate.ps1`.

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
.\rebuild-diagram.ps1        # ponovna izgradnja Biblioteka.mdzip i dijagrama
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
| Python 3.12 + paket `besser` | B-UML put (`besser/.venv`, vidi `besser/requirements.txt`) |
| Akademska licenca | MagicDraw academic licence key (lokacija zavisi od računara) |
| Eclipse IDE for Java | izvor plugina + generisani Library (opciono) |
| Postman | opcione kolekcije u `generated/{showcase}/postman/` |

Postaviti `ADMINGEN_HOME` na apsolutnu putanju ovog AdminGen korena, kako bi MagicDraw plugin razrešio `generate.ps1` (to takođe konfiguriše `plugin/deploy.ps1`).

### A0) Demo prozor

```powershell
cd path\to\admingen
.\AdminGen.bat
```

| Dugme | Šta radi |
|---|---|
| Otvori MagicDraw | `Biblioteka.mdzip` |
| Otvori Eclipse | `MainMenuConfigurator`, `AdminGenGenerateAction`, Library `Book` / `LoanService` |
| BESSER Generate | 1–3 modela. Generišu se samo označeni. CRUD je u React UI. |
| About | Šta je ovaj prozor |

Student office je uključen podrazumevano. Eclipse ne diže API. Generate ide u formatiranoj PowerShell konzoli. Svaki ekran: [`DEMO.md`](DEMO.md).

![Desktop launcher, stranica Eclipse. Open MagicDraw i Open Eclipse.](images/desktop-eclipse.png)

*Stranica Eclipse - MagicDraw drži `Biblioteka.mdzip`. Eclipse drži plugin i generisani Library Java. Nijedan ne diže API.*

![Desktop launcher, stranica BESSER. Student office označen, :8081.](images/desktop-besser.png)

*Stranica BESSER - generišu se samo označeni modeli. Generate diže Spring Boot i Vite.*

![Desktop launcher, stranica About. Hub :5100 i tri porta showcase-a.](images/desktop-about.png)

*Stranica About - AdminGen je generator, ne aplikacija biblioteke. Jedna ručna kuka po showcase-u.*

### Tipičan redosled izvršavanja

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

### A) Demo jednom komandom (preporučeno)

```powershell
cd path\to\admingen
.\generate.ps1
.\run.ps1
```

Otvori **http://127.0.0.1:5100/**. Library, Student Office, Event Ticketing; jezik EN/SR; tamna tema podrazumevano.

| Površina | URL |
|---|---|
| AdminGen hub | http://127.0.0.1:5100/ |
| Library API | http://127.0.0.1:8080/api/… |
| Student office API | http://127.0.0.1:8081/api/… |
| Event ticketing API | http://127.0.0.1:8082/api/… |
| Library standalone UI | http://127.0.0.1:5173/ (`.\run.ps1 library`) |
| Student office standalone UI | http://127.0.0.1:5174/ |
| Event ticketing standalone UI | http://127.0.0.1:5175/ |

JDK 17+ i Maven 3.9+ se uzimaju iz `JAVA_HOME` / PATH (ili `ADMINGEN_JAVA_HOME` / `ADMINGEN_MAVEN`). Vidi `tools/admingen-env.ps1`.

### A2) Izvršavanje iz BESSER-a (Jinja)

```powershell
cd path\to\admingen\besser
.\generate.ps1 student-office

cd ..\generated-besser\student-office\backend
mvn spring-boot:run
```

Student-office API (BESSER, isti portovi kao FreeMarker put): `http://127.0.0.1:8081/api/student` (isto `/course`, `/enrollment`, `/department`, `/professor`).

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

- `.\generate.ps1` je generisao sva tri FreeMarker showcase-a; konkretni servisi su `kept`.  
- `besser\generate.py all --backend native` je generisao sva tri BESSER showcase-a; isto `kept` pravilo.  
- `mvn -DskipTests compile` je prošao za svih šest backend-ova (`generated/*` i `generated-besser/*`).  
- `.\tests\test-showcases.ps1`: **71 passed, 0 failed** (26. 9. 2026: lista, pretraga, invalid 400, valid create, `tsc`, MagicDraw seed put).  
- Live REST provera BESSER studentske službe na `:8081`: `/api/student`, `/api/course`, `/api/enrollment` vratili seed redove.  
- Hub konzola (`generated/hub/`, `:5100`) nastaje iz `generate.ps1` i pokreće je `run.ps1`.

Mapiranje na predmet:

| Tema predavanja | Gde je u projektu |
|---|---|
| MDE, model kao ulaz mašine | ceo pipeline |
| Metamodel / laki DSL | AdminGenProfile |
| Statička semantika | analyzer; ista vrsta pravila kao OCL zadatak |
| Generisanje koda | FreeMarker, Jinja |
| MagicDraw OpenAPI | plugin, Eclipse projekat |
| Integracija ručnog koda | Generation Gap, `beforeSave` |
| BESSER / B-UML | isti generator, drugi prednji kraj |  
- MagicDraw plugin je pod `plugins/admingen`; `Biblioteka.mdzip` se otvara sa profilom i dijagramom **Biblioteka Domain**.

---

## 13. Postupak demonstracije

Sistem se demonstrira kroz desktop launcher `AdminGen.bat`: prvo stranica MagicDraw / Eclipse, zatim BESSER stranica i React UI. Hub konzola objedinjuje sve tri studije.

Preporučeni redosled: MagicDraw i Eclipse → UI test na Library → BESSER generate → isti UI test na službi → kod tog puta.

```mermaid
flowchart LR
  D1[1. MagicDraw i Eclipse] --> D2[2. React UI Library]
  D2 --> D3[3. BESSER generate]
  D3 --> D4[4. React UI služba]
```

| Pitanje | Sažet odgovor |
|---|---|
| Šta čini DSL? | UML profil AdminGenProfile ili B-UML klasni model |
| Gde je definisana statička semantika? | OCL zadatak i `ModelParser.validate` / BESSER analyzer |
| Kako se generiše kod? | FreeMarker (vežbe) ili Jinja (BESSER) nad istim međumodelom |
| Kako se čuvaju ručne izmene? | Abstract service se regeneriše; konkretni service se zadržava |
| Zašto XML, MagicDraw i BESSER? | Isti generator; MagicDraw je lab front-end; BESSER je B-UML front-end; XML radi offline |
| Da li je generator nezavisan od domena? | Da: samo se menja model (biblioteka / služba / događaji) |

---

## 14. Putanje i okruženje na tipičnom računaru

| Stavka | Lokacija |
|---|---|
| Koren projekta | koren repozitorijuma |
| MagicDraw | instalacija MagicDraw 17 na hostu (na lab računarima često `MagicDraw1703`) |
| Deploy-ovani plugin | `<MagicDraw>/plugins/admingen` (nakon `deploy.ps1`) |
| `ADMINGEN_HOME` | apsolutna putanja do ovog AdminGen korena (neophodno za MagicDraw Generate) |
| Maven | Maven 3.9+ sa `mvn` na PATH-u |
| JDK za generisanje | JDK 17+ (u projektu korišćen Temurin 21) |
| JDK za MagicDraw | ugrađeni MagicDraw JRE / Java 8 |

---

## 15. Artefakti za izmenu i artefakti koji se regenerišu

```mermaid
flowchart LR
  subgraph EditOK[Slobodno menjati]
    XML2[models/*.xml]
    BUML3[besser/models/*.py]
    FTL2[templates ftl / jinja]
    SRC2[src/admingen and besser/]
    SVC2[handwritten/* Service.java]
    MD2[Biblioteka.mdzip via UI]
  end
  subgraph Dont[Overwrite na generate]
    ENT[generated entities]
    CTL2[controllers]
    ABS2[Abstract Service]
    FE3[most frontend files]
  end
```

Bezbedno je menjati: model XML, B-UML Python modele, FreeMarker i Jinja šablone, izvornike generatora, fajlove u `handwritten/` i MagicDraw projekat preko interfejsa za modelovanje.

Većinu sadržaja u `generated/` i `generated-besser/` ne treba ručno menjati. Izuzetak su konkretne service klase iz `handwritten/` (npr. `LoanService`).

---

## 16. BESSER / B-UML put

BESSER nema Spring Boot admin generator, pa AdminGen donosi svoj (`besser/admingen_besser/generator.py` implementira `GeneratorInterface`). Analyzer mapira B-UML `DomainModel` na isti međumodel koji koristi FreeMarker.

| Showcase | B-UML fajl | Relevantnost za mentorku |
|---|---|---|
| Library | `besser/models/library.py` | isti demo kao MagicDraw |
| Student office | `besser/models/student_office.py` | „if you modeled a student office in BESSER..." |
| Event ticketing | `besser/models/event_ticketing.py` | originalni domen iz idea-PDF-a |

```powershell
cd besser
.\generate.ps1 student-office
```

Izlaz: `generated-besser/student-office/`. Detalji: [`besser/README.md`](../besser/README.md).
