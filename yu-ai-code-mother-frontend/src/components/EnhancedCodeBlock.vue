<template>
  <div class="enhanced-code-block">
    <!-- 代码块头部 -->
    <div class="code-header" @click="toggleCollapse">
      <div class="code-info">
        <span v-if="filename" class="filename">
          <FileTextOutlined class="file-icon" />
          {{ filename }}
        </span>
        <span v-if="language" class="language-tag" :data-lang="language.toLowerCase()">{{ formatLanguage(language) }}</span>
        <span v-if="!filename && !language" class="code-label">代码</span>
        <span class="code-stats">{{ lineCount }} 行</span>
      </div>
      <div class="code-actions" @click.stop>
        <a-tooltip :title="isCollapsed ? '展开代码' : '折叠代码'">
          <a-button type="text" size="small" @click="toggleCollapse">
            <template #icon>
              <DownOutlined v-if="!isCollapsed" class="expand-icon" />
              <RightOutlined v-if="isCollapsed" class="expand-icon" />
            </template>
          </a-button>
        </a-tooltip>
        <a-tooltip title="复制代码">
          <a-button type="text" size="small" @click="copyCode" :loading="copying">
            <template #icon>
              <CopyOutlined v-if="!copied" />
              <CheckOutlined v-if="copied" style="color: #52c41a" />
            </template>
          </a-button>
        </a-tooltip>
        <a-tooltip title="全屏查看">
          <a-button type="text" size="small" @click="toggleFullscreen">
            <template #icon>
              <ExpandOutlined />
            </template>
          </a-button>
        </a-tooltip>
        <a-tooltip title="应用到项目" v-if="canApply">
          <a-button type="text" size="small" @click="applyCode">
            <template #icon>
              <PlayCircleOutlined />
            </template>
          </a-button>
        </a-tooltip>
        <a-tooltip title="查看差异" v-if="showDiff">
          <a-button type="text" size="small" @click="toggleDiff">
            <template #icon>
              <DiffOutlined />
            </template>
          </a-button>
        </a-tooltip>
      </div>
    </div>
    
    <!-- 代码内容 -->
    <div 
      class="code-content" 
      :class="{ 
        'fullscreen': isFullscreen, 
        'collapsed': isCollapsed,
        [`lang-${language}`]: language 
      }"
      v-show="!isCollapsed"
    >
      <pre class="hljs" ref="codeRef"><code v-html="highlightedCode"></code></pre>
      <!-- 行数显示 -->
      <div class="line-numbers" v-if="showLineNumbers">
        <span v-for="n in lineCount" :key="n" class="line-number">{{ n }}</span>
      </div>
    </div>

    <!-- 折叠状态下的预览 -->
    <div v-if="isCollapsed" class="code-preview">
      <div class="preview-content">
        <div class="preview-lines">
          <span v-for="(line, index) in previewLines" :key="index" class="preview-line">
            {{ line }}
          </span>
          <span v-if="lineCount > 3" class="more-lines">... 还有 {{ lineCount - 3 }} 行</span>
        </div>
        <div class="preview-actions">
          <a-tooltip title="复制完整代码">
            <a-button type="text" size="small" @click.stop="copyCode" :loading="copying">
              <template #icon>
                <CopyOutlined v-if="!copied" />
                <CheckOutlined v-if="copied" style="color: #52c41a" />
              </template>
            </a-button>
          </a-tooltip>
        </div>
      </div>
    </div>

    <!-- 差异视图 -->
    <div v-if="diffVisible && diffContent" class="diff-view">
      <div class="diff-header">
        <span>代码差异</span>
        <a-button type="text" size="small" @click="diffVisible = false">
          <template #icon>
            <CloseOutlined />
          </template>
        </a-button>
      </div>
      <pre class="diff-content" v-html="diffContent"></pre>
    </div>

    <!-- 全屏模态框 -->
    <a-modal
      v-model:open="isFullscreen"
      :title="filename || '代码预览'"
      width="90%"
      class="code-fullscreen-modal"
    >
      <div class="fullscreen-code-content">
        <!-- 全屏模式下的操作栏 -->
        <div class="fullscreen-actions">
          <div class="fullscreen-info">
            <span v-if="language" class="fullscreen-language-tag" :data-lang="language.toLowerCase()">
              {{ formatLanguage(language) }}
            </span>
            <span class="fullscreen-stats">{{ lineCount }} 行</span>
          </div>
          <div class="fullscreen-buttons">
            <a-tooltip title="复制代码">
              <a-button type="text" size="small" @click="copyCode" :loading="copying">
                <template #icon>
                  <CopyOutlined v-if="!copied" />
                  <CheckOutlined v-if="copied" style="color: #52c41a" />
                </template>
                复制
              </a-button>
            </a-tooltip>
          </div>
        </div>
        <!-- 代码内容 -->
        <div class="fullscreen-code-wrapper">
          <pre class="hljs"><code v-html="highlightedCode"></code></pre>
          <!-- 行数显示 -->
          <div class="fullscreen-line-numbers" v-if="showLineNumbers">
            <span v-for="n in lineCount" :key="n" class="line-number">{{ n }}</span>
          </div>
        </div>
      </div>
      
      <template #footer>
        <div class="fullscreen-footer">
          <div class="footer-info">
            <span>{{ props.code.length }} 字符 • {{ lineCount }} 行</span>
          </div>
          <div class="footer-actions">
            <a-button @click="isFullscreen = false">关闭</a-button>
            <a-button type="primary" @click="copyCode" :loading="copying">
              <template #icon>
                <CopyOutlined v-if="!copied" />
                <CheckOutlined v-if="copied" />
              </template>
              {{ copied ? '已复制' : '复制代码' }}
            </a-button>
          </div>
        </div>
      </template>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, nextTick } from 'vue'
