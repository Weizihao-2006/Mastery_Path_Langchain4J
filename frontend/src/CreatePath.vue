<script setup lang="ts">
import { ref } from 'vue'
import { ArrowRight, X } from '@lucide/vue'
import { api, message, post, type Library, type PathSummary } from './workspace'

const emit = defineEmits<{ created: [id: string], library: [] }>()
const dialog = ref<HTMLDialogElement>()
const topic = ref('')
const goal = ref('')
const libraryIds = ref<string[]>([])
const libraries = ref<Library[]>([])
const loading = ref(false)
const busy = ref(false)
const error = ref('')

async function show() {
  dialog.value?.showModal()
  loading.value = true
  error.value = ''
  try {
    libraries.value = await api<Library[]>('/api/libraries')
    libraryIds.value = libraryIds.value.filter(id => libraries.value.some(lib => lib.id === id))
  } catch (e) {
    error.value = '读取资料库失败，' + message(e)
    libraries.value = []
    libraryIds.value = []
  } finally { loading.value = false }
}
defineExpose({ show })

async function submit() {
  if (!topic.value || busy.value || loading.value) return
  busy.value = true
  try {
    const path = await post<PathSummary>('/api/paths', { topic: topic.value, goal: goal.value, libraryIds: libraryIds.value })
    topic.value = goal.value = ''
    libraryIds.value = []
    dialog.value?.close()
    emit('created', path.id)
  } catch (e) { error.value = '创建失败，' + message(e) }
  finally { busy.value = false }
}
</script>
<template>
  <dialog id="create-path" ref="dialog" aria-labelledby="create-title" @cancel="busy && $event.preventDefault()">
    <form id="path-form" class="create-card" @submit.prevent="submit">
      <header class="create-head">
        <h2 id="create-title">新建学习路径</h2>
        <button id="close-create" type="button" class="icon-btn" aria-label="关闭" :disabled="busy" @click="dialog?.close()"><X /></button>
      </header>
      <label class="field"><span class="field-label">学习主题</span>
        <input id="topic" v-model.trim="topic" required maxlength="200" autofocus placeholder="例如，软件工程">
      </label>
      <label class="field"><span class="field-label">学习目标（可选）</span>
        <input id="goal" v-model.trim="goal" maxlength="1000" placeholder="例如，能独立画出用例图和时序图">
      </label>
      <div class="field">
        <span class="field-label">关联资料库（可多选）</span>
        <div class="library-picker">
          <span v-if="loading" class="empty-note">正在读取资料库…</span>
          <button v-else-if="!libraries.length" type="button" class="text-link" :disabled="busy" @click="dialog?.close(); emit('library')">前往创建资料库 <ArrowRight /></button>
          <label v-for="library in libraries" :key="library.id" class="library-option">
            <input v-model="libraryIds" type="checkbox" :value="library.id">{{ library.name }}
          </label>
        </div>
      </div>
      <p v-if="error" id="create-error" role="alert">{{ error }}</p>
      <button class="primary" :disabled="!topic || busy || loading">{{ busy ? '正在创建…' : '创建路径' }}<ArrowRight /></button>
    </form>
  </dialog>
</template>
