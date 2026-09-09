"""Intermediate AdminGen model.

The same shape as the Java classes in ``src/admingen/model`` and as the XML metamodel
instances in ``models/``. The B-UML analyzer fills it in, and the two back-ends (AdminGen
XML writer and the native Spring Boot generator) read from it.
"""

from __future__ import annotations

from dataclasses import dataclass, field

#: AdminGen property types that map to a quoted SQL literal.
TEXT_TYPES = {"String"}

SQL_TYPES = {
    "String": "VARCHAR({length})",
    "Integer": "INTEGER",
    "Long": "BIGINT",
    "Boolean": "BOOLEAN",
    "LocalDate": "DATE",
    "LocalDateTime": "TIMESTAMP",
    "BigDecimal": "NUMERIC(19,2)",
}


@dataclass
class AgProperty:
    """Persistent attribute; «PersistentProperty» (+ «Searchable», «DisplayName»)."""

    name: str
    type: str
    column_name: str
    nullable: bool = True
    unique: bool = False
    length: int = 255
    searchable: bool = False
    display_name: bool = False
    is_enum: bool = False

    @property
    def human_label(self) -> str:
        spaced = ""
        for i, ch in enumerate(self.name):
            if i and ch.isupper() and self.name[i - 1].islower():
                spaced += " "
            spaced += ch
        return spaced[:1].upper() + spaced[1:] if spaced else self.name

    @property
    def sql_type(self) -> str:
        if self.is_enum:
            return "VARCHAR(50)"
        return SQL_TYPES[self.type].format(length=self.length)


@dataclass
class AgReference:
    """Association end; «ManyToOne» / «OneToMany» / «ManyToMany»."""

    name: str
    target: str
    kind: str
    mapped_by: str | None = None
    fetch: str = "LAZY"
    cascade: str | None = None
    nullable: bool = True
    join_column: str | None = None
    join_table: str | None = None

    @property
    def many_to_one(self) -> bool:
        return self.kind == "ManyToOne"

    @property
    def one_to_many(self) -> bool:
        return self.kind == "OneToMany"

    @property
    def many_to_many(self) -> bool:
        return self.kind == "ManyToMany"

    @property
    def owning(self) -> bool:
        return self.mapped_by is None


@dataclass
class AgEntity:
    """Business entity; «Entity»."""

    name: str
    table_name: str
    label: str
    plural_label: str
    label_sr: str | None = None
    plural_label_sr: str | None = None
    properties: list[AgProperty] = field(default_factory=list)
    references: list[AgReference] = field(default_factory=list)
    seed: list[dict[str, str]] = field(default_factory=list)

    @property
    def resolved_label_sr(self) -> str:
        return self.label_sr or self.label

    @property
    def resolved_plural_label_sr(self) -> str:
        return self.plural_label_sr or self.plural_label

    @property
    def display_name_property(self) -> AgProperty | None:
        return next((p for p in self.properties if p.display_name), None)

    @property
    def searchable_properties(self) -> list[AgProperty]:
        return [p for p in self.properties if p.searchable]

    @property
    def many_to_one_references(self) -> list[AgReference]:
        return [r for r in self.references if r.many_to_one]

    @property
    def collection_reference_names(self) -> list[str]:
        return [r.name for r in self.references if not r.many_to_one]

    @property
    def property_types(self) -> list[str]:
        seen: list[str] = []
        for p in self.properties:
            if p.type not in seen:
                seen.append(p.type)
        return seen

    def find_property(self, name: str) -> AgProperty | None:
        return next((p for p in self.properties if p.name == name), None)

    def find_reference(self, name: str) -> AgReference | None:
        return next((r for r in self.references if r.name == name), None)


@dataclass
class AgEnum:
    """Enumeration; «Enumeration»."""

    name: str
    label: str
    literals: list[tuple[str, str]] = field(default_factory=list)


@dataclass
class AgModel:
    """Root of the model: one administration application."""

    name: str
    base_package: str
    enums: list[AgEnum] = field(default_factory=list)
    entities: list[AgEntity] = field(default_factory=list)

    def find_entity(self, name: str) -> AgEntity | None:
        return next((e for e in self.entities if e.name == name), None)

    def find_enum(self, name: str) -> AgEnum | None:
        return next((e for e in self.enums if e.name == name), None)

    def sort_entities_for_ddl(self) -> None:
        """Create referenced tables before the tables that have ManyToOne FKs to them."""
        by_name = {e.name: e for e in self.entities}
        indegree = {e.name: 0 for e in self.entities}
        dependents: dict[str, list[str]] = {e.name: [] for e in self.entities}
        for entity in self.entities:
            for ref in entity.references:
                if not ref.many_to_one or ref.target not in by_name or ref.target == entity.name:
                    continue
                dependents[ref.target].append(entity.name)
                indegree[entity.name] += 1
        ready = [e.name for e in self.entities if indegree[e.name] == 0]
        ordered: list[AgEntity] = []
        while ready:
            name = ready.pop(0)
            ordered.append(by_name[name])
            for dependent in dependents[name]:
                indegree[dependent] -= 1
                if indegree[dependent] == 0:
                    ready.append(dependent)
        if len(ordered) != len(self.entities):
            remaining = [e for e in self.entities if e not in ordered]
            ordered.extend(remaining)
        self.entities[:] = ordered

    @property
    def slug(self) -> str:
        out: list[str] = []
        for i, ch in enumerate(self.name):
            if i and ch.isupper() and self.name[i - 1].islower():
                out.append("-")
            out.append(ch.lower())
        return "".join(out)

    @property
    def title(self) -> str:
        out: list[str] = []
        for i, ch in enumerate(self.name):
            if i and ch.isupper() and self.name[i - 1].islower():
                out.append(" ")
            out.append(ch)
        return "".join(out)

    @property
    def server_port(self) -> int:
        return {"student-office": 8081, "event-ticketing": 8082}.get(self.slug, 8080)

    @property
    def vite_port(self) -> int:
        return {"student-office": 5174, "event-ticketing": 5175}.get(self.slug, 5173)
