# MBRS - Ideja za timski projekat

> Predaja: **`../docs/AdminGen-project-idea.pptx`** (7 slajdova).  
> Regeneracija PPT: `python build_pptx.py`.  
> Implementacija: koren repozitorijuma (generator + tri generisane aplikacije).

---

## 1. Naslov

**AdminGen - model-driven generator full-stack CRUD administracije**
(MagicDraw UML profil, prenosivi XML i BESSER / B-UML kao ulazi; FreeMarker i Jinja kao motori)

## 2. Domen i motivacija

Predmet MBRS se bavi brzim razvojem: modeli koje mašina može da pročita, pa generator umesto
ručnog prepisivanja istih slojeva. Timski projekat zato nije „aplikacija biblioteke" ili „sistem
karata", nego **jezik + generator**. Domeni (biblioteka, studentska služba, prodaja karata) su
studije slučaja kojima se dokazuje da je generator nezavisan od posla.

Administrativne (back-office) aplikacije - evidencije, šifarnici, CRUD pregledi sa pretragom i
vezama među entitetima - čine veliki deo poslovnog softvera i pišu se uvek po istoj šemi. Ideja
projekta: poslovni model se opiše UML dijagramom klasa sa stereotipima (laki DSL preko UML
profila), prenosivim XML-om ili B-UML modelom u BESSER-u; analyzer ga statički proveri, a šabloni
(FreeMarker na laboratorijskom putu, Jinja na BESSER putu) daju odmah pokretljivu aplikaciju
(backend + frontend + SQL). Ručno ostaje samo ono što se u modelu ne može reći - jedna mala
funkcija uz generisani servis, po obrascu Generation Gap.

## 3. Skica metamodela (UML profil - ključni koncepti)

Profil `AdminGenProfile` nad UML dijagramom klasa:

| Stereotip | Primenjuje se na | Tag definicije (izbor) |
|---|---|---|
| `«Entity»` | Class | `tableName`, `labelSr/labelEn`, `pluralLabel` |
| `«PersistentProperty»` | Property | `columnName`, `unique`, `nullable`, `length` |
| `«Searchable»` | Property | uključuje atribut u pretragu/filtere liste |
| `«DisplayName»` | Property | atribut koji predstavlja entitet u padajućim listama |
| `«Enumeration»` | Enumeration | generiše se kao Java enum + combo box na UI |

Veze među entitetima se čitaju sa standardnih UML krajeva asocijacija (multiplicitet, mappedBy,
joinTable); nisu potrebni dodatni stereotipi.

Statička semantika se proverava invarijantama u stilu OCL-a (npr. svaki `«Entity»` ima tačno
jedan `«DisplayName»`; jedinstven `tableName`; ispravni `mappedBy` i `joinTable`), izvršenim u
parseru i u BESSER analyzeru, tako da prenosivi put ne zavisi od MagicDraw-a.

## 4. Šta se generiše

Iz jednog modela generator proizvodi:

- **Backend (Spring Boot):** JPA entitete, Spring Data repozitorijume, apstraktne servise sa
  `beforeSave` kukom, REST kontrolere (CRUD + paginacija + pretraga po `«Searchable»` poljima),
  `application.properties`, H2 šemu i seed podatke iz modela.
- **Frontend (React + TypeScript + Vite):** tabelarni pregled po entitetu (paginacija, pretraga),
  forme za kreiranje i izmenu sa validacijom iz modela (`nullable`, `length`), padajuće liste za
  reference (prikaz preko `«DisplayName»`), navigacioni meni po entitetima, hub konzolu (:5100)
  koja objedinjuje sve generisane aplikacije.
- **Integracija ručno pisanog koda** (tema P06): obrazac Generation Gap - `Abstract*Service` se
  uvek regeneriše, konkretni `*Service` se piše samo ako ne postoji, pa regeneracija ne gazi
  ručne izmene.

## 5. Tehnološki stek

- **Modelovanje:** MagicDraw (UML dijagram klasa + profil `AdminGenProfile`), prenosivi XML,
  BESSER / B-UML (Python); invarijante statičke semantike u parseru i analyzeru
- **Plugin:** Java, MagicDraw OpenAPI (Eclipse projekat kao na vežbama), meni
  **AdminGen → Generate AdminGen app**
- **Generator:** FreeMarker šabloni (`.ftl`) po artefaktu na laboratorijskom putu; Jinja šabloni
  na BESSER putu; zajednički međumodel (Entity, Property, Reference, Enumeration)
- **Ciljne tehnologije generisanog koda:** Spring Boot 3 (Java 17), Spring Data JPA, H2,
  React 18 + TypeScript + Vite

## 6. Nacrt PPT prezentacije (7 slajdova)

1. **Naslov i tim** - naziv projekta, članovi tima, predmet/školska godina.
2. **Problem i motivacija** - repetitivnost CRUD administracije; zašto MDE pristup.
3. **Pregled rešenja** - pipeline: tri ulaza → analiza + validacija → međumodel → FreeMarker /
   Jinja → generisana aplikacija.
4. **Metamodel / UML profil** - stereotipi i tag definicije; primer invarijanti statičke semantike.
5. **Šta se generiše** - spisak artefakata (backend, frontend, šema baze, hub).
6. **Demo scenario** - tri studije slučaja i UI test poslovnog pravila (odbijen pa prihvaćen save).
7. **Realizacija i podela zadataka** - faze, ko šta radi, rizici i kako su pokriveni.

## 7. Zašto je ideja odbranjiva

- Tačno prati arhitekturu sa vežbi (MagicDraw plugin + FreeMarker) - nema tehnološkog rizika.
- Jasna veza sa svim temama kursa: metamodel/profil (P02, P04), OCL (P03), generisanje koda (P05),
  integracija generisanog i ručnog koda (P06).
- Obim se lako skalira: minimalna verzija = backend CRUD; proširenja = frontend, BESSER put,
  hub konzola, testovi.
