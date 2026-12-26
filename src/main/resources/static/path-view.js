const state = { pathId: null, path: null, cards: new Map(), outlineDraft: null };
const $ = (id) => document.getElementById(id);

const SVG_NS = "http://www.w3.org/2000/svg";
const CARD_COLORS = ["#187566", "#486e9d", "#aa5a37", "#7564a4", "#85712d"];
const STATUS_LABEL = { mastered: "已掌握", learning: "学习中", new: "未开始" };
const TYPE_META = {
  memory: { label: "记忆", icon: "brain", tone: "amber" },
  procedure: { label: "流程", icon: "list", tone: "indigo" },
  concept: { label: "概念", icon: "lightbulb", tone: "violet" },
  design: { label: "设计", icon: "layers", tone: "teal" }
};
const COACH_STEP_ICONS = {
  EXPLAIN: "lightbulb",
  QUESTION: "help",
  OBSERVATION: "check-circle",
  MATERIAL: "search",
  MISTAKE: "alert",
  HINT: "zap",
  FINISH: "award",
  ERROR: "alert"
};
const COACH_STATUS_LABEL = {
  RUNNING: "准备练习",
  WAITING_ANSWER: "等待作答",
  WAITING_REVIEW: "已判分",
  COMPLETED: "已完成",
  STOPPED: "已停止",
  FAILED: "出错"
};
const COACH_STATUS_CLASS = {
  RUNNING: "running",
  WAITING_ANSWER: "waiting",
  WAITING_REVIEW: "review",
  COMPLETED: "completed",
  STOPPED: "stopped",
  FAILED: "failed"
};
const DRAFT_STEP_ICONS = {
  CLARIFY: "help",
  ANSWER: "check-circle",
  DRAFT: "sparkles",
  REVISION_REQUEST: "message",
  REVISE: "rotate",
  CONFIRM: "award",
  STOPPED: "alert",
  ERROR: "alert"
};
const DRAFT_STATUS_LABEL = {
  RUNNING: "思考中",
  WAITING_ANSWER: "等待回答",
  WAITING_REVIEW: "待确认",
  COMPLETED: "已确认",
  STOPPED: "已取消",
  FAILED: "出错"
};
const DRAFT_STATUS_CLASS = {
  RUNNING: "running",
  WAITING_ANSWER: "waiting",
  WAITING_REVIEW: "review",
  COMPLETED: "completed",
  STOPPED: "stopped",
  FAILED: "failed"
};

function iconEl(name) {
  const svg = document.createElementNS(SVG_NS, "svg");
  svg.setAttribute("class", "icon");
  svg.setAttribute("aria-hidden", "true");
  const use = document.createElementNS(SVG_NS, "use");
  use.setAttribute("href", `#i-${name}`);
  svg.appendChild(use);
  return svg;
}

function iconText(name, text, className) {
  const span = el("span", className || "icon-text");
  span.appendChild(iconEl(name));
  span.appendChild(document.createTextNode(text));
  return span;
}

function iconButton(className, name, label) {
  const button = el("button", className);
  button.type = "button";
  if (label) {
    button.setAttribute("aria-label", label);
    button.title = label;
  }
  button.appendChild(iconEl(name));
  return button;
}

function isDue(point) {
  return point.mastered && Date.parse(point.reviewDueAt) <= Date.now();
}

async function api(url, options = {}) {
  const response = await fetch(url, {
    headers: { "Content-Type": "application/json", ...(options.headers || {}) },
    ...options
  });
  if (!response.ok) {
    const text = await response.text();
    let message = text;
    try {
      const parsed = JSON.parse(text);
      message = parsed.message || parsed.error || text;
    } catch (ignored) {
    }
    throw new Error(message || `HTTP ${response.status}`);
  }
  return response.status === 204 ? null : response.json();
}

function el(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined) node.textContent = text;
  return node;
}

