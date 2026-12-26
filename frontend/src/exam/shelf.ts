import { openDB, type DBSchema } from 'idb'
import { parseSource, type Source, type Note } from './search'

export interface Course extends Source {
  progress: number
  notes: Note[]
  pdf?: Blob
}
interface Shelf extends DBSchema {
  courses: { key: string; value: Course }
}

export function openShelf() {
  return openDB<Shelf>('masterypath-exam', 1, {
    upgrade(db) { db.createObjectStore('courses', {keyPath:'filename'}) },
  })
}

export async function importFile(file: File): Promise<Course> {
  if (file.size > 20 * 1024 * 1024) throw new Error('单个文件请控制在 20 MB 内。')
  const name = file.name.toLowerCase()
  if (name.endsWith('.json')) {
    let input: unknown
    try { input = JSON.parse(await file.text()) }
    catch { throw new Error('JSON 格式有误，请检查 Python 导出的文件。') }
    return { ...parseSource(input), progress:0, notes:[] }
  }
  if (!name.endsWith('.pdf')) throw new Error('请上传文字版 PDF 或 Python 导出的 .pages.json。')
  const body = new FormData()
  body.append('file', file)
  const response = await fetch('/api/exam/pages', { method:'POST', body })
  if (!response.ok) throw new Error('无法解析 PDF，请确认文件未加密且含有可复制的文字。')
  const source = parseSource(await response.json())
  return { ...source, pdf: file.slice(0, file.size, 'application/pdf'), progress:0, notes:[] }
}
