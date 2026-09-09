# AdminGenProfile - UML profil (specifikacija za MagicDraw)

Ovaj dokument + `AdminGenProfile.profile.uml` opisuju lightweight UML profil koji se
u MagicDraw-u kreira kao profile dijagram i čuva u `.mdzip`. Binarna `.mdzip` datoteka
zahteva MagicDraw UI - ovde je kompletna specifikacija za ručnu izradu (10-15 min na labu).

## Stereotipi

| Stereotip | Meta-klasa | Tag definicije |
|---|---|---|
| `Entity` | Class | `tableName: String`, `labelSr: String`, `labelEn: String`, `pluralLabel: String` |
| `PersistentProperty` | Property | `columnName: String`, `unique: Boolean=false`, `nullable: Boolean=true`, `length: Integer=255` |
| `Searchable` | Property | *(marker)* |
| `DisplayName` | Property | *(marker)* |
| `Enumeration` | Enumeration | `labelSr: String` |
| `ManyToOne` | Property (association end) | `fetchType: String=LAZY`, `cascade: String`, `joinColumn: String`, `nullable: Boolean=true` |
| `OneToMany` | Property | `mappedBy: String`, `fetchType: String=LAZY`, `cascade: String` |
| `ManyToMany` | Property | `mappedBy: String`, `joinTable: String`, `fetchType: String=LAZY` |

## OCL (statička semantika)

Ista pravila kao u `metamodel.md` / `ModelParser.validate`:

1. Svaki `«Entity»` ima tačno jedan `«DisplayName»` atribut.
2. Imena entiteta i `tableName` su jedinstvena.
3. `«OneToMany»` mora imati `mappedBy`.
4. Vlasnički `«ManyToMany»` mora imati `joinTable`.
5. Tip `«PersistentProperty»` je primitivan ili postojeća enumeracija.

## Koraci u MagicDraw-u (automatizovano na ovom PC-ju)

1. Pokrenuti MagicDraw 17.
2. **File → New Project**.
3. **AdminGen → Create Demo Biblioteka Model** - kreira stereotipe + Biblioteka model i snima:
   - `metamodel/AdminGenProfile.mdzip`
   - `metamodel/Biblioteka.mdzip`
4. (Opciono) **AdminGen → Generate AdminGen app**.

Ručna izrada profil dijagrama i dalje je opisana u lab materijalu; plugin Create Demo
zamenjuje 10-15 min kliktanja istim stereotipima/tagovima.

Do tada / bez MagicDraw UI generator koristi `models/library.xml`.