function renderMath(element) {
  if (!element || typeof window.renderMathInElement !== "function") return;
  try {
    window.renderMathInElement(element, {
      delimiters: [
        { left: "$$", right: "$$", display: true },
        { left: "$", right: "$", display: false },
        { left: "\\(", right: "\\)", display: false },
        { left: "\\[", right: "\\]", display: true }
      ],
      throwOnError: false
    });
  } catch (ignored) {
  }
}

let toastTimer = null;
function toast(message, duration = 3600) {
  const node = $("toast");
  node.textContent = message;
  node.hidden = false;
  if (toastTimer) clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { node.hidden = true; }, duration);
}

function showSpinner(text) {
  $("spinner-text").textContent = text || "处理中…";
  $("spinner-overlay").hidden = false;
}
function hideSpinner() {
  $("spinner-overlay").hidden = true;
}

async function openPath(pathId, pointIds = [], review = false) {
  leavePath();
  state.pathId = pathId;
  const path = await api(`/api/paths/${pathId}`);
  if (pathId !== state.pathId) return;
  state.path = path;
  localStorage.setItem("masterypath.lastPath", pathId);
  $("path-title").textContent = path.topic;
  const goal = $("path-goal");
  goal.replaceChildren();
  goal.appendChild(iconEl("target"));
  goal.appendChild(document.createTextNode(path.goal || "未设置目标"));
  renderPathLibraries(path);
  $("path-view").hidden = false;
  document.querySelector(".map-pane").scrollTop = 0;
  renderMap(path);
  if (path.modules.length === 0) {
    loadOutlineDraft().catch(() => {});
  }
  const points = path.modules.flatMap(module => module.knowledgePoints);
  for (const id of pointIds) {
    if (state.pathId !== pathId) return;
    const point = points.find(item => item.id === id);
    if (!point) break;
    if (review && !isDue(point)) {
      toast("这个知识点的复习计划已更新。");
      break;
    }
    await startCoach(id, review);
  }
}

function renderPathLibraries(path) {
  const chips = $("path-library-chips");
  chips.replaceChildren();
  const libraries = path.libraries || [];
  if (libraries.length === 0) {
    const chip = el("span", "library-chip muted");
    chip.appendChild(iconEl("folder"));
    chip.appendChild(document.createTextNode("未关联资料库"));
    chips.appendChild(chip);
    return;
  }
  for (const library of libraries) {
    const chip = el("span", "library-chip");
    chip.appendChild(iconEl("folder"));
    chip.appendChild(document.createTextNode(library.name));
    chips.appendChild(chip);
  }
}

function masteryClass(point) {
  if (point.mastered) return "mastered";
  if (point.mastery > 0) return "learning";
  return "new";
}

function typeBadge(type) {
  const meta = TYPE_META[type] || { label: type || "知识", icon: "circle", tone: "slate" };
  const badge = el("span", `type-badge t-${meta.tone}`);
  badge.appendChild(iconEl(meta.icon));
  badge.appendChild(document.createTextNode(meta.label));
  return badge;
}

function renderOverview() {
  const path = state.path;
  const panel = $("path-overview");
  const hasModules = path && path.modules && path.modules.length > 0;
  panel.hidden = !hasModules;
  if (!hasModules) return;

  const points = path.modules.flatMap((module) => module.knowledgePoints);
  const total = points.length;
  const mastered = points.filter((point) => masteryClass(point) === "mastered").length;
  const learning = points.filter((point) => masteryClass(point) === "learning").length;
  const due = points.filter((point) => isDue(point)).length;
  const overall = total
    ? Math.round(points.reduce((sum, point) => sum + point.mastery, 0) / total * 100)
    : 0;

  $("overview-ring").style.setProperty("--p", String(overall));
  $("overview-percent").textContent = `${overall}%`;
  $("overview-summary").textContent = `${path.modules.length} 个模块 · ${total} 个知识点`;
  $("overview-mastered").textContent = String(mastered);
  $("overview-learning").textContent = String(learning);
  $("overview-new").textContent = String(total - mastered - learning);
  $("overview-due").textContent = String(due);
}

