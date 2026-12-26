<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { BookMarked, Folders, History, LayoutGrid, NotebookPen, Settings2 } from '@lucide/vue'
import { api, colors, message, openSettings, toast, type PathSummary } from './workspace'
import Home from './Home.vue'
import Reviews from './Reviews.vue'
import Library from './Library.vue'
import Exam from './Exam.vue'
import CreatePath from './CreatePath.vue'

const navigation = [
  { key: 'home', label: '学习空间', icon: LayoutGrid },
  { key: 'exam', label: '期末备考', icon: NotebookPen },
  { key: 'review', label: '待复习', icon: History },
  { key: 'library', label: '资料库', icon: Folders },
] as const
type Tab = typeof navigation[number]['key']
const view = ref<Tab | 'path'>('home')
const selected = ref('')
const paths = ref<PathSummary[]>([])
const pathError = ref('')
const reviewFilter = ref('')
const libraryId = ref('')
const create = ref<InstanceType<typeof CreatePath>>()
const loading = ref(true)
const due = computed(() => paths.value.reduce((n, path) => n + path.dueReviewCount, 0))
const last = ref(localStorage.getItem('masterypath.lastPath'))
const recent = computed(() => paths.value.map((path, i) => ({path, color: colors[i % colors.length]}))
  .sort((a,b) => Number(b.path.id === last.value) - Number(a.path.id === last.value)))
let refreshId = 0

async function refresh() {
  const id = ++refreshId
  try {
    const result = await api<PathSummary[]>('/api/paths')
    if (id !== refreshId) return
    paths.value = result
    pathError.value = ''
  } catch (e) {
    if (id === refreshId) pathError.value = '无法读取学习路径。' + message(e)
  } finally {
    if (id === refreshId) loading.value = false
  }
}

function setLocation(params: Record<string, string>) {
  const query = new URLSearchParams(params).toString()
  const url = location.pathname + (query ? '?' + query : '')
  if (url !== location.pathname + location.search) history.pushState(null, '', url)
}

function navigate(tab: Tab, filter = '', push = true) {
  window.studyPath.leavePath()
  view.value = tab
  selected.value = ''
  reviewFilter.value = tab === 'review' ? filter : ''
  libraryId.value = tab === 'library' ? filter : ''
  if (push) {
    const params: Record<string,string> = {}
    if (tab !== 'home') params.view = tab
    if (filter) params[tab === 'library' ? 'library' : 'path'] = filter
    setLocation(params)
  }
  if (tab === 'home' || tab === 'review') void refresh()
}

async function study(id: string, points: string[] = [], review = false, push = true) {
  selected.value = id
  view.value = 'path'
  try {
    await window.studyPath.openPath(id, points, review)
    if (selected.value !== id) return
    last.value = id
    if (push) setLocation({ path: id, ...(points.length ? { kp: points.join(',') } : {}) })
  } catch (e) {
    if (selected.value !== id) return
    toast('打开路径失败，' + message(e))
    navigate('home')
  }
}

function restore() {
  const p = new URLSearchParams(location.search)
  const path = p.get('path') || ''
  const tab = navigation.find(item => item.key === p.get('view'))?.key
  if (p.has('library')) navigate('library', p.get('library') || '', false)
  else if (tab) navigate(tab, path, false)
  else if (path) void study(path, (p.get('kp') || '').split(',').filter(Boolean), false, false)
  else navigate('home', '', false)
}

onMounted(() => {
  window.studyPath.connect({
    refresh,
    review: id => navigate('review', id),
    back: () => history.state?.fromReview ? navigate('review', reviewFilter.value) : navigate('home'),
  })
  restore()
  if (!refreshId) void refresh()
  window.addEventListener('popstate', restore)
})
onUnmounted(() => window.removeEventListener('popstate', restore))

async function practice(path: string, point: string) {
  await study(path, [point], true)
  if (selected.value === path) history.replaceState({ fromReview: true }, '')
}

function created(id: string) {
  void refresh()
  void study(id)
}
</script>

<template>
  <aside class="rail">
    <button class="brand-row" aria-label="MasteryPath 首页" @click="navigate('home')">
      <img src="/mark.svg" width="34" height="32" alt="">MasteryPath
    </button>
    <nav aria-label="工作台">
      <button v-for="item in navigation" :id="item.key+'-btn'" :key="item.key"
        class="rail-item" :aria-current="item.key === view || (view === 'path' && item.key === 'home') ? 'page' : undefined"
        @click="navigate(item.key)">
        <component :is="item.icon" /><span>{{ item.label }}</span>
        <b v-if="item.key === 'review' && due" id="rail-due">{{ due }}</b>
      </button>
    </nav>
    <template v-if="recent.length">
      <div class="rail-section">最近学习</div>
      <div class="rail-paths">
        <button v-for="{path,color} in recent" :key="path.id" class="rail-path" :class="{ current: selected === path.id }"
          :title="path.topic" @click="study(path.id)">
          <BookMarked :style="{color}" />
          <span>{{ path.topic }}</span>
        </button>
      </div>
    </template>
    <button id="model-settings-btn" class="rail-item" aria-haspopup="dialog" @click="openSettings()">
      <Settings2 /><span>模型设置</span>
    </button>
  </aside>
  <main v-if="view !== 'path'" :key="view" class="main view">
    <div class="home-inner">
      <div v-if="(view === 'home' || view === 'review') && pathError" class="load-error" role="alert">
        {{ pathError }} <button class="secondary" @click="refresh">重新加载</button>
      </div>
      <Home v-if="view === 'home'" :paths="paths" :last="last" :loading="loading"
        @create="create?.show()" @study="study" @go="navigate" />
      <Exam v-else-if="view === 'exam'" />
      <Reviews v-else-if="view === 'review'" :paths="paths" :filter="reviewFilter"
        @filter="navigate('review', $event)" @practice="practice" />
      <Library v-else :library-id="libraryId" @select="navigate('library', $event)" />
    </div>
  </main>
  <CreatePath ref="create" @created="created" @library="navigate('library')" />
</template>
