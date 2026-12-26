import { test, expect } from '@playwright/test'

const paths = ['软件工程','Java 集合与并发编程','数据库系统原理','计算机网络'].map((topic, i) => ({
  id: String(i+1), topic, goal:['掌握需求分析、建模与软件测试','掌握集合实现与高并发场景的性能优化','理解索引、事务与并发控制','从协议栈到网络应用'][i],
  knowledgePointCount:[24,18,12,10][i], moduleCount:4, masteredCount:[14,8,4,2][i],dueReviewCount:i ? 0 : 2,
}))

test.beforeEach(async ({page}) => {
  await page.route('https://cdn.jsdelivr.net/**', route => route.abort())
  await page.route('**/api/**', async route => {
    const path = new URL(route.request().url()).pathname
    if (path === '/api/paths') return route.fulfill({ json:route.request().method() === 'POST' ? {id:'5'} : paths })
    if (path === '/api/libraries') return route.fulfill({json:[{id:'a',name:'测试课件',documentCount:0}]})
    if (path === '/api/libraries/a/documents') return route.fulfill({json:[]})
    if (path === '/api/paths/1/review') return route.fulfill({json:[{knowledgePointId:'kp',title:'需求规约',moduleTitle:'第一章',reviewDueAt:'2025-01-02T00:00:00Z'}]})
    if (path === '/api/paths/1') return route.fulfill({json:{...paths[0],modules:[{title:'第一章',knowledgePoints:[{id:'kp',title:'需求规约',type:'concept',mastery:0}]}]}})
    if (path === '/api/paths/5') return route.fulfill({json:{id:'5',topic:'新课程',modules:[]}})
    if (path === '/api/model-settings') return route.fulfill({json:{providers:[]}})
    if (path === '/api/coach/runs/latest') return route.fulfill({json:{
      id:'run', pathId:'1', knowledgePointId:'kp', knowledgePointTitle:'需求规约', sessionId:'session',
      masteryCurrent:0, masteryTarget:0.8, stepCount:1, maxSteps:6, status:'WAITING_ANSWER',
      steps:[{type:'EXPLAIN',title:'可验证的需求',content:'一条好的需求能让开发者和测试人员对验收标准达成共识。试着把模糊的表述改成可以测量的条件。'}],
      pendingQuestion:{id:'q',type:'short',options:[],prompt:'怎样把「页面加载速度要快」改写成一条可验证的需求？'},
    }})
    if (path.startsWith('/api/sessions/session/')) return route.fulfill({json:[]})
    return route.fulfill({status:204})
  })
  await page.goto('/')
})

test('navigation, filtering, dialogs and the existing coach view', async ({page}) => {
  const errors:string[] = []
  page.on('pageerror', err => errors.push(err.message))
  await expect(page.locator('#resume-btn')).toBeVisible()
  await page.evaluate(() => document.fonts.ready)
  await page.screenshot({path:'../.tmp-ui/home.png'})
  await page.getByLabel('列表视图').click()
  await page.getByLabel('搜索学习路径').fill('软件')
  await expect(page.locator('#path-grid .course')).toHaveCount(1)
  await page.locator('#resume-btn').click()
  await expect(page.getByText('教练学习',{exact:true})).toBeVisible()
  await page.locator('.learn-btn').click()
  await expect(page.locator('.coach-question')).toBeVisible()
  await page.locator('.chat-stack').evaluate(el => Promise.all(el.getAnimations().map(a => a.finished)))
  await page.screenshot({path:'../.tmp-ui/coach.png'})
  await page.locator('.chat-close').click()
  await page.locator('#back-home').click()
  await page.locator('#review-btn').click()
  await expect(page.locator('#review-list').getByText('需求规约',{exact:true})).toBeVisible()
  await page.locator('#library-btn').click()
  await page.getByRole('button',{name:'测试课件',exact:true}).click()
  await expect(page.locator('#doc-upload')).toBeVisible()
  await page.locator('#model-settings-btn').click()
  await expect(page.locator('#model-settings')).toBeVisible()
  await page.keyboard.press('Escape')
  await page.locator('#home-btn').click()
  await page.locator('#new-path-btn').click()
  await page.locator('#topic').fill('新课程')
  await page.locator('#path-form button.primary').click()
  await expect(page.locator('#path-title')).toHaveText('新课程')
  expect(errors).toEqual([])
})

test('preserves references and checks all pages before enabling practice', async ({page}) => {
  await page.locator('#exam-btn').click()
  await page.locator('.exam').waitFor()
  await expect(page.getByRole('button',{name:'导入课件'})).toBeEnabled()
  const pages = ['Testing','Validation is useful','Validation overview'].map((text,i) => ({ text,pageNumber:i+1 }))
  await page.locator('input[type=file]').setInputFiles({
    name:'notes.pages.json',mimeType:'application/json',buffer:Buffer.from(JSON.stringify({filename:'notes.pptx',pages})),
  })
  await page.getByRole('textbox',{name:'历年真题'}).fill('What is validation?')
  await page.getByText('用题干查找').click()
  await expect(page.locator('.results article')).toHaveCount(2)
  await page.getByLabel('关联第 2 页',{exact:true}).click()
  await page.getByLabel('关联第 3 页',{exact:true}).click()
  await page.screenshot({path:'../.tmp-ui/exam.png'})
  await page.getByText('保存到练习清单').click()
  await expect(page.getByText('尚有未学页面')).toBeVisible()
  await page.getByLabel('只看关联页全部学过的题').check()
  await expect(page.locator('.practice-note')).toHaveCount(0)
  await page.getByLabel('已学到第几页').fill('3')
  await page.getByLabel('已学到第几页').blur()
  await expect(page.getByText('可以练习')).toBeVisible()
  await page.reload()
  await page.getByText('练习清单 · 1').click()
  await expect(page.getByText('可以练习')).toBeVisible()
  await page.getByText('核对课件 · 2 页').click()
  await expect(page.getByText('Validation overview')).toBeVisible()
})

test('empty workspace directs a new student to the right tool', async ({page}) => {
  await page.route('**/api/paths', route => route.fulfill({json:[]}))
  await page.reload()
  await expect(page.locator('.starters')).toBeVisible()
  await page.screenshot({path:'../.tmp-ui/empty.png'})
  await page.locator('.starters button').first().click()
  await expect(page.locator('.exam .hero')).toBeVisible()
  await page.screenshot({path:'../.tmp-ui/exam-empty.png'})
})

test('usable on a phone', async ({page}) => {
  await page.setViewportSize({ width:390, height:844 })
  await expect(page.locator('#resume-btn')).toBeVisible()
  await page.screenshot({path:'../.tmp-ui/mobile.png'})
  for (const tab of ['home','exam','library','review']) {
    await page.locator('#'+tab+'-btn').click()
    await expect(page.locator('#desk .main')).toBeVisible()
    expect(await page.locator('.main').evaluate(el => el.scrollWidth - el.clientWidth)).toBe(0)
  }
})