function renderMap(path) {
  const modules = $("modules");
  modules.replaceChildren();
  const hasModules = path.modules.length > 0;
  $("outline-empty").hidden = hasModules;
  $("generate-outline").hidden = hasModules;
  if (hasModules) {
    hideOutlineDraft(false);
  }
  renderOverview();
  if (!hasModules) return;

  path.modules.forEach((module, index) => {
    const color = CARD_COLORS[index % CARD_COLORS.length];
    const card = el("div", "module");
    card.style.setProperty("--m-color", color);

    const head = el("div", "module-head");
    const titleWrap = el("div", "module-title-wrap");
    titleWrap.appendChild(el("span", "module-index", String(index + 1).padStart(2, "0")));
    titleWrap.appendChild(el("div", "module-title", module.title));
    head.appendChild(titleWrap);

    const masteredCount = module.knowledgePoints
      .filter((point) => masteryClass(point) === "mastered").length;
    const progress = el("div", "module-progress");
    progress.appendChild(iconEl("check-circle"));
    progress.appendChild(document.createTextNode(
      `${masteredCount}/${module.knowledgePoints.length} 已掌握`));
    head.appendChild(progress);
    card.appendChild(head);

    for (const point of module.knowledgePoints) {
      const status = masteryClass(point);
      const due = isDue(point);
      const row = el("div", "kp-row");
      const info = el("div", "kp-info");

      const titleRow = el("div", "kp-title-row");
      titleRow.appendChild(el("span", `kp-dot ${status}`));
      titleRow.appendChild(el("span", "kp-title", point.title));
      titleRow.appendChild(typeBadge(point.type));
      info.appendChild(titleRow);

      const metaRow = el("div", "kp-meta");
      const bar = el("div", "mastery-bar");
      const fill = el("div", `mastery-fill ${status}`);
      fill.style.width = `${Math.round(point.mastery * 100)}%`;
      bar.appendChild(fill);
      metaRow.appendChild(bar);
      metaRow.appendChild(el("span", "mastery-pct", `${Math.round(point.mastery * 100)}%`));
      metaRow.appendChild(el("span", `status-chip ${status}`, STATUS_LABEL[status]));
      if (due) {
        const badge = el("button", "due-badge");
        badge.type = "button";
        badge.onclick = () => desk.review(path.id);
        badge.appendChild(iconEl("clock"));
        badge.appendChild(document.createTextNode("待复习"));
        metaRow.appendChild(badge);
      }
      info.appendChild(metaRow);
      row.appendChild(info);

      const review = point.mastered;
      const coach = el("button", `learn-btn${review ? " review" : ""}`);
      coach.type = "button";
      coach.append(iconEl(review ? "rotate" : "bot"),
        document.createTextNode(review ? "教练复习" : "教练学习"));
      coach.addEventListener("click", () => startCoach(point.id, due));
      row.appendChild(coach);
      card.appendChild(row);
    }
    modules.appendChild(card);
  });
}

function hideOutlineDraft(showEmpty) {
  const panel = $("outline-draft");
  if (panel) {
    panel.hidden = true;
    panel.replaceChildren();
  }
  state.outlineDraft = null;
  if (showEmpty && state.path && state.path.modules.length === 0) {
    $("outline-empty").hidden = false;
  }
}

async function loadOutlineDraft() {
  if (!state.pathId) return;
  const pathId = state.pathId;
  const draft = await api(`/api/paths/${pathId}/outline/draft`);
  if (pathId !== state.pathId) return;
  if (draft) {
    renderOutlineDraft(draft);
  } else {
    hideOutlineDraft(true);
  }
}

async function generateOutline() {
  if (!state.pathId) return;
  showSpinner("AI 正在准备大纲规划…");
  try {
    const draft = await api(`/api/paths/${state.pathId}/outline/draft`, { method: "POST" });
    renderOutlineDraft(draft);
  } catch (error) {
    toast(`启动大纲规划失败：${error.message}`);
  } finally {
    hideSpinner();
  }
}

