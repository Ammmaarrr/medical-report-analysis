"""Draws the class diagram as SVG and renders it to PNG with headless Edge."""
import html, subprocess, os, pathlib, tempfile
EDGE = r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
LH = 17
boxes = {}
def box(key, x, y, w, title, lines, stereo=None, fill="#ffffff"):
    h = 12 + (14 if stereo else 0) + 20 + 8 + LH * len(lines) + 6
    boxes[key] = dict(x=x, y=y, w=w, h=h, title=title, lines=lines, stereo=stereo, fill=fill)

# groups: (label, x, y, w, h, colour)
groups = [("upload module", 20, 110, 520, 520, "#eaf3ff"), ("model", 20, 650, 520, 230, "#f2f2f2"),
          ("analysis module", 560, 110, 700, 770, "#eefaf0"), ("result module", 1280, 110, 300, 770, "#fff6e5")]

box("app", 1100, 20, 280, "ReportAnalysisApp", ["+main(args)"], fill="#f6f0ff")
box("CE", 150, 150, 260, "ContentExtractor", ["+format(): ReportFormat", "+extract(raw): String"], "<<interface>>")
box("TE", 30, 330, 150, "TextExtractor", ["+extract(raw)"])
box("CS", 195, 330, 150, "CsvExtractor", ["+extract(raw)"])
box("JS", 360, 330, 150, "JsonExtractor", ["+extract(raw)"])
box("RU", 100, 470, 340, "ReportUploader", ["-extractors: Map<Format, Extractor>", "+upload(name, content)", "+uploadDirectory(path)", "+textOf(report): String"])
box("MR", 30, 690, 230, "MedicalReport", ["id, fileName, format,", "rawContent"], "<<record>>")
box("RF", 290, 690, 220, "ReportFormat", ["TEXT, CSV, JSON", "+fromFileName(name)"], "<<enum>>")
box("RP", 800, 150, 300, "ReportProcessor", ["+category(): String", "+matchScore(text): int", "+analyze(report, text): AnalysisResult"], "<<interface>>")
box("AP", 780, 310, 340, "AbstractReportProcessor", ["+matchScore(text) {final}", "+analyze(report, text) {final}", "#keywords(): List<String>", "#readFindings(text): Findings", "#mentionsUnnegated(text, words)"], "<<abstract>>")
box("BP", 570, 490, 180, "BloodTestProcessor", ["#keywords()", "#readFindings(text)"])
box("RA", 810, 490, 190, "RadiologyProcessor", ["#keywords()", "#readFindings(text)"])
box("PA", 1030, 490, 200, "PathologyProcessor", ["#keywords()", "#readFindings(text)"])
box("PR", 580, 590, 280, "ProcessorRegistry", ["+register(processor)", "+classify(text): Optional"])
box("AE", 920, 690, 330, "AnalysisEngine", ["-registry: ProcessorRegistry", "-uploader: ReportUploader", "-repository: ResultRepository", "-pool: ExecutorService", "+analyzeAll(reports): List<Result>", "-analyzeOne(report): Result"])
box("AR", 1300, 150, 260, "AnalysisResult", ["reportId, fileName, category,", "summary, abnormal, thread"], "<<record>>")
box("RR", 1300, 330, 260, "ResultRepository", ["-results: ConcurrentHashMap", "+save(result)", "+all(): List", "+countByCategory()", "+abnormalCount()"])

def anchor(a, b):
    ax, ay = a["x"] + a["w"] / 2, a["y"] + a["h"] / 2
    bx, by = b["x"] + b["w"] / 2, b["y"] + b["h"] / 2
    dx, dy = bx - ax, by - ay
    t = 1e9
    if dx: t = min(t, (a["w"] / 2) / abs(dx))
    if dy: t = min(t, (a["h"] / 2) / abs(dy))
    return ax + dx * t, ay + dy * t

edges = []
def edge(src, dst, kind, label=""):
    edges.append((src, dst, kind, label))
