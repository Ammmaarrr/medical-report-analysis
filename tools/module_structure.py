"""Draws the module structure (not a UML class diagram) as SVG and renders it to PNG with headless Edge."""
import html, os, pathlib, subprocess, tempfile
EDGE = r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
o = ['<svg xmlns="http://www.w3.org/2000/svg" width="1300" height="640" font-family="Times New Roman, serif" font-size="14">',
     '<defs><marker id="a" markerWidth="10" markerHeight="8" refX="9" refY="4" orient="auto"><path d="M0,0 L9,4 L0,8 z" fill="#000"/></marker>'
     '<marker id="t" markerWidth="12" markerHeight="10" refX="11" refY="5" orient="auto"><path d="M0,0 L11,5 L0,10 z" fill="#fff" stroke="#000"/></marker></defs>',
     '<rect width="1300" height="640" fill="#fff"/>']
def rect(x, y, w, h, fill="#fff", dash=False, rx=0, sw=1.3):
    d = ' stroke-dasharray="6 4"' if dash else ""
    o.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" fill="{fill}" stroke="#000" stroke-width="{sw}"{d}/>')
def text(x, y, t, size=14, bold=False, anchor="middle", italic=False):
    st = (' font-weight="bold"' if bold else "") + (' font-style="italic"' if italic else "")
    o.append(f'<text x="{x}" y="{y}" text-anchor="{anchor}" font-size="{size}"{st}>{html.escape(t)}</text>')
def box(x, y, w, h, title, sub=None, stereo=None, fill="#fff", dash=False):
    rect(x, y, w, h, fill, dash)
    cy = y + 20
    if stereo:
        text(x + w / 2, cy, stereo, 12, italic=True); cy += 16
    text(x + w / 2, cy, title, 14, bold=True)
    if sub: text(x + w / 2, cy + 18, sub, 12)
def line(x1, y1, x2, y2, marker="a", dash=False):
    d = ' stroke-dasharray="6 4"' if dash else ""
    o.append(f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="#000" stroke-width="1.3"{d} marker-end="url(#{marker})"/>')

text(650, 28, "AI-Based Medical Report Analysis System: module structure", 18, bold=True)
text(650, 50, "Each module depends only on the interface of the one next to it. Dashed boxes mark where new formats and categories plug in.", 13, italic=True)
# module frames
for x, w, name, col in ((30, 360, "UPLOAD module", "#f3f3f3"), (450, 520, "ANALYSIS module", "#f3f3f3"), (1030, 240, "RESULT module", "#f3f3f3")):
    rect(x, 80, w, 440, col, rx=10, sw=2); text(x + w / 2, 104, name, 16, bold=True)
# upload
box(60, 125, 300, 56, "ContentExtractor", stereo="<<interface>>")
for i, n in enumerate(("TextExtractor", "CsvExtractor", "JsonExtractor")):
    box(60, 215 + i * 48, 300, 38, n)
    o.append(f'<line x1="360" y1="{234 + i * 48}" x2="376" y2="{234 + i * 48}" stroke="#000" stroke-width="1.3"/>')
o.append('<line x1="376" y1="330" x2="376" y2="153" stroke="#000" stroke-width="1.3"/>')
line(376, 153, 360, 153, "t")
text(210, 207, "implemented by", 11, italic=True)
box(60, 372, 300, 38, "+ new file format (e.g. PDF)", dash=True)
box(60, 430, 300, 70, "ReportUploader", "reads files, detects the format,", fill="#fff")
text(210, 488, "converts every format to plain text", 12)
# analysis
box(480, 125, 460, 56, "AnalysisEngine", "thread pool (ExecutorService): one task per report")
box(480, 200, 460, 50, "ProcessorRegistry", "picks the best-matching processor for each report")
box(480, 270, 460, 56, "ReportProcessor", stereo="<<interface>>")
box(480, 345, 460, 48, "AbstractReportProcessor", "template: scoring and result building")
line(710, 181, 710, 200); line(710, 250, 710, 270); line(710, 345, 710, 326, "t")
for x, n in ((480, "BloodTest"), (595, "Radiology"), (710, "Pathology")):
    box(x, 425, 105, 44, n, "Processor")
    line(x + 52, 425, x + 52 if x == 710 else 710, 393, "t")
box(825, 425, 115, 44, "+ new category", "Processor", dash=True)
line(882, 425, 770, 393, "t")
text(710, 493, "only keywords() and readFindings() differ per category", 12, italic=True)
# result
box(1050, 125, 200, 90, "ResultRepository", "thread-safe store,")
text(1150, 190, "counts by category", 12)
box(1050, 250, 200, 60, "AnalysisResult", stereo="<<record>>")
line(1150, 215, 1150, 250)
# flows between modules
text(210, 70 + 0, "", 1)
line(390, 300, 450, 300); text(420, 288, "text", 11, italic=True)
line(970, 300, 1030, 300); text(1000, 288, "results", 11, italic=True)
o.append('<line x1="4" y1="300" x2="30" y2="300" stroke="#000" stroke-width="1.3" marker-end="url(#a)"/>')
text(4, 288, "files", 11, anchor="start", italic=True)
# shared model
rect(30, 545, 1240, 70, "#fff", sw=2); text(650, 568, "MODEL (shared by all three modules)", 15, bold=True)
text(330, 594, "MedicalReport (id, file name, format, raw content)", 13)
text(970, 594, "ReportFormat (TEXT, CSV, JSON)", 13)
o.append('</svg>')
svg = "\n".join(o)
pathlib.Path("docs/module-structure.svg").write_text(svg, encoding="utf-8")
page = pathlib.Path(tempfile.mkdtemp()) / "m.html"
page.write_text(f'<html><body style="margin:0">{svg}</body></html>', encoding="utf-8")
subprocess.run([EDGE, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--window-size=1300,640",
                f"--screenshot={os.path.abspath('docs/screenshots/00-module-structure.png')}", page.as_uri()], check=True, capture_output=True)
print("ok")
