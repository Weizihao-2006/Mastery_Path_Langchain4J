import tempfile
import unittest
from pathlib import Path

from pptx import Presentation
from pptx.util import Inches
from pypdf import PdfWriter

from lesson01 import find_pages
from pages import build_document


class PagesTest(unittest.TestCase):
    def test_keeps_physical_numbers_and_table_text(self):
        with tempfile.TemporaryDirectory() as temp:
            path = Path(temp) / "slides.pptx"
            deck = Presentation()
            deck.slides.add_slide(deck.slide_layouts[6])
            slide = deck.slides.add_slide(deck.slide_layouts[6])
            table = slide.shapes.add_table(1, 2, 0, 0, Inches(5), Inches(1)).table
            table.cell(0, 0).text = "需求"
            table.cell(0, 1).text = "Requirement"
            deck.save(str(path))
            document = build_document(path)
            self.assertEqual("slides.pptx", document["filename"])
            self.assertEqual({"pageNumber": 1, "text": ""}, document["pages"][0])
            self.assertEqual([2], find_pages(document["pages"], "  REQUIREMENT "))
            self.assertEqual([2], find_pages(document["pages"], "需求"))
            self.assertEqual([], find_pages(document["pages"], ""))

    def test_rejects_image_only_pdf(self):
        with tempfile.TemporaryDirectory() as temp:
            path = Path(temp) / "blank.pdf"
            writer = PdfWriter()
            writer.add_blank_page(width=100, height=100)
            writer.write(str(path))
            with self.assertRaisesRegex(ValueError, "OCR"):
                build_document(path)

    def test_rejects_ppt(self):
        with self.assertRaisesRegex(ValueError, "另存为"):
            build_document(Path("old.ppt"))
