"""Native BESSER back-end: renders Spring Boot + React from Jinja templates.

This is the "write your own code generator" path of BESSER: the B-UML model is analyzed
into the AdminGen model and Jinja templates produce the same application the FreeMarker
generator produces. The model-independent React files are copied from
``templates/frontend/static``, the single source shared with the FreeMarker generator.
"""

from __future__ import annotations

import json
import shutil
from pathlib import Path

from jinja2 import Environment, FileSystemLoader, StrictUndefined

from .model import AgModel
from .seed import seed_columns, seed_link_groups, seed_rows

TEMPLATE_DIR = Path(__file__).parent / "templates"


def build_environment() -> Environment:
    env = Environment(
        loader=FileSystemLoader(TEMPLATE_DIR),
        trim_blocks=True,
        lstrip_blocks=True,
        keep_trailing_newline=True,
        undefined=StrictUndefined,
    )
    env.filters["cap_first"] = lambda value: value[:1].upper() + value[1:]
    env.filters["kebab"] = lambda value: value.replace("_", "-")
    env.filters["js_string"] = lambda value: json.dumps("" if value is None else str(value))
    return env


def generate(model: AgModel, output_dir: Path, static_frontend: Path,
             handwritten_dir: Path | None = None) -> None:
    """Writes the whole application for one model."""
    env = build_environment()

    package_path = model.base_package.replace(".", "/")
    java_root = output_dir / "backend/src/main/java" / package_path
    resources_root = output_dir / "backend/src/main/resources"
    frontend_root = output_dir / "frontend"

    context = {
        "model": model,
        "seed_columns": seed_columns,
        "seed_rows": seed_rows,
        "seed_link_groups": lambda entity: seed_link_groups(entity, model),
    }

    _render(env, "pom.xml.jinja", context, output_dir / "backend/pom.xml")
    _render(env, "Application.java.jinja", context, java_root / f"{model.name}Application.java")
    _render(env, "application.properties.jinja", context, resources_root / "application.properties")
    _render(env, "CorsConfig.java.jinja", context, java_root / "config/CorsConfig.java")
    _render(env, "RestExceptionHandler.java.jinja", context, java_root / "config/RestExceptionHandler.java")
    _render(env, "schema.sql.jinja", context, output_dir / "sql/schema.sql")
    _render(env, "schema.sql.jinja", context, resources_root / "schema.sql")
    _render(env, "data.sql.jinja", context, resources_root / "data.sql")

    # Hand-written code is the source of the Generation Gap files; it always wins.
    _copy_handwritten_sources(handwritten_dir, java_root)

    for enumeration in model.enums:
        _render(env, "enumeration.java.jinja", {**context, "enumeration": enumeration},
                java_root / f"model/{enumeration.name}.java")

    for entity in model.entities:
        entity_context = {**context, "entity": entity}
        _render(env, "entity.java.jinja", entity_context, java_root / f"model/{entity.name}.java")
        _render(env, "repository.java.jinja", entity_context,
                java_root / f"repository/{entity.name}Repository.java")
        _render(env, "service_abstract.java.jinja", entity_context,
                java_root / f"service/generated/Abstract{entity.name}Service.java")
        _render(env, "service_concrete.java.jinja", entity_context,
                java_root / f"service/{entity.name}Service.java", overwrite=False)
        _render(env, "controller.java.jinja", entity_context,
                java_root / f"controller/{entity.name}Controller.java")

    _render(env, "frontend/package.json.jinja", context, frontend_root / "package.json")
    _render(env, "frontend/index.html.jinja", context, frontend_root / "index.html")
    _render(env, "frontend/App.tsx.jinja", context, frontend_root / "src/App.tsx")
    _copy_static_files(static_frontend, frontend_root)
    _render(env, "frontend/vite.config.ts.jinja", context, frontend_root / "vite.config.ts")
    _render(env, "frontend/config.ts.jinja", context, frontend_root / "src/config.ts")
    _render(env, "postman_collection.jinja", {
        **context,
        "create_body": lambda entity, omit=None: _create_body(entity, model, omit),
        "first_required": _first_required,
    }, output_dir / f"postman/{model.slug}.postman_collection.json")

    print("Generation finished successfully.")


def _render(env: Environment, template_name: str, context: dict, target: Path,
            overwrite: bool = True) -> None:
    if not overwrite and target.exists():
        print(f"  kept      {target} (hand-written / already present)")
        return
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(env.get_template(template_name).render(**context), encoding="utf-8")
    print(f"  generated {target}")


def _copy_static_files(static_dir: Path, target_root: Path) -> None:
    if not static_dir.is_dir():
        raise FileNotFoundError(f"Missing static frontend directory: {static_dir}")
    for source in sorted(p for p in static_dir.rglob("*") if p.is_file()):
        target = target_root / source.relative_to(static_dir)
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source, target)
        print(f"  copied    {target}")


def _copy_handwritten_sources(handwritten_dir: Path | None, java_root: Path) -> None:
    if handwritten_dir is None or not handwritten_dir.is_dir():
        return
    for source in sorted(handwritten_dir.rglob("*.java")):
        target = java_root / source.relative_to(handwritten_dir)
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source, target)
        print(f"  handwritten  {target} (Generation Gap)")


def _sample_value(prop, model):
    if prop.is_enum:
        enum = model.find_enum(prop.type)
        if enum and enum.literals:
            return enum.literals[0][0]
    return {
        "String": f"Sample {prop.name}",
        "Integer": 1,
        "Long": 1,
        "Boolean": True,
        "LocalDate": "2026-09-05",
        "LocalDateTime": "2026-09-05T10:00:00",
        "BigDecimal": "9.99",
    }.get(prop.type, None)


def _typed_seed(prop, raw: str):
    if prop.type in ("Integer", "Long"):
        return int(raw)
    if prop.type == "Boolean":
        return raw.lower() == "true"
    return raw


def _create_body(entity, model, omit=None) -> str:
    seed = entity.seed[0] if entity.seed else {}
    body = {}
    for prop in entity.properties:
        if prop.name == omit:
            continue
        if prop.name in seed:
            body[prop.name] = _typed_seed(prop, seed[prop.name])
        else:
            body[prop.name] = _sample_value(prop, model)
    for ref in entity.references:
        if ref.many_to_one:
            raw = seed.get(ref.name, "1")
            body[ref.name] = {"id": int(raw)}
    return json.dumps(body, indent=4, ensure_ascii=False)


def _first_required(entity) -> str | None:
    for prop in entity.properties:
        if not prop.nullable:
            return prop.name
    return None