function renderOutlineDraft(run) {
  state.outlineDraft = run;
  const panel = $("outline-draft");
  panel.replaceChildren();
  panel.hidden = false;
  $("outline-empty").hidden = true;

  const card = el("div", "outline-draft-card");
  const head = el("div", "draft-head");
  const icon = el("div", "draft-head-icon");
  icon.appendChild(iconEl("sparkles"));
  head.appendChild(icon);
  const copy = el("div", "draft-head-copy");
  copy.appendChild(el("h2", "", "AI 大纲规划"));
  copy.appendChild(el("p", "", `步数 ${run.stepCount || 0}/${run.maxSteps || 8}`));
  head.appendChild(copy);
  const status = run.status || "RUNNING";
  head.appendChild(el("span", `draft-status ${DRAFT_STATUS_CLASS[status] || "running"}`,
    DRAFT_STATUS_LABEL[status] || status));
  card.appendChild(head);

  const timeline = el("div", "draft-timeline");
  for (const step of (run.steps || [])) {
    timeline.appendChild(renderDraftStep(step));
  }
  card.appendChild(timeline);

  if (status === "WAITING_ANSWER" && (run.pendingQuestions || []).length > 0) {
    card.appendChild(renderDraftQuestions(run));
  }

  if (run.plan) {
    card.appendChild(renderDraftPlan(run.plan));
  }

  if (status === "WAITING_REVIEW") {
    const revise = el("div", "draft-revise");
    revise.appendChild(el("p", "draft-note", "哪里不满意可以直接说，AI 会按你的意见改草稿。"));
    const textarea = el("textarea");
    textarea.id = "draft-revise-input";
    textarea.placeholder = "例如：把第二个模块拆细一点，删掉不重要的知识点，或者调整顺序…";
    revise.appendChild(textarea);
    const actions = el("div", "draft-actions");
    const reviseBtn = el("button", "secondary", "按意见修改");
    reviseBtn.type = "button";
    reviseBtn.appendChild(iconEl("rotate"));
    reviseBtn.addEventListener("click", () => reviseOutlineDraft(run));
    actions.appendChild(reviseBtn);
    const confirmBtn = el("button", "primary", "确认并生成路径");
    confirmBtn.type = "button";
    confirmBtn.appendChild(iconEl("check-circle"));
    confirmBtn.addEventListener("click", () => confirmOutlineDraft(run));
    actions.appendChild(confirmBtn);
    revise.appendChild(actions);
    card.appendChild(revise);
  }

  if (status === "FAILED" || status === "STOPPED") {
    const actions = el("div", "draft-actions");
    const restart = el("button", "primary", "重新开始");
    restart.type = "button";
    restart.appendChild(iconEl("rotate"));
    restart.addEventListener("click", () => generateOutline());
    actions.appendChild(restart);
    card.appendChild(actions);
  }

  if (status === "COMPLETED") {
    const actions = el("div", "draft-actions");
    const open = el("button", "primary", "进入学习路径");
    open.type = "button";
    open.addEventListener("click", () => openPath(run.pathId));
    actions.appendChild(open);
    card.appendChild(actions);
  }

  panel.appendChild(card);
  panel.scrollIntoView({ behavior: "smooth", block: "start" });
}

function renderDraftStep(step) {
  const type = (step.type || "").toLowerCase();
  const box = el("div", `draft-step ${type}`);
  const iconWrap = el("div", "draft-step-icon");
  iconWrap.appendChild(iconEl(DRAFT_STEP_ICONS[step.type] || "sparkles"));
  box.appendChild(iconWrap);
  const body = el("div", "draft-step-body");
  body.appendChild(el("div", "draft-step-title", step.title || step.type || ""));
  const content = el("div", "draft-step-content", step.content || "");
  body.appendChild(content);
  box.appendChild(body);
  renderMath(content);
  return box;
}

