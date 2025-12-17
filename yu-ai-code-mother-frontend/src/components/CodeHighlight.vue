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
// 注意：必须先导入 CSS 和 JavaScript，再导入 markup（HTML），这样才能在 HTML 中高亮内联的 CSS 和 JS
import 'prismjs/components/prism-css'
import 'prismjs/components/prism-javascript'
import 'prismjs/components/prism-typescript'
import 'prismjs/components/prism-jsx'
import 'prismjs/components/prism-tsx'
import 'prismjs/components/prism-scss'
import 'prismjs/components/prism-json'
import 'prismjs/components/prism-markup' // HTML (必须在 CSS 和 JS 之后导入)
import 'prismjs/components/prism-markdown'
import 'prismjs/components/prism-bash'

// 扩展 markup 语言以支持内联 CSS 和 JavaScript 高亮
// 这需要在所有组件加载后执行
const extendMarkupLanguage = () => {
  if (typeof Prism === 'undefined' || !Prism.languages.markup) {
    return
  }

  // 确保 CSS 和 JavaScript 语言已加载
  if (!Prism.languages.css || !Prism.languages.javascript) {
    console.warn('Prism.js: CSS 或 JavaScript 语言未加载，无法扩展 markup 语言')
    return
  }

  // 检查是否已经扩展过，避免重复扩展
  if (Prism.languages.markup.style || Prism.languages.markup.script) {
    return
  }

  try {
    // 使用 insertBefore 在 'cdata' token 之前插入新的 token
    // 如果 'cdata' 不存在，则插入到语言定义的开头
    const insertPoint = Prism.languages.markup.cdata ? 'cdata' : 'comment'

    Prism.languages.insertBefore('markup', insertPoint, {
      'style': {
        pattern: /<style[\s\S]*?>[\s\S]*?<\/style>/gi,
        inside: {
          'tag': {
            pattern: /<style[\s\S]*?>|<\/style>/gi,
            inside: Prism.languages.markup.tag?.inside || {}
          },
          rest: Prism.languages.css
        }
      },
      'script': {
        pattern: /<script[\s\S]*?>[\s\S]*?<\/script>/gi,
        inside: {
          'tag': {
            pattern: /<script[\s\S]*?>|<\/script>/gi,
            inside: Prism.languages.markup.tag?.inside || {}
          },
          rest: Prism.languages.javascript
        }
      }
    })

    console.log('✅ Prism.js: 已扩展 markup 语言以支持内联 CSS 和 JavaScript 高亮')
  } catch (error) {
    console.error('❌ Prism.js: 扩展 markup 语言失败:', error)
  }
}

// 在模块加载时执行扩展
extendMarkupLanguage()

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

// 检测代码内容类型（用于智能识别语言）
const detectContentType = (code: string): string | null => {
  const trimmed = code.trim()

  // 如果包含 HTML 标签（如 <div>, </div>, <style>, <script> 等），保持为 HTML（markup）
  // Prism.js 的 markup 组件会自动高亮 <style> 和 <script> 标签内的内容
  if (trimmed.includes('</') || trimmed.includes('/>') || /<[a-z][\s\S]*>/i.test(trimmed)) {
    return null // 保持 HTML，让 Prism.js 的 markup 处理内联 CSS/JS
  }

  // 检测是否为纯 CSS（不包含 HTML 标签）
  // CSS 特征：包含选择器（.class, #id, tag）和属性声明（property: value;）
  const cssPattern = /([.#]?[\w-]+\s*\{|@[\w-]+|:\s*[^;]+;)/g
  const cssMatches = (trimmed.match(cssPattern) || []).length

  // 检测是否为纯 JavaScript
  // JS 特征：包含关键字、函数声明、变量声明等
  const jsPattern = /(let|const|var|function|class|import|export|=>|\(\)|console\.|document\.|window\.|getElementById|addEventListener)/g
  const jsMatches = (trimmed.match(jsPattern) || []).length

  // 如果 CSS 特征更明显，返回 CSS
  if (cssMatches > 2 && cssMatches > jsMatches) {
    return 'css'
  }

  // 如果 JS 特征更明显，返回 JavaScript
  if (jsMatches > 1 && jsMatches >= cssMatches) {
    return 'javascript'
  }

  // 如果都不明显，但包含大括号和分号，可能是 CSS
  if (trimmed.includes('{') && trimmed.includes('}') && trimmed.includes(':') && !trimmed.includes('function')) {
    return 'css'
  }

  return null
}

// 获取实际的 Prism 语言
const getPrismLanguage = (lang: string, code?: string): string => {
  const normalized = lang.toLowerCase()

  // 如果语言是 HTML，尝试检测内容类型
  if (normalized === 'html' || normalized === 'markup') {
    const detected = code ? detectContentType(code) : null
    if (detected) {
      return detected
    }
  }

  return languageMap[normalized] || normalized || 'markup'
}

// 高亮代码
const highlightedCode = computed(() => {
  try {
    const prismLang = getPrismLanguage(props.language, props.code)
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
