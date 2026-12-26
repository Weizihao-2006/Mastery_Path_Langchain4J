"""把一份课件转成备考页能读取的 JSON。页码从 1 开始，包括空白页。"""
import argparse
import json
from pathlib import Path

from pptx import Presentation
from pptx.enum.shapes import MSO_SHAPE_TYPE
from pypdf import PdfReader
from pypdf.errors import PdfReadError


def slide_lines(shapes):
    """按形状顺序读正文、组合形状和表格，不读取讲者备注。"""
    for shape in shapes:
        if shape.shape_type == MSO_SHAPE_TYPE.GROUP:
            yield from slide_lines(shape.shapes)
        elif shape.has_table:
            for row in shape.table.rows:
                yield " | ".join(cell.text.strip() for cell in row.cells)
        elif shape.has_text_frame:
            yield shape.text.strip()


def read_pages(path: Path) -> list[str]:
    suffix = path.suffix.lower()
    if suffix == ".pdf":
        with path.open("rb") as stream:
            reader = PdfReader(stream)
            if reader.is_encrypted:
                raise ValueError("请先另存为未加密的 PDF。")
            return [(page.extract_text() or "").strip() for page in reader.pages]
    if suffix == ".pptx":
        deck = Presentation(str(path))
        return ["\n".join(filter(None, slide_lines(slide.shapes))) for slide in deck.slides]
    raise ValueError("支持 PDF、PPTX。旧版 .ppt 请先另存为这两种格式之一。")


def build_document(path: Path) -> dict:
    pages = []
    for number, text in enumerate(read_pages(path), start=1):
        pages.append({"pageNumber": number, "text": text})
    if not any(page["text"] for page in pages):
        raise ValueError("课件没有可读取的文字。扫描件需要先做 OCR。")
    return {"filename": path.name, "pages": pages}


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("file", type=Path, help="单个 PDF 或 PPTX 课件")
    parser.add_argument("-o", "--output", type=Path, help="默认生成到当前目录的 data/exam 下")
    args = parser.parse_args()
    target = args.output or Path("data/exam") / (args.file.name + ".pages.json")
    try:
        document = build_document(args.file)
        target.parent.mkdir(parents=True, exist_ok=True)
        with target.open("x", encoding="utf-8") as out:
            json.dump(document, out, ensure_ascii=False, indent=2)
    except FileExistsError:
        parser.error(f"输出文件已存在，请用 -o 指定另一个文件名：{target}")
    except (OSError, ValueError, PdfReadError) as exc:
        parser.error(str(exc))
    blank = sum(not page["text"] for page in document["pages"])
    print(f"共 {len(document['pages'])} 页，其中 {blank} 页无文字。\n{target}")


if __name__ == "__main__":
    main()
