# Assignment 1 — OCL pravila za meta-model / OCL Rules for the Meta-Model

| | |
|---|---|
| **Student** | Laslo Uri |
| **Indeks** | E2-163/2023 |
| **Predmet** | MBRS — Metodologije brzog razvoja softvera (FTN, master, 1. semestar) |
| **Zadatak** | Assignment 1 — OCL rules for meta-model (10 poena, 50% teorijskog dela ispita) |
| **Datum** | 6. avgust 2026. |

---

## 1. Meta-model na koji se pravila odnose

Pravila su pisana za **meta-model jezika za crtanje blok dijagrama algoritama** definisan na 2. predavanju (izvor: `MBRS - P02 - Projektovanje meta-modela.pptx`, MagicDraw model `Metamodel.mdzip` i slika meta-modela `P02 - metamodel - image.docx`). Domen jezika: algoritmi za računanje matematičkih izraza; operatori `+ - * /`; tipovi operanada `integer` i `float`; operatori poređenja `== != > >= < <=`. Ključni zahtev sa predavanja: model zasnovan na ovom meta-modelu mora biti **100% izvršiv**.

### 1.1 Klase meta-modela (iz `Metamodel.mdzip`)

- **`Element`** *(apstraktna)* — koren hijerarhije; svaki element može imati komentare.
- **`Comment`** — `text : String`; povezan sa elementima koje opisuje.
- **`Statement`** *(apstraktna, nasleđuje `Element`)* — korak algoritma; ima referencu `next : Statement [0..1]` na sledeći korak.
  - **`Start`**, **`End`** — početak i kraj algoritma.
  - **`Input`** — učitava vrednosti u promenljive (`Variable [*]`).
  - **`Output`** — ispisuje vrednosti izraza (`Expression [*]`).
  - **`AssignamentStatement`** — dodela: jedna `Variable [1]` i jedan `Expression [1]`.
  - **`Choice`** — grananje: `left : Expression [1]`, `right : Expression [1]`, jedan `ComparationOperand [1]`, i dve izlazne grane `nextIfTrue : Statement [1] {subsets next}` i `nextIfFalse : Statement [1]`.
- **`ExpressionPart`** *(apstraktna, nasleđuje `Element`)* — sve što može biti deo izraza.
  - **`Expression`** — sastoji se od delova `ExpressionPart [*]` (operandi, operatori, ugnježdeni izrazi).
  - **`Operand`** *(apstraktna)* → **`ArithmeticOperand`** *(apstraktna)* sa konkretnim `Add`, `Substraction`, `Multiply`, `Div`; → **`ComparationOperand`** *(apstraktna)* — po napomeni sa dijagrama treba dodati konkretne operatore poređenja (`==`, `!=`, `>`, `>=`, `<`, `<=`).
  - **`TypedElement`** *(apstraktna)* — `value`; ima tačno jedan `DataType [1]`.
    - **`Constant`** — konstanta.
    - **`Variable`** — `name : String`.
- **`DataType`** *(apstraktna)* sa konkretnim **`Integer`**, **`Float`**, **`Boolean`**.

### 1.2 Pretpostavke (assumptions)

Materijali su na nekim mestima nedorečeni, pa pravila počivaju na sledećim eksplicitnim pretpostavkama:

1. **Imena krajeva asocijacija:** krajevi bez imena u modelu dobijaju podrazumevano OCL ime — ime ciljne klase sa malim početnim slovom: `Element.comment`, `Comment.element`, `Input.variable`, `Output.expression`, `AssignamentStatement.variable`, `AssignamentStatement.expression`, `Choice.comparationOperand`, `TypedElement.dataType`, `Expression.expressionPart`.
2. **Multiplicitet `next`:** na slici meta-modela `next` je `0..1` (samo `End` nema sledbenika) — to koristimo, iako XMI zapis ne navodi eksplicitne granice.
3. **Sudar imena sa OCL primitivima:** klase `Integer`, `Float` i `Boolean` iz meta-modela dele imena sa OCL primitivnim tipovima. U pravilima se ta imena odnose na **klase meta-modela** (po potrebi bi se kvalifikovala imenom paketa, npr. `metamodel::Integer`).
4. **`TypedElement.value`** tretiramo kao `String` (tip nije naveden u modelu).
5. Koriste se OCL 2.3+ operacije (`closure`, `selectByKind`); pravila su pisana prema OCL 2.4 specifikaciji koja je deo materijala uz P03.

