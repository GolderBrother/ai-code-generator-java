<script setup lang="ts">
import BasicLayout from '@/layouts/BasicLayout.vue'
import { storeToRefs } from 'pinia'
import { useThemeStore } from '@/stores/theme'
import { theme as antdTheme } from 'ant-design-vue'

const themeStore = useThemeStore()
const { isDark } = storeToRefs(themeStore)
</script>

<template>
  <a-config-provider 
    :theme="{
      algorithm: isDark ? antdTheme.darkAlgorithm : antdTheme.defaultAlgorithm,
      token: {
        colorPrimary: isDark ? '#60a5fa' : '#6366f1',
        colorInfo: isDark ? '#60a5fa' : '#6366f1',
        colorBgContainer: isDark ? '#1e293b' : '#ffffff',
        colorBgElevated: isDark ? '#1e293b' : '#ffffff',
        colorBgLayout: isDark ? '#0b1220' : '#f7f8fa',
        colorBorder: isDark ? '#334155' : '#e5e7eb',
        colorBorderSecondary: isDark ? '#1f2937' : '#f1f5f9',
        colorText: isDark ? '#e5e7eb' : '#1f2328',
        colorTextBase: isDark ? '#e5e7eb' : '#1f2328',
        colorTextSecondary: isDark ? '#cbd5e1' : '#475569',
        colorTextTertiary: isDark ? '#94a3b8' : '#64748b',
        colorTextQuaternary: isDark ? '#64748b' : '#94a3b8',
        colorTextPlaceholder: isDark ? '#64748b' : '#94a3b8',
        colorBgBase: isDark ? '#0b1220' : '#ffffff',
        colorBgSpotlight: isDark ? '#1e293b' : '#ffffff',
        colorFillSecondary: isDark ? '#334155' : '#f7f8fa',
        colorFillTertiary: isDark ? '#1e293b' : '#e5e7eb',
        colorFillQuaternary: isDark ? '#1f2937' : '#f1f5f9',
        colorSplit: isDark ? '#334155' : '#e5e7eb',
        borderRadius: 8
      }
    }">
    <BasicLayout />
  </a-config-provider>
</template>

<style>
/* 全局样式优化 */
*,
*::before,
*::after {
  box-sizing: border-box;
}

html.theme-dark {
  color-scheme: dark;
}

body {
  margin: 0;
  padding: 0;
  font-family:
    -apple-system, BlinkMacSystemFont, 'Segoe UI', 'Roboto', 'Oxygen', 'Ubuntu', 'Cantarell',
    'Fira Sans', 'Droid Sans', 'Helvetica Neue', sans-serif;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  overflow-x: hidden;
  transition: background-color 0.3s ease, color 0.3s ease;
  color: var(--text);
}

html.theme-dark body {
  background-color: var(--bg);
  color: var(--text);
}

html.theme-dark a {
  color: #93c5fd;
}



































html {
  overflow-x: hidden;
}





/* 添加全局动画效果 */
@keyframes gradientShift {
  0% { background-position: 0% 50%; }
  50% { background-position: 100% 50%; }
  100% { background-position: 0% 50%; }
}

body {
  background-size: 200% 200%;
  animation: gradientShift 15s ease infinite;
}

/* 增强卡片效果 */
:deep(.ant-card) {
  box-shadow: 0 4px 12px rgba(99, 102, 241, 0.08);
  border: 1px solid rgba(99, 102, 241, 0.15);
  background: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(10px);
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

:deep(.ant-card:hover) {
  box-shadow: 0 12px 32px rgba(99, 102, 241, 0.2);
  transform: translateY(-4px) scale(1.02);
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  background: rgba(255, 255, 255, 0.95);
}

html.theme-dark :deep(.ant-card) {
  background: rgba(30, 41, 59, 0.8);
  border: 1px solid rgba(96, 165, 250, 0.15);
  box-shadow: 0 4px 12px rgba(96, 165, 250, 0.08);
}

html.theme-dark :deep(.ant-card:hover) {
  background: rgba(30, 41, 59, 0.95);
  box-shadow: 0 12px 32px rgba(96, 165, 250, 0.2);
}



/* 输入框焦点效果 */
:deep(.ant-input:focus) {
  border-color: #6366f1;
  box-shadow: 0 0 0 2px rgba(99, 102, 241, 0.25);
}

:deep(.ant-input-affix-wrapper:focus) {
  border-color: #6366f1;
  box-shadow: 0 0 0 2px rgba(99, 102, 241, 0.25);
}
</style>
