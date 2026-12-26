<div align="center">

<img src="src/main/resources/static/mark.svg" width="60" alt="">

# MasteryPath

**学到哪，练到哪。**

AI 学习教练与期末备考工作台，让你从一道真题找到课件原文，也知道下一步该练什么。

*Build a study plan with an AI tutor, trace past exam questions back to your slides, and review what’s due.*

[期末备考](#期末备考) · [AI 学习教练](#ai-学习教练) · [快速开始](#快速开始) · [模型设置](#模型设置) · [技术实现](#技术实现)

</div>

![MasteryPath 学习空间，展示最近的学习路径、掌握进度和待复习数量](docs/images/workspace.png)

<p align="center"><sub>界面使用示例数据 · <a href="docs/images/mobile.png">查看手机端</a></sub></p>

## 期末备考

> “我刚复习到第 4 章，往年的卷子里，哪些题现在就能做？”

导入课件，粘贴一道历年真题，MasteryPath 会按关键词列出相关页面。核对原文、保存页码后，**你每往后学一页，练习清单就跟着更新。**

*Find the relevant slides, check the source, and practice questions covered by the pages you’ve studied.*

![期末备考，左侧录入真题并关联页码，右侧查看命中的课件原文](docs/images/exam.png)

假设一道题问的是 **V 模型与瀑布模型有什么关系**，你手上只有英文课件。

1. 搜索课件里的原词 `V-model`，点 **查看全文** 核对上下文。直接导入的 PDF 还可以跳到原页。
2. 如果第 4 页讲瀑布模型、第 5 页讲 V 模型，就把两页都关联到这道题，保存到 **练习清单**。
3. 勾选 **只看关联页全部学过的题**。进度停在第 4 页时，这道题会被隐藏。学完第 5 页，它就会出现在清单里。

**这条流程无需 API Key。** 支持直接导入文字版 PDF，也可以用 [Python 工具](python/README.md) 把 PDF、PPTX 转成 `.pages.json`，单个导入文件上限 20 MB。当前按单份课件检索，题目和页码由你确认，暂不支持跨语言语义匹配。

## AI 学习教练

> “我知道什么是可验证的需求，可轮到自己写，就不知道怎么下笔了。”

试着把「页面加载速度要快」改写成一条能验收的需求。卡住了，问教练「先给我一点提示」。提交后，看看答案里还缺哪些条件，再让它换个场景考你一次。

*Ask for a hint, try a different example, or challenge the feedback on your answer.*

![AI 学习教练，围绕需求规约给出讲解、简答题和换题入口](docs/images/coach.png)

| 你想做什么 | 在 MasteryPath 里怎么做 |
| --- | --- |
| **从目标开始** | 输入「准备 Java 后端面试」，和教练聊聊基础与偏好。大纲可以逐轮修改，确认后再生成学习路径。 |
| **用自己的材料学习** | 把 Markdown、TXT 或文字版 PDF 放进资料库，关联到学习路径。教练可以检索并引用原文，也能围绕聊天里粘贴的截图答疑。 |
| **换个角度练习** | 选择题、简答题、开放题都能练。直接说「换一道有具体例子的」，教练会围绕当前知识点重新出题。 |
| **看懂哪里失分** | 简答题支持等价表述，开放题按评分要点反馈。对判分有疑问，可以接着追问。 |
| **记住学过的内容** | 每次作答都会更新掌握度。达到 80% 后，系统安排间隔复习，到期的知识点统一出现在 **待复习**。 |

## 快速开始

**Quick start** · 准备好 Docker 和 Docker Compose，在终端运行以下命令。

```bash
git clone https://github.com/Weizihao-2006/Mastery_Path_Langchain4J.git
cd Mastery_Path_Langchain4J
docker compose up -d --build app redis
```

打开 [学习空间](http://localhost:8080) 后，选择你想先体验的功能。

| 入口 | 需要的配置 |
| --- | --- |
| [期末备考](http://localhost:8080/?view=exam) | 直接导入一份课件即可，无需模型或向量数据库。 |
| [AI 学习教练](http://localhost:8080) | 在侧栏完成[对话模型设置](#模型设置)，再点 **新建路径**。 |
| [资料库](http://localhost:8080/?view=library) | 运行 `docker compose up -d --build` 启动 Milvus 及其依赖，再配置 Embedding 模型。 |

<details>
<summary><strong>在本地用 JDK 启动</strong> · Run from source</summary>

准备 JDK 21 和 Node.js 24。首次运行、修改前端或用 Maven 打包前，在项目根目录构建工作台。Docker 构建已包含这一步。

```bash
npm --prefix frontend ci
npm --prefix frontend run build
```

只体验期末备考时可以直接启动 Java 应用。使用教练对话或资料库时，按需启动以下服务。

```bash
# 教练对话
docker compose up -d redis
# 资料库向量检索
docker compose up -d etcd minio milvus
```

macOS / Linux

```bash
./mvnw spring-boot:run
```

Windows PowerShell

```powershell
.\mvnw.cmd spring-boot:run
```

前端由 Spring Boot 提供，浏览器访问 [http://localhost:8080](http://localhost:8080)。

</details>

## 模型设置

在侧栏打开 **模型设置**，添加 OpenAI 兼容服务商，填写 Base URL 和服务商要求的 API Key。

1. 点击 **获取模型列表**，保存服务商。也可以先保存，再手动输入模型 ID。
2. 选择支持工具调用（Tool Calling）的 **对话模型**，点击 **测试并应用**。截图答疑还需要模型支持图片输入。
3. 需要资料库检索时，再选择 **Embedding 模型** 并测试应用。

模型配置保存在 SQLite 中。已有资料库继续使用建立索引时的 Embedding 模型。想更换向量模型时，请新建资料库、重新上传源文件，再关联到学习路径。

<details>
<summary>聊天附件、容器连接与环境变量</summary>

- 支持 PNG、JPG、Markdown、TXT 和文字版 PDF。附件随对话保留，可打开或下载。每条消息最多 3 个附件，合计不超过 10 MB，单张图片不超过 5 MB。文字附件合计最多 12,000 字符，扫描件需要先做 OCR。
- 容器访问宿主机上的模型服务时，可在 Base URL 中使用 `host.docker.internal`。
- 可通过 `OPENAI_BASE_URL`、`OPENAI_API_KEY`、`OPENAI_MODEL` 提供初始模型配置。资料库还可配置 `EMBEDDING_MODEL` 和 `EMBEDDING_DIMENSION`。页面上已应用的设置优先。

</details>

## 技术实现

**Under the hood** · Java 21 / Spring Boot / LangChain4j / Vue 3 / TypeScript / Python

| 模块 | 设计与源码 |
| --- | --- |
| 学习教练 | [CoachTutor](src/main/java/com/masterypath/coach/planning/CoachTutor.java) 通过 LangChain4j 调用教材检索和错题回顾工具，生成结构化的教学内容。[CoachService](src/main/java/com/masterypath/coach/service/CoachService.java) 负责练习进度与持久化。 |
| 掌握度与复习 | [MasteryPolicy](src/main/java/com/masterypath/learning/policy/MasteryPolicy.java) 根据判分更新掌握度，[ReviewScheduler](src/main/java/com/masterypath/learning/policy/ReviewScheduler.java) 按 SM-2 风格的算法安排复习。 |
| 资料库检索 | [KnowledgeDocumentService](src/main/java/com/masterypath/learning/rag/KnowledgeDocumentService.java) 对新 PDF 按物理页切分，使用 Milvus 做向量检索，给教练的上下文保留来源和页码。 |
| 真题对照 | [PDFBox 解析器](src/main/java/com/masterypath/learning/rag/DocumentTextExtractor.java) 与 [Python 课件工具](python/pages.py) 保留原始页码。[浏览器端检索](frontend/src/exam/search.ts) 提高稀有关键词的权重，并检查一道题的所有关联页是否学完。 |

<details>
<summary><strong>一次练习是如何推进的？</strong></summary>

1. 教练先检查待答题目、最近判分、掌握目标和连续答错次数。若有未答题，继续练习会返回原题。
2. 每次教学请求绑定当前学习会话，模型最多进行 4 轮工具调用。教学阶段只能读取学习资料和错题记录。
3. 模型返回 `Lesson`，其中包含一道练习或一段总结，也可附带讲解或提示。[QuestionDraft](src/main/java/com/masterypath/learning/dto/QuestionDraft.java) 校验题型、选项和答案。Java 重新读取状态，确认仍然适用后，在同一事务中保存轨迹和题目。
4. 出题后进入 `WAITING_ANSWER`，提交答案后进入 `WAITING_REVIEW`，点击继续才会推进。聊天换题只针对当前未答题。判分、掌握度更新和复习排期均由后端控制。

工具调用次数和页面显示的教学步骤数分别计算。大纲每次请求只做一次决策，返回澄清问题或草稿，确认后才写入正式学习路径。

</details>

<details>
<summary><strong>前端开发与测试</strong> · Development</summary>

Vue 负责工作台、路径创建、备考、复习列表和资料库。大纲和教练保留在 `path-view.js`、`coach-learning.js`，通过 [workspace.ts](frontend/src/workspace.ts) 连接。Vite 构建到 Spring Boot 的 `static/desk/`，该目录不提交。

保持 Java 服务运行，另开终端执行 `npm --prefix frontend run dev`。Vite 默认代理到 `http://127.0.0.1:8080`，可用环境变量 `MASTERY_API` 指定后端地址。

```bash
npm --prefix frontend test
# 浏览器测试使用 Playwright Chromium。Windows 已安装 Edge 时，可先在 PowerShell 设置 $env:CHROME_CHANNEL='msedge'
npm --prefix frontend run test:e2e
python -m pip install -r python/requirements.txt
python -m unittest discover -s python
```

想从一个小功能读懂代码？跟着 [Python 第一课](python/README.md)，给课件搜索加上匹配行预览。

</details>

## 部署与数据

项目适合本地或受控环境中的单用户使用。公开部署前请配置访问控制，并妥善保管包含 API Key 的 SQLite 文件和备份。

- **期末备考** · PDF 发给当前应用服务器临时解析，JSON 在浏览器内读取。课件、进度和练习清单保存在当前站点的 IndexedDB 中，不自动写入教练资料库。更换浏览器、域名或端口后无法直接访问原清单，清除站点数据会删除清单。请保留原件。
- **教练资料库** · 历史索引保持不变。如果需要为旧 PDF 补上页码，请在新资料库中重新导入原件。

<details>
<summary><strong>端口、数据卷与数据库迁移</strong></summary>

| 配置 | 默认值与环境变量 |
| --- | --- |
| Web 端口 | Compose 使用 `APP_PORT`，默认 `8080`。 |
| Redis | 本地默认 `127.0.0.1:6379`，可用 `SPRING_DATA_REDIS_HOST` 和 `SPRING_DATA_REDIS_PORT` 调整。Compose 默认连接 `redis` 服务。 |
| Milvus | 本地默认 `127.0.0.1:19530`，可用 `MILVUS_HOST` 和 `MILVUS_PORT` 调整。Compose 默认连接 `milvus` 服务。 |
| SQLite | 本地使用 `data/masterypath.db`。Compose 使用 `masterypath-data` 卷保存应用数据和模型配置。 |

用 `docker compose logs -f app` 查看启动日志。

升级到 V13 时，Flyway 会自动迁移 SQLite。首次升级前建议停止旧实例并备份数据库，升级后的库不能直接给旧版程序使用。迁移保留练习、题目和作答记录，按原序号和插入顺序整理步骤。步数从步骤表计算，前端仍可读取 `stepCount` 和 `mastered`。

</details>

---

项目设计受到 [DeepTutor](https://github.com/HKUDS/DeepTutor) 启发。如果你有一道很难在课件里找到出处的真题，欢迎在 [Issues](https://github.com/Weizihao-2006/Mastery_Path_Langchain4J/issues) 分享脱敏后的例子。
