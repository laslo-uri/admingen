# Parser tests

`test-parser.ps1` compiles the generator and runs `ModelParserTest` (no Spring, no MagicDraw):

- showcase XML parses (`library`, `student-office`, `event-ticketing`)
- MagicDraw `labelSr` is accepted as `label`
- `mappedBy` must name a real opposite end
- ManyToOne targets are created before dependents in DDL order

```powershell
.\tests\test-parser.ps1
```

# Showcase tests

`test-showcases.ps1` starts with the parser tests, then starts each generated Spring Boot app on its own port, then checks:

1. Seeded list endpoints (minimum row counts)
2. One «Searchable» query
3. Hand-written `beforeSave` rule → HTTP 400 (including ticket undersell after reloading the event)
4. A valid create → HTTP 200
5. Frontend TypeScript (`tsc --noEmit`)

| App | Port in the test |
|---|---|
| library FreeMarker | 18081 |
| student-office FreeMarker | 18082 |
| event-ticketing FreeMarker | 18083 |
| library BESSER | 18084 |
| student-office BESSER | 18085 |
| event-ticketing BESSER | 18086 |

```powershell
.\tests\test-showcases.ps1
```

Run from the AdminGen root (the folder with `generate.ps1`).

The suite does not start the hub console (`generated/hub/`, `:5100`). After `.\generate.ps1`, use `.\run.ps1` for that demo. JDK/Maven come from `JAVA_HOME` / PATH (see `tools/admingen-env.ps1`).