function renderDraftQuestions(run) {
  const box = el("div", "draft-questions");
  for (const question of run.pendingQuestions) {
    const card = el("div", "draft-question");
    card.dataset.field = question.field;
    card.appendChild(el("div", "draft-question-prompt", question.prompt));
    const options = question.options || [];
    if (options.length > 0) {
      const optionBox = el("div", "draft-options");
      const name = `draft-${run.id}-${question.field}`;
      for (const option of options) {
        const label = el("label", "draft-option");
        const radio = document.createElement("input");
        radio.type = "radio";
        radio.name = name;
        radio.value = option;
        label.appendChild(radio);
        label.appendChild(el("span", "", option));
        optionBox.appendChild(label);
      }
      card.appendChild(optionBox);
    }
    const input = el("input", "draft-custom");
    input.placeholder = options.length > 0 ? "或输入你的补充…" : "输入你的回答…";
    input.dataset.custom = "true";
    card.appendChild(input);
    box.appendChild(card);
  }
  const actions = el("div", "draft-actions");
  const submit = el("button", "primary", "提交回答");
  submit.type = "button";
  submit.appendChild(iconEl("send"));
  submit.addEventListener("click", () => submitOutlineAnswers(run));
  actions.appendChild(submit);
  box.appendChild(actions);
  return box;
}

function renderDraftPlan(plan) {
  const box = el("div", "draft-plan");
  const modules = plan.modules || [];
  const pointCount = modules.reduce((sum, m) => sum + (m.knowledgePoints || []).length, 0);
  const head = el("div", "draft-plan-head");
  head.appendChild(el("span", "", "大纲草稿"));
  head.appendChild(el("span", "", `${modules.length} 个模块 · ${pointCount} 个知识点`));
  box.appendChild(head);
  modules.forEach((module, index) => {
    const card = el("div", "draft-module");
    const title = el("div", "draft-module-title");
    title.appendChild(el("span", "draft-module-index", String(index + 1).padStart(2, "0")));
    title.appendChild(el("span", "", module.title));
    card.appendChild(title);
    const points = el("div", "draft-points");
    for (const point of (module.knowledgePoints || [])) {
      const row = el("div", "draft-point");
      row.appendChild(iconEl("circle"));
      row.appendChild(el("span", "", point.title));
      row.appendChild(typeBadge(point.type));
      points.appendChild(row);
    }
    card.appendChild(points);
    box.appendChild(card);
  });
  return box;
}

async function submitOutlineAnswers(run) {
  const answers = {};
  let missing = false;
  for (const question of (run.pendingQuestions || [])) {
    const card = document.querySelector(`.draft-question[data-field="${CSS.escape(question.field)}"]`);
    if (!card) continue;
    const checked = card.querySelector("input[type=radio]:checked");
    const custom = card.querySelector("input.draft-custom");
    const value = custom && custom.value.trim()
      ? custom.value.trim()
      : (checked ? checked.value : "");
    if (!value) {
      missing = true;
      break;
    }
    answers[question.field] = value;
  }
  if (missing) {
    toast("请先回答所有问题");
    return;
  }
  showSpinner("AI 正在整理大纲草稿…");
  try {
    const updated = await api(`/api/outline-drafts/${run.id}/answers`, {
      method: "POST",
      body: JSON.stringify({ answers })
    });
    renderOutlineDraft(updated);
  } catch (error) {
    toast(`提交回答失败：${error.message}`);
  } finally {
    hideSpinner();
  }
}

async function reviseOutlineDraft(run) {
  const input = $("draft-revise-input");
  const message = input ? input.value.trim() : "";
  if (!message) {
    toast("先写下你想怎么修改");
    return;
  }
  showSpinner("AI 正在修改大纲…");
  try {
    const updated = await api(`/api/outline-drafts/${run.id}/revise`, {
      method: "POST",
      body: JSON.stringify({ message })
    });
    renderOutlineDraft(updated);
  } catch (error) {
    toast(`修改大纲失败：${error.message}`);
  } finally {
    hideSpinner();
  }
}

