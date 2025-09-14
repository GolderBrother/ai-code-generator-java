<template>
  <div class="smart-code-highlighter">
    <div class="code-header" v-if="showHeader">
      <div class="code-info">
        <span class="language-badge" :class="`lang-${normalizedLanguage}`">
          {{ getLanguageDisplayName(language) }}
        </span>
        <span v-if="filename" class="filename">{{ filename }}</span>
        <span class="type-indicator" :class="`type-${detectedType}`">
          {{ getTypeDisplayName(detectedType) }}
        </span>
      </div>
      <div class="code-actions">
        <a-tooltip title="复制代码">
          <a-button type="text" size="small" @click="copyCode" :loading="copying">
            <template #icon>
              <CopyOutlined v-if="!copied" />
              <CheckOutlined v-if="copied" style="color: #52c41a" />
            </template>
          </a-button>
        </a-tooltip>
      </div>
    </div>
    
    <div class="code-content" :class="{ 'with-header': showHeader }">
      <pre 
        class="hljs smart-highlight" 
        :class="`lang-${normalizedLanguage} type-${detectedType}`"
        ref="codeRef"
      ><code v-html="enhancedHighlightedCode"></code></pre>
      
      <!-- 行数显示 -->
      <div class="line-numbers" v-if="showLineNumbers">
        <span 
          v-for="n in lineCount" 
          :key="n" 
          class="line-number"
          :class="{ 'important': isImportantLine(n) }"
        >{{ n }}</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { message } from 'ant-design-vue'
import hljs from 'highlight.js'
import { CopyOutlined, CheckOutlined } from '@ant-design/icons-vue'

interface Props {
  code: string
  language?: string
  filename?: string
  showHeader?: boolean
  showLineNumbers?: boolean
  enhanceTypes?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  showHeader: true,
  showLineNumbers: true,
  enhanceTypes: true
})

const copying = ref(false)
const copied = ref(false)
const codeRef = ref<HTMLElement>()

// 标准化语言名称
const normalizedLanguage = computed(() => {
  if (!props.language) return 'text'
  return props.language.toLowerCase().replace(/[^a-z0-9]/g, '')
})

// 检测代码类型
const detectedType = computed(() => {
  const code = props.code.toLowerCase()
  const lang = normalizedLanguage.value
  
  // 基于语言的基础类型
  if (['html', 'xml', 'svg'].includes(lang)) return 'markup'
  if (['css', 'scss', 'sass', 'less', 'stylus'].includes(lang)) return 'style'
  if (['javascript', 'typescript', 'js', 'ts'].includes(lang)) return 'script'
  if (['vue', 'svelte', 'react'].includes(lang)) return 'component'
  if (['json', 'yaml', 'yml', 'toml', 'ini'].includes(lang)) return 'config'
  if (['sql', 'mysql', 'postgresql', 'sqlite'].includes(lang)) return 'database'
  if (['dockerfile', 'docker'].includes(lang)) return 'container'
  if (['bash', 'shell', 'sh', 'zsh', 'fish'].includes(lang)) return 'shell'
  
  // 基于内容的高级检测
  if (code.includes('export default') || code.includes('import ')) return 'module'
  if (code.includes('function ') || code.includes('const ') || code.includes('let ')) return 'script'
  if (code.includes('class ') && code.includes('public ')) return 'class'
  if (code.includes('interface ') || code.includes('type ')) return 'types'
  if (code.includes('select ') || code.includes('insert ') || code.includes('update ')) return 'database'
  if (code.includes('<!doctype') || code.includes('<html')) return 'markup'
  if (code.includes('{') && code.includes('"')) return 'config'
  if (code.includes('def ') || code.includes('class ')) return 'class'
  if (code.includes('package ') || code.includes('import ')) return 'module'
  
  return 'code'
})

// 计算行数
const lineCount = computed(() => {
  return props.code.split('\n').length
})

// 检测重要行（包含关键字的行）
const isImportantLine = (lineNumber: number): boolean => {
  const lines = props.code.split('\n')
  const line = lines[lineNumber - 1]?.toLowerCase() || ''
  
  const importantKeywords = [
    'export', 'import', 'function', 'class', 'interface', 'type',
    'const', 'let', 'var', 'async', 'await', 'return',
    'if', 'else', 'for', 'while', 'switch', 'case',
    'try', 'catch', 'throw', 'new', 'delete'
  ]
  
  return importantKeywords.some(keyword => 
    line.includes(keyword + ' ') || line.includes(keyword + '(')
  )
}

