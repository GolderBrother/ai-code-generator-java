<template>
  <div class="markdown-content" v-html="renderedMarkdown"></div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import MarkdownIt from 'markdown-it'
import hljs from 'highlight.js'

// 引入代码高亮样式
import 'highlight.js/styles/github.css'

interface Props {
  content: string
}

const props = defineProps<Props>()

// 增强 Markdown 代码高亮
const enhanceMarkdownCodeHighlighting = (code: string, language: string): string => {
  let enhanced = code
  const lang = language.toLowerCase()
  
  // Vue 组件特殊处理
  if (lang === 'vue') {
    enhanced = enhanced.replace(
      /(&lt;template&gt;|&lt;script.*?&gt;|&lt;style.*?&gt;)/g,
      '<span class="vue-section">$1</span>'
    )
    enhanced = enhanced.replace(
      /(v-if|v-else|v-for|v-model|v-show|v-bind|v-on|@\w+)/g,
      '<span class="vue-directive">$1</span>'
    )
  }
  
  // TypeScript 类型增强
  if (['typescript', 'ts'].includes(lang)) {
    enhanced = enhanced.replace(
      /(interface|type)\s+([A-Z][a-zA-Z0-9]*)/g,
      '<span class="hljs-keyword">$1</span> <span class="type-definition">$2</span>'
    )
  }
  
  // JavaScript/TypeScript 导入导出
  if (['javascript', 'typescript', 'js', 'ts'].includes(lang)) {
    enhanced = enhanced.replace(
      /(from\s+['"`])([^'"`]+)(['"`])/g,
      '$1<span class="import-path">$2</span>$3'
    )
  }
  
  // JSON 键值增强
  if (lang === 'json') {
    enhanced = enhanced.replace(
      /"([^"]+)"(\s*:\s*)/g,
      '<span class="json-key">"$1"</span>$2'
    )
  }
  
  // 通用增强
  enhanced = enhanced.replace(
    /(TODO|FIXME|NOTE)(:?\s*.*)/gi,
    '<span class="code-todo">$1$2</span>'
  )
  
  return enhanced
}

// 配置 markdown-it 实例
const md: MarkdownIt = new MarkdownIt({
  html: true,
  linkify: true,
  typographer: true,
  highlight: function (str: string, lang: string): string {
    if (lang && hljs.getLanguage(lang)) {
      try {
        let highlighted = hljs.highlight(str, { language: lang, ignoreIllegals: true }).value
        
        // 应用类型增强
        highlighted = enhanceMarkdownCodeHighlighting(highlighted, lang)
        
        return (
          `<pre class="hljs enhanced-highlight lang-${lang.toLowerCase()}"><code>` +
          highlighted +
          '</code></pre>'
        )
      } catch {
        // 忽略错误，使用默认处理
      }
    }

    return '<pre class="hljs"><code>' + md.utils.escapeHtml(str) + '</code></pre>'
  },
})

// 计算渲染后的 Markdown
const renderedMarkdown = computed(() => {
  return md.render(props.content)
})
</script>

<style scoped>
.markdown-content {
  line-height: 1.6;
  color: #333;
  word-wrap: break-word;
}

/* 全局样式，影响 v-html 内容 */
.markdown-content :deep(h1),
.markdown-content :deep(h2),
.markdown-content :deep(h3),
.markdown-content :deep(h4),
.markdown-content :deep(h5),
.markdown-content :deep(h6) {
  margin: 1.5em 0 0.5em 0;
  font-weight: 600;
  line-height: 1.25;
}

.markdown-content :deep(h1) {
  font-size: 1.5em;
  border-bottom: 1px solid #eee;
  padding-bottom: 0.3em;
}

.markdown-content :deep(h2) {
  font-size: 1.3em;
  border-bottom: 1px solid #eee;
  padding-bottom: 0.3em;
}

.markdown-content :deep(h3) {
  font-size: 1.1em;
}

.markdown-content :deep(p) {
  margin: 0.8em 0;
}

.markdown-content :deep(ul),
.markdown-content :deep(ol) {
  margin: 0.8em 0;
  padding-left: 1.5em;
}

.markdown-content :deep(li) {
  margin: 0.3em 0;
}

.markdown-content :deep(blockquote) {
  margin: 1em 0;
  padding: 0.5em 1em;
  border-left: 4px solid #ddd;
  background-color: #f9f9f9;
  color: #666;
}

.markdown-content :deep(code) {
  background-color: #f1f1f1;
  padding: 0.2em 0.4em;
  border-radius: 3px;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 0.9em;
}

.markdown-content :deep(pre) {
  background-color: #f8f8f8;
  border: 1px solid #e1e1e1;
  border-radius: 6px;
  padding: 1em;
  overflow-x: auto;
  margin: 1em 0;
}

.markdown-content :deep(pre code) {
  background-color: transparent;
  padding: 0;
  border-radius: 0;
  font-size: 0.9em;
  line-height: 1.4;
}

.markdown-content :deep(table) {
  border-collapse: collapse;
  margin: 1em 0;
  width: 100%;
}

.markdown-content :deep(table th),
.markdown-content :deep(table td) {
  border: 1px solid #ddd;
  padding: 0.5em 0.8em;
  text-align: left;
}

.markdown-content :deep(table th) {
  background-color: #f5f5f5;
  font-weight: 600;
}

.markdown-content :deep(table tr:nth-child(even)) {
  background-color: #f9f9f9;
}

.markdown-content :deep(a) {
  color: #1890ff;
  text-decoration: none;
}

.markdown-content :deep(a:hover) {
  text-decoration: underline;
}

.markdown-content :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 4px;
  margin: 0.5em 0;
}

.markdown-content :deep(hr) {
  border: none;
  border-top: 1px solid #eee;
  margin: 1.5em 0;
}

/* 代码高亮样式优化 */
.markdown-content :deep(.hljs) {
  background-color: #f8f8f8 !important;
  border-radius: 6px;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 0.9em;
  line-height: 1.4;
}

/* 特定语言的代码块样式 */
.markdown-content :deep(.hljs-keyword) {
  color: #d73a49;
  font-weight: 600;
}

.markdown-content :deep(.hljs-string) {
  color: #032f62;
}

.markdown-content :deep(.hljs-comment) {
  color: #6a737d;
  font-style: italic;
}

.markdown-content :deep(.hljs-number) {
  color: #005cc5;
}

.markdown-content :deep(.hljs-function) {
  color: #6f42c1;
}

.markdown-content :deep(.hljs-tag) {
  color: #22863a;
}

.markdown-content :deep(.hljs-attr) {
  color: #6f42c1;
}

.markdown-content :deep(.hljs-title) {
  color: #6f42c1;
  font-weight: 600;
}

/* 增强代码高亮样式 */
.markdown-content :deep(.enhanced-highlight) {
  position: relative;
}

.markdown-content :deep(.vue-section) {
  color: #e91e63;
  font-weight: 600;
  background: rgba(233, 30, 99, 0.1);
  padding: 1px 4px;
  border-radius: 3px;
}

.markdown-content :deep(.vue-directive) {
  color: #9c27b0;
  font-weight: 600;
  background: rgba(156, 39, 176, 0.1);
  padding: 1px 3px;
  border-radius: 2px;
}

.markdown-content :deep(.type-definition) {
  color: #4caf50;
  font-weight: 600;
  text-decoration: underline;
  text-decoration-color: rgba(76, 175, 80, 0.4);
}

.markdown-content :deep(.import-path) {
  color: #607d8b;
  font-style: italic;
  background: rgba(96, 125, 139, 0.1);
  padding: 1px 3px;
  border-radius: 2px;
}

.markdown-content :deep(.json-key) {
  color: #673ab7;
  font-weight: 600;
}

.markdown-content :deep(.code-todo) {
  background: rgba(255, 193, 7, 0.2);
  color: #f57c00;
  font-weight: 600;
  padding: 2px 6px;
  border-radius: 4px;
  border-left: 3px solid #ffc107;
}

/* 语言特定样式 */
.markdown-content :deep(.lang-vue .hljs-tag) {
  color: #42b883;
}

.markdown-content :deep(.lang-typescript .hljs-keyword) {
  color: #3178c6;
  font-weight: 600;
}

.markdown-content :deep(.lang-json .hljs-attr) {
  color: #d73a49;
  font-weight: 600;
}

.markdown-content :deep(.lang-sql .hljs-keyword) {
  color: #0000ff;
  font-weight: 600;
  text-transform: uppercase;
}

/* 代码块语言标识 */
.markdown-content :deep(.enhanced-highlight::before) {
  content: attr(class);
  position: absolute;
  top: 8px;
  right: 8px;
  background: rgba(0, 0, 0, 0.1);
  color: #666;
  padding: 2px 6px;
  border-radius: 3px;
  font-size: 10px;
  font-weight: 600;
  text-transform: uppercase;
  pointer-events: none;
}
</style>
