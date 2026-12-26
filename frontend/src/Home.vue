<script setup lang="ts">
import { computed, ref } from 'vue'
import {
  ArrowRight, ArrowUpRight, BookOpen, CalendarDays, CheckCircle2, ChevronRight, Clock3, Folders, Layers,
  LayoutGrid, List, NotebookPen, Plus, Search
} from '@lucide/vue'
import { colors, type PathSummary } from './workspace'
import Book from './Book.vue'

const props = defineProps<{ paths: PathSummary[], last: string | null, loading: boolean }>()
const emit = defineEmits<{
  study: [path: string], create: [], go: [tab: 'exam' | 'library' | 'review', id?: string]
}>()
const keyword = ref('')
const list = ref(localStorage.getItem('masterypath.layout') === 'list')
function layout(mode: 'grid' | 'list') {
  list.value = mode === 'list'
  localStorage.setItem('masterypath.layout', mode)
}
const date = new Date().toLocaleDateString('zh-CN', {month:'long',day:'numeric',weekday:'long'})
const resume = computed(() => props.paths.find(p => p.id === props.last) || props.paths[0])
const courses = computed(() => props.paths
  .map((path,i) => ({ path, i, percent: Math.round(100 * path.masteredCount / (path.knowledgePointCount || 1)) }))
  .filter(({path}) => (path.topic + ' ' + path.goal).toLowerCase().includes(keyword.value.toLowerCase())))
const stats = computed(() => {
  const total = (key: 'knowledgePointCount' | 'masteredCount' | 'dueReviewCount') =>
    props.paths.reduce((sum, p) => sum + p[key],0)
  return [
    { label:'学习路径', count:props.paths.length, icon:BookOpen },
    { label:'知识点', count:total('knowledgePointCount'), icon:Layers },
    { label:'已掌握', count:total('masteredCount'), icon:CheckCircle2 },
    { label:'待复习', count:total('dueReviewCount'), icon:Clock3 },
  ]
})
</script>

<template>
  <header class="desk-heading">
    <h1>学习空间</h1>
    <span class="today"><CalendarDays />{{ date }}</span>
    <button id="new-path-btn" class="primary" aria-haspopup="dialog" @click="emit('create')"><Plus />新建路径</button>
  </header>
  <p v-if="loading" role="status">正在读取学习进度…</p>
  <template v-else>
    <section class="hero">
      <div class="hero-copy">
        <div class="eyebrow"><i />{{ resume ? (resume.id === last ? '上次学习' : '最近创建') : '开始学习' }}</div>
        <h2 :title="resume?.topic">{{ resume?.topic || '从一个目标出发' }}</h2>
        <p v-if="!resume">说说你想学什么，和 AI 教练一起制定学习路径。</p>
        <p v-else-if="resume.knowledgePointCount">{{ resume.moduleCount }} 个模块 <span>·</span> 已掌握 {{ resume.masteredCount }} / {{ resume.knowledgePointCount }} 个知识点</p>
        <p v-else>和 AI 教练一起制定这条路径的学习大纲。</p>
        <button id="resume-btn" class="primary" @click="resume ? emit('study',resume.id) : emit('create')">
          {{ resume ? '继续学习' : '创建第一条路径' }}<ArrowRight />
        </button>
      </div>
    </section>

    <template v-if="paths.length">
      <section class="desk-stats" aria-label="学习统计">
        <component :is="i === 3 ? 'button' : 'div'" v-for="(stat,i) in stats" :key="stat.label"
          @click="i === 3 && emit('go','review')">
          <span class="stat-symbol"><component :is="stat.icon" /></span>
          <span class="stat-data"><b>{{ stat.count }}</b>{{ stat.label }}</span>
          <ChevronRight v-if="i === 3" />
        </component>
      </section>

      <div class="section-head">
        <h2>我的路径</h2>
        <label class="path-search"><Search /><input id="path-search" v-model.trim="keyword" type="search" aria-label="搜索学习路径" placeholder="搜索路径"></label>
        <div class="layout-switch" role="group" aria-label="显示方式">
          <button aria-label="网格视图" :aria-pressed="!list" @click="layout('grid')"><LayoutGrid /></button>
          <button aria-label="列表视图" :aria-pressed="list" @click="layout('list')"><List /></button>
        </div>
      </div>
      <div id="path-grid" :class="['path-grid',{rows:list}]">
        <div v-if="!courses.length" class="empty-state"><Search /><strong>没有匹配的路径</strong><button class="text-link" @click="keyword=''">清空搜索</button></div>
        <article v-for="{path,i,percent} in courses" :key="path.id" class="path-card course"
          :style="{'--card-accent': colors[i%colors.length]}">
          <div class="path-card-top">
            <Book :index="i" />
            <button v-if="path.dueReviewCount" class="review-chip" @click="emit('go','review',path.id)">
              <Clock3 />{{ path.dueReviewCount }} 待复习
            </button>
            <ArrowUpRight v-else />
          </div>
          <div class="course-info">
            <button class="path-card-title" :title="path.topic" @click="emit('study',path.id)">{{ path.topic }}</button>
            <div class="path-card-goal">{{ path.goal || (path.moduleCount ? path.moduleCount + ' 个模块' : '等待制定学习大纲') }}</div>
          </div>
          <div class="course-progress">
            <div class="path-card-meta">
              <span>{{ path.knowledgePointCount ? '已掌握 ' + path.masteredCount + ' / ' + path.knowledgePointCount : '尚未开始' }}</span>
              <b>{{ percent }}%</b>
            </div>
            <progress :aria-label="path.topic+' 已掌握'" :max="path.knowledgePointCount || 1" :value="path.masteredCount" />
          </div>
        </article>
      </div>
    </template>
    <section v-else class="starters">
      <h2>快速开始</h2>
      <button @click="emit('go','exam')">
        <NotebookPen /><span><b>期末备考</b>用真题查找对应的课件页码</span><ArrowUpRight />
      </button>
      <button @click="emit('go','library')">
        <Folders /><span><b>整理资料库</b>添加教练答疑时可查阅的资料</span><ArrowUpRight />
      </button>
    </section>
  </template>
</template>