import { message } from 'ant-design-vue'
import hljs from 'highlight.js'
import { 
  CopyOutlined, 
  CheckOutlined, 
  PlayCircleOutlined, 
  DiffOutlined,
  CloseOutlined,
  FileTextOutlined,
  ExpandOutlined,
  DownOutlined,
  RightOutlined
} from '@ant-design/icons-vue'

interface Props {
  code: string
  language?: string
  filename?: string
  canApply?: boolean
  showDiff?: boolean
  originalCode?: string
  showLineNumbers?: boolean
  autoCollapse?: boolean
  autoCollapseThreshold?: number
}

const props = withDefaults(defineProps<Props>(), {
  canApply: false,
  showDiff: false,
  showLineNumbers: true,
  autoCollapse: true,
  autoCollapseThreshold: 20
})

const emit = defineEmits<{
  apply: [code: string, filename?: string]
}>()

const codeRef = ref<HTMLElement>()
const copying = ref(false)
const copied = ref(false)
const diffVisible = ref(false)
const isFullscreen = ref(false)

// 初始折叠状态：如果启用自动折叠且代码行数超过阈值则折叠
const isCollapsed = ref(
  props.autoCollapse && props.code.split('\n').length > props.autoCollapseThreshold
)

// 计算行数
const lineCount = computed(() => {
  return props.code.split('\n').length
})

// 预览行（折叠时显示前3行）
const previewLines = computed(() => {
  return props.code.split('\n').slice(0, 3).filter(line => line.trim())
})

// 格式化语言显示
const formatLanguage = (lang: string) => {
  const langMap: Record<string, string> = {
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
    'md': 'Markdown',
    'bash': 'Bash',
    'shell': 'Shell',
    'sh': 'Shell',
    'python': 'Python',
    'py': 'Python',
    'java': 'Java',
    'go': 'Go',
    'rust': 'Rust',
    'php': 'PHP',
    'sql': 'SQL',
    'mysql': 'MySQL',
    'postgresql': 'PostgreSQL',
    'js': 'JavaScript',
    'ts': 'TypeScript',
    'jsx': 'React JSX',
    'tsx': 'React TSX'
  }
  return langMap[lang.toLowerCase()] || lang.toUpperCase()
}

// 增强的代码高亮
const highlightedCode = computed(() => {
  let highlighted = ''
  
  // 语言别名映射
  const languageAliases: Record<string, string> = {
    'js': 'javascript',
    'ts': 'typescript',
    'jsx': 'javascript',
    'tsx': 'typescript',
    'py': 'python',
    'sh': 'bash',
    'yml': 'yaml',
    'xml': 'xml',
    'md': 'markdown'
  }
  
  const actualLanguage = languageAliases[props.language || ''] || props.language
  
  // 基础高亮
  if (actualLanguage && hljs.getLanguage(actualLanguage)) {
    try {
      highlighted = hljs.highlight(props.code, { 
        language: actualLanguage, 
        ignoreIllegals: true 
      }).value
    } catch (error) {
      console.warn('Code highlighting failed:', error)
      highlighted = hljs.highlightAuto(props.code).value
    }
  } else {
    // 自动检测语言
    const autoResult = hljs.highlightAuto(props.code, [
      'javascript', 'typescript', 'vue', 'html', 'css', 'scss', 
      'json', 'python', 'java', 'go', 'rust', 'php', 'sql', 'bash'
    ])
    highlighted = autoResult.value
  }
  
  // 类型增强处理
  highlighted = enhanceCodeHighlighting(highlighted, actualLanguage || '')
  
  return highlighted
})

