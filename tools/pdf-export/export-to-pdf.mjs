/**
 * Export AdminGen DOCUMENTATION*.md to PDF with rendered Mermaid diagrams.
 * Mermaid sources are kept out of pandoc (placeholders) so arrows/quotes stay intact.
 * Font size: pdf-style.css sets html { font-size: 75%; }.
 */
import fs from "fs";
import path from "path";
import { fileURLToPath, pathToFileURL } from "url";
import { execFileSync } from "child_process";
import puppeteer from "puppeteer-core";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, "../..");
const docsDir = path.join(root, "docs");
const outDir = path.join(root, "docs-export", "pdf");
const cssPath = path.join(__dirname, "pdf-style.css");
const cssText = fs.readFileSync(cssPath, "utf8");

const edgeCandidates = [
  process.env["ProgramFiles(x86)"] + "\\Microsoft\\Edge\\Application\\msedge.exe",
  process.env.ProgramFiles + "\\Microsoft\\Edge\\Application\\msedge.exe",
  process.env.ProgramFiles + "\\Google\\Chrome\\Application\\chrome.exe",
];
const browserPath = edgeCandidates.find((p) => p && fs.existsSync(p));
if (!browserPath) {
  console.error("Edge/Chrome not found.");
  process.exit(1);
}

const pandoc = "C:\\Program Files\\Pandoc\\pandoc.exe";
if (!fs.existsSync(pandoc)) {
  console.error("pandoc not found at", pandoc);
  process.exit(1);
}

const docs = [
  {
    file: "DOCUMENTATION.md",
    title: "AdminGen: Project Documentation",
    outName: "MBRS-AdminGen-Documentation-EN.pdf",
  },
  {
    file: "DOCUMENTATION.sr.md",
    title: "AdminGen: Dokumentacija projekta",
    outName: "MBRS-AdminGen-Dokumentacija-SR.pdf",
  },
  {
    file: "DOCUMENTATION.hu.md",
    title: "AdminGen: Projektdokumentáció",
    outName: "MBRS-AdminGen-Projektdokumentacio-HU.pdf",
  },
];

fs.mkdirSync(outDir, { recursive: true });

