"""Build AdminGen project-idea PPTX for MBRS course submission."""
from pathlib import Path

from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE
from pptx.util import Inches, Pt

OUT = Path(__file__).resolve().parent / "AdminGen-project-idea.pptx"

SLIDES = [
    (
        "AdminGen",
        [
            "Model-driven generator full-stack CRUD administracije",
            "MBRS — Metodologije brzog razvoja softvera",
            "FTN Novi Sad · Master · 2025/2026",
            "Student: Laslo Uri, E2-163/2023",
            "(Dopuniti članove tima pre predaje)",
        ],
    ),
    (
        "Problem i motivacija",
        [
            "Back-office CRUD (evidencije, šifarnici, veze, pretraga) se piše po istoj šemi.",
            "Ručno ponavljanje → greške, spora evolucija, divergencija UI/API/šeme.",
            "MDE pristup: jedan poslovni model → backend + frontend + SQL.",
            "Direktna veza sa vežbama: UML profil + FreeMarker (+ MagicDraw plugin na labu).",
        ],
    ),
    (
        "Pregled rešenja",
        [
            "Pipeline: Model (XML / MagicDraw) → parser/analiza + OCL validacija",
            "→ FreeMarker šabloni → Spring Boot + React + schema.sql",
            "In-memory metamodel (Entity, Property, Reference, Enumeration) je stabilan API.",
            "XmlModelSource danas; MagicDrawModelAnalyzer stub za OpenAPI na labu.",
        ],
    ),
    (
        "Metamodel / UML profil",
        [
            "Profil AdminGenProfile: «Entity», «PersistentProperty», «Searchable», «DisplayName»",
            "«Enumeration», «ManyToOne» / «OneToMany» / «ManyToMany»",
            "OCL / statička semantika: tačno 1 DisplayName, unique tableName, mappedBy…",
            "Spec: metamodel/metamodel.md + PROFILE.md (+ .profile.uml)",
        ],
    ),
    (
        "Šta se generiše",
        [
            "Backend: JPA, Spring Data, Abstract*Service + *Service, REST, H2, CORS",
            "Frontend: React + Vite + TypeScript (liste, pretraga, forme)",
            "SQL: DDL šema + demo seed (Biblioteka)",
            "P06: konkretni *Service se ne pregaze; LoanService demo (dueDate ≥ loanDate)",
        ],
    ),
    (
        "Demo scenario — Biblioteka",
        [
            "Entiteti: Author, Book, Member, Loan + enum MembershipStatus",
            "Veze: Book↔Author (M:N), Loan→Book/Member (N:1)",
            "Pokretanje: .\\generate.ps1 → mvn spring-boot:run + npm run dev",
            "API: /api/book, /api/author, /api/member, /api/loan (+ search)",
        ],
    ),
    (
        "Plan rada i podela",
        [
            "1) Profil + demo model u MagicDraw (.mdzip) — na labu",
            "2) Šabloni backend/frontend — urađeno u team-project/",
            "3) Integracija ručnog koda (P06) — urađeno (Template Method)",
            "4) (Opciono) MagicDraw plugin OpenAPI binding",
            "Rizik: MagicDraw dostupan samo na labu → XML pipeline je portable fallback",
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
