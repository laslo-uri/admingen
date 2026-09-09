# Postman collections

Optional. The generated React UI covers CRUD. Generate still writes Collection v2.1
JSON here.

```text
legacy/postman/
├── templates/
│   ├── postman_collection.ftl
│   └── postman_collection.jinja
└── generated/          gitignored
    ├── {slug}.postman_collection.json
    └── besser-{slug}.postman_collection.json
```

```powershell
.\generate.ps1
# or  .\besser\generate.ps1 student-office
```

Import `legacy/postman/generated/*.json`. Start APIs with `.\run.ps1` or
`.\run-besser.ps1`. Variables: `baseUrl`, `id`.
