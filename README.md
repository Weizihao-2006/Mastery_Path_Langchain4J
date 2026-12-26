<div align="center">

# MasteryPath

**为自学设计的 AI 学习工作台**

告诉教练你想学什么，制定一份能跟着练的学习计划。<br>
按知识点提问、做题和复习，随时看见自己已经掌握了什么。

[功能](#功能) · [界面预览](#界面预览) · [快速开始](#快速开始) · [模型设置](#模型设置)

**Java 21 · Spring Boot · LangChain4j · Vue 3 · TypeScript · Python**

</div>

![MasteryPath 学习空间，展示最近学习的路径、掌握进度和待复习数量](docs/images/workspace.png)

## 功能

| 功能 | 你可以做什么 |
| --- | --- |
| **定制学习路径** | 从「准备 Java 后端面试」这样的目标出发。教练先了解你的基础和偏好，再生成可修改的学习大纲。 |
| **期末备考** | 导入课件，粘贴真题并查找相关页。核对原文、关联页码后，可以按学习进度筛出能练的题。 |
| **随时向教练提问** | 围绕当前知识点聊天。做题时可以要提示、质疑选项，也可以直接说「这题太抽象，换一道有具体例子的」。 |
| **练习与作答反馈** | 做选择题、简答题和开放题。简答题支持等价表述，开放题按评分要点给出反馈。交卷后可以针对自己的答案继续追问。 |
| **掌握度与间隔复习** | 在路径中查看各知识点的掌握进度。从「待复习」汇总页筛选已掌握且到期的知识点，点开就能练。 |
| **自己的资料库** | 上传 Markdown、TXT 或有文字层的 PDF，并关联到学习路径。教练可检索资料片段并标注引用。 |
| **截图答疑与聊天附件** | 在教练输入框粘贴截图，或上传 PNG、JPG、Markdown、TXT 和有文字层的 PDF。教练可以围绕附件答疑，文件随对话保留。 |
| **页面配置模型** | 添加 OpenAI 兼容服务商，获取可选模型或手动输入模型 ID，分别测试和应用对话模型与 Embedding 模型。 |

## 界面预览

![期末备考，用题干查找课件并关联多页](docs/images/exam.png)

![学习路径和教练练习区，显示模块进度、当前练习题以及换题按钮](docs/images/coach.png)

界面使用示例数据。[查看手机版学习空间](docs/images/mobile.png)。

## 快速开始

在终端获取源码，后续命令均在仓库目录下运行。

```bash
git clone https://github.com/Weizihao-2006/Mastery_Path_Langchain4J.git
cd Mastery_Path_Langchain4J
```

### Docker Compose

准备好 Docker 和 Compose。首次体验大纲、教练和复习，可以只启动应用和 Redis。

```bash
docker compose up -d --build app redis
```

如果也想上传资料并让教练引用，启动包含 Milvus 的完整服务。

```bash
docker compose up -d --build
```

打开 [http://localhost:8080](http://localhost:8080)，完成下方的[模型设置](#模型设置)即可开始。用 `docker compose logs -f app` 查看启动日志。

### 用 JDK 本地运行

准备 JDK 21 和 Node.js 24。首次运行或修改前端后，在项目根目录构建工作台。Docker 构建已包含这一步。

```bash
npm --prefix frontend ci
npm --prefix frontend run build
```

教练对话需要 Redis。资料库向量索引需要 Milvus 及其依赖。单独使用期末备考可跳过这两项。

```bash
docker compose up -d redis
# 需要资料库时执行下行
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

前端由 Spring Boot 一起提供，浏览器访问 [http://localhost:8080](http://localhost:8080)。

## 用一道真题开始备考

1. 打开 [期末备考](http://localhost:8080/?view=exam)，导入有文字层的 PDF，或导入 [Python 工具](python/README.md) 从 PDF、PPTX 导出的 `.pages.json`。单个文件上限 20 MB。
2. 粘贴题干，点 **用题干查找**。按当前课件中的关键词排序，暂无跨语言语义匹配。中英混用时，可以在右侧搜索框填入课件原词。点击 **查看全文** 核实出处。直接导入的 PDF 还可以点 **原 PDF** 跳到原页。
3. 关联这道题涉及的所有页，保存到 **练习清单**。设置已学页数，勾选 **只看关联页全部学过的题**。每份课件有独立的进度和清单，题目需要手动录入与确认。

备考页不调用模型。PDF 发送给当前 Spring Boot 应用临时解析，JSON 在浏览器中解析。内容、进度和题目存储在当前浏览器的 IndexedDB，按站点和文件名区分。更换端口、浏览器或清除站点数据会影响访问，请保留原文件。此功能不自动写入教练资料库。

单独上传到资料库的新 PDF 会按物理页拆分并在检索上下文中标注页码。历史索引保持不变。如需为旧资料补上页码，请在新资料库重新导入原件。

## 前端开发

Vue 负责工作台、路径创建、备考、复习列表和资料库。现有大纲和教练保留在 `path-view.js`、`coach-learning.js`，通过 [workspace.ts](frontend/src/workspace.ts) 连接。Vite 构建到 Spring Boot 的 `static/desk/`，该目录不提交。直接用 Maven 打包前也请先构建前端。

开发时保持 Java 服务运行，另开终端执行 `npm --prefix frontend run dev`，打开终端显示的地址。默认代理到 127.0.0.1 的 8080 端口，可用环境变量 `MASTERY_API` 指定完整后端地址。

```bash
npm --prefix frontend test
# 浏览器测试使用 Playwright Chromium。已安装 Edge 时，可在 PowerShell 先设置 $env:CHROME_CHANNEL='msedge'
npm --prefix frontend run test:e2e
python -m unittest discover -s python
```

## 模型设置

教练练习需要支持 OpenAI 兼容工具调用（Tool Calling）的对话模型。测试连接后，可启动一次练习，确认模型能按要求返回结构化题目。

1. 打开侧栏的 **模型设置**。填写服务商名称、OpenAI 兼容的 Base URL，以及服务商要求的 API Key。
2. 点击 **获取模型列表** 查看可用模型，再保存服务商。也可以直接保存，然后手动输入模型 ID。
3. 选择 **对话模型**，点击 **测试并应用**。如果要上传资料并建立索引，也需要为 **Embedding 模型**执行同样的操作。

模型配置保存在 SQLite 中，重启后仍可使用。已经索引的资料库会继续使用原来的 Embedding 模型。更换已有资料的向量模型时，可以新建资料库、重新上传源文件，再将学习路径关联过去。

> 容器使用宿主机上的模型服务时，可在 Base URL 中使用 `host.docker.internal` 指向宿主机。

图片答疑需要支持图片输入的对话模型。附件随本轮问题送给模型，可在聊天记录中打开或下载。每条消息最多 3 个附件，合计不超过 10 MB，单张图片不超过 5 MB。文字附件合计最多 12,000 字符，扫描版 PDF 需要先做 OCR。

## 教练如何推进一轮练习

1. [CoachService](src/main/java/com/masterypath/coach/service/CoachService.java) 检查待答题目、判分、掌握目标和连续答错次数。已有未答题时，继续练习会返回原题。
2. [CoachTutor](src/main/java/com/masterypath/coach/planning/CoachTutor.java) 为本次请求绑定当前学习会话。LangChain4j 的 `AiServices` 负责模型和工具间的往返，最多 4 轮。模型只有查教材和看错题两项只读工具。
3. 模型返回结构化的 `Lesson`，可带讲解、提示，以及一道题或一段结束总结。[QuestionDraft](src/main/java/com/masterypath/learning/dto/QuestionDraft.java) 校验题型、选项和答案。Java 重新读取练习状态，确认结果仍适用后，在同一事务中保存轨迹和题目。工具调用次数和页面显示的教学步骤数分别计算。
4. 出题后状态为 `WAITING_ANSWER`。学生提交答案后进入 `WAITING_REVIEW`，点击继续才会推进。聊天换题走单独的流程，只有当前未答题可换。判分、掌握度和复习排期不对模型开放写入工具。

大纲每次请求只做一次决策，返回澄清问题或草稿。确认后才写入正式学习路径。

## 部署与数据

升级到 V13 时，Flyway 会自动迁移 SQLite。首次升级前建议停止旧实例并备份数据库，升级后的库不能直接给旧版程序使用。迁移保留练习、题目和作答记录，按原序号和插入顺序整理步骤。步数从步骤表计算，是否掌握由 `MasteryPolicy` 根据分数判断，前端仍可读取 `stepCount` 和 `mastered`。

| 配置 | 从哪里设置 |
| --- | --- |
| Web 端口 | Compose 的 `APP_PORT`，默认 `8080`。 |
| Redis | 本地默认 `127.0.0.1:6379`，可用 `SPRING_DATA_REDIS_HOST` 和 `SPRING_DATA_REDIS_PORT` 调整。Compose 中应用直接连接 `redis` 服务。 |
| Milvus | 本地默认 `127.0.0.1:19530`。Compose 默认连接 `milvus` 服务，连接已有实例时可设 `MILVUS_HOST`。 |
| SQLite 数据 | 本地默认 `data/masterypath.db`。Compose 使用 `masterypath-data` 卷保存应用数据和模型配置。 |

<details>
<summary>通过环境变量配置模型</summary>

自动化或已有部署可以通过 `OPENAI_BASE_URL`、`OPENAI_API_KEY`、`OPENAI_MODEL` 提供初始模型配置。使用资料库时，可同时配置 `EMBEDDING_MODEL` 和 `EMBEDDING_DIMENSION`。页面上已应用的模型设置优先。

</details>

项目目前适合本地或受控环境中的单用户使用。请保护含有 API Key 的 SQLite 文件和备份。公开部署前应配置访问控制。

---

项目设计受到 [DeepTutor](https://github.com/HKUDS/DeepTutor) 启发。欢迎在 [Issues](https://github.com/Weizihao-2006/Mastery_Path_Langchain4J/issues) 分享使用反馈。