// 增强的代码高亮
const enhancedHighlightedCode = computed(() => {
  let highlighted = ''
  
  // 基础高亮
  if (props.language && hljs.getLanguage(props.language)) {
    try {
      highlighted = hljs.highlight(props.code, { 
        language: props.language, 
        ignoreIllegals: true 
      }).value
    } catch (error) {
      console.warn('Code highlighting failed:', error)
      highlighted = hljs.highlightAuto(props.code).value
    }
  } else {
    highlighted = hljs.highlightAuto(props.code).value
  }
  
  if (!props.enhanceTypes) return highlighted
  
  // 类型增强处理
  highlighted = enhanceTypeHighlighting(highlighted, detectedType.value, normalizedLanguage.value)
  
  return highlighted
})

// 增强类型高亮
const enhanceTypeHighlighting = (code: string, type: string, language: string): string => {
  let enhanced = code
  
  // 根据不同类型应用特殊高亮
  switch (type) {
    case 'component':
      enhanced = enhanceComponentHighlighting(enhanced, language)
      break
    case 'types':
      enhanced = enhanceTypeDefinitions(enhanced)
      break
    case 'config':
      enhanced = enhanceConfigHighlighting(enhanced)
      break
    case 'database':
      enhanced = enhanceDatabaseHighlighting(enhanced)
      break
    case 'module':
      enhanced = enhanceModuleHighlighting(enhanced)
      break
    case 'class':
      enhanced = enhanceClassHighlighting(enhanced)
      break
  }
  
  // 通用增强
  enhanced = enhanceCommonPatterns(enhanced)
  
  return enhanced
}

// 组件高亮增强
const enhanceComponentHighlighting = (code: string, language: string): string => {
  let enhanced = code
  
  if (language === 'vue') {
    // Vue 特殊语法高亮
    enhanced = enhanced.replace(
      /(&lt;template&gt;|&lt;script.*?&gt;|&lt;style.*?&gt;)/g,
      '<span class="vue-section-tag">$1</span>'
    )
    enhanced = enhanced.replace(
      /(v-if|v-else|v-for|v-model|v-show|v-bind|v-on|@click|@input)/g,
      '<span class="vue-directive">$1</span>'
    )
  }
  
  // React JSX 增强
  enhanced = enhanced.replace(
    /(&lt;[A-Z][a-zA-Z0-9]*)/g,
    '<span class="component-tag">$1</span>'
  )
  
  return enhanced
}

// 类型定义增强
const enhanceTypeDefinitions = (code: string): string => {
  let enhanced = code
  
  // TypeScript 接口和类型
  enhanced = enhanced.replace(
    /(interface|type)\s+([A-Z][a-zA-Z0-9]*)/g,
    '<span class="hljs-keyword">$1</span> <span class="type-name">$2</span>'
  )
  
  // 泛型类型
  enhanced = enhanced.replace(
    /&lt;([A-Z][a-zA-Z0-9]*(?:\s*,\s*[A-Z][a-zA-Z0-9]*)*)&gt;/g,
    '<span class="generic-type">&lt;$1&gt;</span>'
  )
  
  return enhanced
}

// 配置文件增强
const enhanceConfigHighlighting = (code: string): string => {
  let enhanced = code
  
  // JSON 键值对增强
  enhanced = enhanced.replace(
    /"([^"]+)"(\s*:\s*)/g,
    '<span class="config-key">"$1"</span>$2'
  )
  
  // 环境变量
  enhanced = enhanced.replace(
    /([A-Z_]+)=/g,
    '<span class="env-var">$1</span>='
  )
  
  return enhanced
}

// 数据库查询增强
const enhanceDatabaseHighlighting = (code: string): string => {
  let enhanced = code
  
  // SQL 表名增强
  enhanced = enhanced.replace(
    /\b(FROM|JOIN|INTO|UPDATE)\s+([a-zA-Z_][a-zA-Z0-9_]*)/gi,
    '<span class="hljs-keyword">$1</span> <span class="table-name">$2</span>'
  )
  
  // 字段名增强
  enhanced = enhanced.replace(
    /\b(SELECT|WHERE|ORDER BY|GROUP BY)\s+([a-zA-Z_][a-zA-Z0-9_,\s]*)/gi,
    (match, keyword, fields) => {
      const highlightedFields = fields.replace(
        /\b([a-zA-Z_][a-zA-Z0-9_]*)\b/g,
        '<span class="field-name">$1</span>'
      )
      return `<span class="hljs-keyword">${keyword}</span> ${highlightedFields}`
    }
  )
  
  return enhanced
}