for k in ("TE", "CS", "JS"): edge(k, "CE", "implements")
edge("RU", "MR", "uses", "creates")
edge("MR", "RF", "uses")
edge("AP", "RP", "implements")
for k in ("BP", "RA", "PA"): edge(k, "AP", "extends")
edge("PR", "RP", "uses", "1..*")
edge("AE", "PR", "uses"); edge("AE", "RR", "uses")
edge("AP", "AR", "uses", "creates")
edge("RR", "AR", "uses", "1..*")

out = ['<svg xmlns="http://www.w3.org/2000/svg" width="1600" height="900" font-family="Segoe UI, Arial" font-size="12">',
       '<defs>'
       '<marker id="tri" markerWidth="14" markerHeight="12" refX="13" refY="6" orient="auto"><path d="M0,0 L13,6 L0,12 z" fill="#fff" stroke="#333"/></marker>'
       '<marker id="open" markerWidth="12" markerHeight="10" refX="11" refY="5" orient="auto"><path d="M0,0 L11,5 L0,10" fill="none" stroke="#333"/></marker>'
       '</defs>', '<rect width="1600" height="900" fill="#fff"/>',
       '<text x="20" y="22" font-size="15" font-weight="bold">AI-Based Medical Report Analysis System: class diagram</text>',
       '<text x="20" y="42" fill="#555">Solid triangle arrow = extends, dashed triangle arrow = implements, open arrow = uses.</text>',
       '<text x="20" y="60" fill="#555">ReportAnalysisApp creates and wires the upload, analysis and result modules together.</text>']
for label, x, y, w, h, col in groups:
    out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="8" fill="{col}" stroke="#999" stroke-dasharray="6 4"/>')
    out.append(f'<text x="{x+10}" y="{y+18}" font-weight="bold" fill="#444">{html.escape(label)}</text>')
for s, d, kind, label in edges:
    x1, y1 = anchor(boxes[s], boxes[d]); x2, y2 = anchor(boxes[d], boxes[s])
    dash = ' stroke-dasharray="6 4"' if kind == "implements" else ""
    mk = "tri" if kind in ("implements", "extends") else "open"
    out.append(f'<line x1="{x1:.0f}" y1="{y1:.0f}" x2="{x2:.0f}" y2="{y2:.0f}" stroke="#333"{dash} marker-end="url(#{mk})"/>')
    if label:
        out.append(f'<text x="{(x1+x2)/2+4:.0f}" y="{(y1+y2)/2-3:.0f}" fill="#444" font-size="11">{html.escape(label)}</text>')
for b in boxes.values():
    out.append(f'<rect x="{b["x"]}" y="{b["y"]}" width="{b["w"]}" height="{b["h"]}" fill="{b["fill"]}" stroke="#222" stroke-width="1.4"/>')
    ty = b["y"] + 18
    if b["stereo"]:
        out.append(f'<text x="{b["x"]+b["w"]/2}" y="{ty}" text-anchor="middle" font-size="11" fill="#555">{html.escape(b["stereo"])}</text>'); ty += 14
    out.append(f'<text x="{b["x"]+b["w"]/2}" y="{ty}" text-anchor="middle" font-weight="bold" font-size="13">{html.escape(b["title"])}</text>')
    sep = ty + 7
    out.append(f'<line x1="{b["x"]}" y1="{sep}" x2="{b["x"]+b["w"]}" y2="{sep}" stroke="#222"/>')
    for i, ln in enumerate(b["lines"]):
        out.append(f'<text x="{b["x"]+8}" y="{sep+16+i*LH}" font-family="Consolas, monospace" font-size="11.5">{html.escape(ln)}</text>')
out.append('</svg>')
svg = "\n".join(out)
pathlib.Path("docs/class-diagram.svg").write_text(svg, encoding="utf-8")
page = pathlib.Path(tempfile.mkdtemp()) / "d.html"
page.write_text(f'<html><body style="margin:0">{svg}</body></html>', encoding="utf-8")
subprocess.run([EDGE, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--window-size=1600,900",
                f"--screenshot={os.path.abspath('docs/screenshots/00-class-diagram.png')}", page.as_uri()], check=True, capture_output=True)
print("ok")
