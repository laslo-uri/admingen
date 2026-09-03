"""B-UML analyzer: turns a BESSER ``DomainModel`` into the intermediate AdminGen model.

This is the BESSER counterpart of ``MagicDrawModelAnalyzer``: it walks a class model and
reads the extra administration details AdminGen needs. MagicDraw keeps those details in
stereotype tags of ``AdminGenProfile``; B-UML has no such profile, so they come from
conventions plus an explicit :class:`AdminGenProfile` declared next to the model.
"""

from __future__ import annotations

import re
from dataclasses import dataclass, field
from datetime import datetime

from besser.BUML.metamodel.structural import Class, DomainModel, Enumeration, Property

from .model import AgEntity, AgEnum, AgModel, AgProperty, AgReference

#: B-UML primitive type name -> AdminGen property type.
TYPE_MAP = {
    "str": "String",
    "int": "Integer",
    "float": "BigDecimal",
    "bool": "Boolean",
    "date": "LocalDate",
    "datetime": "LocalDateTime",
}


@dataclass
class AdminGenProfile:
    """Administration details that B-UML itself does not carry.

    Everything is optional; the analyzer falls back to conventions. The keys that address a
    single member use ``"Class.member"`` notation.
    """

    #: Forces the order of entities, which is also the INSERT order of the seed data.
    entity_order: list[str] = field(default_factory=list)
    #: {"Loan": "loanDate"} - the «DisplayName» attribute of an entity.
    display_names: dict[str, str] = field(default_factory=dict)
    #: {"Book": ["title", "isbn"]} - «Searchable» attributes; default: every String attribute.
    searchable: dict[str, list[str]] = field(default_factory=dict)
    #: {"Book.title": 200} - column length of String attributes.
    lengths: dict[str, int] = field(default_factory=dict)
    #: {"Book.isbn"} - unique columns (attributes marked is_id are unique anyway).
    unique: set[str] = field(default_factory=set)
    #: {"book_author_assoc": "Book"} - owning side of a ManyToMany, keyed by association name.
    many_to_many_owner: dict[str, str] = field(default_factory=dict)
    #: {"Book.authors": "book_author"} - join table name of an owning ManyToMany.
    join_tables: dict[str, str] = field(default_factory=dict)
    #: {"Loan.member"} - references fetched lazily; ManyToOne is EAGER by default.
    lazy: set[str] = field(default_factory=set)
    #: {"Book": "book"} - table names; default: snake_case of the class name.
    table_names: dict[str, str] = field(default_factory=dict)
    #: {"Book": "Books"} - plural labels; default: label + "s".
    plural_labels: dict[str, str] = field(default_factory=dict)
    #: {"Book": [{"title": "...", "authors": "1"}]} - sample rows, like <seed> in the XML.
    seed: dict[str, list[dict[str, str]]] = field(default_factory=dict)


class ModelError(Exception):
    """Raised when a B-UML model cannot be mapped onto the AdminGen metamodel."""


def analyze(domain_model: DomainModel, base_package: str | None = None,
            profile: AdminGenProfile | None = None) -> AgModel:
    """Maps a B-UML domain model onto the AdminGen metamodel."""
    profile = profile or AdminGenProfile()

    name = _pascal_case(domain_model.name)
    model = AgModel(
        name=name,
        base_package=base_package or f"com.ftn.{name.lower()}",
    )

    for enumeration in _sorted_elements(t for t in domain_model.types if isinstance(t, Enumeration)):
        model.enums.append(AgEnum(
            name=enumeration.name,
            label=_humanize(enumeration.name),
            literals=[(literal.name, _humanize(literal.name))
                      for literal in _sorted_elements(enumeration.literals)],
        ))

    classes = _sorted_elements(t for t in domain_model.types if isinstance(t, Class))
    if profile.entity_order:
        by_name = {c.name: c for c in classes}
        unknown = set(profile.entity_order) - by_name.keys()
        if unknown:
            raise ModelError(f"entity_order names classes that are not in the model: {sorted(unknown)}")
        classes = [by_name[n] for n in profile.entity_order] + \
                  [c for c in classes if c.name not in profile.entity_order]

    for uml_class in classes:
        model.entities.append(_to_entity(uml_class, model, profile))

    for uml_class in classes:
        _add_references(uml_class, model, profile)

    validate(model)
    model.sort_entities_for_ddl()
    return model


