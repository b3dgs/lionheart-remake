// Theme of the website: the default theme, the colors of the launcher menu (style.css) and the screenshot viewer
// (viewer.ts).
import DefaultTheme from 'vitepress/theme'
import type { Theme } from 'vitepress'
import { installViewer } from './viewer'
import './style.css'

export default {
  extends: DefaultTheme,
  enhanceApp() {
    if (typeof window !== 'undefined') {
      installViewer(window.document)
    }
  }
} satisfies Theme
