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

## 2. Pravila statičke semantike (OCL - vezuje se na Assignment 1)

Parser (`ModelParser.validate`) sprovodi sledeća pravila; u MagicDraw verziji ista pravila
biće izražena kao OCL invarijante nad profilom:

1. **Tačno jedan `displayName` po entitetu**
   `context Entity inv oneDisplayName: self.properties->select(displayName)->size() = 1`
2. **Cilj reference mora postojati u modelu**
   `context Reference inv targetExists: self.model.entities->includes(self.target)`
3. **`OneToMany` mora imati `mappedBy`**
   `context Reference inv oneToManyInverse: self.kind = RefKind::OneToMany implies self.mappedBy <> null`
4. **Jedinstvena imena entiteta i tabela**
   `context Model inv uniqueNames: self.entities->isUnique(name) and self.entities->isUnique(tableName)`
5. **Tip atributa je primitivan ili postojeća enumeracija**
   `context Property inv validType: primitiveTypes->includes(self.type) or self.model.enumerations->exists(e | e.name = self.type)`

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
