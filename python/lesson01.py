"""第一课：从 pages.py 导出的课件中找到包含关键词的页码。"""
import json
import sys
from pathlib import Path


def find_pages(pages: list[dict], keyword: str) -> list[int]:
    numbers = []
    keyword = keyword.strip().casefold()
    if not keyword:
        return numbers
    for page in pages:
        if keyword in page["text"].casefold():
            numbers.append(page["pageNumber"])
    return numbers


if __name__ == "__main__":
    if len(sys.argv) != 3:
        raise SystemExit("用法：python python/lesson01.py 课件.pages.json 关键词")
    document = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
    print("课件：", document["filename"])
    print("匹配页码：", find_pages(document["pages"], sys.argv[2]))