### 1.3 Pomoćna definicija

Za pravila o toku algoritma korisna je pomoćna operacija koja vraća skup direktnih sledbenika iskaza (kod `Choice` su to obe grane, kod ostalih `next`):

```ocl
context Statement
def: successors() : Set(Statement) =
    if self.oclIsKindOf(Choice)
    then Set{self.oclAsType(Choice).nextIfTrue,
             self.oclAsType(Choice).nextIfFalse}
    else self.next->asSet()
    endif
```

---

## 2. OCL pravila

### A) Tok algoritma (control flow)

---

#### R01 — Tačno jedan početak

**SR:** Algoritam ima tačno jedan `Start` element.

**EN:** An algorithm has exactly one `Start` element.

```ocl
context Start
inv exactlyOneStart:
    Start.allInstances()->size() = 1
```

---

#### R02 — Postoji bar jedan kraj

**SR:** Algoritam ima bar jedan `End` element.

**EN:** An algorithm has at least one `End` element.

```ocl
context Start
inv atLeastOneEnd:
    End.allInstances()->notEmpty()
```

*Napomena: kontekst je `Start` (koji po R01 uvek postoji), jer invarijanta pisana u kontekstu `End` ne bi bila proverena ni na jednoj instanci kada `End` uopšte ne postoji.*

---

#### R03 — Start nema prethodnika

**SR:** Nijedan iskaz ne sme pokazivati na `Start` — ni preko `next`, ni preko grana grananja.

**EN:** No statement may point to a `Start` element — neither via `next` nor via the branches of a `Choice`.

```ocl
context Start
inv startHasNoPredecessor:
    Statement.allInstances()->forAll(s | s.successors()->excludes(self))
```

---

#### R04 — End nema sledbenika

**SR:** `End` element nema sledeći iskaz.

**EN:** An `End` element has no successor statement.

```ocl
context End
inv endHasNoSuccessor:
    self.next->isEmpty()
```

---

#### R05 — Svaki ne-završni iskaz ima sledbenika

**SR:** Svaki iskaz koji nije `End` mora imati bar jednog sledbenika (kod `Choice` su to obe grane), da bi algoritam bio izvršiv bez „slepih ulica".

**EN:** Every statement that is not an `End` must have at least one successor (for a `Choice`, both branches), so the algorithm has no dead ends and remains executable.

```ocl
context Statement
inv nonTerminalHasSuccessor:
    (not self.oclIsKindOf(End)) implies self.successors()->notEmpty()
```

---

#### R06 — Grane grananja su različite

**SR:** Grane `nextIfTrue` i `nextIfFalse` elementa `Choice` moraju voditi ka različitim iskazima; u suprotnom grananje nema smisla.

**EN:** The `nextIfTrue` and `nextIfFalse` branches of a `Choice` must lead to different statements; otherwise the branching is meaningless.

```ocl
context Choice
inv branchesAreDistinct:
    self.nextIfTrue <> self.nextIfFalse
```

---

#### R07 — Svi iskazi su dostižni iz Start-a

