import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export type ThemeMode = 'light' | 'dark' | 'system'

const THEME_STORAGE_KEY = 'theme-mode'

export const useThemeStore = defineStore('theme', () => {
  // 从本地存储读取主题设置，默认浅色
  const savedMode = localStorage.getItem(THEME_STORAGE_KEY) as ThemeMode
  const mode = ref<ThemeMode>(savedMode && ['light', 'dark', 'system'].includes(savedMode) ? savedMode : 'light')

  const isDark = computed(() => {
    if (mode.value === 'system') {
      return window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches
    }
    return mode.value === 'dark'
  })

  const setMode = (m: ThemeMode) => {
    mode.value = m
    localStorage.setItem(THEME_STORAGE_KEY, m)
    applyTheme()
  }

  const applyTheme = () => {
    const root = document.documentElement
    if (isDark.value) {
      root.classList.add('theme-dark')
      root.classList.remove('theme-light')
      root.setAttribute('data-theme', 'dark')
    } else {
      root.classList.add('theme-light')
      root.classList.remove('theme-dark')
      root.setAttribute('data-theme', 'light')
    }
  }

  // 初始化
  const init = () => {
    applyTheme()
    
    // 监听系统主题变化
    if (window.matchMedia) {
      const mql = window.matchMedia('(prefers-color-scheme: dark)')
      mql.addEventListener('change', () => {
        if (mode.value === 'system') {
          applyTheme()
        }
      })
    }
  }

  return { mode, isDark, setMode, applyTheme, init }
})