def _to_entity(uml_class: Class, model: AgModel, profile: AdminGenProfile) -> AgEntity:
    entity = AgEntity(
        name=uml_class.name,
        table_name=profile.table_names.get(uml_class.name, _snake_case(uml_class.name)),
        label=_humanize(uml_class.name),
        plural_label=profile.plural_labels.get(uml_class.name, _humanize(uml_class.name) + "s"),
        seed=list(profile.seed.get(uml_class.name, [])),
    )

    attributes = _sorted_elements(uml_class.attributes)
    display_name = profile.display_names.get(uml_class.name) or _default_display_name(uml_class.name, attributes)
    searchable = profile.searchable.get(uml_class.name)

    for attribute in attributes:
        key = f"{uml_class.name}.{attribute.name}"
        is_enum = isinstance(attribute.type, Enumeration)
        if is_enum:
            type_name = attribute.type.name
            if model.find_enum(type_name) is None:
                raise ModelError(f"{key}: enumeration '{type_name}' is not part of the model types")
        else:
            type_name = TYPE_MAP.get(attribute.type.name)
            if type_name is None:
                raise ModelError(f"{key}: B-UML type '{attribute.type.name}' has no AdminGen mapping")

        entity.properties.append(AgProperty(
            name=attribute.name,
            type=type_name,
            column_name=_snake_case(attribute.name),
            nullable=_is_optional(attribute),
            unique=attribute.is_id or key in profile.unique,
            length=profile.lengths.get(key, 255),
            searchable=(attribute.name in searchable) if searchable is not None
            else (type_name == "String"),
            display_name=attribute.name == display_name,
            is_enum=is_enum,
        ))

    return entity


def _add_references(uml_class: Class, model: AgModel, profile: AdminGenProfile) -> None:
    """Turns the association ends of a class into AdminGen references."""
    entity = model.find_entity(uml_class.name)

    for association in _sorted_elements(uml_class.associations):
        ends = list(association.ends)
        if len(ends) != 2:
            raise ModelError(f"association '{association.name}': only binary associations are supported")

        far = next((e for e in ends if e.type is not uml_class), None)
        near = next((e for e in ends if e is not far), None)
        if far is None or near is None:
            raise ModelError(f"association '{association.name}': self-associations are not supported")

        key = f"{uml_class.name}.{far.name}"
        fetch = "LAZY" if key in profile.lazy else "EAGER"

        if _max(far) == 1:
            entity.references.append(AgReference(
                name=far.name,
                target=far.type.name,
                kind="ManyToOne",
                fetch=fetch,
                nullable=far.multiplicity.min == 0 or far.is_optional,
                join_column=f"{_snake_case(far.name)}_id",
            ))
        elif _max(near) == 1:
            entity.references.append(AgReference(
                name=far.name,
                target=far.type.name,
                kind="OneToMany",
                mapped_by=near.name,
                fetch="LAZY",
            ))
        else:
            owner = profile.many_to_many_owner.get(association.name) or \
                    min(uml_class.name, far.type.name)
            if owner == uml_class.name:
                entity.references.append(AgReference(
                    name=far.name,
                    target=far.type.name,
                    kind="ManyToMany",
                    fetch="LAZY",
                    join_table=profile.join_tables.get(
                        key, f"{_snake_case(uml_class.name)}_{_snake_case(far.type.name)}"),
                ))
            else:
                entity.references.append(AgReference(
                    name=far.name,
                    target=far.type.name,
                    kind="ManyToMany",
                    mapped_by=near.name,
                    fetch="LAZY",
                ))


PRIMITIVE_TYPES = {"String", "Integer", "Long", "Boolean", "LocalDate", "LocalDateTime", "BigDecimal"}


