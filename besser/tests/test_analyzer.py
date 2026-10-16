"""Unit tests for admingen_besser.analyzer (B-UML -> AdminGen model).

Run from besser/ with the venv active:

    python -m pytest tests
"""

from __future__ import annotations

import sys
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[1]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from besser.BUML.metamodel.structural import (  # noqa: E402
    BinaryAssociation,
    Class,
    DomainModel,
    Enumeration,
    EnumerationLiteral,
    IntegerType,
    Multiplicity,
    Property,
    StringType,
)

from admingen_besser.analyzer import AdminGenProfile, ModelError, analyze  # noqa: E402
from models import event_ticketing, library, student_office  # noqa: E402


def _parent_child():
    """Parent 1 -- * Child, both with one String attribute."""
    parent = Class(name="Parent", attributes={Property(name="name", type=StringType)})
    child = Class(name="Child", attributes={Property(name="title", type=StringType)})
    child_parent = Property(name="parent", type=parent, multiplicity=Multiplicity(1, 1))
    parent_children = Property(name="children", type=child, multiplicity=Multiplicity(0, "*"))
    assoc = BinaryAssociation(name="parent_child", ends={child_parent, parent_children})
    return DomainModel(name="Family", types={parent, child}, associations={assoc})


@pytest.mark.parametrize("module, entities", [
    (library, 4),
    (student_office, 5),
    (event_ticketing, 5),
])
def test_showcases_analyze(module, entities):
    model = analyze(module.MODEL, base_package=module.BASE_PACKAGE, profile=module.PROFILE)
    assert len(model.entities) == entities
    assert model.base_package == module.BASE_PACKAGE
    for entity in model.entities:
        assert entity.display_name_property is not None


def test_library_mapping_details():
    model = analyze(library.MODEL, base_package=library.BASE_PACKAGE, profile=library.PROFILE)
    loan = model.find_entity("Loan")
    book_ref = loan.find_reference("book")
    assert book_ref.kind == "ManyToOne"
    assert book_ref.nullable is False
    assert book_ref.join_column == "book_id"

    member = model.find_entity("Member")
    status = member.find_property("status")
    assert status.is_enum and status.type == "MembershipStatus"
    assert member.find_property("cardNumber").unique  # is_id -> unique

    owners = [e for e in model.entities
              for r in e.references if r.kind == "ManyToMany" and r.owning]
    assert len(owners) == 1 and owners[0].find_reference("authors").join_table


def test_one_to_many_and_ddl_order():
    model = analyze(_parent_child())
    assert model.name == "Family"
    assert model.base_package == "com.ftn.family"
    assert [e.name for e in model.entities] == ["Parent", "Child"]
    children = model.find_entity("Parent").find_reference("children")
    assert children.kind == "OneToMany" and children.mapped_by == "parent"
    child = model.find_entity("Child")
    assert child.table_name == "child"
    assert child.display_name_property.name == "title"


def test_default_display_name_and_searchable():
    item = Class(name="StockItem", attributes={
        Property(name="code", type=StringType),
        Property(name="count", type=IntegerType, is_optional=True),
    })
    model = analyze(DomainModel(name="Stock", types={item}))
    entity = model.find_entity("StockItem")
    assert entity.table_name == "stock_item"
    assert entity.find_property("code").display_name
    assert entity.find_property("code").searchable
    assert not entity.find_property("count").searchable
    assert entity.find_property("count").nullable


def test_unmapped_type_rejected():
    item = Class(name="Item", attributes={
        Property(name="name", type=StringType),
        Property(name="blob", type=Class(name="Blob")),
    })
    with pytest.raises(ModelError, match="has no AdminGen mapping"):
        analyze(DomainModel(name="Bad", types={item}))


def test_class_without_string_needs_display_name():
    item = Class(name="Counter", attributes={Property(name="value", type=IntegerType)})
    with pytest.raises(ModelError, match="no String attribute"):
        analyze(DomainModel(name="Bad", types={item}))
    model = analyze(DomainModel(name="Ok", types={item}),
                    profile=AdminGenProfile(display_names={"Counter": "value"}))
    assert model.find_entity("Counter").find_property("value").display_name


def test_unknown_entity_order_rejected():
    with pytest.raises(ModelError, match="entity_order"):
        analyze(_parent_child(), profile=AdminGenProfile(entity_order=["Ghost"]))


def test_duplicate_table_name_rejected():
    profile = AdminGenProfile(table_names={"Parent": "t", "Child": "t"})
    with pytest.raises(ModelError, match="Duplicate table name: t"):
        analyze(_parent_child(), profile=profile)


def test_seed_rules():
    ok = AdminGenProfile(seed={"Parent": [{"name": "P1"}], "Child": [{"title": "C1", "parent": "1"}]})
    analyze(_parent_child(), profile=ok)

    cases = [
        ({"Parent": [{"name": "P1", "colour": "red"}]}, "unknown attribute 'colour'"),
        ({"Parent": [{"name": "P1"}], "Child": [{"title": "C1", "parent": "2"}]}, "points at row 2"),
        ({"Parent": [{"name": "P1"}], "Child": [{"title": "C1", "parent": "x"}]}, "expects seed row number"),
        ({"Parent": [{"name": "P1"}], "Child": [{"title": "C1"}]}, "mandatory reference 'parent'"),
        ({"Parent": [{}]}, "mandatory property 'name'"),
        ({"Parent": [{"name": "P1", "children": "1"}], "Child": [{"title": "C1", "parent": "1"}]},
         "inverse side"),
    ]
    for seed, message in cases:
        with pytest.raises(ModelError, match=message):
            analyze(_parent_child(), profile=AdminGenProfile(seed=seed))


def test_seed_enum_literal_rejected():
    kind = Enumeration(name="Kind", literals={EnumerationLiteral(name="BIG")})
    item = Class(name="Item", attributes={
        Property(name="name", type=StringType),
        Property(name="kind", type=kind),
    })
    domain = DomainModel(name="Enums", types={item, kind})
    analyze(domain, profile=AdminGenProfile(seed={"Item": [{"name": "a", "kind": "BIG"}]}))
    with pytest.raises(ModelError, match="is not a literal of Kind"):
        analyze(domain, profile=AdminGenProfile(seed={"Item": [{"name": "a", "kind": "SMALL"}]}))