// 模块导入导出增强
const enhanceModuleHighlighting = (code: string): string => {
  let enhanced = code
  
  // 导入路径增强
  enhanced = enhanced.replace(
    /(from\s+['"`])([^'"`]+)(['"`])/g,
    '$1<span class="import-path">$2</span>$3'
  )
  
  // 导出名称增强
  enhanced = enhanced.replace(
    /(export\s+(?:default\s+)?(?:const|let|var|function|class)\s+)([a-zA-Z_][a-zA-Z0-9_]*)/g,
    '$1<span class="export-name">$2</span>'
  )
  
  return enhanced
}

// 类定义增强
const enhanceClassHighlighting = (code: string): string => {
  let enhanced = code
  
  // 类名增强
  enhanced = enhanced.replace(
    /(class\s+)([A-Z][a-zA-Z0-9]*)/g,
    '$1<span class="class-name">$2</span>'
  )
  
  // 方法名增强
  enhanced = enhanced.replace(
    /\b([a-zA-Z_][a-zA-Z0-9_]*)\s*\(/g,
    '<span class="method-name">$1</span>('
  )
  
  return enhanced
}

// 通用模式增强
const enhanceCommonPatterns = (code: string): string => {
  let enhanced = code
  
  // URL 和路径
  enhanced = enhanced.replace(
    /(https?:\/\/[^\s<>"']+)/g,
    '<span class="url">$1</span>'
  )
  
  // 文件路径
  enhanced = enhanced.replace(
    /(['"`])([./][^'"`]*\.[a-zA-Z0-9]+)(['"`])/g,
    '$1<span class="file-path">$2</span>$3'
  )
  
  // 版本号
  enhanced = enhanced.replace(
    /\b(\d+\.\d+\.\d+(?:-[a-zA-Z0-9.-]+)?)\b/g,
    '<span class="version">$1</span>'
  )
  
  // TODO 和 FIXME 注释
  enhanced = enhanced.replace(
    /(TODO|FIXME|NOTE|HACK|XXX)(:?\s*.*)/gi,
    '<span class="todo-comment">$1$2</span>'
  )
  
  return enhanced
}

// 获取语言显示名称
const getLanguageDisplayName = (lang?: string): string => {
  if (!lang) return 'Text'
  
  const displayNames: Record<string, string> = {
    'javascript': 'JavaScript',
    'typescript': 'TypeScript',
    'vue': 'Vue.js',
    'html': 'HTML',
    'css': 'CSS',
    'scss': 'SCSS',
    'sass': 'Sass',
    'less': 'Less',
    'json': 'JSON',
    'xml': 'XML',
    'yaml': 'YAML',
    'yml': 'YAML',
    'markdown': 'Markdown',
    'bash': 'Bash',
    'shell': 'Shell',
    'python': 'Python',
    'java': 'Java',
    'go': 'Go',
    'rust': 'Rust',
    'php': 'PHP',
    'sql': 'SQL',
    'dockerfile': 'Docker',
    'nginx': 'Nginx'
  }
  
  return displayNames[lang.toLowerCase()] || lang.toUpperCase()
}

// 获取类型显示名称
const getTypeDisplayName = (type: string): string => {
  const typeNames: Record<string, string> = {
    'markup': '标记语言',
    'style': '样式文件',
    'script': '脚本文件',
    'component': '组件文件',
    'config': '配置文件',
    'database': '数据库',
    'container': '容器配置',
    'shell': '脚本命令',
    'module': '模块文件',
    'class': '类定义',
    'types': '类型定义',
    'code': '代码文件'
  }
  
  return typeNames[type] || '代码'
}

// 复制代码
const copyCode = async () => {
  copying.value = true
  try {
    await navigator.clipboard.writeText(props.code)
    copied.value = true
    message.success('代码已复制到剪贴板')
    
    setTimeout(() => {
      copied.value = false
    }, 2000)
  } catch (error) {
    message.error('复制失败')
    console.error('Copy failed:', error)
  } finally {
    copying.value = false
  }
}
</script>

<style scoped>
.smart-code-highlighter {
  margin: 1em 0;
  border: 1px solid #e1e4e8;
  border-radius: 8px;
  overflow: hidden;
  background: #ffffff;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.code-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  background: linear-gradient(135deg, #f8f9fa 0%, #e9ecef 100%);
  border-bottom: 1px solid #e1e4e8;
  font-size: 12px;
}

.code-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.language-badge {
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

/* 语言特定的颜色 */
.lang-javascript { background: #f7df1e; color: #000; }
.lang-typescript { background: #3178c6; color: #fff; }
.lang-vue { background: #4fc08d; color: #fff; }
.lang-html { background: #e34f26; color: #fff; }
.lang-css { background: #1572b6; color: #fff; }
.lang-scss { background: #cf649a; color: #fff; }
.lang-json { background: #000000; color: #fff; }
.lang-python { background: #3776ab; color: #fff; }
.lang-java { background: #ed8b00; color: #fff; }
.lang-go { background: #00add8; color: #fff; }
.lang-rust { background: #000000; color: #fff; }
.lang-sql { background: #336791; color: #fff; }
.lang-bash, .lang-shell { background: #4eaa25; color: #fff; }

.filename {
  font-weight: 600;
  color: #24292e;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  background: rgba(255, 255, 255, 0.8);
  padding: 2px 6px;
  border-radius: 4px;
}

.type-indicator {
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 10px;
  font-weight: 500;
  background: rgba(108, 117, 125, 0.1);
  color: #6c757d;
  border: 1px solid rgba(108, 117, 125, 0.2);
}

/* 类型特定的颜色 */
.type-component { background: rgba(76, 175, 80, 0.1); color: #4caf50; border-color: rgba(76, 175, 80, 0.3); }
.type-config { background: rgba(255, 193, 7, 0.1); color: #ffc107; border-color: rgba(255, 193, 7, 0.3); }
.type-database { background: rgba(156, 39, 176, 0.1); color: #9c27b0; border-color: rgba(156, 39, 176, 0.3); }
.type-types { background: rgba(33, 150, 243, 0.1); color: #2196f3; border-color: rgba(33, 150, 243, 0.3); }
.type-module { background: rgba(255, 87, 34, 0.1); color: #ff5722; border-color: rgba(255, 87, 34, 0.3); }

.code-actions {
  display: flex;
  gap: 4px;
}

.code-content {
  background: #ffffff;
  overflow-x: auto;
  position: relative;
}

.code-content.with-header pre {
  margin: 0;
  padding: 16px 16px 16px 50px;
}

.code-content:not(.with-header) pre {
  margin: 0;
  padding: 16px 16px 16px 50px;
}

.smart-highlight {
  background: transparent !important;
  border: none;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 13px;
  line-height: 1.5;
}

.smart-highlight code {
  background: transparent !important;
  padding: 0 !important;
}

.line-numbers {
  position: absolute;
  left: 0;
  top: 0;
  padding: 16px 8px;
  background: #f8f9fa;
  border-right: 1px solid #e1e4e8;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 13px;
  line-height: 1.5;
  color: #6a737d;
  user-select: none;
  width: 40px;
  text-align: right;
}

.line-number {
  display: block;
  transition: all 0.2s ease;
}

.line-number.important {
  background: rgba(255, 193, 7, 0.1);
  color: #e65100;
  font-weight: 600;
  margin: 0 -8px;
  padding: 0 8px;
  border-radius: 2px;
}

/* 增强高亮样式 */
.smart-highlight :deep(.vue-section-tag) {
  color: #e91e63;
  font-weight: 600;
}

.smart-highlight :deep(.vue-directive) {
  color: #9c27b0;
  font-weight: 600;
}

.smart-highlight :deep(.component-tag) {
  color: #2196f3;
  font-weight: 600;
}

.smart-highlight :deep(.type-name) {
  color: #4caf50;
  font-weight: 600;
}

.smart-highlight :deep(.generic-type) {
  color: #ff9800;
  font-style: italic;
}

.smart-highlight :deep(.config-key) {
  color: #673ab7;
  font-weight: 600;
}

.smart-highlight :deep(.env-var) {
  color: #795548;
  font-weight: 600;
  text-transform: uppercase;
}

.smart-highlight :deep(.table-name) {
  color: #3f51b5;
  font-weight: 600;
}

.smart-highlight :deep(.field-name) {
  color: #009688;
  font-weight: 500;
}

.smart-highlight :deep(.import-path) {
  color: #607d8b;
  font-style: italic;
}

.smart-highlight :deep(.export-name) {
  color: #ff5722;
  font-weight: 600;
}

.smart-highlight :deep(.class-name) {
  color: #e91e63;
  font-weight: 600;
}

.smart-highlight :deep(.method-name) {
  color: #9c27b0;
  font-weight: 500;
}

.smart-highlight :deep(.url) {
  color: #2196f3;
  text-decoration: underline;
}

.smart-highlight :deep(.file-path) {
  color: #795548;
  font-style: italic;
}

.smart-highlight :deep(.version) {
  color: #4caf50;
  font-weight: 600;
  background: rgba(76, 175, 80, 0.1);
  padding: 1px 4px;
  border-radius: 3px;
}

.smart-highlight :deep(.todo-comment) {
  background: rgba(255, 193, 7, 0.2);
  color: #f57c00;
  font-weight: 600;
  padding: 1px 4px;
  border-radius: 3px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .code-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }
  
  .code-actions {
    align-self: flex-end;
  }
  
  .smart-highlight {
    font-size: 12px;
  }
}
</style>