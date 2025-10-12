import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import router from './router'

import Antd from 'ant-design-vue'
import 'ant-design-vue/dist/reset.css'

// 导入 highlight.js 样式
import 'highlight.js/styles/github.css'

// 导入响应式样式
import '@/assets/styles/responsive.css'
import '@/assets/styles/theme.css'
import '@/assets/styles/dark-mode.css'

import '@/access'
import { useThemeStore } from './stores/theme'

const applyInitialTheme = () => {
  try {
    const saved = localStorage.getItem('theme-mode') as 'light' | 'dark' | 'system' | null
    const prefersDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches
    const dark = saved === 'dark' || (saved === 'system' ? prefersDark : false)
    const root = document.documentElement
    root.classList.toggle('theme-dark', !!dark)
    root.classList.toggle('theme-light', !dark)
    root.setAttribute('data-theme', dark ? 'dark' : 'light')
  } catch {
    const root = document.documentElement
    root.setAttribute('data-theme', 'light')
  }
}

applyInitialTheme()

const app = createApp(App)
const pinia = createPinia()
app.use(pinia)
app.use(router)
app.use(Antd)
app.mount('#app')

const themeStore = useThemeStore()
themeStore.init()
