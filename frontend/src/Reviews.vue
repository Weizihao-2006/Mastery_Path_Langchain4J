<script setup lang="ts">
import { ref, watch } from 'vue'
import { CheckCheck, ChevronRight, History } from '@lucide/vue'
import { api, message, type PathSummary, type Review } from './workspace'

const props = defineProps<{ paths: PathSummary[], filter: string }>()
const emit = defineEmits<{ filter: [value: string], practice: [path: string, point: string] }>()
const items = ref<{path: PathSummary, point: Review}[]>([])
const status = ref('')
const dates = new Intl.DateTimeFormat('zh-CN', {month:'short',day:'numeric',hour:'2-digit',minute:'2-digit'})
watch(() => [props.paths, props.filter], async (_, __, onCleanup) => {
  let stale = false
  onCleanup(() => { stale = true })
  status.value = '正在读取复习计划…'
  try {
    const paths = props.paths.filter(p => props.filter ? p.id === props.filter : p.dueReviewCount)
    const rows = await Promise.all(paths.map(async path => {
      const points = await api<Review[]>('/api/paths/' + path.id + '/review')
      return points.map(point => ({path, point}))
    }))
    if (stale) return
    items.value = rows.flat().sort((a,b) => Date.parse(a.point.reviewDueAt) - Date.parse(b.point.reviewDueAt))
    status.value = ''
  } catch (e) { if (!stale) status.value = '读取复习计划失败，' + message(e) }
}, { immediate: true })
</script>
<template>
  <header class="desk-heading">
    <h1>待复习</h1>
    <select id="review-filter" :value="filter" aria-label="按学习路径筛选" @change="emit('filter', ($event.target as HTMLSelectElement).value)">
      <option value="">全部学习路径</option>
      <option v-for="p in paths" :key="p.id" :value="p.id">{{ p.topic }}</option>
    </select>
  </header>
  <div id="review-list" aria-live="polite">
    <p v-if="status">{{ status }}</p>
    <div v-else-if="!items.length" class="empty-state"><CheckCheck /><strong>当前没有到期的知识点</strong><span>掌握度达到 80% 后，首次复习安排在 1 天后。</span></div>
    <button v-for="{path,point} in items" v-else :key="point.knowledgePointId" class="review-row" @click="emit('practice',path.id,point.knowledgePointId)">
      <History /><span class="review-info"><strong>{{ point.title }}</strong><span>{{ path.topic }} / {{ point.moduleTitle }}</span></span>
      <time :datetime="point.reviewDueAt">{{ dates.format(new Date(point.reviewDueAt)) }}</time>
      <span class="review-start">开始复习 <ChevronRight /></span>
    </button>
  </div>
</template>
