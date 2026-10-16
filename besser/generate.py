"""Generate a Spring Boot + React admin app from a B-UML showcase model.

Usage (from this directory, with the venv active):

    python generate.py                  # all three showcases, native Jinja path
    python generate.py library
    python generate.py student-office
    python generate.py event-ticketing
    python generate.py library --backend xml
    python generate.py library --backend freemarker

Back-ends
    native      BESSER GeneratorInterface + Jinja (default)
    xml         only write AdminGen XML (bridge artefact)
    freemarker  write XML, then run the existing Java / FreeMarker generator
"""

from __future__ import annotations

import argparse
import importlib
import os
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent
TEAM = ROOT.parent
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from admingen_besser.generator import AdminGenSpringBootGenerator
from admingen_besser.xml_writer import write_xml

SHOWCASES = {
    "library": "models.library",
    "student-office": "models.student_office",
    "event-ticketing": "models.event_ticketing",
}

STATIC_FRONTEND = TEAM / "templates" / "frontend" / "static"


def load_showcase(slug: str):
    if slug not in SHOWCASES:
        raise SystemExit(f"Unknown showcase '{slug}'. Use: {', '.join(SHOWCASES)}")
    module = importlib.import_module(SHOWCASES[slug])
    return module.MODEL, module.PROFILE, module.SLUG, module.BASE_PACKAGE


def generate_native(slug: str) -> Path:
    domain, profile, slug, base_package = load_showcase(slug)
    output = TEAM / "generated-besser" / slug
    generator = AdminGenSpringBootGenerator(
        model=domain,
        output_dir=str(output),
        profile=profile,
        base_package=base_package,
        static_frontend=STATIC_FRONTEND,
        handwritten_dir=TEAM / "handwritten" / slug,
    )
    generator.generate()
    return output


def generate_xml(slug: str) -> Path:
    from admingen_besser.analyzer import analyze

    domain, profile, slug, base_package = load_showcase(slug)
    model = analyze(domain, base_package=base_package, profile=profile)
    path = ROOT / "out" / f"{slug}.xml"
    write_xml(model, path)
    print(f"  wrote     {path}")
    return path


def generate_freemarker(slug: str) -> Path:
    xml_path = generate_xml(slug)
    output = TEAM / "generated-besser" / slug
    java = _find_java()
    classpath = os.pathsep.join([str(TEAM / "out"), str(TEAM / "lib" / "freemarker-2.3.32.jar")])
    cmd = [
        java, "-cp", classpath, "admingen.Generator",
        str(xml_path), str(TEAM / "templates"), str(output), str(TEAM / "handwritten" / slug),
    ]
    print("  running   " + " ".join(cmd))
    subprocess.run(cmd, check=True)
    return output


def _find_java() -> str:
    for key in ("ADMINGEN_JAVA_HOME", "JAVA_HOME"):
        home = Path(os.environ[key]) if key in os.environ and os.environ[key] else None
        exe = "java.exe" if os.name == "nt" else "java"
        if home and (home / "bin" / exe).exists():
            return str(home / "bin" / exe)
    return "java"


def main() -> None:
    parser = argparse.ArgumentParser(description="AdminGen BESSER generator")
    parser.add_argument(
        "showcase",
        nargs="?",
        default="all",
        help="library | student-office | event-ticketing | all",
    )
    parser.add_argument(
        "--backend",
        choices=("native", "xml", "freemarker"),
        default="native",
        help="native Jinja (default), XML export, or FreeMarker via the Java generator",
    )
    args = parser.parse_args()

    slugs = list(SHOWCASES) if args.showcase == "all" else [args.showcase]
    backends = {
        "native": generate_native,
        "xml": generate_xml,
        "freemarker": generate_freemarker,
    }
    run = backends[args.backend]

    print("AdminGen / BESSER")
    print(f"  backend:   {args.backend}")
    for slug in slugs:
        print(f"\n==> {slug}")
        run(slug)

    if args.backend != "xml":
        print("\nDone. Run a generated app with:")
        for slug in slugs:
            print(f"  cd generated-besser\\{slug}\\backend ; mvn spring-boot:run")
            print(f"  cd generated-besser\\{slug}\\frontend ; npm install ; npm run dev")


if __name__ == "__main__":
    main()
