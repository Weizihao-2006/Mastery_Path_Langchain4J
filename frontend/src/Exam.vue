<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, shallowRef } from 'vue'
import { ArrowUpRight, Bookmark, Check, FileText, Plus, Search, Trash2, Upload, X } from '@lucide/vue'
import { makeIndex, preview, ready, type Note, type Page } from './exam/search'
import { openShelf, importFile, type Course } from './exam/shelf'
import { message, toast } from './workspace'
import './exam/exam.css'

const courses = shallowRef<Course[]>([])
const selected = ref('')
const course = computed(() => courses.value.find(c => c.filename === selected.value))
const book = ref<HTMLInputElement>()
const query = ref('')
const question = ref('')
const linked = ref<number[]>([])
const page = shallowRef<Page>()
const saved = ref(false)
const onlyReady = ref(false)
const error = ref('')
const busy = ref(true)
const cap = ref(10)
const pdf = ref('')
const pages = computed(() => course.value?.pages || [])
const search = computed(() => makeIndex(pages.value))
const results = computed(() => search.value(query.value))
const visible = computed(() => results.value.slice(0,cap.value)
  .map(({page,term}) => ({item:page, snippet:preview(page,term)})))
const notes = computed(() => course.value?.notes.filter(n => !onlyReady.value || ready(n, course.value!.progress)) || [])
const db = openShelf()

onMounted(async () => {
  try {
    courses.value = await (await db).getAll('courses')
    const last = localStorage.getItem('masterypath.exam.last')
    select(courses.value.find(item => item.filename === last)?.filename || courses.value[0]?.filename || '')
  } catch { error.value = '无法访问本地资料，请在浏览器中允许本站存储数据。' }
  finally { busy.value = false }
})
onUnmounted(() => {
  URL.revokeObjectURL(pdf.value)
  void db.then(storage => storage.close(), () => {})
})

function select(filename: string) {
  URL.revokeObjectURL(pdf.value)
  selected.value = filename
  if (filename) localStorage.setItem('masterypath.exam.last', filename)
  else localStorage.removeItem('masterypath.exam.last')
  pdf.value = course.value?.pdf ? URL.createObjectURL(course.value.pdf) : ''
  error.value = ''
  onlyReady.value = false
  edit()
}

async function execute(action: () => Promise<void>) {
  if (busy.value) return
  error.value = ''
  busy.value = true
  try { await action() }
  catch (e) { error.value = message(e) }
  finally { busy.value = false }
}

function upload() {
  const file = book.value?.files?.[0]
  if (!file) return
  book.value!.value = ''
  void execute(async () => {
    const input = await importFile(file)
    if (courses.value.some(item => item.filename === input.filename)) {
      throw new Error('已有同名课件。请切换到已有课件，或重命名后重新导入。')
    }
    await (await db).add('courses', input)
    courses.value = [input, ...courses.value]
    select(input.filename)
  })
}

async function update(changes: Partial<Pick<Course,'notes' | 'progress'>>) {
  const next = { ...course.value!, ...changes }
  await (await db).put('courses', next)
  courses.value = courses.value.map(c => c.filename === next.filename ? next : c)
}

function remove() {
  const name = selected.value
  if (!confirm('从此浏览器删除「' + name + '」及其所有真题关联？')) return
  void execute(async () => {
    await (await db).delete('courses', name)
    courses.value = courses.value.filter(c => c.filename !== name)
    select(courses.value[0]?.filename || '')
  })
}

function progress(event: Event) {
  const input = event.target as HTMLInputElement
  const number = input.valueAsNumber
  if (!input.checkValidity()) {
    input.reportValidity()
    input.value = String(course.value!.progress)
    return
  }
  void execute(() => update({progress: number}))
}

function edit(note?: Note) {
  saved.value = false
  query.value = ''
  question.value = note?.question || ''
  linked.value = note ? [...note.pageNumbers] : []
  cap.value = Math.max(10, note?.pageNumbers[0] || 0)
  page.value = note ? course.value?.pages[note.pageNumbers[0]-1] : undefined
}

function toggle(number: number) {
  linked.value = linked.value.includes(number) ? linked.value.filter(n => n !== number)
    : [...linked.value, number].sort((a,b) => a-b)
}

function save() {
  const text = question.value.trim()
  if (!text || !linked.value.length) return
  const existing = course.value!.notes
  if (existing.some(n => n.question === text) && !confirm('更新这道题关联的页码？')) return
  const note = {question:text, pageNumbers:[...linked.value]}
  void execute(async () => {
    await update({notes:[note,...existing.filter(n => n.question !== text)]})
    edit()
    onlyReady.value = false
    saved.value = true
    toast('已保存真题和课件页码')
  })
}
function forget(note: Note) {
  if (!confirm('删除这道真题及其页码关联？')) return
  void execute(() => update({notes:course.value!.notes.filter(n => n !== note)}))
}
</script>

