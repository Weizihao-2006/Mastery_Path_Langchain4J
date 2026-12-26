<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ArrowLeft, FileText, Folder, Folders, Plus, Trash2, Upload } from '@lucide/vue'
import { api, colors, hideSpinner, message, post, showSpinner, toast, type DocumentView, type Library } from './workspace'

const props = defineProps<{ libraryId: string }>()
const emit = defineEmits<{ select: [id: string] }>()
const libraries = ref<Library[]>([])
const docs = ref<DocumentView[]>([])
const name = ref('')
const input = ref<HTMLInputElement>()
const current = computed(() => libraries.value.find(l => l.id === props.libraryId))
const status = ref('')
let version = 0

async function load() {
  const request = ++version
  status.value = '正在读取资料…'
  try {
    const list = await api<Library[]>('/api/libraries')
    if (request !== version) return
    libraries.value = list
    if (current.value) {
      const files = await api<DocumentView[]>('/api/libraries/' + current.value.id + '/documents')
      if (request !== version) return
      docs.value = files
    }
    status.value = ''
  } catch (e) { if (request === version) status.value = '读取资料失败，' + message(e) }
}
watch(() => props.libraryId, load, { immediate: true })

async function action(label: string, task: () => Promise<void>) {
  showSpinner(label)
  try { await task(); await load() }
  catch (e) { toast('操作失败，' + message(e)) }
  finally { hideSpinner() }
}

function createLibrary() {
  if (!name.value) return
  void action('正在创建资料库…', async () => {
    await post('/api/libraries', { name: name.value })
    name.value = ''
    toast('资料库已创建')
  })
}

function remove(item: Library | DocumentView) {
  const library = 'name' in item
  if (!confirm(library ? '删除资料库「' + item.name + '」及其全部资料和向量索引？' : '删除「' + item.filename + '」及其向量索引？')) return
  void action('正在删除资料与索引…', async () => {
    await api((library ? '/api/libraries/' : '/api/documents/') + item.id, { method: 'DELETE' })
    toast('已删除')
  })
}

function upload() {
  const file = input.value?.files?.[0]
  if (!file) return toast('先选择一个文件')
  void action('正在解析和建立索引…', async () => {
    const body = new FormData()
    body.append('file', file)
    const response = await fetch('/api/libraries/' + props.libraryId + '/documents', { method: 'POST', body })
    if (!response.ok) throw new Error(await response.text() || 'HTTP ' + response.status)
    if (input.value) input.value.value = ''
    toast('资料已建立索引')
  })
}
</script>
<template>
  <template v-if="!current">
    <header class="library-header">
      <div><h1>资料库</h1><p class="sub">上传 Markdown、TXT 或文字版 PDF，供学习教练检索。</p></div>
      <form class="library-create" @submit.prevent="createLibrary">
        <input id="library-name" v-model.trim="name" placeholder="新资料库名称" required maxlength="100" aria-label="新资料库名称">
        <button class="primary"><Plus />创建资料库</button>
      </form>
    </header>
    <div v-if="!status" class="path-grid">
      <div v-if="!libraries.length" class="empty-state"><Folders /><strong>还没有资料库</strong><span>先创建一个资料库，再上传资料。</span></div>
      <article v-for="(lib,i) in libraries" :key="lib.id" class="path-card library-card" :style="{'--card-accent':colors[i%colors.length]}">
        <div class="path-card-top">
          <span class="card-icon"><Folder /></span>
          <button class="doc-delete" :aria-label="'删除资料库 '+lib.name" @click="remove(lib)"><Trash2 /></button>
        </div>
        <button class="path-card-title" @click="emit('select',lib.id)">{{ lib.name }}</button>
        <div class="path-card-meta"><span class="meta-chip">{{ lib.documentCount }} 份资料</span></div>
      </article>
    </div>
  </template>
  <template v-else>
    <header class="library-detail-head">
      <button class="icon-btn" aria-label="返回资料库" @click="emit('select','')"><ArrowLeft /></button>
      <h2>{{ current.name }}</h2>
    </header>
    <div class="doc-upload">
      <input id="doc-file" ref="input" type="file" aria-label="选择资料" accept=".md,.markdown,.txt,.pdf">
      <button id="doc-upload" class="primary" @click="upload"><Upload />上传并建立索引</button>
    </div>
    <div v-if="!status" class="doc-list">
      <div v-if="!docs.length" class="empty-state"><FileText /><strong>还没有资料</strong><span>上传 Markdown、TXT 或文字版 PDF。</span></div>
      <div v-for="doc in docs" :key="doc.id" class="doc-row">
        <span :class="['file-badge','ft-'+doc.fileType]">{{ doc.fileType.toUpperCase() }}</span>
        <div class="doc-info"><div class="doc-name">{{ doc.filename }}</div>
          <div class="doc-meta">{{ new Date(doc.createdAt).toLocaleDateString() }}</div>
        </div>
        <button class="doc-delete" :aria-label="'删除资料 '+doc.filename" @click="remove(doc)"><Trash2 /></button>
      </div>
    </div>
  </template>
  <p v-if="status" role="status">{{ status }}</p>
</template>