def validate(model: AgModel) -> None:
    """Static semantics of the AdminGen metamodel, mirroring ``ModelParser.validate``."""
    errors: list[str] = []
    entity_names: set[str] = set()
    table_names: set[str] = set()

    for entity in model.entities:
        if entity.name in entity_names:
            errors.append(f"Duplicate entity name: {entity.name}")
        entity_names.add(entity.name)
        if entity.table_name in table_names:
            errors.append(f"Duplicate table name: {entity.table_name}")
        table_names.add(entity.table_name)

        display_names = [p for p in entity.properties if p.display_name]
        if len(display_names) != 1:
            errors.append(f"Entity {entity.name} must have exactly one displayName property "
                          f"(has {len(display_names)})")

        member_names: set[str] = set()
        for prop in entity.properties:
            if prop.name in member_names:
                errors.append(f"Entity {entity.name}: duplicate property '{prop.name}'")
            member_names.add(prop.name)
            if not prop.is_enum and prop.type not in PRIMITIVE_TYPES:
                errors.append(f"Entity {entity.name}, property {prop.name}: unknown type '{prop.type}'")

        for reference in entity.references:
            if reference.name in member_names:
                errors.append(f"Entity {entity.name}: duplicate member '{reference.name}'")
            member_names.add(reference.name)
            if model.find_entity(reference.target) is None:
                errors.append(f"Entity {entity.name}, reference {reference.name}: "
                              f"target entity '{reference.target}' does not exist")
            if reference.one_to_many and reference.mapped_by is None:
                errors.append(f"Entity {entity.name}, reference {reference.name}: OneToMany requires mappedBy")
            if reference.many_to_many and reference.owning and reference.join_table is None:
                errors.append(f"Entity {entity.name}, reference {reference.name}: "
                              f"owning ManyToMany requires joinTable")

        errors.extend(_validate_seed(entity, model))

    for entity in model.entities:
        for reference in entity.references:
            if not reference.mapped_by:
                continue
            target = model.find_entity(reference.target)
            if target is None:
                continue
            if target.find_reference(reference.mapped_by) is None:
                errors.append(f"Entity {entity.name}, reference {reference.name}: "
                              f"mappedBy '{reference.mapped_by}' does not exist on {reference.target}")

    if errors:
        raise ModelError("Model validation failed:\n  - " + "\n  - ".join(errors))


def _validate_seed(entity: AgEntity, model: AgModel) -> list[str]:
    errors: list[str] = []
    for number, row in enumerate(entity.seed, start=1):
        where = f"Entity {entity.name}, seed row {number}"
        for key, value in row.items():
            prop = entity.find_property(key)
            ref = entity.find_reference(key)
            if prop is None and ref is None:
                errors.append(f"{where}: unknown attribute '{key}'")
                continue
            if prop is not None:
                if prop.is_enum:
                    literals = [name for name, _ in model.find_enum(prop.type).literals]
                    if value not in literals:
                        errors.append(f"{where}: property '{key}' value '{value}' is not a literal of {prop.type}")
                continue
            if ref.one_to_many or (ref.many_to_many and not ref.owning):
                errors.append(f"{where}: reference '{key}' is an inverse side and cannot be seeded")
                continue
            target = model.find_entity(ref.target)
            for index in str(value).split(","):
                if not index.strip().isdigit():
                    errors.append(f"{where}: reference '{key}' expects seed row number(s), got '{index}'")
                elif not 1 <= int(index) <= len(target.seed):
                    errors.append(f"{where}: reference '{key}' points at row {index} of {ref.target}, "
                                  f"which declares {len(target.seed)} seed row(s)")

        for prop in entity.properties:
            if not prop.nullable and prop.name not in row:
                errors.append(f"{where}: missing value for mandatory property '{prop.name}'")
        for ref in entity.many_to_one_references:
            if not ref.nullable and ref.name not in row:
                errors.append(f"{where}: missing value for mandatory reference '{ref.name}'")
    return errors


def _default_display_name(class_name: str, attributes: list[Property]) -> str:
    for attribute in attributes:
        if getattr(attribute.type, "name", None) == "str":
            return attribute.name
    raise ModelError(f"Class {class_name} has no String attribute; declare display_names in the profile")


def _is_optional(attribute: Property) -> bool:
    return bool(attribute.is_optional) or attribute.multiplicity.min == 0


def _max(end: Property) -> int | str:
    return end.multiplicity.max


def _sorted_elements(elements) -> list:
    """B-UML keeps elements in sets, so restore the declaration order via timestamps."""
    return sorted(elements, key=lambda el: (getattr(el, "timestamp", None) or datetime.min, el.name))


def _snake_case(name: str) -> str:
    return re.sub(r"(?<!^)(?=[A-Z])", "_", name).lower()


def _pascal_case(name: str) -> str:
    parts = re.split(r"[^A-Za-z0-9]+", name)
    return "".join(part[:1].upper() + part[1:] for part in parts if part)


def _humanize(name: str) -> str:
    if name.isupper():
        return name.capitalize()
    spaced = re.sub(r"(?<!^)(?=[A-Z])", " ", name)
    return spaced[:1].upper() + spaced[1:]
