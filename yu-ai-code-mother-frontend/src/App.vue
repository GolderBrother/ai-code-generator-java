<script setup lang="ts">
import BasicLayout from '@/layouts/BasicLayout.vue'
import { storeToRefs } from 'pinia'
import { useThemeStore } from '@/stores/theme'
import { theme as antdTheme } from 'ant-design-vue'

const themeStore = useThemeStore()
const { isDark } = storeToRefs(themeStore)
</script>

<template>
  <a-config-provider :theme="{
      algorithm: isDark ? antdTheme.darkAlgorithm : antdTheme.defaultAlgorithm,
      token: {
        colorBgBase: isDark ? '#0f172a' : '#ffffff',
        colorTextBase: isDark ? '#e5e7eb' : '#1f2328',
        colorText: isDark ? '#e5e7eb' : '#1f2328',
        colorTextSecondary: isDark ? '#cbd5e1' : '#475569',
        colorBorder: isDark ? '#334155' : '#e5e7eb',
        colorBorderSecondary: isDark ? '#1f2937' : '#f1f5f9',
        colorBgContainer: isDark ? '#0b1220' : '#ffffff'
      }
    }">
    <BasicLayout />
  </a-config-provider>
</template>

<style>
/* 全局样式优化 */
* {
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
  color: #1e293b;
  transition: background-color 0.5s ease, color 0.5s ease;
}

html.theme-dark body {
  background-color: #0b1220;
  color: #e5e7eb;
}


html.theme-dark a {
  color: #93c5fd;
}

html.theme-dark .ant-typography,
html.theme-dark .ant-form,
html.theme-dark .ant-input,
html.theme-dark .ant-select,
html.theme-dark .ant-pagination,
html.theme-dark .ant-table,
html.theme-dark .ant-card,
html.theme-dark .ant-modal,
html.theme-dark .ant-dropdown,
html.theme-dark .ant-descriptions,
html.theme-dark .ant-list,
html.theme-dark .ant-statistic,
html.theme-dark .ant-result,
html.theme-dark .ant-btn,
html.theme-dark .ant-menu,
html.theme-dark .ant-dropdown-menu,
html.theme-dark .ant-tabs,
html.theme-dark .ant-collapse,
html.theme-dark .ant-message {
  color: #e5e7eb;
}

html.theme-dark .ant-input::placeholder,
html.theme-dark .ant-select-selection-placeholder {
  color: #64748b;
}

html.theme-dark .ant-form-item-label > label {
  color: #f1f5f9;
}

html.theme-dark .ant-btn-default,
html.theme-dark .ant-btn {
  background: rgba(30, 41, 59, 0.8);
  border-color: #334155;
  color: #e5e7eb;
}

html.theme-dark .ant-btn-default:hover,
html.theme-dark .ant-btn:hover {
  background: rgba(30, 41, 59, 1);
  border-color: #475569;
  color: #f1f5f9;
}

html.theme-dark .ant-btn-primary {
  color: white;
}

html.theme-dark .ant-btn-primary:hover {
  color: white;
}

html.theme-dark .ant-pagination-item {
  background: rgba(30, 41, 59, 0.8);
  border-color: #334155;
  color: #e5e7eb;
}

html.theme-dark .ant-pagination-item:hover {
  border-color: #60a5fa;
  color: #60a5fa;
}

html.theme-dark .ant-pagination-item-active {
  background: #60a5fa;
  border-color: #60a5fa;
  color: white;
}

html.theme-dark .ant-pagination-item-link {
  background: rgba(30, 41, 59, 0.8);
  border-color: #334155;
  color: #e5e7eb;
}

html.theme-dark .ant-pagination-item-link:hover {
  border-color: #60a5fa;
  color: #60a5fa;
}

html.theme-dark .ant-pagination-options-quick-jumper input {
  background: #334155;
  border-color: #475569;
  color: #f1f5f9;
}

html.theme-dark .ant-divider {
  border-color: #334155;
}

html.theme-dark .ant-empty-description {
  color: #94a3b8;
}

html {
  overflow-x: hidden;
}

/* 紫色主题覆盖 */
:deep(.ant-btn-primary) {
  background: linear-gradient(135deg, #a78bfa, #c4b5fd, #ddd6fe);
  border-color: #a78bfa;
  box-shadow: 0 4px 12px rgba(167, 139, 250, 0.25);
  color: #4c1d95;
  font-weight: 600;
}

:deep(.ant-btn-primary:hover) {
  background: linear-gradient(135deg, #8b5cf6, #a78bfa, #c4b5fd);
  border-color: #8b5cf6;
  box-shadow: 0 6px 16px rgba(139, 92, 246, 0.35);
  transform: translateY(-1px);
  color: #4c1d95;
}

:deep(.ant-btn-primary:focus) {
  background: linear-gradient(135deg, #a78bfa, #c4b5fd, #ddd6fe);
  border-color: #a78bfa;
  box-shadow: 0 0 0 2px rgba(167, 139, 250, 0.3);
  color: #4c1d95;
}

/* 菜单项悬停效果 */
:deep(.ant-menu-item:hover) {
  color: #6366f1;
}

:deep(.ant-menu-item-selected) {
  color: #6366f1;
  border-bottom-color: #6366f1;
}

html.theme-dark :deep(.ant-menu-item:hover) {
  color: #818cf8;
}

html.theme-dark :deep(.ant-menu-item-selected) {
  color: #818cf8;
  border-bottom-color: #818cf8;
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

/* 增强按钮效果 */
:deep(.ant-btn-primary) {
  background: linear-gradient(135deg, #6366f1, #8b5cf6, #a855f7);
  border-color: #6366f1;
  box-shadow: 0 4px 12px rgba(99, 102, 241, 0.25);
  color: white;
  font-weight: 600;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

:deep(.ant-btn-primary:hover) {
  background: linear-gradient(135deg, #4f46e5, #7c3aed, #9333ea);
  border-color: #4f46e5;
  box-shadow: 0 8px 20px rgba(79, 70, 229, 0.4);
  transform: translateY(-2px) scale(1.05);
  color: white;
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
