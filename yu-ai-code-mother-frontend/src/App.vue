<script setup lang="ts">
import { onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { storeToRefs } from 'pinia'
import { useThemeStore } from '@/stores/theme'
import ModernLayout from '@/layouts/ModernLayout.vue'

const themeStore = useThemeStore()
const { isDark, mode } = storeToRefs(themeStore)
const route = useRoute()

// Apply theme to document
const applyTheme = () => {
  const html = document.documentElement
  
  if (isDark.value) {
    html.setAttribute('data-theme', 'dark')
    html.classList.add('theme-dark')
  } else {
    html.setAttribute('data-theme', 'light')
    html.classList.remove('theme-dark')
  }
}

// Watch for theme changes
watch(isDark, applyTheme, { immediate: true })

// Initialize theme on mount
onMounted(() => {
  applyTheme()
})
</script>

<template>
  <ModernLayout />
</template>

<style>
/* Import modern design system */
@import './assets/styles/modern-design.css';

/* Base styles */
*,
*::before,
*::after {
  box-sizing: border-box;
}

html {
  scroll-behavior: smooth;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
}

body {
  margin: 0;
  padding: 0;
  font-family: var(--font-sans);
  background-color: var(--bg-primary);
  color: var(--text-primary);
  line-height: 1.6;
  min-height: 100vh;
  transition: background-color 0.3s ease, color 0.3s ease;
}

/* Dark mode overrides - ensure dark theme is applied correctly */
html[data-theme="dark"] body {
  background-color: #0a0a0f;
  color: #f8fafc;
}

html[data-theme="dark"] {
  color-scheme: dark;
}

/* Ant Design Vue Overrides */
.ant-btn {
  border-radius: var(--radius-lg);
  font-weight: 500;
  transition: all 0.2s ease;
}

.ant-btn-primary {
  background: linear-gradient(135deg, var(--primary-500), var(--primary-600));
  border: none;
  box-shadow: 0 4px 14px rgba(99, 102, 241, 0.4);
}

.ant-btn-primary:hover {
  background: linear-gradient(135deg, var(--primary-600), var(--primary-700));
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(99, 102, 241, 0.5);
}

.ant-input,
.ant-input-affix-wrapper {
  border-radius: var(--radius-lg);
  border-color: var(--border-medium);
  background: var(--bg-elevated);
  color: var(--text-primary);
}

.ant-input:focus,
.ant-input-affix-wrapper:focus {
  border-color: var(--primary-500);
  box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.1);
}

.ant-card {
  border-radius: var(--radius-xl);
  border-color: var(--border-light);
  background: var(--bg-elevated);
}

.ant-modal-content {
  border-radius: var(--radius-2xl);
  background: var(--bg-elevated);
}

.ant-modal-header {
  border-radius: var(--radius-2xl) var(--radius-2xl) 0 0;
  background: var(--bg-elevated);
  border-bottom-color: var(--border-light);
}

.ant-modal-title {
  color: var(--text-primary);
  font-weight: 600;
}

.ant-dropdown-menu {
  border-radius: var(--radius-xl);
  background: var(--bg-elevated);
  border: 1px solid var(--border-light);
  box-shadow: var(--shadow-xl);
}

.ant-dropdown-menu-item {
  color: var(--text-secondary);
}

.ant-dropdown-menu-item:hover {
  background: var(--bg-tertiary);
  color: var(--text-primary);
}

.ant-message-notice-content {
  border-radius: var(--radius-lg);
  background: var(--bg-elevated);
  border: 1px solid var(--border-light);
  box-shadow: var(--shadow-lg);
}

/* Pagination */
.ant-pagination-item {
  border-radius: var(--radius-md);
  border-color: var(--border-light);
  background: var(--bg-elevated);
}

.ant-pagination-item-active {
  border-color: var(--primary-500);
  background: var(--primary-500);
}

.ant-pagination-item-active a {
  color: white;
}

/* Avatar */
.ant-avatar {
  border: 2px solid var(--border-light);
}

/* Tooltip */
.ant-tooltip-inner {
  border-radius: var(--radius-lg);
  background: var(--bg-elevated);
  border: 1px solid var(--border-light);
  color: var(--text-primary);
}

/* Scrollbar */
::-webkit-scrollbar {
  width: 8px;
  height: 8px;
}

::-webkit-scrollbar-track {
  background: var(--bg-secondary);
}

::-webkit-scrollbar-thumb {
  background: var(--border-strong);
  border-radius: var(--radius-full);
}

::-webkit-scrollbar-thumb:hover {
  background: var(--text-muted);
}

/* Selection */
::selection {
  background: rgba(99, 102, 241, 0.3);
  color: var(--text-primary);
}
</style>
