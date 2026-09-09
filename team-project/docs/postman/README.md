# Postman collections

AdminGen writes a Postman Collection v2.1 for every showcase when you run the generator.

```powershell
cd ..
.\generate.ps1
```

Then import:

| Showcase | File | API |
|---|---|---|
| Library | `generated/library/postman/library.postman_collection.json` | `:8080` |
| Student office | `generated/student-office/postman/student-office.postman_collection.json` | `:8081` |
| Event ticketing | `generated/event-ticketing/postman/event-ticketing.postman_collection.json` | `:8082` |

BESSER path: `generated-besser/{showcase}/postman/{showcase}.postman_collection.json`.

The demo window (`.\AdminGen.bat`) opens the collection for the models you checked after BESSER generate.

Start the APIs with `.\run.ps1` (or one backend with `mvn spring-boot:run`). In Postman: **Import** the JSON, then send List / Search / Create / Update / Delete. `baseUrl` and `id` are collection variables.

The collection is generated from the model (same as the controllers), not written by hand.
