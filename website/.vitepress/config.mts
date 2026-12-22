// Configuration of the website of Lionheart Remake. The labels of each language are in locales/<lang>.json; the
// navigation is built from the folders of src/ (sidebar.mts).
import { existsSync, readdirSync, readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { defineConfig, type DefaultTheme, type LocaleSpecificConfig } from 'vitepress'
import { sidebar } from './sidebar.mts'

const SRC = fileURLToPath(new URL('../src', import.meta.url))
const REPOSITORY = 'https://github.com/b3dgs/lionheart-remake'
const BASE = process.env.SITE_BASE ?? '/lionheart-remake/'
/** The folder of each translation: a two-letter folder of src/ with its labels in locales/. English is the root. */
const TRANSLATIONS = readdirSync(SRC, { withFileTypes: true })
  .filter((entry) => entry.isDirectory() && /^[a-z]{2}$/.test(entry.name) && entry.name !== 'en')
  .map((entry) => entry.name)
  .filter((lang) => existsSync(new URL(`./locales/${lang}.json`, import.meta.url)))
  .sort()

/** Labels of one language. */
type Labels = Record<string, any>

function labels(lang: string): Labels {
  return JSON.parse(readFileSync(new URL(`./locales/${lang}.json`, import.meta.url), 'utf-8'))
}

function locale(lang: string, prefix: string): LocaleSpecificConfig<DefaultTheme.Config> & { label: string } {
  const l = labels(lang)
  return {
    label: l.label,
    lang: l.lang,
    description: l.description,
    themeConfig: {
      nav: l.nav,
      sidebar: sidebar(SRC, prefix),
      footer: { message: l.footer },
      outline: { level: [2, 3], label: l.outline },
      docFooter: l.docFooter,
      sidebarMenuLabel: l.sidebarMenuLabel,
      returnToTopLabel: l.returnToTopLabel,
      langMenuLabel: l.langMenuLabel,
      notFound: l.notFound
    }
  }
}

export default defineConfig({
  title: 'Lionheart Remake',
  srcDir: 'src',
  // GitHub Pages project address; a custom domain sets SITE_BASE=/.
  base: BASE,
  cleanUrls: true,
  lastUpdated: false,
  // The colors of the game are made for black: one dark theme.
  appearance: 'force-dark',
  markdown: {
    theme: 'github-dark',
    lineNumbers: false
  },
  locales: {
    root: locale('en', ''),
    ...Object.fromEntries(TRANSLATIONS.map((lang) => [lang, { ...locale(lang, lang), link: `/${lang}/` }]))
  },
  themeConfig: {
    socialLinks: [{ icon: 'github', link: REPOSITORY }],
    search: {
      provider: 'local',
      options: {
        locales: {
          root: labels('en').search,
          ...Object.fromEntries(TRANSLATIONS.map((lang) => [lang, labels(lang).search]))
        }
      }
    }
  }
})
