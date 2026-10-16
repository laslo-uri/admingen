# Demo

```powershell
.\AdminGen.bat
```

WPF window. Dark / light, EN / SR. MagicDraw is the model. Eclipse is the plugin source. BESSER generates the checked models, then starts Spring Boot and the React UI. Neither Eclipse nor MagicDraw starts the APIs.

## Desktop launcher

### Eclipse

Opens MagicDraw 17 on `metamodel/Biblioteka.mdzip` (menu **AdminGen** is the plugin). Opens Eclipse on `MainMenuConfigurator`, `AdminGenGenerateAction`, generated Library `Book` / `LoanService`, and `student_office.py`. Do not Run from Eclipse.

![Desktop launcher, Eclipse page. Two actions: Open MagicDraw (Biblioteka.mdzip) and Open Eclipse (plugin + generated Library Java).](images/desktop-eclipse.png)

*Desktop launcher - Eclipse page. MagicDraw holds the model. Eclipse holds the plugin and the generated Library classes. Generate is the MagicDraw menu, or `generate.ps1`.*

### BESSER

Check the models you want. **Generate** writes those apps in a formatted PowerShell console, then starts Spring Boot and Vite. Student office is checked by default (`:8081`). **Open React UI** starts the BESSER stack if it is down.

![Desktop launcher, BESSER page. Checkboxes for Library :8080, Student office :8081 (checked), Event ticketing :8082. Buttons Generate and Open React UI.](images/desktop-besser.png)

*Desktop launcher - BESSER page. Only checked models are written. Same generator, B-UML input, Jinja templates.*

### About

States the contract: AdminGen is a generator, not a library app. One hand-written hook per showcase. Hub after `run.ps1`: `http://127.0.0.1:5100/`. Library `:8080`, student office `:8081`, event ticketing `:8082`.

![Desktop launcher, About page. Explains that AdminGen generates Spring Boot, React, and SQL from a model, and lists the hub and showcase ports.](images/desktop-about.png)

*Desktop launcher - About page. The product is the generator. The three apps are evidence.*

---

```powershell
.\generate.ps1
.\run.ps1
```

| | URL |
|---|---|
| Hub | http://127.0.0.1:5100/ |
| Library API | http://127.0.0.1:8080 |
| Student office API | http://127.0.0.1:8081 |
| Event ticketing API | http://127.0.0.1:8082 |
| BESSER Student office UI | http://127.0.0.1:5174/ |

Same chrome on every showcase: sidebar of entities, search on `«Searchable»` fields, table, New form, Edit / Delete. Only the model changes. Same check on both paths: list → invalid save (hook) → valid save.

1. MagicDraw / Eclipse - Library on `:8080`, then `LoanService`.
2. BESSER - Student office on `:5174`, then `student_office.py` and `EnrollmentService`.

## Student office (`StudentOffice`, `:8081`)

CRUD views generated from the student-office model. Seed carries our index numbers and the course MBRS. Hand-written hook: `EnrollmentService` (PASSED needs a grade 6–10).

### Departments

![Student office, Departments. Table of Computing and Control (E2) and Power Engineering (E1). Search on Name. New Department form with Name and Code.](images/ui-student-office-departments.png)

*Departments - `name` is `«DisplayName»`, `code` is unique. Seed: E2 Computing and Control, E1 Power Engineering.*

### Students

![Student office, Students. Rows include E2-163/2023 Laslo Uri and E2-166/2023 Denis Dautovic. Search on Index Number. New Student form.](images/ui-student-office-students.png)

*Students - searchable `indexNumber`, `fullName` as display name, optional email, required study year. The seed is the team.*

### Professors

![Student office, Professors. Gordana Milosavljevic, Nenad Todorovic, Ivan Markovic, each linked to a Department. Search on First Name.](images/ui-student-office-professors.png)

*Professors - `lastName` is `«DisplayName»`. Department is `«ManyToOne»`; the select shows the department display name.*

### Courses

![Student office, Courses. Rapid Software Development Methodologies (MBRS, 6 ESPB), Software Engineering, Electrical Measurements. Lecturer last names in the last column.](images/ui-student-office-courses.png)

