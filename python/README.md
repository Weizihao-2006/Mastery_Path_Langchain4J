# 第一课 · 用 Python 找到真题的出处

先用 20 分钟练习。你的目标是读懂一份课件 JSON，再独立写一个按关键词返回页码的函数。暂时用不到 FastAPI、模型或向量数据库。

## 1. 跑通一份课件

下面的命令都从 MasteryPath 仓库根目录运行。如果已经有 `data/exam/Chapter_04-new.pptx.pages.json`，直接到第 2 步。

在新环境里准备 Python 3.11 或更高版本。Windows PowerShell 可用以下命令创建独立环境。若当前 Python 已装好两个依赖，也可以直接用 `python`。

```powershell
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r python/requirements.txt
.\.venv\Scripts\python.exe python/pages.py "课件目录\Chapter_04-new.pptx"
```

命令会生成 `data/exam/Chapter_04-new.pptx.pages.json`。换成 PDF 也可以。默认不会覆盖现有文件，可用 `-o data/exam/second.pages.json` 指定新名称。旧版 .ppt 需先另存成 .pptx 或 PDF。当前只提取文字层、PPTX 文本框和表格，图片中的字需另外做 OCR。

## 2. 看懂 3 层结构

打开生成的文件，观察最外层的字典、`pages` 列表和其中一页的字典。以下是简化示例。

```json
{
  "filename": "example.pptx",
  "pages": [
    {"pageNumber": 1, "text": "Software process"},
    {"pageNumber": 2, "text": ""},
    {"pageNumber": 3, "text": "The V-model"}
  ]
}
```

读 [lesson01.py](lesson01.py) 的 `find_pages`。在执行前，先想想第 2 页没有文字时，搜 `v-MODEL` 应该返回什么。再试一份实际课件。

```powershell
python python/lesson01.py data/exam/Chapter_04-new.pptx.pages.json V-model
python python/lesson01.py data/exam/Chapter_04-new.pptx.pages.json waterfall
```

在这份软件工程第四章中，第一条命令命中第 5 页，第二条命中第 3、4、5、7、8、17 页。其他版本的课件可能不同。

- `json.loads` 把文本解析成 Python 对象。
- `for page in pages` 逐页取出字典。
- `keyword in page["text"].casefold()` 判断处理过大小写的文本是否包含关键词。
- `numbers.append(page["pageNumber"])` 保留原始页码。过滤空白页再重新编号会造成错位。

## 3. 自己写一个函数

保留现有的 `find_pages`。在它下面写一个新函数 `find_lines(pages, keyword)`，为每个命中页返回第一条匹配行。先在纸上想一下两层循环的顺序，再动手。

```python
def find_lines(pages, keyword):
    # 用 splitlines() 拆行。匹配后把 (页码, 行文本) 加入结果，再退出内层循环。
    ...
```

把下面的自测放在新函数后面。运行上面的查找命令，程序应该正常输出，没有 AssertionError。

```python
sample = [
    {"pageNumber": 1, "text": ""},
    {"pageNumber": 2, "text": "Intro\nV-model example\nV-model again"},
    {"pageNumber": 3, "text": "Another V-MODEL"},
]
assert find_lines(sample, "v-model") == [(2, "V-model example"), (3, "Another V-MODEL")]
assert find_lines(sample, "   ") == []
assert find_lines(sample, "missing") == []
```

## 4. 在产品里验证

1. 在期末备考页导入上面的第四章 JSON。
2. 输入一道练习题 `How is the V-model related to the waterfall model?`，点击「用题干查找」。
3. 展开第 5 页，核对原文后关联该页并保存。
4. 将进度从第 4 页改到第 5 页，观察这道题如何出现在可练习清单里。

**下一课** 读 [pages.py](pages.py) 的 `build_document`，解释 `enumerate(..., start=1)` 为什么从 1 开始。再比较 [前端的检索实现](../frontend/src/exam/search.ts) 与你写的 Python 函数，找出两者结果不同的一个例子。