function escapeHtml(s) {
  return s
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

function extractMermaid(md) {
  const blocks = [];
  const replaced = md.replace(/```mermaid\r?\n([\s\S]*?)```/g, (_, code) => {
    const i = blocks.length;
    blocks.push(code.replace(/\r\n/g, "\n").trim());
    // Unique token pandoc will not interpret as markdown
    return `\n\nMERMAIDPLACEHOLDER${i}END\n\n`;
  });
  return { md: replaced, blocks };
}

function injectMermaid(html, blocks) {
  let out = html;
  for (let i = 0; i < blocks.length; i++) {
    const token = `MERMAIDPLACEHOLDER${i}END`;
    const div =
      `<div class="mermaid" id="mermaid-${i}">\n` +
      escapeHtml(blocks[i]) +
      `\n</div>`;
    if (!out.includes(token)) {
      throw new Error(`Placeholder missing in HTML: ${token}`);
    }
    // Pandoc may wrap the token in <p>...</p>
    out = out.replace(new RegExp(`<p>\\s*${token}\\s*</p>`, "g"), div);
    out = out.replaceAll(token, div);
  }
  return out;
}

async function exportOne({ file, title, outName }) {
  const src = path.join(docsDir, file);
  const base = path.basename(file, path.extname(file));
  const tmpMd = path.join(outDir, `${base}.pre.md`);
  const tmpHtml = path.join(outDir, `${base}.html`);
  const pdfPath = path.join(outDir, outName);

  console.log(`\n=== ${file} ===`);
  const raw = fs.readFileSync(src, "utf8");
  const { md, blocks } = extractMermaid(raw);
  fs.writeFileSync(tmpMd, md, "utf8");
  console.log(`Mermaid diagrams: ${blocks.length}`);

  execFileSync(
    pandoc,
    [
      tmpMd,
      "-f",
      "markdown",
      "-t",
      "html5",
      "-s",
      "--metadata",
      `pagetitle=${title}`,
      "-o",
      tmpHtml,
    ],
    { stdio: "inherit" }
  );

  let html = fs.readFileSync(tmpHtml, "utf8");
  // Embed CSS (avoid file:// links that expose local usernames/paths)
  if (html.includes("</head>")) {
    html = html.replace(
      "</head>",
      `<style>\n${cssText}\n</style>\n</head>`
    );
  } else {
    html = `<style>\n${cssText}\n</style>\n` + html;
  }
  html = injectMermaid(html, blocks);

  const inject = `
<script type="module">
  import mermaid from 'https://cdn.jsdelivr.net/npm/mermaid@10/dist/mermaid.esm.min.mjs';
  mermaid.initialize({
    startOnLoad: false,
    theme: 'neutral',
    securityLevel: 'loose',
    flowchart: { htmlLabels: true, curve: 'basis' }
  });
  const nodes = [...document.querySelectorAll('.mermaid')];
  let ok = 0;
  let fail = 0;
  for (const node of nodes) {
    try {
      await mermaid.run({ nodes: [node] });
      if (node.querySelector('.error-icon, .error-text')) {
        fail++;
      } else if (node.querySelector('svg')) {
        ok++;
      } else {
        fail++;
      }
    } catch (e) {
      fail++;
      console.error(e);
    }
  }
  window.__MERMAID_DONE__ = true;
  window.__MERMAID_OK__ = ok;
  window.__MERMAID_FAIL__ = fail;
  window.__MERMAID_TOTAL__ = nodes.length;
</script>
`;
  if (html.includes("</body>")) {
    html = html.replace("</body>", `${inject}</body>`);
  } else {
    html += inject;
  }
  fs.writeFileSync(tmpHtml, html, "utf8");

  // Sanity: first diagram source still has -->
  const sample = html.match(/id="mermaid-0"[^>]*>([\s\S]*?)<\/div>/);
  if (sample && !sample[1].includes("--&gt;") && !sample[1].includes("-->")) {
    console.warn("Warning: mermaid-0 may be missing arrow tokens");
  }
  if (sample && sample[1].includes("--&gt;")) {
    console.log("mermaid-0 arrows preserved as HTML entities (OK)");
  }

  const browser = await puppeteer.launch({
    executablePath: browserPath,
    headless: true,
    args: ["--no-sandbox", "--disable-gpu"],
  });
  try {
    const page = await browser.newPage();
    const logs = [];
    page.on("console", (msg) => {
      if (msg.type() === "error") logs.push(msg.text());
    });
    await page.goto(pathToFileURL(tmpHtml).href, {
      waitUntil: "networkidle0",
      timeout: 180000,
    });
    await page.waitForFunction(() => window.__MERMAID_DONE__ === true, {
      timeout: 180000,
    });
    const stats = await page.evaluate(() => ({
      ok: window.__MERMAID_OK__,
      fail: window.__MERMAID_FAIL__,
      total: window.__MERMAID_TOTAL__,
      firstText: document.querySelector("#mermaid-0")?.textContent?.slice(0, 120) || "",
    }));
    console.log(`Mermaid OK=${stats.ok} FAIL=${stats.fail} TOTAL=${stats.total}`);
    if (stats.fail > 0) {
      console.error("First console errors:", logs.slice(0, 5));
      console.error("First diagram text sample:", stats.firstText);
      throw new Error(`Mermaid render failures: ${stats.fail}/${stats.total}`);
    }
    await page.pdf({
      path: pdfPath,
      format: "A4",
      printBackground: true,
      margin: { top: "12mm", right: "12mm", bottom: "14mm", left: "12mm" },
      displayHeaderFooter: true,
      headerTemplate: "<div></div>",
      footerTemplate:
        '<div style="font-size:8px;width:100%;text-align:center;color:#666;"><span class="pageNumber"></span> / <span class="totalPages"></span></div>',
    });
    console.log(`Wrote ${pdfPath}`);
  } finally {
    await browser.close();
  }

  fs.unlinkSync(tmpMd);
}

for (const doc of docs) {
  await exportOne(doc);
}
console.log("\nAll PDFs ready in", outDir);
