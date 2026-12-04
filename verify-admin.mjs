import { chromium } from 'playwright-core'

const BASE = 'http://localhost:5173'
const browser = await chromium.launch({
  executablePath: 'C:/Program Files/Google/Chrome/Application/chrome.exe',
  headless: true,
})
const page = await browser.newPage({ viewport: { width: 1440, height: 900 } })
const errors = []
page.on('console', (m) => {
  if (m.type() === 'error') errors.push(m.text())
})
page.on('pageerror', (e) => errors.push(String(e)))

await page.goto(`${BASE}/login`, { waitUntil: 'domcontentloaded' })
await page.waitForSelector('input[placeholder="输入工号 1001 或手机号"]')
await page.fill('input[placeholder="输入工号 1001 或手机号"]', 'admin')
await page.fill('input[type="password"]', '123456')
await page.click('.login-agree .check-box')
await page.click('button.login-submit')
await page.waitForURL(/\/app\//, { timeout: 20000 })

await page.goto(`${BASE}/app/admin/permissions`, { waitUntil: 'domcontentloaded' })
await page.waitForTimeout(2000)
const stats = []
const statNodes = page.locator('.member-stat b')
for (let i = 0; i < (await statNodes.count()); i += 1) stats.push((await statNodes.nth(i).innerText()).replace(/\s+/g, ' ').trim())
console.log('PERMISSION_STATS', JSON.stringify(stats))
console.log('PERMISSION_GROUPS', await page.locator('.panel').count())

await page.goto(`${BASE}/app/admin/approvals`, { waitUntil: 'domcontentloaded' })
await page.waitForTimeout(2000)
const rows = page.locator('table.data-table tbody tr')
const pendingRows = await rows.filter({ hasText: '待审' }).count()
const passButtons = await page.getByRole('button', { name: '通过' }).count()
const waitingTexts = await page.locator('table.data-table tbody td .sub').filter({ hasText: '待' }).count()
console.log('APPROVAL_ROWS', await rows.count())
console.log('APPROVAL_PENDING_ROWS', pendingRows)
console.log('APPROVAL_PASS_BUTTONS', passButtons)
console.log('APPROVAL_WAITING_FOR_OTHER', waitingTexts)
console.log('CONSOLE_ERRORS', JSON.stringify(errors))
await page.screenshot({ path: '.codeartsdoer/temp/verify-approvals.png', fullPage: true })
await browser.close()