<template>
  <header class="desk-heading">
    <h1>期末备考</h1>
    <input ref="book" type="file" hidden accept=".pdf,.json" @change="upload">
    <button class="primary" :disabled="busy" @click="book?.click()"><Plus />导入课件</button>
  </header>
  <div class="exam">
    <div v-if="busy" role="status">正在读取资料…</div>
    <p v-if="error" role="alert" class="load-error">{{ error }}</p>
    <template v-if="!course">
      <section class="hero">
        <div class="hero-copy">
          <div class="eyebrow"><i />真题对照</div>
          <h2>这道题在哪一页？</h2>
          <p>导入课件，用题干或关键词查找原文。核对页码后，把真题加入练习清单。</p>
          <button class="primary" :disabled="busy" @click="book?.click()"><Upload />选择课件</button>
        </div>
      </section>
      <section class="exam-help">
        <h2>导入说明</h2>
        <p>直接选择有文字层的 PDF，或导入 Python 工具从 PDF、PPTX 提取的 .pages.json 文件。单个文件不超过 20 MB。</p>
        <p>PDF 由当前应用服务器解析，JSON 在浏览器内读取。课件、页码和练习清单只保存在此浏览器中，与资料库相互独立。中英文课件请使用对应语言的关键词。</p>
      </section>
    </template>
    <template v-else>
      <section class="course-bar">
        <FileText />
        <select aria-label="选择课件" :value="selected" :disabled="busy" @change="select(($event.target as HTMLSelectElement).value)">
          <option v-for="c in courses" :key="c.filename" :value="c.filename">{{ c.filename }}</option>
        </select>
        <label>已学到第 <input type="number" aria-label="已学到第几页" :value="course.progress" min="0" :max="course.pages.length" required :disabled="busy" @change="progress"> / {{ course.pages.length }} 页</label>
        <button class="icon-btn" aria-label="删除本地课件" :disabled="busy" @click="remove"><Trash2 /></button>
      </section>
      <div class="exam-tabs">
        <button :aria-pressed="!saved" @click="saved = false">真题对照</button>
        <button :aria-pressed="saved" @click="saved = true">练习清单 · {{ course.notes.length }}</button>
      </div>
      <div v-if="!saved" class="exam-grid">
        <div class="exam-query">
          <label class="field"><b>历年真题</b>
            <textarea v-model="question" rows="4" maxlength="4000" placeholder="粘贴一道真题，或手动输入题干…"></textarea>
          </label>
          <button class="secondary" :disabled="!question.trim()" @click="query=question.trim(); cap=10; page=undefined"><Search />用题干查找</button>
          <div class="chosen">
            <b>关联页码</b>
            <p v-if="!linked.length">核对课件原文后，选中一道题涉及的所有页面。</p>
            <button v-for="n in linked" :key="n" :aria-label="'取消关联第 '+n+' 页'" @click="toggle(n)">P. {{ n }} <X /></button>
          </div>
          <button class="primary" :disabled="busy || !question.trim() || !linked.length" @click="save"><Bookmark />保存到练习清单</button>
          <button v-if="question || linked.length" class="text-link" @click="edit()">清空本题</button>
        </div>
        <section class="results">
          <label class="path-search"><Search /><input v-model="query" aria-label="搜索课件" placeholder="输入课件中的关键词" type="search" @input="cap=10; page=undefined"></label>
          <p>{{ query.trim() ? '按关键词匹配，需核对原文' : '按原课件页码排列' }} · {{ results.length }} 页</p>
          <p v-if="!results.length" class="empty-state">未找到匹配页。试试原文中的术语，或清空搜索逐页查看。</p>
          <article v-for="{item,snippet} in visible" :key="item.pageNumber" :class="{expanded:page===item}">
            <div class="result-head">
              <b>第 {{ item.pageNumber }} 页</b>
              <a v-if="pdf" :href="pdf+'#page='+item.pageNumber" target="_blank" rel="noopener">原 PDF <ArrowUpRight /></a>
              <button :aria-pressed="linked.includes(item.pageNumber)" :aria-label="'关联第 '+item.pageNumber+' 页'" @click="toggle(item.pageNumber)">
                <template v-if="linked.includes(item.pageNumber)"><Check />已关联</template><template v-else><Plus />关联</template>
              </button>
            </div>
            <button v-if="item.text" class="page-toggle" :aria-expanded="page===item" @click="page = page===item ? undefined : item">
              <span v-if="page===item" class="page-text">{{ item.text }}</span>
              <span v-else class="page-text">{{ snippet.before }}<mark v-if="snippet.hit">{{ snippet.hit }}</mark>{{ snippet.after }}</span>
              <span class="more">{{ page===item ? '收起全文' : '查看全文' }}</span>
            </button>
            <p v-else>此页无可提取文字</p>
          </article>
          <button v-if="results.length > cap" class="secondary" @click="cap+=10">加载更多页面</button>
        </section>
      </div>
      <template v-else>
        <label class="ready-filter"><input v-model="onlyReady" type="checkbox">只看关联页全部学过的题</label>
        <div v-if="!notes.length" class="empty-state">
          <strong>{{ onlyReady ? '已学范围内还没有真题' : '清单里还没有题目' }}</strong>
          <button class="text-link" @click="edit()">去关联第一道题</button>
        </div>
        <article v-for="note in notes" :key="note.question" class="practice-note">
          <b>{{ ready(note,course.progress) ? '可以练习' : '尚有未学页面' }}</b>
          <p>{{ note.question }}</p>
          <details><summary>核对课件 · {{ note.pageNumbers.length }} 页</summary>
            <section v-for="n in note.pageNumbers" :key="n">
              <b>第 {{ n }} 页</b><p>{{ course.pages[n-1].text || '此页无可提取文字' }}</p>
            </section>
          </details>
          <div><button class="text-link" @click="edit(note)">重新关联</button>
            <button class="icon-btn" aria-label="删除真题" :disabled="busy" @click="forget(note)"><Trash2 /></button>
          </div>
        </article>
      </template>
      <p class="storage-tip">仅在此浏览器中保存。清除站点数据将移除本地课件和练习清单。</p>
    </template>
  </div>
</template>
