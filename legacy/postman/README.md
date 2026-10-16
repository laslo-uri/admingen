# Postman collections

Optional. The generated React UI covers CRUD. Each generation still writes a
Collection v2.1 JSON into the output directory; only the templates live here.

```text
legacy/postman/
└── templates/
    ├── postman_collection.ftl      FreeMarker (admingen.Generator)
    └── postman_collection.jinja    Jinja (BESSER native backend)

generated/{slug}/postman/{slug}.postman_collection.json
generated-besser/{slug}/postman/besser-{slug}.postman_collection.json   (native backend)
```

```powershell
.\generate.ps1
# or  .\besser\generate.ps1 student-office
```

Import `generated/*/postman/*.json` (or `generated-besser/*/postman/*.json`).
Start APIs with `.\run.ps1` or `.\run-besser.ps1`. Variables: `baseUrl`, `id`.
The old `legacy/postman/generated/` folder is no longer written and can be deleted.
