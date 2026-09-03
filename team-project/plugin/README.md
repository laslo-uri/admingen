# MagicDraw plugin

OpenAPI plugin: profile + demo model + **Generate**.

```powershell
.\deploy.ps1
```

Restart MagicDraw, then **AdminGen → Generate AdminGen app**.
That exports `models/from-magicdraw.xml` (portable `label` plus `labelSr`/`labelEn`),
merges `<seed>` rows from `models/{slug}.xml` when that file exists, and writes
`generated/{slug}/` (Library → `generated/library`) so `.\run.ps1 library` works.

`ADMINGEN_HOME` is set to the AdminGen root (the folder that contains `generate.ps1`).

`ADMINGEN_HOME` is set to the AdminGen root (the folder that contains `generate.ps1`).

| Action | Effect |
|---|---|
| Create Demo Biblioteka Model | Builds profile + Biblioteka and saves `.mdzip` |
| Show Class Diagram | Rebuilds **Biblioteka Domain** |
| Generate AdminGen app | Export XML + generate |

Without MagicDraw, use `..\generate.ps1 library`.
