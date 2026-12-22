// Browser smoke test of the built site: serves .vitepress/dist under its base, visits every page with Chromium, and
// fails on a console error, a page error or a failed request, or a picture that did not load. On one page with a
// picture it checks that a click opens the viewer.
// Run after `npm run build`: `npm run test:smoke`. Set PW_CHROMIUM_PATH to use an installed Chromium instead of the
// one that `npx playwright install chromium` downloads.
import { createServer } from 'node:http'
import { existsSync, readdirSync, readFileSync, statSync } from 'node:fs'
import { extname, join, normalize, relative, sep } from 'node:path'
import { fileURLToPath } from 'node:url'
import { chromium } from 'playwright'

const DIST = fileURLToPath(new URL('../.vitepress/dist', import.meta.url))
const BASE = process.env.SITE_BASE ?? '/lionheart-remake/'
/** The page whose picture is clicked to open the viewer. */
const VIEWER_PAGE = '04-original/02-colours'
const TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.woff2': 'font/woff2',
  '.txt': 'text/plain; charset=utf-8'
}

/** Returns the pages of the built site, as paths under the base without extension ("" is the home page). */
function pages(directory = DIST) {
  const found = []
  for (const entry of readdirSync(directory, { withFileTypes: true })) {
    const path = join(directory, entry.name)
    if (entry.isDirectory()) {
      if (entry.name !== 'assets') {
        found.push(...pages(path))
      }
    } else if (entry.name.endsWith('.html') && entry.name !== '404.html') {
      const page = relative(DIST, path).split(sep).join('/').replace(/\.html$/, '')
      found.push(page === 'index' ? '' : page.replace(/\/index$/, '/'))
    }
  }
  return found.sort()
}

/** Resolves a request path under the base to a file of the build, as a static host does. */
function resolve(pathname) {
  if (!pathname.startsWith(BASE)) {
    return null
  }
  const relativePath = normalize(decodeURIComponent(pathname.slice(BASE.length)))
  if (relativePath.startsWith('..')) {
    return null
  }
  const base = join(DIST, relativePath)
  for (const candidate of [base, `${base}.html`, join(base, 'index.html')]) {
    if (existsSync(candidate) && statSync(candidate).isFile()) {
      return candidate
    }
  }
  return null
}

const server = createServer((request, response) => {
  const file = resolve(new URL(request.url ?? '/', 'http://localhost').pathname)
  if (file === null) {
    response.writeHead(404, { 'content-type': TYPES['.txt'] })
    response.end('Not found')
    return
  }
  response.writeHead(200, { 'content-type': TYPES[extname(file)] ?? 'application/octet-stream' })
  response.end(readFileSync(file))
})
await new Promise((done) => server.listen(0, '127.0.0.1', done))
const origin = `http://127.0.0.1:${server.address().port}`

const list = pages()
if (list.length === 0) {
  console.error(`No page in ${DIST}: run "npm run build" first.`)
  process.exit(1)
}

const problems = []
const browser = await chromium.launch({ executablePath: process.env.PW_CHROMIUM_PATH || undefined })
try {
  const page = await browser.newPage({ viewport: { width: 1280, height: 800 } })
  let where = ''
  page.on('console', (message) => {
    if (message.type() === 'error') {
      problems.push(`${where}: console error: ${message.text()}`)
    }
  })
  page.on('pageerror', (error) => problems.push(`${where}: page error: ${error.message}`))
  page.on('requestfailed', (request) => problems.push(`${where}: request failed: ${request.url()}`))
  page.on('response', (response) => {
    if (response.status() >= 400) {
      problems.push(`${where}: HTTP ${response.status()}: ${response.url()}`)
    }
  })

  for (const path of list) {
    where = path || '/'
    await page.goto(`${origin}${BASE}${path}`, { waitUntil: 'networkidle' })
    await page.waitForSelector('.VPContent')
    const broken = await page.evaluate(() =>
      [...document.images].filter((image) => image.getAttribute('src') && (!image.complete || image.naturalWidth === 0)).map((image) => image.src)
    )
    problems.push(...broken.map((src) => `${where}: picture not loaded: ${src}`))
  }

  where = `${VIEWER_PAGE} (viewer)`
  await page.goto(`${origin}${BASE}${VIEWER_PAGE}`, { waitUntil: 'networkidle' })
  await page.click('.vp-doc img[src*="/shots/"]')
  await page.waitForSelector('dialog.shot-viewer[open] img')
  await page.keyboard.press('Escape')
} finally {
  await browser.close()
  server.close()
}

if (problems.length > 0) {
  console.error(`${problems.length} problem(s) found:`)
  for (const problem of problems) {
    console.error(`  - ${problem}`)
  }
  process.exit(1)
}
console.log(`OK: ${list.length} page(s) visited, pictures loaded, the viewer opens.`)
