"""Bridge back-end: writes an AdminGen XML model out of the intermediate model.

The result is an instance of the same metamodel that MagicDraw exports and that
``models/*.xml`` contains (``label``, plus optional ``labelSr`` / ``labelEn``),
so a B-UML model can be fed into the existing FreeMarker generator.
"""

from __future__ import annotations

from pathlib import Path
from xml.sax.saxutils import quoteattr

from .model import AgEntity, AgModel, AgProperty, AgReference

DEFAULT_LENGTH = 255


def to_xml(model: AgModel) -> str:
    lines = [
        '<?xml version="1.0" encoding="UTF-8"?>',
        "<!--",
        f"  GENERATED from the B-UML model '{model.name}' by admingen_besser.",
        "  Instance of the AdminGen metamodel: the same shape as models/*.xml and as the",
        "  XML the MagicDraw plugin exports, so it runs through the same FreeMarker generator.",
        "-->",
        f"<model name={quoteattr(model.name)} basePackage={quoteattr(model.base_package)}>",
    ]

    for enumeration in model.enums:
        lines.append("")
        lines.append(f"    <enumeration name={quoteattr(enumeration.name)} "
                     f"label={quoteattr(enumeration.label)}>")
        for literal_name, literal_label in enumeration.literals:
            lines.append(f"        <literal name={quoteattr(literal_name)} "
                         f"label={quoteattr(literal_label)}/>")
        lines.append("    </enumeration>")

    for entity in model.entities:
        lines.append("")
        lines.extend(_entity_lines(entity))

    lines.append("")
    lines.append("</model>")
    return "\n".join(lines) + "\n"


def write_xml(model: AgModel, path: Path) -> Path:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(to_xml(model), encoding="utf-8")
    return path


def _entity_lines(entity: AgEntity) -> list[str]:
    lines = [
        f"    <entity name={quoteattr(entity.name)} tableName={quoteattr(entity.table_name)} "
        f"label={quoteattr(entity.label)} pluralLabel={quoteattr(entity.plural_label)}>"
    ]

    for prop in entity.properties:
        lines.append("        " + _property_tag(prop))
    for reference in entity.references:
        lines.append("        " + _reference_tag(entity, reference))

    if entity.seed:
        lines.append("        <seed>")
        for row in entity.seed:
            attributes = " ".join(f"{name}={quoteattr(str(value))}" for name, value in row.items())
            lines.append(f"            <row {attributes}/>")
        lines.append("        </seed>")

    lines.append("    </entity>")
    return lines


def _property_tag(prop: AgProperty) -> str:
    parts = [f"<property name={quoteattr(prop.name)}", f"type={quoteattr(prop.type)}",
             f"columnName={quoteattr(prop.column_name)}"]
    if prop.type == "String" and prop.length != DEFAULT_LENGTH:
        parts.append(f'length="{prop.length}"')
    if not prop.nullable:
        parts.append('nullable="false"')
    if prop.unique:
        parts.append('unique="true"')
    if prop.searchable:
        parts.append('searchable="true"')
    if prop.display_name:
        parts.append('displayName="true"')
    return " ".join(parts) + "/>"


def _reference_tag(entity: AgEntity, reference: AgReference) -> str:
    parts = [f"<reference name={quoteattr(reference.name)}", f"target={quoteattr(reference.target)}",
             f"kind={quoteattr(reference.kind)}"]
    if reference.mapped_by:
        parts.append(f"mappedBy={quoteattr(reference.mapped_by)}")
    if reference.join_table:
        parts.append(f"joinTable={quoteattr(reference.join_table)}")
    if reference.many_to_one:
        default_join_column = f"{reference.name}_id"
        if reference.join_column and reference.join_column != default_join_column:
            parts.append(f"joinColumn={quoteattr(reference.join_column)}")
        if not reference.nullable:
            parts.append('nullable="false"')
    parts.append(f"fetch={quoteattr(reference.fetch)}")
    return " ".join(parts) + "/>"
