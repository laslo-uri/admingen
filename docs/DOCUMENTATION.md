# AdminGen: Project Documentation

**Course:** MBRS (Faculty of Technical Sciences, University of Novi Sad), Master studies, Semester 1  
**Team project:** Model-driven generator of CRUD administration applications

## Table of contents

1. [Motivation and Objective](#1-motivation-and-objective)
2. [Project Scope and Structure](#2-project-scope-and-structure)
3. [Generation Pipeline](#3-generation-pipeline)
4. [Directory Organisation](#4-directory-organisation)
5. [UML Profile: AdminGenProfile](#5-uml-profile-admingenprofile)
6. [Demonstration Model: Biblioteka](#6-demonstration-model-biblioteka)
7. [Generator](#7-generator)
8. [Integration of Generated and Hand-Written Code](#8-integration-of-generated-and-hand-written-code)
9. [MagicDraw Plugin](#9-magicdraw-plugin)
10. [Execution](#10-execution)
11. [Mapping from Stereotypes to Generated Code](#11-mapping-from-stereotypes-to-generated-code)
12. [Verification Performed](#12-verification-performed)
13. [Demonstration Procedure](#13-demonstration-procedure)
14. [Paths and Environment on a Typical Host](#14-paths-and-environment-on-a-typical-host)
15. [Editable versus Regenerated Artefacts](#15-editable-versus-regenerated-artefacts)
16. [BESSER / B-UML Path](#16-besser--b-uml-path)

---

## 1. Motivation and Objective

### What the course is about

MBRS (Metodologije brzog razvoja softvera) is not a course about writing one more business application by hand. It is about methods that let software be specified at a useful level of abstraction and then **derived**, so that a change in the business description does not mean rewriting the same layers again.

The lectures start from a practical observation: companies live in a market that changes faster than a typical code base. Competition, new technology, and shifts in how work is organised all demand software that can follow. If every new entity means another week of repositories, controllers, forms, and SQL, the information system becomes the bottleneck. Two families of answers appear in the course. One is agile process (short cycles, feedback). The other, and the centre of this project, is **model-driven engineering (MDE)**: describe the system in a language a machine can read, then generate the repetitive parts.

The course definition of a model is stricter than “a diagram for the slide deck”:

> A model is a simplified representation of a real system, created for a definite purpose. In MDE it is a description of a system, or part of a system, written in a well-defined language that supports automatic interpretation by a computer.

That last clause is the whole point. A sketch that only humans can understand is documentation. A model that a generator can walk is an engineering artefact. The same lectures insist on **high abstraction**: one notion from the problem (Book, Loan, Enrollment) should map to one model element, not to a pile of Java files the author already had in mind. If the model is just the code drawn as boxes, nothing was gained.

OMG’s MDA is presented as one standardised way to do this (CIM / PIM / PSM, then code). We do not pretend to implement a full MDA tool chain. We take the useful core: a platform-independent description of a domain, and a generator that produces a platform-specific stack (Spring Boot, JPA, REST, React, H2). Stahl and Völter put it bluntly in *Model-Driven Software Development*: models are not an extra document beside the system; they are **the** artefact from which the system is obtained. Kleppe, Warmer and Bast, in *MDA Explained*, make the same bet: raise the abstraction, keep the description formal enough to transform.

### Why we built a generator, not a library or a ticket shop

A back-office CRUD application (catalogues, registers, search, links between records) is always the same shape. Writing it three times teaches little. Building a **language and a generator** that emit that shape from a model is exactly what the laboratories train: a UML profile as a lightweight DSL, an analyser that reads MagicDraw, FreeMarker templates, and a rule for mixing generated and hand-written code.

The topic is the **code generator**. A domain (library, student office, events) is only a case study. If the same generator can take a student-office model and still produce Spring Boot, the claim is proved.

So AdminGen is the product. The three generated apps are evidence.

### What we actually did

We defined a small language for administration apps: stereotypes such as Entity, PersistentProperty, Searchable, DisplayName, and the usual association ends. That is the “lightweight” way from the profile lectures: adapt UML instead of inventing a new language and a new editor. Static rules (exactly one display name, consistent associations, valid seed data) live in the analyser. They are the same kind of constraints the OCL lectures put on a metamodel; we evaluate them in the parser so the portable path does not depend on MagicDraw.

Three equally valid inputs feed one intermediate model:

- a MagicDraw project with the profile (the laboratory path);
- a portable XML instance of the same metamodel (so the generator runs on any machine);
- a B-UML class model (the BESSER path), rendered with Jinja.

From that model the generator writes the parts that pay off: JPA entities, repositories, abstract services, REST controllers (list, get, create, update, delete, search, pagination), SQL schema and seed, and a React administration UI. Optional Postman collections land in `postman/` inside each output directory (template: `legacy/postman/templates/`). Shared UI files are written once and copied; only the model-specific files are templated. That matches the lecture advice: put what is identical for every element into a small framework, and generate only what differs.

Hand-written code is the exception, not the application. The course spends a lecture on this because regeneration that wipes the programmer’s work kills the method. We use **controlled inheritance** (Generation Gap): the generator always overwrites `Abstract*Service`; the concrete `*Service` is copied from `handwritten/` on every run, and only entities without a hand-written class get a generated stub, which is never overwritten once it exists. One rule per showcase is enough to show the join: a loan cannot be due before it starts; a passed enrollment needs a grade; a paid ticket needs a timestamp and cannot undersell the event. That is the “one small function that fits the generated code.”

Three domains (library, student office, event ticketing) and one hub console are there to show the generator does not know or care which business it is looking at. Change the model, run the same scripts, get another admin app.

### Why this is worth doing

It is useful first as **engineering**: the interesting decisions (what is an entity, what can be searched, how records relate) sit in one place. The Java and TypeScript that follow are a consequence. When the domain grows, you extend the model and regenerate; you do not hunt through controllers for a missed column.

It is useful as **course work**: the project is a single thread through metamodelling, profiles, constraints, code generation, MagicDraw OpenAPI, template engines, and integration of generated and manual code. Each chapter of this document maps onto one of those course topics.

It is useful as **honesty about scope**. We generate CRUD administration, not an arbitrary information system. Business rules that cannot be said with stereotypes stay in the hand-written hook. That is not a failure of the generator; it is the split the lectures ask for. The point of MBRS here is to know where the machine should stop and the programmer should start.

```mermaid
flowchart LR
  M[UML / XML / B-UML] --> A[Analyzer + validate]
  A --> G[FreeMarker or Jinja]
  G --> B[Spring Boot API]
  G --> F[React Admin UI]
  G --> S[SQL schema]
```

---

## 2. Project Scope and Structure

| Component | Location |
|---|---|
| UML profile and Biblioteka `.mdzip` | `metamodel/` |
| XML demonstration models | `models/library.xml`, `student-office.xml`, `event-ticketing.xml` |
| B-UML models + Jinja generator | `besser/` |
| Static validation rules | `ModelParser.validate` / `admingen_besser.analyzer.validate` |
| Generator and FreeMarker templates | `src/admingen/`, `templates/` |
| Generated applications | `generated/{showcase}/`, `generated-besser/{showcase}/` |
| Hand-written integration | `handwritten/{showcase}/*Service` (Loan, Enrollment, Ticket) |
| MagicDraw plugin | `plugin/` (deployed under MagicDraw `plugins/admingen`) |

The idea presentation is in the sibling directory `../project-idea/`. Assignment 1 (OCL, rules R01–R20) lives in `ocl-assignment/` in this repository.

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

## 3. Generation Pipeline

The architecture provides three input paths and one intermediate AdminGen model.

```mermaid
flowchart TB
  subgraph INPUT["1. Input"]
    MD["MagicDraw Biblioteka.mdzip + AdminGenProfile"]
    XML["Portable XML models/*.xml"]
    BUML["BESSER B-UML besser/models/*.py"]
  end

  subgraph ANALYSIS["2. Analysis"]
    OPENAPI["MagicDrawOpenApiAnalyzer to from-magicdraw.xml"]
    PARSER["ModelParser.parse"]
    BAN["admingen_besser.analyzer"]
    VAL["static validation"]
    IM["AdminGen model"]
  end

  subgraph GEN["3. Generation"]
    FTL["FreeMarker templates"]
    JINJA["Jinja templates"]
  end

  subgraph OUT["4. Output"]
    BE["backend Spring Boot 4 JPA REST H2"]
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

This organisation is consistent with laboratory exercise V2: the UML profile is the front-end DSL, FreeMarker realises code generation. The XML path runs without MagicDraw. The BESSER path is the same generator over a B-UML class model.

---

## 4. Directory Organisation

```mermaid
flowchart TB
  TP[repository root]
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
├── AdminGen.bat            desktop launcher (Eclipse / BESSER / About)
├── generate.ps1
├── run.ps1                 three APIs + hub console
├── lib/                    freemarker JAR
├── metamodel/              profile specifications, Biblioteka.mdzip
├── models/                 library.xml, student-office.xml, event-ticketing.xml
├── src/admingen/           Generator, HubGenerator, parser, model
├── templates/              FreeMarker .ftl + frontend/static + hub/
├── handwritten/            hand-written *Service per showcase
├── besser/                 B-UML models + Jinja generator
├── generated/              FreeMarker showcases + generated/hub/
├── generated-besser/       BESSER / Jinja output per showcase
├── docs/                   DOCUMENTATION (EN / SR / HU), DEMO.md, dossier.html
├── legacy/postman/         Postman templates (output: <out>/postman/)
├── tests/                  live API + tsc runner
├── tools/                  env helper, desktop launcher, BESSER console scripts
└── plugin/                 MagicDraw plugin
```

---

## 5. UML Profile: AdminGenProfile

The profile attaches generator-oriented metadata to standard UML classifiers and properties.

| Stereotype | Applied to | Tagged values / role |
|---|---|---|
| Entity | Class | tableName, labelSr, labelEn, pluralLabel |
| PersistentProperty | Property | columnName, unique, nullable, length |
| Searchable | Property | inclusion in list filters |
| DisplayName | Property | label used in tables and selection controls (exactly one per entity) |
| Enumeration | Enumeration | labelSr |
| ManyToOne | Property | fetchType, cascade, joinColumn, nullable |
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

### Static Checks Prior to Generation

Full OCL evaluation is not executed inside MagicDraw within this team project. Equivalent constraints are implemented in `ModelParser.validate`. The separate OCL assignment addresses the lecture metamodel.

The eight invariants of `metamodel/metamodel.md` (section 2) are also stored in the portable profile `metamodel/AdminGenProfile.profile.uml` as `uml:Constraint` elements whose specification is an `OpaqueExpression` with language `OCL`; the text is identical to `metamodel.md`. They are a specification, not an executable check: no tool loads that file (the MagicDraw profile in `AdminGenProfile.mdzip` is built by the plugin and carries no constraints), and the OCL is written over the metamodel classes, not over the stereotypes. `ModelParser.validate` and the BESSER analyzer remain the code that rejects a broken model, and each rule has a negative test.

```mermaid
flowchart TD
  V[ModelParser.validate] --> R1[Exactly one DisplayName per Entity]
  V --> R2[Unique entity names and tableName]
  V --> R3[OneToMany requires mappedBy]
  V --> R4[Owning ManyToMany requires joinTable]
  V --> R5[Property type is primitive or existing enum]
  R1 --> OK{All OK?}
  R2 --> OK
  R3 --> OK
  R4 --> OK
  R5 --> OK
  OK -->|yes| GEN[Continue generation]
  OK -->|no| ERR[IllegalStateException]
```

The same kind of invariant, written as the lectures would write OCL:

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

Owning ManyToMany also requires `joinTable`. Seed rows may only refer to existing identifiers. The BESSER analyzer runs the same checks before Jinja renders.

Additional stereotype and constraint descriptions are maintained under `metamodel/`.

The intermediate model that the parser builds (and that MagicDraw, XML, and B-UML all become) is:

| Intermediate | UML profile |
|---|---|
| `Model` (`name`, `basePackage`, entities, enumerations) | the modelled package |
| `Entity` | `«Entity»` on Class |
| `Property` | `«PersistentProperty»` plus optional `«Searchable»` / `«DisplayName»` |
| `Reference.kind` | `«ManyToOne»` / `«OneToMany»` / `«ManyToMany»` |
| `Enumeration` | `«Enumeration»` on a UML Enumeration |

---

## 6. Demonstration Model: Biblioteka

### MagicDraw

Open `metamodel/Biblioteka.mdzip` in MagicDraw 17 (on course lab machines typically `mduml.exe` under the MagicDraw 17 install).

- Package **Biblioteka**: Author, Book, Member, Loan, MembershipStatus  
- Diagram **Biblioteka Domain**  
- Profile **AdminGenProfile** applied to the model  

### Relationships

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

### Portable XML Representation

`models/library.xml` encodes the same Biblioteka content. `generate.ps1` without arguments generates all three showcases (`library`, `student-office`, `event-ticketing`). The B-UML counterpart is `besser/models/library.py`.

Seed travels with the model (Orwell, Le Guin, Calvino; members; two loans). The same rows appear in H2, in the React UI, and in `GET /api/book`. That is part of the model, so the demo does not start from an empty database.

![Library, Authors. Orwell, Le Guin, Calvino with birth year.](images/ui-library-authors.png)

*Authors - `lastName` is `«DisplayName»`. Many-to-many with Book.*

![Library, Books. Nineteen Eighty-Four, The Dispossessed, Invisible Cities.](images/ui-library-books.png)

*Books - `title` is `«DisplayName»`, `isbn` is unique. Same seed as `GET /api/book`.*

![Library, Members. LIB-001 Anna Peterson ACTIVE, LIB-003 Elena Nikolic EXPIRED.](images/ui-library-members.png)

*Members - card number, full name, optional email, `MembershipStatus` as a combo box.*

![Library, Loans. Open loan of Nineteen Eighty-Four; returned Dispossessed.](images/ui-library-loans.png)

*Loans - dates plus `«ManyToOne»` to Book and Member. `LoanService` rejects a due date before the loan date.*

### Student office

This is the supervisor example: if the student office is modelled in BESSER, does the same generator still emit Spring Boot? Yes. The generator does not change. The model does.

Entities: Department, Professor, Course, Student, Enrollment. Status enumeration: ENROLLED, PASSED, FAILED, WITHDRAWN. Professor belongs to a Department. Course has a lecturer and many-to-many assistants. Enrollment points at Student and Course.

`EnrollmentService` (kept): PASSED requires a grade 6-10; ENROLLED or WITHDRAWN must have no grade. API on `:8081` (`/api/department`, `/professor`, `/course`, `/student`, `/enrollment`).

![Student office, Departments. Computing and Control (E2), Power Engineering (E1).](images/ui-student-office-departments.png)

*Departments - `name` is `«DisplayName»`, `code` is unique.*

![Student office, Students. Seed includes E2-163/2023 Laslo Uri and E2-166/2023 Denis Dautovic.](images/ui-student-office-students.png)

*Students - searchable `indexNumber`, `fullName` as display name. The seed is the team.*

![Student office, Professors. Lecturers linked to a Department.](images/ui-student-office-professors.png)

*Professors - `lastName` is `«DisplayName»`. Department is `«ManyToOne»`.*

![Student office, Courses. MBRS (6 ESPB) is in the seed.](images/ui-student-office-courses.png)

*Courses - title, unique code, ESPB, lecturer.*

![Student office, Enrollments. Date, optional grade, status, student, course.](images/ui-student-office-enrollments.png)

*Enrollments - validation: PASSED without a grade is rejected with 400; PASSED with grade 8 is accepted.*

### Event ticketing

Domain from the original project idea. Still a case study, not a hand-built event system.

Entities: Venue, Artist, Event, Customer, Ticket. Status: RESERVED, PAID, CANCELLED, USED. Event belongs to a Venue and has many-to-many artists (`event_performer`). Ticket points at Event and Customer.

`TicketService` (kept): PAID requires `purchasedAt`; price must not be below `Event.basePrice`. API on `:8082`.

![Event ticketing, Venues. Spens Hall and Studio M, Novi Sad.](images/ui-event-venues.png)

*Venues - `name` is `«DisplayName»`. Seed is local.*

![Event ticketing, Artists. Nova Quartet, Signal Loss, City Choir.](images/ui-event-artists.png)

*Artists - display name plus optional genre. Many-to-many with Event.*

![Event ticketing, Customers. Petar Vasic, Sara Kovac.](images/ui-event-customers.png)

*Customers - `fullName` is `«DisplayName»`, email is unique, phone is optional.*

![Event ticketing, Events. Winter Jazz Night, Electronic Sessions, New Year Concert.](images/ui-event-events.png)

*Events - title, `startsAt`, `basePrice`, venue. Ticket price must not fall below this base.*

![Event ticketing, Tickets. A-12 PAID, B-03 RESERVED, A-13 CANCELLED.](images/ui-event-tickets.png)

*Tickets - seat, price, status enum, optional `purchasedAt`. PAID without a timestamp, or a price under `basePrice`, is rejected with 400.*

| Showcase | Entities | Port | Hand-written hook |
|---|---|---|---|
| Library | 4 + enum | 8080 | `LoanService` |
| Student office | 5 + enum | 8081 | `EnrollmentService` |
| Event ticketing | 5 + enum | 8082 | `TicketService` |

---

## 7. Generator

### Invocation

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

| Entry point | Behaviour |
|---|---|
| Terminal | `.\generate.ps1 [library\|student-office\|event-ticketing\|all]` compiles `src/` and executes `admingen.Generator` |
| MagicDraw | AdminGen → Generate exports `models/from-magicdraw.xml`, then executes the same script |
| BESSER | `besser\generate.ps1 [showcase]` runs `AdminGenSpringBootGenerator` (Jinja) into `generated-besser/` |

### Principal Java Types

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

### Templates

Approximately 23 FreeMarker templates are located under `templates/`.

Backend: `pom.ftl`, `application.ftl`, `application_properties.ftl`, `cors_config.ftl`, `rest_exception_handler.ftl`, `entity.ftl`, `enumeration.ftl`, `repository.ftl`, `service_abstract.ftl`, `service_concrete.ftl`, `controller.ftl`, `schema.ftl`, `data_sql.ftl`.

Frontend: `frontend/package.json.ftl`, together with Vite, TypeScript, HTML, application shell, API client, EntityPage, and style templates. Shared chrome lives in `templates/frontend/static/` (copied, not domain-generated): language **EN / SR**, **dark** theme by default with a Light option, and a hamburger drawer on narrow viewports.

`HubGenerator` scans `models/*.xml` and emits `generated/hub/`: one console with tabs for every showcase.

The generated user interface supports **list, search, create, edit, and delete**. The same operations exist on REST (`GET`, `POST`, `PUT`, `DELETE`, plus search by each Searchable field).

### REST written by the template

| Method | Path | Note |
|---|---|---|
| GET | `/api/{table}?page=&size=` | list, pagination |
| GET | `/api/{table}/{id}` | one row |
| GET | `/api/{table}/search/by-{column}?value=` | Searchable |
| POST | `/api/{table}` | create; `beforeSave` |
| PUT | `/api/{table}/{id}` | update; `beforeSave`; React edit form |
| DELETE | `/api/{table}/{id}` | `beforeDelete` / `afterDelete` |

`basePackage` becomes Java packages. `tableName` becomes the URL and the SQL table. Labels become UI text. Nothing is typed twice. `RestExceptionHandler` maps Bean Validation and `IllegalArgumentException` from `beforeSave` to HTTP 400.

### Artefacts Generated per Entity

```mermaid
flowchart LR
  E[Entity Book] --> JPA[Book.java]
  E --> REPO[BookRepository]
  E --> ABS[AbstractBookService]
  E --> SVC[BookService]
  E --> CTL[BookController]
  E --> UI[React EntityPage]
```

Shared artefacts include the Spring Boot application class, CORS configuration, exception handling, H2 settings, and SQL scripts.

---

## 8. Integration of Generated and Hand-Written Code

A generated application almost always needs additional hand-written logic. When the model changes and generation is repeated, that hand-written logic must not be overwritten. This is the standard MBRS topic of integrating generated and hand-written code (two common strategies: protected regions inside the same files, or physical separation of files).

AdminGen uses **physical separation** with **controlled inheritance** (Template Method), not protected regions:

1. `Abstract{Entity}Service` is always regenerated (including extension hooks such as `beforeSave`).  
2. Concrete `{Entity}Service` has two sources. If `handwritten/{showcase}/` holds the class, it is copied into the output on **every** run and overwrites what is there (`REPLACE_EXISTING`), so `handwritten/` is the single source of truth. Otherwise a stub from `service_concrete.ftl` is written **only if the file does not already exist** (`overwrite=false`), so edits made in place survive regeneration.  
3. Demonstration rule in `LoanService`: reject persistence when `dueDate` precedes `loanDate`.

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

Hand-written sources live in `handwritten/{showcase}/` and are copied into the output on every run with `REPLACE_EXISTING` (`Generator.copyHandwrittenSources`). A file already in the output is overwritten by the copy from `handwritten/`.

- Library: `LoanService` (dueDate must not precede loanDate)
- Student office: `EnrollmentService` (passed enrollment needs a grade 6-10)
- Event ticketing: `TicketService` (paid ticket needs `purchasedAt`; price may not be below event base price)

Generated concrete-service stubs (entities with no hand-written class) are written only when the target file is still missing (`overwrite=false`). The next generation copies `handwritten/` again and leaves those stubs alone.

Before rendering, the generator removes stale files from the generator-owned folders of the output (`backend/src`, `sql`, `postman`, `frontend/src`, `frontend/public`), so a renamed or deleted entity leaves no orphaned classes. Concrete `service/{Entity}Service.java` files of entities still in the model are kept; `node_modules`, `target`, `dist` and lock files are not touched.

The `// ADMIN_GEN_MANUAL_BEGIN` / `// ADMIN_GEN_MANUAL_END` comments in the stub and in `handwritten/` are **visual markers only**. The generator does not parse them and does not merge protected regions; preservation comes entirely from the file-level rules above.

---

## 9. MagicDraw Plugin

Sources are located in `plugin/`. After `deploy.ps1`, the plugin is installed into MagicDraw’s `plugins/admingen` directory.  
The environment variable `ADMINGEN_HOME` must reference the repository root so that Generate can locate templates and `generate.ps1`.

### AdminGen Menu

```mermaid
flowchart TB
  AG[AdminGen menu]
  AG --> C[Create Demo Biblioteka Model]
  AG --> S[Show Class Diagram]
  AG --> G[Generate AdminGen app]

  C --> MDZIP[Save metamodel/*.mdzip]
  S --> DIAG[Biblioteka Domain diagram]
  G --> XML[models/from-magicdraw.xml]
  XML --> SEED[merge seeds from models/slug.xml]
  SEED --> PS[generate.ps1]
  PS --> APP[generated/slug]
```

| Action | Effect |
|---|---|
| Create Demo Biblioteka Model | Constructs the profile and Biblioteka content and stores `.mdzip` |
| Show Class Diagram | Rebuilds the diagram **Biblioteka Domain** |
| Generate AdminGen app | Exports XML (writes `label` plus `labelSr`/`labelEn`), copies seeds from `models/{slug}.xml` if present, generates into `generated/{slug}` |

### Plugin Classes

```mermaid
flowchart LR
  AdminGenPlugin --> MainMenuConfigurator
  AdminGenPlugin --> CreateDemoModelAction
  AdminGenPlugin --> ShowClassDiagramAction
  AdminGenPlugin --> AdminGenGenerateAction
  AdminGenGenerateAction --> MagicDrawOpenApiAnalyzer
  AdminGenGenerateAction --> generate_ps1[generate.ps1]
```

### Deployment Scripts

```powershell
cd plugin
.\deploy.ps1                 # install plugin into MagicDraw; restart MagicDraw afterwards
.\rebuild-diagram.ps1        # rebuild Biblioteka.mdzip and diagram
```

If MagicDraw presents a licence or agreement dialogue during scripted execution, confirm with Agree / OK.

---

## 10. Execution

### Required Tools

| Tool | Purpose |
|---|---|
| JDK 17+ (JDK 21 used for generation in this project) | `generate.ps1`, Spring Boot |
| Maven 3.9+ | backend (`mvn` on PATH, or a local Maven installation) |
| Node.js and npm | frontend |
| MagicDraw 17.0.3 | laboratory modelling tool (typical install folder name: `MagicDraw1703`) |
| Python 3.12 + `besser` package | B-UML path (`besser/.venv`, see `besser/requirements.txt`) |
| Academic licence | MagicDraw academic licence key (location depends on the host) |
| Eclipse IDE for Java | plugin source + generated Library classes (optional) |
| Postman | optional collections under `generated/{showcase}/postman/` |

Set `ADMINGEN_HOME` to the absolute path of this AdminGen root so that the MagicDraw plugin resolves `generate.ps1` (also configured by `plugin/deploy.ps1`).

### A0) Demo window

```powershell
cd path\to\admingen
.\AdminGen.bat
```

| Button | Effect |
|---|---|
| Open MagicDraw | `Biblioteka.mdzip` |
| Open Eclipse | `MainMenuConfigurator`, `AdminGenGenerateAction`, Library `Book` / `LoanService` |
| BESSER Generate | Check 1–3 models. Only those are written. CRUD is in the React UI. |
| About | What the window is for |

Student office is checked by default. Eclipse does not start the APIs. Generate runs in a formatted PowerShell console. Walkthrough with every screen: [`DEMO.md`](DEMO.md).

![Desktop launcher, Eclipse page. Open MagicDraw and Open Eclipse.](images/desktop-eclipse.png)

*Eclipse page - MagicDraw holds `Biblioteka.mdzip`. Eclipse holds the plugin and generated Library Java. Neither starts the APIs.*

![Desktop launcher, BESSER page. Student office checked on :8081.](images/desktop-besser.png)

*BESSER page - only checked models are written. Generate starts Spring Boot and Vite.*

![Desktop launcher, About page. Hub :5100 and the three showcase ports.](images/desktop-about.png)

*About page - AdminGen is a generator, not a library app. One hand-written hook per showcase.*

### Typical Execution Sequence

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

### A) One-command demo (recommended)

```powershell
cd path\to\admingen
.\generate.ps1
.\run.ps1
```

Open **http://127.0.0.1:5100/**. Library, Student Office, Event Ticketing; language EN/SR; dark theme by default.

| Surface | URL |
|---|---|
| AdminGen hub | http://127.0.0.1:5100/ |
| Library API | http://127.0.0.1:8080/api/… |
| Student office API | http://127.0.0.1:8081/api/… |
| Event ticketing API | http://127.0.0.1:8082/api/… |
| Library standalone UI | http://127.0.0.1:5173/ (`.\run.ps1 library`) |
| Student office standalone UI | http://127.0.0.1:5174/ |
| Event ticketing standalone UI | http://127.0.0.1:5175/ |

JDK 17+ and Maven 3.9+ are resolved from `JAVA_HOME` / PATH (or `ADMINGEN_JAVA_HOME` / `ADMINGEN_MAVEN`). See `tools/admingen-env.ps1`.

### A2) Execution from BESSER (Jinja)

```powershell
cd path\to\admingen\besser
.\generate.ps1 student-office

cd ..\generated-besser\student-office\backend
mvn spring-boot:run
```

Student-office API (BESSER, same ports as the FreeMarker path): `http://127.0.0.1:8081/api/student` (likewise `/course`, `/enrollment`, `/department`, `/professor`).

### B) Execution from MagicDraw

```mermaid
flowchart TD
  A[Start MagicDraw] --> B[Open Biblioteka.mdzip]
  B --> C[Open Biblioteka Domain]
  C --> D[AdminGen Generate]
  D --> E[Run backend + frontend]
```

### C) Reconstruction of the Model inside MagicDraw

```mermaid
flowchart TD
  N[File New Project] --> C[AdminGen Create Demo Biblioteka Model]
  C --> S[Optional Show Class Diagram]
  S --> G[AdminGen Generate]
```

---

## 11. Mapping from Stereotypes to Generated Code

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

| Model element | Generated artefact |
|---|---|
| Entity Book | Book.java, repository, services, controller |
| PersistentProperty title | column and form field |
| Searchable | filter on the list page |
| DisplayName | label in tables and selection controls |
| ManyToOne book on Loan | foreign key and dropdown |
| ManyToMany Author-Book | join table `book_author` |
| MembershipStatus | Java enumeration and combo box |

---

## 12. Verification Performed

Re-run on 26 September 2026:

- `.\generate.ps1` produced all three FreeMarker showcases; hand-written services were copied from `handwritten/` with `REPLACE_EXISTING`.  
- `besser\generate.ps1` produced all three BESSER showcases.  
- `.\tests\test-parser.ps1`: all parser checks passed.  
- `.\tests\test-showcases.ps1`: **71 passed, 0 failed** (list, search, invalid 400 including ticket undersell, valid create, `tsc` on all seven frontends, MagicDraw seed path included).  
- `.\tests\test-launcher-besser.ps1`: **5 passed, 0 failed** (only the selected showcase is rewritten).
- Generated backends are a **local demo**: no Spring Security, H2 console on, empty password. Do not expose them on a network.  
- Bean Validation (`@NotNull` / `@NotBlank` / `@Valid`) is generated from the model; business rules stay in `beforeSave`.  
- MagicDraw Generate writes the same XML attributes as `models/*.xml` (`label` plus bilingual tags) into `generated/{slug}/`. Seed rows are copied from the matching showcase XML because UML does not store them.  
- Hub console (`generated/hub/`, `:5100`) is produced by `generate.ps1` and started by `run.ps1`.  

Mapping onto the course:

| Lecture topic | Where it is in the project |
|---|---|
| MDE, the model as machine input | the whole pipeline |
| Metamodel / lightweight DSL | AdminGenProfile |
| Static semantics | analyzer; same kind of rules as the OCL assignment |
| Code generation | FreeMarker, Jinja |
| MagicDraw OpenAPI | plugin, Eclipse project |
| Integration of hand-written code | Generation Gap, `beforeSave` |
| BESSER / B-UML | same generator, other front-end |

---

## 13. Demonstration Procedure

The system is demonstrated through the desktop launcher `AdminGen.bat`: the MagicDraw / Eclipse page first, then the BESSER page and the React UI. The hub console aggregates all three showcases.

Recommended order: MagicDraw and Eclipse → UI test on Library → BESSER generate → the same UI test on Student office → the code of that path.

```mermaid
flowchart LR
  D1[1. MagicDraw and Eclipse] --> D2[2. React UI Library]
  D2 --> D3[3. BESSER generate]
  D3 --> D4[4. React UI Student office]
```

| Question | Concise answer |
|---|---|
| What constitutes the DSL? | UML profile AdminGenProfile (MagicDraw) or B-UML class model (BESSER) |
| Where is static semantics defined? | OCL assignment and `ModelParser.validate` / BESSER analyzer |
| How is code generated? | FreeMarker (labs) or Jinja (BESSER) over the same intermediate model |
| How are manual modifications preserved? | Abstract service is regenerated; concrete service is retained |
| Why XML, MagicDraw and BESSER? | Same generator; MagicDraw is the lab front-end; BESSER is the B-UML front-end; XML runs offline |
| Is the generator domain-independent? | Yes: swap the model (library / student office / events) without changing generator code |

---

## 14. Paths and Environment on a Typical Host

| Item | Location |
|---|---|
| Project root | the repository root |
| MagicDraw | MagicDraw 17 install on the host (lab machines often use `MagicDraw1703`) |
| Deployed plugin | `<MagicDraw>/plugins/admingen` (after `deploy.ps1`) |
| `ADMINGEN_HOME` | absolute path to this AdminGen root (required for MagicDraw Generate) |
| Maven | Maven 3.9+ with `mvn` available on PATH |
| JDK for generation | JDK 17+ (Temurin 21 used in this project) |
| JDK for MagicDraw | MagicDraw bundled JRE / Java 8 |

---

## 15. Editable versus Regenerated Artefacts

```mermaid
flowchart LR
  subgraph EditOK[Edit freely]
    XML2[models/*.xml]
    BUML3[besser/models/*.py]
    FTL2[templates ftl / jinja]
    SRC2[src/admingen and besser/]
    SVC2[handwritten/* Service.java]
    MD2[Biblioteka.mdzip via UI]
  end
  subgraph Dont[Overwritten on generate]
    ENT[generated entities]
    CTL2[controllers]
    ABS2[Abstract Service]
    FE3[most frontend files]
  end
```

Safe to modify: model XML, B-UML Python models, FreeMarker and Jinja templates, generator sources, files under `handwritten/`, and the MagicDraw project through the modelling interface.

Most content under `generated/` and `generated-besser/` should not be edited by hand. The exception is concrete service classes copied from `handwritten/` (for example `LoanService`).

---

## 16. BESSER / B-UML Path

BESSER has no Spring Boot admin generator, so AdminGen supplies one (`besser/admingen_besser/generator.py` implements `GeneratorInterface`). The analyzer maps a B-UML `DomainModel` onto the same intermediate model used by FreeMarker.

| Showcase | B-UML file | Supervisor relevance |
|---|---|---|
| Library | `besser/models/library.py` | same demo as MagicDraw |
| Student office | `besser/models/student_office.py` | "if you modeled a student office in BESSER..." |
| Event ticketing | `besser/models/event_ticketing.py` | original idea-PDF domain |

```powershell
cd besser
.\generate.ps1 student-office
```

Output: `generated-besser/student-office/`. Details: [`besser/README.md`](../besser/README.md).
