# Creating AdminGen `.mdzip` files

MagicDraw 17 is assumed on the host (lab folder name often `MagicDraw1703`). The AdminGen plugin is deployed to `<MagicDraw>/plugins/admingen`.

Set `ADMINGEN_HOME` to the AdminGen root (the folder that contains `generate.ps1`; also set by `plugin\deploy.ps1`).

## Create profile + Biblioteka model (required once)

### Option A: menu (recommended)

1. Start **MagicDraw** (`mduml.exe` from the MagicDraw install, or Desktop shortcut).
2. Accept license agreement if shown; choose Software Architect perspective.
3. **File → New Project** (blank UML project).
4. Menu **AdminGen → Create Demo Biblioteka Model**.
5. Confirm the success dialog.

### Option B: script

```powershell
cd plugin
.\create-mdzip.ps1
```

Click through license/agreement dialogs if they appear. The plugin creates and saves:

- `metamodel\Biblioteka.mdzip`
- `metamodel\AdminGenProfile.mdzip`

If the **AdminGen** menu is missing: run `plugin\deploy.ps1` and restart MagicDraw.

## Generate from MagicDraw

With the Biblioteka project open:

1. **AdminGen → Generate AdminGen app**
2. Plugin exports `models\from-magicdraw.xml` and runs `generate.ps1` (external JDK 17+).
3. Output lands in `generated\` (same FreeMarker pipeline as the portable XML path).

## Rebuild / redeploy plugin

```powershell
cd plugin
.\deploy.ps1
```

Then restart MagicDraw.

## Portable path (no MagicDraw UI)

```powershell
.\generate.ps1 library
```

Uses `models\library.xml`: same FreeMarker pipeline, same static checks.
