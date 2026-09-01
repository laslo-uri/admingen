"""Turns the sample rows of the model into SQL literals.

Same rules as ``ModelParser.buildSeedData`` on the Java side: a seed row references the
n-th row of the target entity (1-based), which matches the IDENTITY values H2 assigns.
"""

from __future__ import annotations

from .model import AgEntity, AgModel

#: join table, left column, right column, list of (left row, right row)
JoinGroup = tuple[str, str, str, list[tuple[int, int]]]


def seed_columns(entity: AgEntity) -> list[str]:
    """Column list shared by every seed INSERT of the entity."""
    columns = [p.column_name for p in entity.properties if _used_in_seed(entity, p.name)]
    columns += [r.join_column for r in entity.many_to_one_references if _used_in_seed(entity, r.name)]
    return columns


def seed_rows(entity: AgEntity) -> list[list[str]]:
    """SQL literals per row, aligned with :func:`seed_columns`."""
    properties = [p for p in entity.properties if _used_in_seed(entity, p.name)]
    references = [r for r in entity.many_to_one_references if _used_in_seed(entity, r.name)]

    rows = []
    for row in entity.seed:
        literals = [_sql_literal(p, row.get(p.name)) for p in properties]
        literals += [str(row[r.name]).strip() if r.name in row else "NULL" for r in references]
        rows.append(literals)
    return rows


def seed_link_groups(entity: AgEntity, model: AgModel) -> list[JoinGroup]:
    """One group of join-table rows per owning ManyToMany reference of the entity."""
    groups: list[JoinGroup] = []
    for reference in entity.references:
        if not (reference.many_to_many and reference.owning):
            continue
        target = model.find_entity(reference.target)
        rows: list[tuple[int, int]] = []
        for left_id, row in enumerate(entity.seed, start=1):
            value = row.get(reference.name)
            if not value:
                continue
            rows.extend((left_id, int(index.strip())) for index in str(value).split(","))
        if rows:
            groups.append((reference.join_table, f"{entity.table_name}_id",
                           f"{target.table_name}_id", rows))
    return groups


def _used_in_seed(entity: AgEntity, name: str) -> bool:
    return any(name in row for row in entity.seed)


def _sql_literal(prop, value) -> str:
    if value is None:
        return "NULL"
    text = str(value)
    if prop.is_enum or prop.type == "String":
        return _quote(text)
    if prop.type == "LocalDate":
        return f"DATE {_quote(text)}"
    if prop.type == "LocalDateTime":
        return f"TIMESTAMP {_quote(text.replace('T', ' '))}"
    return text


def _quote(value: str) -> str:
    return "'" + value.replace("'", "''") + "'"
