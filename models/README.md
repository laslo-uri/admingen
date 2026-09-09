# Portable XML models

These are the showcase inputs for `generate.ps1` (FreeMarker path).
Each file is a complete AdminGen model: entities, properties, associations, enumerations.

| File | Domain |
|---|---|
| `library.xml` | Biblioteka (Author, Book, Member, Loan) |
| `student-office.xml` | Studentska služba |
| `event-ticketing.xml` | Event ticketing |

`from-magicdraw.xml` is written by the MagicDraw plugin and is gitignored.
The plugin writes the same attributes as these files (`label`, `nullable` on
ManyToOne, etc.) and copies `<seed>` blocks from the matching showcase XML so
the generated app is not empty.

B-UML equivalents live in `../besser/models/`.