async function confirmOutlineDraft(run) {
  showSpinner("正在生成学习路径…");
  try {
    const path = await api(`/api/outline-drafts/${run.id}/confirm`, { method: "POST" });
    hideOutlineDraft(false);
    state.path = path;
    renderMap(path);
    await desk.refresh();
    toast("学习路径已生成");
  } catch (error) {
    toast(`确认大纲失败：${error.message}`);
  } finally {
    hideSpinner();
  }
}

function renderCoachStep(step) {
  const type = (step.type || "").toLowerCase();
  const box = el("div", `coach-step ${type} ${step.tone || ""}`);
  const iconWrap = el("div", "coach-step-icon");
  iconWrap.appendChild(iconEl(COACH_STEP_ICONS[step.type] || "sparkles"));
  box.appendChild(iconWrap);
  const body = el("div", "coach-step-body");
  body.appendChild(el("div", "coach-step-title", step.title || step.type || ""));
  const content = el("div", "coach-step-content", step.content || "");
  body.appendChild(content);
  box.appendChild(body);
  renderMath(content);
  return box;
}

function closeCard(card) {
  state.cards.delete(card.run.knowledgePointId);
  clearCoachAttachments(card);
  card.element.remove();
  if (state.cards.size === 0) {
    $("path-body").classList.remove("chat-open");
  }
  restack();
}

function closeAllCards() {
  for (const card of [...state.cards.values()]) {
    clearCoachAttachments(card);
    card.element.remove();
  }
  state.cards.clear();
  hideOutlineDraft(false);
  $("path-body").classList.remove("chat-open");
}

function restack() {
  const cards = [...$("chat-stack").children];
  cards.forEach((element, index) => {
    const depth = cards.length - 1 - index;
    element.style.zIndex = String(index + 1);
    element.style.transform = depth === 0
      ? "translateX(0) translateY(0) scale(1)"
      : `translateX(${depth * 14}px) translateY(${depth * 14}px) scale(${1 - depth * 0.03})`;
    element.style.opacity = depth === 0 ? "1" : "0.8";
    element.style.background = depth === 0 ? "" : "#eef0f7";
    element.style.pointerEvents = depth === 0 ? "auto" : "none";
  });
}

async function refreshPath() {
  const pathId = state.pathId;
  if (!pathId) return;
  const path = await api(`/api/paths/${pathId}`);
  if (state.pathId !== pathId) return;
  state.path = path;
  renderMap(path);
  await desk.refresh();
}

document.querySelectorAll(".generate-btn").forEach((button) => {
  button.addEventListener("click", generateOutline);
});

let resizeStart = null;
$("chat-resizer").addEventListener("mousedown", (event) => {
  if (state.cards.size === 0) return;
  resizeStart = {
    x: event.clientX,
    width: $("chat-stack").getBoundingClientRect().width
  };
  document.body.classList.add("resizing");
  event.preventDefault();
});
window.addEventListener("mousemove", (event) => {
  if (!resizeStart) return;
  const max = Math.min(760, window.innerWidth * 0.7);
  const next = Math.min(max, Math.max(320, resizeStart.width - (event.clientX - resizeStart.x)));
  document.documentElement.style.setProperty("--chat-width", `${Math.round(next)}px`);
});
window.addEventListener("mouseup", () => {
  if (!resizeStart) return;
  resizeStart = null;
  document.body.classList.remove("resizing");
  const width = getComputedStyle($("chat-stack")).width;
  localStorage.setItem("masterypath.chatWidth", width);
});

const savedWidth = localStorage.getItem("masterypath.chatWidth");
if (savedWidth) {
  document.documentElement.style.setProperty("--chat-width", savedWidth);
}

function leavePath() {
  closeAllCards();
  state.pathId = null;
  state.path = null;
  $("path-view").hidden = true;
}

// The coach still owns its card DOM and stream. Vue owns workspace navigation.
let desk;
window.studyPath = {
  connect(handlers) {
    desk = handlers;
    $("back-home").onclick = () => desk.back();
    $("path-review").onclick = () => desk.review(state.pathId);
  },
  openPath, leavePath, api, toast, showSpinner, hideSpinner
};
