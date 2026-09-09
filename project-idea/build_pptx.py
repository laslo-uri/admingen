"""Build AdminGen project-idea PPTX for MBRS course submission."""
from pathlib import Path

from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE
from pptx.util import Inches, Pt

OUT = Path(__file__).resolve().parent.parent / "docs" / "AdminGen-project-idea.pptx"

SLIDES = [
    (
        "AdminGen",
        [
            "Model-driven generator full-stack CRUD administracije",
            "MBRS - Metodologije brzog razvoja softvera",
            "FTN Novi Sad · Master · 2025/2026",
            "Laslo Uri, E2-163/2023",
            "Denis Dautović, E2-166/2023",
        ],
    ),
    (
        "Problem i motivacija",
        [
            "Back-office CRUD (evidencije, šifarnici, veze, pretraga) se piše po istoj šemi.",
            "Ručno ponavljanje → greške, spora evolucija, divergencija UI/API/šeme.",
            "MDE pristup: jedan poslovni model → backend + frontend + SQL.",
            "Direktna veza sa vežbama: UML profil + FreeMarker + MagicDraw plugin.",
        ],
    ),
    (
        "Pregled rešenja",
        [
            "Tri ulaza: MagicDraw (UML profil), prenosivi XML, BESSER / B-UML.",
            "Analyzer + statička validacija → zajednički međumodel",
            "(Entity, Property, Reference, Enumeration).",
            "FreeMarker (lab put) / Jinja (BESSER put) → Spring Boot + React + schema.sql.",
        ],
    ),
    (
        "Metamodel / UML profil",
        [
            "Profil AdminGenProfile: «Entity», «PersistentProperty», «Searchable», «DisplayName», «Enumeration»",
            "Veze: standardni UML krajevi asocijacija (multiplicitet, mappedBy, joinTable).",
            "Statička semantika u stilu OCL-a: tačno 1 DisplayName, unique tableName, mappedBy…",
            "Invarijante rade u parseru i BESSER analyzeru - prenosivi put ne zavisi od MagicDraw-a.",
        ],
    ),
    (
        "Šta se generiše",
        [
            "Backend: JPA, Spring Data, Abstract*Service + *Service, REST (CRUD, pretraga, paginacija), H2 + seed",
            "Frontend: React + Vite + TypeScript (liste, pretraga, create/edit/delete forme)",
            "Hub konzola (:5100) objedinjuje sve generisane aplikacije.",
            "P06 / Generation Gap: konkretni *Service se ne pregaze; jedna beforeSave kuka po studiji.",
        ],
    ),
    (
        "Demo scenario - tri studije slučaja",
        [
            "Biblioteka (MagicDraw put): Author, Book, Member, Loan + enum MembershipStatus.",
            "Studentska služba (BESSER put) i Prodaja karata (XML put): isti generator, drugi modeli.",
            "Pokretanje: .\\generate.ps1 + .\\run.ps1; BESSER: .\\besser\\generate.ps1 + .\\run-besser.ps1.",
            "UI test pravila: loš save se odbija sa 400 (ručna kuka), dobar save prolazi.",
        ],
    ),
    (
        "Realizacija i podela",
        [
            "1) Profil + model u MagicDraw (.mdzip) - urađeno",
            "2) Parser, validacija i FreeMarker šabloni - urađeno",
            "3) MagicDraw plugin (OpenAPI meni Generate) - urađeno",
            "4) BESSER / B-UML generator (Jinja) + hub + testovi - urađeno",
            "Rizik pokriven: XML pipeline radi bez MagicDraw licence na svakoj mašini.",
        ],
    ),
]


def style_title(shape):
    tf = shape.text_frame
    p = tf.paragraphs[0]
    p.font.size = Pt(32)
    p.font.bold = True
    p.font.color.rgb = RGBColor(0x17, 0x35, 0x2E)


def style_body(shape):
    tf = shape.text_frame
    for p in tf.paragraphs:
        p.font.size = Pt(18)
        p.font.color.rgb = RGBColor(0x1C, 0x19, 0x14)
        p.level = 0


def main():
    prs = Presentation()
    prs.slide_width = Inches(13.333)
    prs.slide_height = Inches(7.5)
    blank = prs.slide_layouts[6]

    for title, bullets in SLIDES:
        slide = prs.slides.add_slide(blank)
        # accent bar
        bar = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, Inches(0), Inches(0), Inches(13.333), Inches(0.25))
        bar.fill.solid()
        bar.fill.fore_color.rgb = RGBColor(0x0F, 0x5C, 0x4C)
        bar.line.fill.background()

        title_box = slide.shapes.add_textbox(Inches(0.7), Inches(0.6), Inches(12), Inches(1))
        title_box.text_frame.text = title
        style_title(title_box)

        body = slide.shapes.add_textbox(Inches(0.7), Inches(1.8), Inches(12), Inches(5))
        tf = body.text_frame
        tf.word_wrap = True
        for i, line in enumerate(bullets):
            p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
            p.text = "•  " + line
            p.font.size = Pt(20)
            p.font.color.rgb = RGBColor(0x1C, 0x19, 0x14)
            p.space_after = Pt(12)

    prs.save(OUT)
    print(f"Wrote {OUT}")


if __name__ == "__main__":
    main()