**SR:** Svaki iskaz u modelu mora biti dostižan iz `Start` elementa praćenjem `next` veza i grana grananja (nema „mrtvog" koda).

**EN:** Every statement in the model must be reachable from the `Start` element by following `next` links and choice branches (no dead code).

```ocl
context Start
inv allStatementsReachableFromStart:
    Statement.allInstances()->forAll(st |
        st = self or
        self->closure(s | s.successors())->includes(st))
```

---

#### R08 — Iz svakog iskaza se može stići do kraja

**SR:** Iz svakog iskaza mora postojati putanja do nekog `End` elementa — algoritam iz svake tačke može da se završi.

**EN:** From every statement there must exist a path to some `End` element — the algorithm can terminate from any point.

```ocl
context Statement
inv everyStatementCanReachEnd:
    self.oclIsKindOf(End) or
    self->closure(s | s.successors())->exists(s | s.oclIsKindOf(End))
```

*Napomena: ciklusi (petlje) su u toku algoritma dozvoljeni — primer sa predavanja ih sadrži — pa se ne zahteva acikličnost toka, već samo dostižnost kraja.*

---

### B) Promenljive

---

#### R09 — Ime promenljive je definisano

**SR:** Svaka promenljiva mora imati definisano, neprazno ime.

**EN:** Every variable must have a defined, non-empty name.

```ocl
context Variable
inv variableNameIsDefined:
    not self.name.oclIsUndefined() and self.name.size() > 0
```

---

#### R10 — Imena promenljivih su jedinstvena

**SR:** Ne postoje dve promenljive sa istim imenom u jednom modelu (algoritmu).

**EN:** No two variables in one model (algorithm) may have the same name.

```ocl
context Variable
inv variableNamesAreUnique:
    Variable.allInstances()->isUnique(v | v.name)
```

---

#### R11 — Promenljiva mora negde dobiti vrednost

**SR:** Svaka promenljiva mora dobiti vrednost pre upotrebe: ili se učitava kroz neki `Input`, ili je cilj neke dodele (`AssignamentStatement`). U suprotnom bi njena vrednost bila nedefinisana i model ne bi bio 100% izvršiv.

**EN:** Every variable must obtain a value: it is either read by some `Input` or is the target of some `AssignamentStatement`. Otherwise its value would be undefined and the model would not be 100% executable.

```ocl
context Variable
inv variableHasOrigin:
    Input.allInstances()->exists(i | i.variable->includes(self)) or
    AssignamentStatement.allInstances()->exists(a | a.variable = self)
```

---

### C) Izrazi

---

#### R12 — Izraz nije prazan

**SR:** Svaki izraz mora sadržati bar jedan deo (`ExpressionPart`).

**EN:** Every expression must contain at least one part (`ExpressionPart`).

```ocl
context Expression
inv expressionIsNotEmpty:
    self.expressionPart->notEmpty()
```

---

#### R13 — Balans operanada i operatora

**SR:** U izrazu broj operanada (tipizirani elementi i ugnježdeni izrazi) mora biti tačno za jedan veći od broja aritmetičkih operatora — kao u ispravnom infiksnom izrazu (npr. `a + b * c`: 3 operanda, 2 operatora).

**EN:** In an expression, the number of operands (typed elements and nested expressions) must be exactly one greater than the number of arithmetic operators — as in a well-formed infix expression (e.g. `a + b * c`: 3 operands, 2 operators).

```ocl
context Expression
inv operandsAndOperatorsBalanced:
    self.expressionPart
        ->select(p | p.oclIsKindOf(TypedElement) or p.oclIsKindOf(Expression))
        ->size()
    = self.expressionPart->select(p | p.oclIsKindOf(ArithmeticOperand))->size() + 1
```

---

#### R14 — Bez operatora poređenja unutar izraza

**SR:** Aritmetički izraz ne sme sadržati operator poređenja; operatori poređenja se koriste isključivo u iskazu grananja (`Choice`), između njegovog levog i desnog izraza.

**EN:** An arithmetic expression must not contain a comparison operator; comparison operators are used exclusively in a `Choice` statement, between its left and right expressions.

```ocl
context Expression
inv noComparisonOperatorInExpression:
    self.expressionPart->selectByKind(ComparationOperand)->isEmpty()
```

---

#### R15 — Operandi izraza su numeričkog tipa

**SR:** Svi tipizirani operandi u izrazu moraju biti tipa `Integer` ili `Float` — domen jezika dozvoljava samo numeričke operande u matematičkim izrazima (tip `Boolean` nije dozvoljen).

**EN:** All typed operands in an expression must be of type `Integer` or `Float` — the language domain allows only numeric operands in mathematical expressions (the `Boolean` type is not allowed).

```ocl
context Expression
inv operandsAreNumeric:
    self.expressionPart->selectByKind(TypedElement)
        ->forAll(t | t.dataType.oclIsTypeOf(Integer) or
                     t.dataType.oclIsTypeOf(Float))
```

---

#### R16 — Bez cikličnog ugnježdavanja izraza

**SR:** Izraz ne sme, direktno ni tranzitivno, sadržati samog sebe kao svoj deo — struktura izraza mora biti aciklična (stablo).

**EN:** An expression must not, directly or transitively, contain itself as one of its parts — the expression structure must be acyclic (a tree).

```ocl
context Expression
inv noCyclicExpressionNesting:
    not self->closure(e | e.expressionPart->selectByKind(Expression))
            ->includes(self)
```

---

### D) Tipska saglasnost

---

#### R17 — Tipska saglasnost dodele

**SR:** Ako je promenljiva na levoj strani dodele tipa `Integer`, svi tipizirani operandi u izrazu na desnoj strani (uključujući ugnježdene izraze) moraju biti tipa `Integer` — implicitno sužavanje `Float` → `Integer` nije dozvoljeno. (Obratno, `Float` promenljiva sme primiti i `Integer` operande — proširenje je bezbedno.)

**EN:** If the variable on the left-hand side of an assignment is of type `Integer`, all typed operands in the right-hand side expression (including nested expressions) must be of type `Integer` — implicit narrowing `Float` → `Integer` is not allowed. (Conversely, a `Float` variable may receive `Integer` operands — widening is safe.)

```ocl
context AssignamentStatement
inv assignmentTypeCompatibility:
    let allExprs : Set(Expression) =
        self.expression->asSet()->union(
            self.expression->asSet()
                ->closure(e | e.expressionPart->selectByKind(Expression))
                ->asSet())
    in
    self.variable.dataType.oclIsTypeOf(Integer) implies
        allExprs.expressionPart->selectByKind(TypedElement)
            ->forAll(t | t.dataType.oclIsTypeOf(Integer))
```

---

### E) Ulaz, izlaz i komentari

---

#### R18 — Ulaz čita bar jednu promenljivu

**SR:** Svaki `Input` iskaz mora učitavati bar jednu promenljivu; ulaz koji ništa ne čita je besmislen.

**EN:** Every `Input` statement must read at least one variable; an input that reads nothing is meaningless.

```ocl
context Input
inv inputReadsAtLeastOneVariable:
    self.variable->notEmpty()
```

---

#### R19 — Izlaz ispisuje bar jedan izraz

**SR:** Svaki `Output` iskaz mora ispisivati bar jedan izraz.

**EN:** Every `Output` statement must print at least one expression.

```ocl
context Output
inv outputWritesAtLeastOneExpression:
    self.expression->notEmpty()
```

---

#### R20 — Komentar ima sadržaj

**SR:** Tekst komentara mora biti definisan i neprazan.

**EN:** The text of a comment must be defined and non-empty.

```ocl
context Comment
inv commentHasText:
    not self.text.oclIsUndefined() and self.text.size() > 0
```

---

## 3. Literatura

- `MBRS - P02 - Projektovanje meta-modela.pptx` + `Metamodel.mdzip` + `P02 - metamodel - image.docx` (2. predavanje)
- `MBRS - P03 - Object Constraint Language (OCL).pptx` (3. predavanje)
- *Object Constraint Language (OCL), version 2.4*, OMG, formal/2014-02-03
- *OCL 2.0 Quick Reference*
