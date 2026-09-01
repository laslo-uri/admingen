"""BESSER ``GeneratorInterface`` adapter for AdminGen.

This is the extension point the BESSER lecture described: if the platform has no
generator for a given stack (here: Spring Boot + React admin), you write one.
"""

from __future__ import annotations

from pathlib import Path

from besser.BUML.metamodel.structural import DomainModel
from besser.generators.generator_interface import GeneratorInterface

from .analyzer import AdminGenProfile, analyze
from .model import AgModel
from .springboot_generator import generate as render_app


class AdminGenSpringBootGenerator(GeneratorInterface):
    """B-UML structural model -> Spring Boot + React CRUD application."""

    def __init__(self, model: DomainModel, output_dir: str | None = None,
                 profile: AdminGenProfile | None = None,
                 base_package: str | None = None,
                 static_frontend: str | Path | None = None,
                 handwritten_dir: str | Path | None = None):
        super().__init__(model, output_dir)
        self.profile = profile
        self.base_package = base_package
        self.static_frontend = Path(static_frontend) if static_frontend else None
        self.handwritten_dir = Path(handwritten_dir) if handwritten_dir else None

    def generate(self, *args) -> AgModel:
        if self.static_frontend is None:
            raise ValueError("static_frontend must point at templates/frontend/static")

        ag_model = analyze(self.model, base_package=self.base_package, profile=self.profile)
        print(f"B-UML '{self.model.name}' -> AdminGen '{ag_model.name}': "
              f"{len(ag_model.entities)} entities, {len(ag_model.enums)} enumerations.")
        render_app(
            ag_model,
            Path(self.build_generation_dir()),
            self.static_frontend,
            self.handwritten_dir,
        )
        return ag_model
