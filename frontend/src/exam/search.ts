export interface Page { pageNumber: number; text: string }
export interface Source { filename: string; pages: Page[] }
export interface Note { question: string; pageNumbers: number[] }

export function parseSource(value: unknown): Source {
  const file = value as Partial<Source>
  if (!file || typeof file.filename !== 'string' || !file.filename.trim() ||
    !Array.isArray(file.pages) || file.pages.length === 0 ||
    !file.pages.every((page, index) => page?.pageNumber === index + 1 && typeof page.text === 'string')) {
    throw new Error('请选择按原页码从 1 连续编号的 .pages.json 文件。')
  }
  if (file.pages.every(page => !page.text.trim())) throw new Error('没有可搜索的文字，扫描件需先做 OCR。')
  return { filename: file.filename, pages: file.pages.map(({ pageNumber, text }) => ({ pageNumber, text })) }
}

const stop = new Set('the a an of and or in on is are what how why explain describe to for with does do this that'.split(' '))
function normalize(text: string) {
  return text.normalize('NFKC').toLowerCase().replace(/\s+/g, ' ').trim()
}

// Local, deterministic baseline. Weight uncommon words more heavily than slide footers.
function tokens(text: string): string[] {
  const units = normalize(text).match(/[\p{Script=Han}]+|[a-z0-9+#]+(?:-[a-z0-9]+)*/gu) || []
  return units.flatMap(word => {
    if (stop.has(word)) return []
    if (word.length <= 2 || !/\p{Script=Han}/u.test(word)) return [word]
    return Array.from({length:word.length - 1}, (_, i) => word.slice(i, i + 2))
  })
}

export function makeIndex(pages: Page[]) {
  const freq = new Map<string,number>()
  const index = pages.map(page => {
    const words = new Set(tokens(page.text))
    for (const word of words) freq.set(word, (freq.get(word) || 0) + 1)
    return {page, words, full: normalize(page.text)}
  })
  return (query: string) => {
    const phrase = normalize(query)
    if (!phrase) return pages.map(page => ({page, term:''}))
    const terms = [...new Set(tokens(query))].sort((a,b) => (freq.get(a) || 0) - (freq.get(b) || 0))
    return index.map(({page, words, full}) => {
      let term = full.includes(phrase) ? phrase : ''
      let score = term ? 10 : 0
      for (const word of terms) {
        if (words.has(word)) {
          term ||= word
          score += Math.log(1 + pages.length / (freq.get(word) || 1))
        }
      }
      return {page, score, term}
    }).filter(item => item.score > 0)
      .sort((a,b) => b.score-a.score || a.page.pageNumber-b.page.pageNumber)
  }
}

export function preview(page: Page, term: string) {
  const text = page.text.normalize('NFKC').replace(/\s+/g, ' ')
  const at = term ? text.toLowerCase().indexOf(term) : -1
  if (at < 0) return { before:text.slice(0,240), hit:'', after:'' }
  const start = Math.max(0, at - 36)
  return {
    before: (start ? '…' : '') + text.slice(start, at),
    hit: text.slice(at, at + term.length),
    after: text.slice(at + term.length, at + term.length + 200),
  }
}

export function ready(note: Note, progress: number) {
  return note.pageNumbers.length > 0 && note.pageNumbers.every(page => page <= progress)
}
