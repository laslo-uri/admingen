# PDF export (optional)

Renders `docs/DOCUMENTATION*.md` (including Mermaid) to PDF.

```powershell
cd tools\pdf-export
npm install
node export-to-pdf.mjs
```

Needs Pandoc and Edge or Chrome. Output: `docs-export/pdf/` (gitignored).
