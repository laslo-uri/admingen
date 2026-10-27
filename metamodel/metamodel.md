# AdminGen - metamodel (tekstualna definicija)

> Specifikacija metamodela / UML profila `AdminGenProfile`.  
> Za MagicDraw korake vidi `PROFILE.md`. Portable instanca za generator: `models/library.xml`.

Metamodel opisuje poslovni model administrativne (CRUD) aplikacije. Instanca metamodela
(XML u `models\`, ili MagicDraw UML sa stereotipima) je ulaz za FreeMarker generator.

## 1. Klase metamodela

### Model
Koren modela; odgovara UML paketu sa primenjenim profilom.

| Atribut | Tip | Obaveznost | Opis |
|---|---|---|---|
| `name` | String | 1 | Naziv poslovnog modela (npr. `Library`) |
| `basePackage` | String | 1 | Osnovni Java paket generisanog koda (npr. `com.ftn.library`) |

Sadrži: `entities: Entity[0..*]` (kompozicija), `enumerations: Enumeration[0..*]` (kompozicija).

### Entity  (odgovara stereotipu `«Entity»` na UML klasi)

| Atribut | Tip | Obaveznost | Opis |
|---|---|---|---|
| `name` | String | 1 | Ime klase (PascalCase) |
| `tableName` | String | 1 | Ime tabele u bazi |
| `labelSr` / `labelEn` | String | 1 / 1 | Labela za UI (srpski/engleski) |
| `pluralLabel` | String | 1 | Labela za tabelarni pregled / meni |

Sadrži: `properties: Property[1..*]` (kompozicija), `references: Reference[0..*]` (kompozicija).

### Property  (odgovara `«PersistentProperty»` + `«Searchable»` + `«DisplayName»`)

| Atribut | Tip | Obaveznost | Podrazumevano | Opis |
|---|---|---|---|---|
| `name` | String | 1 | - | Ime atributa (camelCase) |
| `type` | String | 1 | - | `String`, `Integer`, `Long`, `Boolean`, `LocalDate`, `LocalDateTime`, `BigDecimal` ili ime `Enumeration`-a |
| `columnName` | String | 0..1 | = `name` | Ime kolone |
| `nullable` | Boolean | 0..1 | `true` | Da li kolona sme biti NULL |
| `unique` | Boolean | 0..1 | `false` | UNIQUE ograničenje |
| `length` | Integer | 0..1 | `255` | Dužina za `String` kolone |
| `searchable` | Boolean | 0..1 | `false` | Ulazi u pretragu/filtere liste (`«Searchable»`) |
| `displayName` | Boolean | 0..1 | `false` | Predstavlja entitet u padajućim listama (`«DisplayName»`) |

### Reference  (odgovara `«ManyToOne»` / `«OneToMany»` / `«ManyToMany»` na kraju asocijacije)

| Atribut | Tip | Obaveznost | Podrazumevano | Opis |
|---|---|---|---|---|
| `name` | String | 1 | - | Ime polja u izvornom entitetu |
| `target` | Entity | 1 | - | Ciljni entitet (referenca, ne kompozicija) |
| `kind` | RefKind | 1 | - | `ManyToOne` \| `OneToMany` \| `ManyToMany` |
| `mappedBy` | String | 0..1 | - | Inverzna strana (obavezno za `OneToMany` i inverzni `ManyToMany`) |
| `fetch` | String | 0..1 | `LAZY` | `LAZY` \| `EAGER` |
| `cascade` | String | 0..1 | - | JPA cascade tip (npr. `ALL`) |
| `nullable` | Boolean | 0..1 | `true` | Samo za `ManyToOne` (FK kolona) |
| `joinColumn` | String | 0..1 | `name + "_id"` | Samo za `ManyToOne` |
| `joinTable` | String | 0..1 | - | Samo za vlasničku stranu `ManyToMany` |

### Enumeration  (odgovara stereotipu `«Enumeration»`)

| Atribut | Tip | Obaveznost |
|---|---|---|
| `name` | String | 1 |
| `labelSr` | String | 0..1 |

Sadrži: `literals: EnumLiteral[1..*]` (kompozicija); `EnumLiteral` ima `name: String[1]` i `label: String[0..1]`.

## 2. Pravila statičke semantike (OCL)

Pravila se danas proveravaju u kodu, pre svakog generisanja: `ModelParser.validate`
(`src/admingen/parser/ModelParser.java`, XML i MagicDraw put) i `validate` u
`besser/admingen_besser/analyzer.py` (BESSER put). Isti spisak je opisan u
`docs/DOCUMENTATION*.md`, poglavlje 5. U MagicDraw profilu (`AdminGenProfile.mdzip`) ova
pravila **nisu** zakačena kao izvršna OCL ograničenja; OCL ispod je njihova specifikacija
nad klasama iz poglavlja 1, a svako pravilo ima negativan test u
`tests/parser/ModelParserTest.java`. Isti tekst stoji u `AdminGenProfile.profile.uml` kao
osam `uml:Constraint` elemenata (`OpaqueExpression`, jezik `OCL`); pri izmeni pravila
menjati oba mesta, kao i `ModelParser` i analyzer.

```ocl
-- 1. Tačno jedan displayName po entitetu
context Entity inv oneDisplayName:
  self.properties->select(p | p.displayName)->size() = 1

-- 2. Jedinstvena imena entiteta i tabela
context Model inv uniqueNames:
  self.entities->isUnique(e | e.name) and self.entities->isUnique(e | e.tableName)

-- 3. Jedinstvena imena članova (atributi i reference) u entitetu
context Entity inv uniqueMembers:
  self.properties.name->union(self.references.name)->size()
    = self.properties->size() + self.references->size()

-- 4. Cilj reference postoji u modelu
context Model inv targetExists:
  self.entities->forAll(e | e.references->forAll(r | self.entities->includes(r.target)))

-- 5. OneToMany mora imati mappedBy
context Reference inv oneToManyInverse:
  self.kind = RefKind::OneToMany implies not self.mappedBy.oclIsUndefined()

-- 6. Vlasnički ManyToMany (bez mappedBy) mora imati joinTable
context Reference inv owningManyToManyJoinTable:
  (self.kind = RefKind::ManyToMany and self.mappedBy.oclIsUndefined())
    implies not self.joinTable.oclIsUndefined()

-- 7. mappedBy imenuje postojeću referencu na ciljnom entitetu
context Reference inv mappedByExists:
  not self.mappedBy.oclIsUndefined()
    implies self.target.references->exists(r | r.name = self.mappedBy)

-- 8. Tip atributa je primitivan ili enumeracija iz istog modela
context Model inv validTypes:
  self.entities.properties->forAll(p |
    Set{'String', 'Integer', 'Long', 'Boolean', 'LocalDate', 'LocalDateTime', 'BigDecimal'}
      ->includes(p.type)
    or self.enumerations->exists(en | en.name = p.type))
```

Seed redovi (`<seed><row>`) prolaze dodatne provere koje se teško zapisuju kao OCL nad
profilom, pa postoje samo u kodu: poznati atributi, obavezne vrednosti, format vrednosti po
tipu, postojeći literal enumeracije, redni broj ciljnog seed reda u opsegu i zabrana
seed-ovanja inverzne strane veze.

## 3. Dijagram (mermaid classDiagram)

```mermaid
classDiagram
    class Model {
        +String name
        +String basePackage
    }
    class Entity {
        +String name
        +String tableName
        +String labelSr
        +String labelEn
        +String pluralLabel
    }
    class Property {
        +String name
        +String type
        +String columnName
        +Boolean nullable
        +Boolean unique
        +Integer length
        +Boolean searchable
        +Boolean displayName
    }
    class Reference {
        +String name
        +RefKind kind
        +String mappedBy
        +String fetch
        +String cascade
        +Boolean nullable
        +String joinColumn
        +String joinTable
    }
    class Enumeration {
        +String name
        +String labelSr
    }
    class EnumLiteral {
        +String name
        +String label
    }
    class RefKind {
        <<enumeration>>
        ManyToOne
        OneToMany
        ManyToMany
    }

    Model "1" *-- "0..*" Entity : entities
    Model "1" *-- "0..*" Enumeration : enumerations
    Entity "1" *-- "1..*" Property : properties
    Entity "1" *-- "0..*" Reference : references
    Reference "0..*" --> "1" Entity : target
    Reference --> RefKind : kind
    Enumeration "1" *-- "1..*" EnumLiteral : literals
```

## 4. Mapiranje na planirani UML profil (MagicDraw)

| Metamodel klasa/atribut | UML profil |
|---|---|
| `Entity` | `«Entity»` na `Class` (tagovi `tableName`, `labelSr`, `labelEn`, `pluralLabel`) |
| `Property` | `«PersistentProperty»` na `Property` (tagovi `columnName`, `unique`, `nullable`, `length`) |
| `Property.searchable` | `«Searchable»` na `Property` |
| `Property.displayName` | `«DisplayName»` na `Property` |
| `Reference.kind` | `«ManyToOne»` / `«OneToMany»` / `«ManyToMany»` na kraju asocijacije (tagovi `fetchType`, `cascade`) |
| `Enumeration` | `«Enumeration»` na UML `Enumeration` |
