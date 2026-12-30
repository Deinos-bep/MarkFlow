"""Crea documentos sintéticos para las pruebas con la instalación existente."""
from pathlib import Path
from zipfile import ZipFile
from openpyxl import Workbook
from pptx import Presentation

folder = Path("build/fixtures")
folder.mkdir(parents=True, exist_ok=True)
(folder / "Prueba inicial.html").write_text(
    "<h1>MarkFlow</h1><p>Conversión de prueba</p>", encoding="utf-8")
(folder / "texto.txt").write_text("MarkFlow  texto\n\n\nPrueba de texto", encoding="utf-8")
(folder / "dañado.pdf").write_bytes(b"%PDF-1.4\n%%EOF")
(folder / "vacío.txt").write_text("", encoding="utf-8")
book = Workbook()
book.active.append(["MarkFlow", "Datos"])
book.active.append(["Prueba", 123])
book.save(folder / "hoja.xlsx")
slides = Presentation()
slide = slides.slides.add_slide(slides.slide_layouts[0])
slide.shapes.title.text = "MarkFlow"
slides.save(folder / "presentación.pptx")
with ZipFile(folder / "informe.docx", "w") as doc:
    doc.writestr("[Content_Types].xml", """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
        <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
        <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
    </Types>""")
    doc.writestr("_rels/.rels", """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
        <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
    </Relationships>""")
    doc.writestr("word/document.xml", """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
        <w:body><w:p><w:r><w:t>MarkFlow</w:t></w:r></w:p></w:body></w:document>""")
stream = b"BT /F1 20 Tf 40 760 Td (MarkFlow) Tj ET"
objects = [
    b"<< /Type /Catalog /Pages 2 0 R >>",
    b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
    b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
    b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
    b"<< /Length %d >>\nstream\n" % len(stream) + stream + b"\nendstream",
]
pdf = bytearray(b"%PDF-1.4\n")
offsets = []
for i, obj in enumerate(objects, 1):
    offsets.append(len(pdf))
    pdf.extend(b"%d 0 obj\n" % i + obj + b"\nendobj\n")
xref = len(pdf)
pdf.extend(b"xref\n0 6\n0000000000 65535 f \n")
for offset in offsets:
    pdf.extend(b"%010d 00000 n \n" % offset)
pdf.extend(b"trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n%d\n%%%%EOF\n" % xref)
(folder / "informe.pdf").write_bytes(pdf)
