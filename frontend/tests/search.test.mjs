import test from 'node:test'
import assert from 'node:assert/strict'
import { makeIndex, parseSource, preview, ready } from '../src/exam/search.ts'

const pages = ['', 'The software process', 'Requirements and validation', '需求规约'].map((text,i) => ({ pageNumber:i+1,text }))

test('keyword matching is case insensitive and preserves page numbers', () => {
  const search = makeIndex(pages)
  assert.equal(search('What IS validation?')[0].page.pageNumber, 3)
  assert.equal(search('解释需求规约的作用')[0].page.pageNumber, 4)
  assert.deepEqual(search('unrelated'), [])
  assert.deepEqual(search('').map(result => result.page), pages)
})
test('previews a distinctive term even when it occurs far down a long slide', () => {
  const page = { pageNumber:5, text:'Process models '.repeat(60) + 'V-model' }
  const search = makeIndex([page,{pageNumber:6, text:'Process models'}])
  const result = search('What is the V-model process?')[0]
  const snippet = preview(result.page, result.term)
  assert.equal(snippet.hit, 'V-model')
  assert.ok(snippet.before.length < 40)
})
test('rejects non-contiguous or unreadable pages', () => {
  assert.throws(() => parseSource({ filename:'a', pages:pages.slice(1) }))
  assert.throws(() => parseSource({ filename:'a', pages:pages.slice(0,1) }))
  assert.equal(parseSource({filename:'a',pages}).pages[2].pageNumber,3)
})
test('all linked pages need to have been studied', () => {
  const note = { question:'example', pageNumbers:[3,2] }
  assert.equal(ready(note,2),false)
  assert.equal(ready(note,3),true)
  assert.equal(ready({question:'', pageNumbers:[]}, 0),false)
})