*Courses - title, unique code, ESPB, lecturer. MBRS is in the seed so the demo is visibly ours.*

### Enrollments

![Student office, Enrollments. Date, optional grade, status PASSED / ENROLLED / FAILED, student and course columns. New Enrollment form with date, grade, status, student, course.](images/ui-student-office-enrollments.png)

*Enrollments - join of Student and Course plus date, optional grade, and status enum. This is the oral test: PASSED without a grade must 400; PASSED + 8 must stay.*

## Library (`Library`, `:8080`)

CRUD views generated from the Biblioteka / Library model. Seed: Orwell, Le Guin, Calvino; two loans. Hand-written hook: `LoanService` (due date must not precede loan date).

### Authors

![Library, Authors. George Orwell 1903, Ursula Le Guin 1929, Italo Calvino 1923. Search on First Name. New Author form.](images/ui-library-authors.png)

*Authors - `lastName` is `«DisplayName»`. Many-to-many with Book.*

### Books

![Library, Books. Nineteen Eighty-Four, The Dispossessed, Invisible Cities, with ISBN, year, and page count. Search on Title.](images/ui-library-books.png)

*Books - `title` is `«DisplayName»`, `isbn` is unique. Same rows appear in H2 and in `GET /api/book`.*

### Members

![Library, Members. LIB-001 Anna Peterson ACTIVE, LIB-002 Mark Johnson ACTIVE, LIB-003 Elena Nikolic EXPIRED. Status is an enum. New Member form.](images/ui-library-members.png)

*Members - card number, full name, optional email, `MembershipStatus` enumeration (ACTIVE / EXPIRED) as a combo box.*

### Loans

![Library, Loans. Loan date, due date, optional return date, book title, member name. One open loan (Nineteen Eighty-Four / Anna Peterson) and one returned (The Dispossessed / Mark Johnson).](images/ui-library-loans.png)

*Loans - `«ManyToOne»` to Book and Member. Oral test: due date before loan date must 400; valid dates must stay.*

## Event ticketing (`EventTicketing`, `:8082`)

CRUD views generated from the event-ticketing model. Same chrome. Hand-written hook: `TicketService` (PAID needs `purchasedAt`; price must not undersell `Event.basePrice`).

### Venues

![Event ticketing, Venues. Spens Hall, Novi Sad, capacity 11000; Studio M, Novi Sad, capacity 450. Search on Name. New Venue form.](images/ui-event-venues.png)

*Venues - `name` is `«DisplayName»`. Seed is local (Spens Hall, Studio M).*

### Artists

![Event ticketing, Artists. Nova Quartet / Jazz, Signal Loss / Electronic, City Choir / Classical. Search on Name. New Artist form with Name and Genre.](images/ui-event-artists.png)

*Artists - display name plus optional genre. Events link artists many-to-many (`event_performer`). The generator still does not know this is a concert.*

### Customers

![Event ticketing, Customers. Petar Vasic and Sara Kovac, email required, phone optional. Search on Full Name.](images/ui-event-customers.png)

*Customers - `fullName` is `«DisplayName»`, email is unique, phone is optional. Ticket points at Customer.*

### Events

![Event ticketing, Events. Winter Jazz Night at Studio M, Electronic Sessions and New Year Concert at Spens Hall, with startsAt and basePrice.](images/ui-event-events.png)

*Events - title, start timestamp, `basePrice`, `«ManyToOne»` Venue. `TicketService` refuses a price below this base.*

### Tickets

![Event ticketing, Tickets. Seat A-12 PAID, B-03 RESERVED, A-13 CANCELLED, with price, purchasedAt, event and customer. New Ticket form.](images/ui-event-tickets.png)

*Tickets - seat label, price, status enum (RESERVED / PAID / CANCELLED / USED), optional `purchasedAt`. Oral test: PAID without a timestamp, or a price under `Event.basePrice`, must 400.*

---

Optional REST collections: `generated/{showcase}/postman/` (see [`../legacy/postman/`](../legacy/postman/README.md)).

[DOCUMENTATION.md](DOCUMENTATION.md)