// 增强代码高亮
const enhanceCodeHighlighting = (code: string, language: string): string => {
  let enhanced = code
  const lang = language.toLowerCase()
  
  // Vue 组件特殊处理
  if (lang === 'vue') {
    enhanced = enhanced.replace(
      /(&lt;template&gt;|&lt;script.*?&gt;|&lt;style.*?&gt;)/g,
      '<span class="vue-section-tag">$1</span>'
    )
    enhanced = enhanced.replace(
      /(v-if|v-else|v-for|v-model|v-show|v-bind|v-on|@click|@input|@change)/g,
      '<span class="vue-directive">$1</span>'
    )
  }
  
  // TypeScript 类型增强
  if (['typescript', 'ts'].includes(lang)) {
    enhanced = enhanced.replace(
      /(interface|type)\s+([A-Z][a-zA-Z0-9]*)/g,
      '<span class="hljs-keyword">$1</span> <span class="type-name">$2</span>'
    )
    enhanced = enhanced.replace(
      /&lt;([A-Z][a-zA-Z0-9]*(?:\s*,\s*[A-Z][a-zA-Z0-9]*)*)&gt;/g,
      '<span class="generic-type">&lt;$1&gt;</span>'
    )
  }
  
  // JavaScript/TypeScript 模块增强
  if (['javascript', 'typescript', 'js', 'ts'].includes(lang)) {
    enhanced = enhanced.replace(
      /(from\s+['"`])([^'"`]+)(['"`])/g,
      '$1<span class="import-path">$2</span>$3'
    )
    enhanced = enhanced.replace(
      /(export\s+(?:default\s+)?(?:const|let|var|function|class)\s+)([a-zA-Z_][a-zA-Z0-9_]*)/g,
      '$1<span class="export-name">$2</span>'
    )
  }
  
  // JSON 配置增强
  if (lang === 'json') {
    enhanced = enhanced.replace(
      /"([^"]+)"(\s*:\s*)/g,
      '<span class="config-key">"$1"</span>$2'
    )
  }
  
  // SQL 增强
  if (['sql', 'mysql', 'postgresql'].includes(lang)) {
    enhanced = enhanced.replace(
      /\b(FROM|JOIN|INTO|UPDATE)\s+([a-zA-Z_][a-zA-Z0-9_]*)/gi,
      '<span class="hljs-keyword">$1</span> <span class="table-name">$2</span>'
    )
  }
  
  // 通用增强
  enhanced = enhanced.replace(
    /(TODO|FIXME|NOTE|HACK|XXX)(:?\s*.*)/gi,
    '<span class="todo-comment">$1$2</span>'
  )
  
  enhanced = enhanced.replace(
    /(https?:\/\/[^\s<>"']+)/g,
    '<span class="url-link">$1</span>'
  )
  
  enhanced = enhanced.replace(
    /\b(\d+\.\d+\.\d+(?:-[a-zA-Z0-9.-]+)?)\b/g,
    '<span class="version-number">$1</span>'
  )
  
  return enhanced
}

// 差异内容
const diffContent = computed(() => {
  if (!props.originalCode || !props.showDiff) return null
  // 这里可以集成 diff2html 或其他差异库
  // 简单实现：标记新增和删除
  const original = props.originalCode.split('\n')
  const current = props.code.split('\n')
  
  let result = ''
  const maxLines = Math.max(original.length, current.length)
  
  for (let i = 0; i < maxLines; i++) {
    const oldLine = original[i] || ''
    const newLine = current[i] || ''
    
    if (oldLine !== newLine) {
      if (oldLine) {
        result += `<span class="diff-removed">- ${oldLine}</span>\n`
      }
      if (newLine) {
        result += `<span class="diff-added">+ ${newLine}</span>\n`
      }
    } else {
      result += `  ${newLine}\n`
    }
  }
  
  return result
})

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

// 应用代码
const applyCode = () => {
  emit('apply', props.code, props.filename)
  message.success('代码已应用到项目')
}

// 切换差异视图
const toggleDiff = () => {
  diffVisible.value = !diffVisible.value
}

// 切换全屏
const toggleFullscreen = () => {
  isFullscreen.value = !isFullscreen.value
}

// 切换折叠状态
const toggleCollapse = () => {
  isCollapsed.value = !isCollapsed.value
}
</script>

<style scoped>
.enhanced-code-block {
  margin: 1em 0;
  border: 1px solid #e1e4e8;
  border-radius: 8px;
  overflow: hidden;
  background: #f8f9fa;
}

.code-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  background: #f1f3f4;
  border-bottom: 1px solid #e1e4e8;
  font-size: 12px;
  cursor: pointer;
  transition: background-color 0.2s ease;
}

.code-header:hover {
  background: #e8eaed;
}

.code-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.code-stats {
  color: #586069;
  font-size: 10px;
  background: #e1e4e8;
  padding: 2px 6px;
  border-radius: 10px;
}

.filename {
  font-weight: 600;
  color: #24292e;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  display: flex;
  align-items: center;
  gap: 4px;
}

.file-icon {
  font-size: 14px;
  color: #586069;
}

.code-label {
  font-weight: 600;
  color: #586069;
  font-size: 12px;
}

.language-tag {
  color: white;
  padding: 2px 6px;
  border-radius: 3px;
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  background: #0366d6; /* 默认颜色 */
}

/* 语言特定的标签颜色 */
.language-tag[data-lang="vue"] { background: #42b883; }
.language-tag[data-lang="javascript"] { background: #f7df1e; color: #323330; }
.language-tag[data-lang="typescript"] { background: #3178c6; }
.language-tag[data-lang="html"] { background: #e34c26; }
.language-tag[data-lang="css"] { background: #1572b6; }
.language-tag[data-lang="scss"] { background: #cf649a; }
.language-tag[data-lang="json"] { background: #292929; }
.language-tag[data-lang="python"] { background: #3776ab; }
.language-tag[data-lang="java"] { background: #ed8b00; }
.language-tag[data-lang="go"] { background: #00add8; }
.language-tag[data-lang="rust"] { background: #ce422b; }
.language-tag[data-lang="php"] { background: #777bb4; }
.language-tag[data-lang="sql"] { background: #336791; }

.code-actions {
  display: flex;
  gap: 4px;
}

.expand-icon {
  transition: transform 0.2s ease;
}

.code-content {
  background: #ffffff;
  overflow-x: auto;
  position: relative;
}

.code-content pre {
  margin: 0;
  padding: 16px 16px 16px 50px;
  background: transparent !important;
  border: none;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 13px;
  line-height: 1.45;
}

.code-content code {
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
  line-height: 1.45;
  color: #6a737d;
  user-select: none;
  width: 40px;
  text-align: right;
}

.line-number {
  display: block;
}

.fullscreen-code-content {
  display: flex;
  flex-direction: column;
  height: 70vh;
  background: #ffffff;
  border: 1px solid #e1e4e8;
  border-radius: 6px;
  overflow: hidden;
}

.fullscreen-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: #f8f9fa;
  border-bottom: 1px solid #e1e4e8;
  font-size: 12px;
}

.fullscreen-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.fullscreen-language-tag {
  color: white;
  padding: 2px 6px;
  border-radius: 3px;
  font-size: 10px;
  font-weight: 600;
  text-transform: uppercase;
  background: #0366d6; /* 默认颜色 */
}

/* 全屏模式下的语言标签颜色 */
.fullscreen-language-tag[data-lang="vue"] { background: #42b883; }
.fullscreen-language-tag[data-lang="javascript"] { background: #f7df1e; color: #323330; }
.fullscreen-language-tag[data-lang="typescript"] { background: #3178c6; }
.fullscreen-language-tag[data-lang="html"] { background: #e34c26; }
.fullscreen-language-tag[data-lang="css"] { background: #1572b6; }
.fullscreen-language-tag[data-lang="scss"] { background: #cf649a; }
.fullscreen-language-tag[data-lang="json"] { background: #292929; }
.fullscreen-language-tag[data-lang="python"] { background: #3776ab; }
.fullscreen-language-tag[data-lang="java"] { background: #ed8b00; }
.fullscreen-language-tag[data-lang="go"] { background: #00add8; }
.fullscreen-language-tag[data-lang="rust"] { background: #ce422b; }
.fullscreen-language-tag[data-lang="php"] { background: #777bb4; }
.fullscreen-language-tag[data-lang="sql"] { background: #336791; }

.fullscreen-stats {
  color: #586069;
  font-size: 11px;
  background: #e1e4e8;
  padding: 2px 6px;
  border-radius: 10px;
}

.fullscreen-buttons {
  display: flex;
  gap: 4px;
}

.fullscreen-code-wrapper {
  flex: 1;
  position: relative;
  overflow: auto;
  background: #ffffff;
}

.fullscreen-code-wrapper pre {
  margin: 0;
  padding: 20px 20px 20px 60px;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 14px;
  line-height: 1.5;
  background: transparent !important;
  border: none;
  min-height: 100%;
}

.fullscreen-code-wrapper code {
  background: transparent !important;
  padding: 0 !important;
}

.fullscreen-line-numbers {
  position: absolute;
  left: 0;
  top: 0;
  padding: 20px 12px;
  background: #f8f9fa;
  border-right: 1px solid #e1e4e8;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 14px;
  line-height: 1.5;
  color: #6a737d;
  user-select: none;
  width: 50px;
  text-align: right;
  height: 100%;
  overflow: hidden;
}

.fullscreen-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0;
}

.footer-info {
  font-size: 12px;
  color: #6a737d;
}

.footer-actions {
  display: flex;
  gap: 8px;
}

.diff-view {
  border-top: 1px solid #e1e4e8;
  background: #f8f9fa;
}

.diff-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  background: #fff3cd;
  font-size: 12px;
  font-weight: 600;
}

.diff-content {
  margin: 0;
  padding: 12px;
  background: #ffffff;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 12px;
  line-height: 1.4;
  white-space: pre-wrap;
  overflow-x: auto;
}

.diff-content :deep(.diff-added) {
  background-color: #d4edda;
  color: #155724;
  display: block;
  padding: 0 4px;
}

.diff-content :deep(.diff-removed) {
  background-color: #f8d7da;
  color: #721c24;
  display: block;
  padding: 0 4px;
}

/* 折叠预览样式 */
.code-preview {
  background: #f8f9fa;
  border-top: 1px solid #e1e4e8;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 12px;
  color: #586069;
}

.preview-content {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  padding: 12px 16px;
  gap: 12px;
}

.preview-lines {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
  min-width: 0; /* 允许文本溢出处理 */
}

.preview-actions {
  display: flex;
  gap: 4px;
  flex-shrink: 0;
  opacity: 0;
  transition: opacity 0.2s ease;
}

.code-preview:hover .preview-actions {
  opacity: 1;
}

.preview-line {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 100%;
  line-height: 1.4;
  min-height: 16px;
}

.more-lines {
  font-style: italic;
  color: #6a737d;
  margin-top: 4px;
  font-size: 11px;
}

/* 折叠状态样式 */
.enhanced-code-block.collapsed {
  border-bottom: 1px solid #e1e4e8;
}

.code-content.collapsed {
  display: none;
}

/* 代码块悬停效果 */
.enhanced-code-block:not(.collapsed):hover .code-header {
  background: #e8eaed;
}

/* 增强高亮样式 */
.code-content :deep(.vue-section-tag) {
  color: #e91e63;
  font-weight: 600;
  background: rgba(233, 30, 99, 0.1);
  padding: 1px 4px;
  border-radius: 3px;
}

.code-content :deep(.vue-directive) {
  color: #9c27b0;
  font-weight: 600;
  background: rgba(156, 39, 176, 0.1);
  padding: 1px 3px;
  border-radius: 2px;
}

.code-content :deep(.type-name) {
  color: #4caf50;
  font-weight: 600;
  text-decoration: underline;
  text-decoration-color: rgba(76, 175, 80, 0.3);
}

.code-content :deep(.generic-type) {
  color: #ff9800;
  font-style: italic;
  background: rgba(255, 152, 0, 0.1);
  padding: 1px 3px;
  border-radius: 2px;
}

.code-content :deep(.import-path) {
  color: #607d8b;
  font-style: italic;
  background: rgba(96, 125, 139, 0.1);
  padding: 1px 3px;
  border-radius: 2px;
}

.code-content :deep(.export-name) {
  color: #ff5722;
  font-weight: 600;
  background: rgba(255, 87, 34, 0.1);
  padding: 1px 4px;
  border-radius: 3px;
}

.code-content :deep(.config-key) {
  color: #673ab7;
  font-weight: 600;
}

.code-content :deep(.table-name) {
  color: #3f51b5;
  font-weight: 600;
  text-decoration: underline;
  text-decoration-color: rgba(63, 81, 181, 0.3);
}

.code-content :deep(.todo-comment) {
  background: rgba(255, 193, 7, 0.2);
  color: #f57c00;
  font-weight: 600;
  padding: 2px 6px;
  border-radius: 4px;
  border-left: 3px solid #ffc107;
}

.code-content :deep(.url-link) {
  color: #2196f3;
  text-decoration: underline;
  background: rgba(33, 150, 243, 0.1);
  padding: 1px 3px;
  border-radius: 2px;
}

.code-content :deep(.version-number) {
  color: #4caf50;
  font-weight: 600;
  background: rgba(76, 175, 80, 0.15);
  padding: 2px 6px;
  border-radius: 4px;
  border: 1px solid rgba(76, 175, 80, 0.3);
}

/* 语言特定的增强样式 */
.code-content.lang-vue :deep(.hljs-tag) {
  color: #42b883;
  font-weight: 600;
}

.code-content.lang-vue :deep(.hljs-name) {
  color: #42b883;
}

.code-content.lang-typescript :deep(.hljs-keyword) {
  color: #3178c6;
  font-weight: 600;
}

.code-content.lang-typescript :deep(.hljs-type) {
  color: #267f99;
  font-weight: 600;
}

.code-content.lang-javascript :deep(.hljs-keyword) {
  color: #f7df1e;
  background: #323330;
  padding: 1px 3px;
  border-radius: 2px;
}

.code-content.lang-json :deep(.hljs-attr) {
  color: #d73a49;
  font-weight: 600;
}

.code-content.lang-json :deep(.hljs-string) {
  color: #032f62;
}

.code-content.lang-sql :deep(.hljs-keyword) {
  color: #0000ff;
  font-weight: 600;
  text-transform: uppercase;
}

.code-content.lang-python :deep(.hljs-keyword) {
  color: #ff7b72;
  font-weight: 600;
}

.code-content.lang-java :deep(.hljs-keyword) {
  color: #cf222e;
  font-weight: 600;
}

.code-content.lang-go :deep(.hljs-keyword) {
  color: #00add8;
  font-weight: 600;
}

.code-content.lang-rust :deep(.hljs-keyword) {
  color: #dea584;
  font-weight: 600;
}

.code-content.lang-html :deep(.hljs-tag) {
  color: #e34c26;
}

.code-content.lang-css :deep(.hljs-selector-tag) {
  color: #1572b6;
  font-weight: 600;
}

.code-content.lang-scss :deep(.hljs-variable) {
  color: #c678dd;
}

/* 通用语法增强 */
.code-content :deep(.hljs-comment) {
  color: #6a737d !important;
  font-style: italic;
}

.code-content :deep(.hljs-string) {
  color: #032f62;
}

.code-content :deep(.hljs-number) {
  color: #005cc5;
  font-weight: 600;
}

.code-content :deep(.hljs-function) {
  color: #6f42c1;
  font-weight: 600;
}

.code-content :deep(.hljs-class) {
  color: #6f42c1;
  font-weight: 600;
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

  .preview-content {
    flex-direction: column;
    gap: 8px;
  }

  .preview-actions {
    align-self: flex-end;
    opacity: 1; /* 在移动设备上始终显示 */
  }

  /* 全屏模态框响应式 */
  .fullscreen-actions {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .fullscreen-buttons {
    align-self: flex-end;
  }

  .fullscreen-code-wrapper pre {
    padding: 16px 16px 16px 50px;
    font-size: 12px;
  }

  .fullscreen-line-numbers {
    padding: 16px 8px;
    font-size: 12px;
    width: 40px;
  }

    .footer-actions {
    flex-direction: column;
    gap: 4px;
  }
}

/* 全屏模态框样式 */
.code-fullscreen-modal :deep(.ant-modal-content) {
  padding: 0;
  overflow: hidden;
}

.code-fullscreen-modal :deep(.ant-modal-header) {
  padding: 16px 20px;
  border-bottom: 1px solid #e1e4e8;
  background: #fafbfc;
}

.code-fullscreen-modal :deep(.ant-modal-title) {
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 14px;
  font-weight: 600;
}

.code-fullscreen-modal :deep(.ant-modal-body) {
  padding: 0;
}

.code-fullscreen-modal :deep(.ant-modal-footer) {
  padding: 16px 20px;
  border-top: 1px solid #e1e4e8;
  background: #fafbfc;
}
</style>