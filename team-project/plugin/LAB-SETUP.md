# MBRS lab setup: Eclipse + MagicDraw plugin

Based on course files: `Potrebne instalacije.txt`, `Konfigurisanje okruženja.txt`, video [MBRS setup](https://www.youtube.com/watch?v=bjMxIfxd0Ls).

## Expected tools

| Tool | Note |
|---|---|
| JDK 8 | MagicDraw runtime (lab machines usually ship with MD’s JRE) |
| JDK 17+ | Used by `generate.ps1` / Spring Boot |
| Eclipse IDE for Java | Optional; only if rebuilding the plugin from Eclipse |
| MagicDraw 17.0.3 | Typical lab install folder name: `MagicDraw1703` |
| Academic license | Activate in MagicDraw |
| `ADMINGEN_HOME` | Absolute path to the AdminGen root (the folder with `generate.ps1`) |

## MagicDraw paths

| Item | Path |
|---|---|
| Preferred install | MagicDraw 17 home (lab default often `MagicDraw1703`) |
| Plugin deploy | `plugin\deploy.ps1` → `<MagicDraw>/plugins/admingen` |
| Create / refresh `.mdzip` | `plugin\create-mdzip.ps1` or `make-nice-diagram.ps1` |

## Eclipse steps (optional rebuild)

1. Run Eclipse; import `plugin/`.
2. Java Build Path → Add External JARs → all under `<MagicDraw>/lib`.
3. Compiler compliance **1.7**.
4. Run `.\deploy.ps1` (or Ant `build.xml` with JDK 11+ for Ant itself).
5. Restart MagicDraw → menu **AdminGen**.

## AdminGen vs V2 sample

| Piece | V2 lab sample | AdminGen |
|---|---|---|
| Analyzer | `myplugin.analyzer.ModelAnalyzer` | `MagicDrawOpenApiAnalyzer` (+ portable `MagicDrawModelAnalyzer`) |
| Generator | FreeMarker EJB | FreeMarker Spring/React via `generate.ps1` |
| Model without MD | | `models/library.xml` (also `student-office.xml`, `event-ticketing.xml`) |

## Checklist

- [ ] MagicDraw 17.0.3 + academic key
- [ ] Plugin deployed (`plugins\admingen`)
- [ ] `ADMINGEN_HOME` set to the AdminGen root
- [ ] `AdminGenProfile` / `Biblioteka` `.mdzip` under `metamodel\`
- [ ] Portable generate works without MagicDraw UI (`.\generate.ps1 library`)
