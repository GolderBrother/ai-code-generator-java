<template>
  <div class="code-highlight">
    <pre class="code-pre"><code :class="`language-${language}`" v-html="highlightedCode"></code></pre>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import Prism from 'prismjs'
import 'prismjs/themes/prism-tomorrow.css'

// 导入常用语言支持
import 'prismjs/components/prism-javascript'
import 'prismjs/components/prism-typescript'
import 'prismjs/components/prism-jsx'
import 'prismjs/components/prism-tsx'
import 'prismjs/components/prism-css'
import 'prismjs/components/prism-scss'
import 'prismjs/components/prism-json'
import 'prismjs/components/prism-markup' // HTML
import 'prismjs/components/prism-markdown'
import 'prismjs/components/prism-bash'

interface Props {
  code: string
  language: string
}

const props = defineProps<Props>()

// 语言映射
const languageMap: Record<string, string> = {
  js: 'javascript',
  ts: 'typescript',
  vue: 'markup', // Vue 使用 HTML 高亮
  html: 'markup',
  htm: 'markup',
  xml: 'markup',
  svg: 'markup',
  css: 'css',
  scss: 'scss',
  sass: 'scss',
  less: 'css',
  json: 'json',
  md: 'markdown',
  markdown: 'markdown',
  sh: 'bash',
  bash: 'bash',
  shell: 'bash',
}

// 获取实际的 Prism 语言
const getPrismLanguage = (lang: string): string => {
  const normalized = lang.toLowerCase()
  return languageMap[normalized] || normalized || 'markup'
}

// 高亮代码
const highlightedCode = computed(() => {
  try {
    const prismLang = getPrismLanguage(props.language)
    const grammar = Prism.languages[prismLang]
    
    if (grammar) {
      return Prism.highlight(props.code, grammar, prismLang)
    } else {
      // 如果语言不支持,返回转义的纯文本
      return escapeHtml(props.code)
    }
  } catch (error) {
    console.error('代码高亮失败:', error)
    return escapeHtml(props.code)
  }
})

// HTML 转义
const escapeHtml = (text: string): string => {
  const div = document.createElement('div')
  div.textContent = text
  return div.innerHTML
}
</script>

<style scoped>
.code-highlight {
  width: 100%;
  height: 100%;
  overflow: auto;
}

.code-pre {
  margin: 0;
  padding: 16px;
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 14px;
  line-height: 1.6;
  background: #1e1e1e;
  color: #d4d4d4;
  overflow: auto;
}

.code-pre code {
  font-family: inherit;
  background: transparent;
  padding: 0;
}

/* 滚动条样式 */
.code-highlight::-webkit-scrollbar,
.code-pre::-webkit-scrollbar {
  width: 10px;
  height: 10px;
}

.code-highlight::-webkit-scrollbar-track,
.code-pre::-webkit-scrollbar-track {
  background: #1e1e1e;
}

.code-highlight::-webkit-scrollbar-thumb,
.code-pre::-webkit-scrollbar-thumb {
  background: #424242;
  border-radius: 5px;
}

.code-highlight::-webkit-scrollbar-thumb:hover,
.code-pre::-webkit-scrollbar-thumb:hover {
  background: #4e4e4e;
}
</style>
