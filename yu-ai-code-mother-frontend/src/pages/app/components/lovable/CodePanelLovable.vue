<template>
  <div class="code-panel-lovable">
    <!-- ========== 预览模式：全屏独立页面 ========== -->
    <div v-if="currentView === 'preview'" class="preview-mode">
      <!-- 正在生成时显示 -->
      <div v-if="isGenerating" class="preview-loading">
        <a-spin size="large" />
        <p>正在生成网站,请稍等...</p>
      </div>
      <!-- 有预览URL时显示iframe -->
      <div v-else-if="showPreview && previewUrl" class="preview-container">
        <iframe
          :src="previewUrl"
          class="preview-iframe"
          frameborder="0"
          @load="$emit('preview-loaded')"
        />
      </div>
      <!-- 没有预览URL时显示占位符 -->
      <div v-else class="empty-state">
        <div class="empty-icon">
          <EyeOutlined />
        </div>
        <p class="empty-text">暂无预览内容</p>
        <p class="empty-hint">开始对话以生成代码</p>
      </div>
    </div>

    <!-- ========== 代码模式：VSCode风格左右分栏 ========== -->
    <div v-else-if="currentView === 'code'" class="code-mode">
      <!-- 左侧：文件树 -->
      <div class="file-explorer" :style="{ width: explorerWidth + 'px' }">
        <!-- 文件树头部 -->
        <div class="explorer-header">
          <div class="header-title">
            <FolderOutlined class="title-icon" />
            <span>资源管理器</span>
          </div>
        </div>

        <!-- 文件树内容 -->
        <div class="explorer-content">
          <!-- 项目名称 -->
          <div class="project-root">
            <FolderOpenOutlined class="root-icon" />
            <span class="root-name">{{ projectName }}</span>
          </div>

          <!-- 文件树 -->
          <div class="file-list">
            <!-- HTML 单文件 -->
            <div
              v-if="codeGenType === 'html' && simpleCodeFile"
              class="file-item active"
            >
              <FileTextOutlined class="file-icon" />
              <span class="file-name">{{ simpleCodeFile.name || 'index.html' }}</span>
            </div>

            <!-- 多文件项目 - 使用文件树组件 -->
            <FileTree
              v-else-if="displayFiles.length > 0"
              :files="displayFiles"
              :active-file-key="activeFileKey"
              @file-click="handleFileClick"
            />

            <!-- 空状态 -->
            <div v-if="!hasFiles" class="explorer-empty">
              <CodeOutlined class="empty-icon-small" />
              <p class="empty-text-small">等待文件生成</p>
            </div>
          </div>
        </div>
      </div>

      <!-- 竖向分隔条 -->
      <div class="vertical-resizer" @mousedown="startResize" @dblclick="resetSize">
        <div class="resizer-handle"></div>
      </div>

      <!-- 右侧：代码编辑器 -->
      <div class="code-editor-area">
        <!-- 文件标签栏 -->
        <div v-if="hasFiles" class="file-tabs">
          <!-- HTML 单文件 -->
          <div
            v-if="codeGenType === 'html' && simpleCodeFile"
            class="file-tab active"
          >
            <FileTextOutlined class="tab-icon" />
            <span class="tab-name">{{ simpleCodeFile.name || 'index.html' }}</span>
          </div>

          <!-- 多文件项目 -->
          <div
            v-for="file in displayFiles"
            :key="file.id"
            class="file-tab"
            :class="{ active: activeFileKey === file.id }"
            @click="handleFileClick(file.id)"
          >
            <component :is="getFileIcon(file.name)" class="tab-icon" />
            <span class="tab-name">{{ file.name }}</span>
            <CloseOutlined class="tab-close" />
          </div>
        </div>

        <!-- 代码编辑器主体 -->
        <div class="editor-main">
          <!-- HTML 单文件 -->
          <div v-if="codeGenType === 'html' && simpleCodeFile" class="editor-container">
            <!-- 工具栏 -->
            <div class="editor-toolbar">
              <div class="file-info">
                <span class="file-path">{{ simpleCodeFile.name || 'index.html' }}</span>
                <span class="file-stats">
                  {{ getLineCount(simpleCodeFile.content) }} 行 ·
                  {{ getFileSize(simpleCodeFile.content) }}
                </span>
              </div>
              <button class="copy-btn" @click="copyCode(simpleCodeFile.content)" title="复制代码">
                <CopyOutlined />
                <span>复制</span>
              </button>
            </div>

            <!-- 代码内容 -->
            <div class="code-content">
              <CodeHighlight
                :code="simpleCodeFile.content"
                :language="simpleCodeFile.language || 'html'"
              />
            </div>
          </div>

          <!-- 多文件项目 -->
          <div v-else-if="currentFile" class="editor-container">
            <!-- 工具栏 -->
            <div class="editor-toolbar">
              <div class="file-info">
                <span class="file-path">{{ currentFile.name }}</span>
                <span class="file-stats">
                  {{ getLineCount(currentFile.content) }} 行 ·
                  {{ getFileSize(currentFile.content) }}
                </span>
              </div>
              <button class="copy-btn" @click="copyCode(currentFile.content)" title="复制代码">
                <CopyOutlined />
                <span>复制</span>
              </button>
            </div>

            <!-- 代码内容 -->
            <div class="code-content">
              <CodeHighlight :code="currentFile.content" :language="currentFile.language" />
            </div>
          </div>

          <!-- 空状态 -->
          <div v-else class="empty-state">
            <div class="empty-icon">
              <CodeOutlined />
            </div>
            <p class="empty-text">等待代码生成</p>
            <p class="empty-hint">AI 正在为你创建精彩的代码</p>
          </div>
        </div>

        <!-- 状态栏 -->
        <div v-if="hasFiles" class="status-bar">
          <div class="status-left">
            <span class="status-item">
              <BranchesOutlined class="status-icon" />
              main
            </span>
          </div>
          <div class="status-right">
            <span class="status-item" v-if="currentFile || simpleCodeFile">
              LF
            </span>
            <span class="status-item" v-if="currentFile || simpleCodeFile">
              {{ (currentFile || simpleCodeFile)?.language || 'plaintext' }}
            </span>
            <span class="status-item" v-if="currentFile || simpleCodeFile">
              UTF-8
            </span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { message } from 'ant-design-vue'
import {
  FileTextOutlined,
  CodeOutlined,
  CopyOutlined,
  FolderOutlined,
  FolderOpenOutlined,
  EyeOutlined,
  CloseOutlined,
  BranchesOutlined,
} from '@ant-design/icons-vue'
import CodeHighlight from '@/components/CodeHighlight.vue'
import FileTree from './FileTree.vue'

interface GeneratedFile {
  id: string
  name: string
  content: string
  language: string
}

interface Props {
  currentView: 'preview' | 'code'
  codeGenType?: string
  showPreview: boolean
  previewUrl?: string
  isGenerating: boolean
  simpleCodeFile?: GeneratedFile | null
  multiFiles?: GeneratedFile[]
  activeFileKey?: string
}

const props = withDefaults(defineProps<Props>(), {
  multiFiles: () => [],
})

const emit = defineEmits<{
  'preview-loaded': []
  'update:activeFileKey': [key: string]
}>()

// 监控 props 变化
watch(() => props.multiFiles, () => {
  // 文件列表变化时的处理
}, { immediate: true, deep: true })

watch(() => props.codeGenType, () => {
  // 代码类型变化时的处理
}, { immediate: true })

// ========== Mock 数据：Vue 项目文件列表 ==========
const mockFiles: any = ref([
  {
    id: '1',
    name: 'App.vue',
    language: 'vue',
    content: `<template>
  <div id="app">
    <h1>{{ title }}</h1>
    <p>{{ description }}</p>
    <button @click="handleClick">点击我</button>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const title = ref('欢迎使用 Vue 3')
const description = ref('这是一个由 AI 生成的 Vue 应用')

const handleClick = () => {
  alert('按钮被点击了！')
}
<\/script>

<style scoped>
#app {
  font-family: Avenir, Helvetica, Arial, sans-serif;
  text-align: center;
  color: #2c3e50;
  margin-top: 60px;
}

h1 {
  color: #42b983;
}

button {
  background-color: #42b983;
  color: white;
  border: none;
  padding: 10px 20px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 16px;
}

button:hover {
  background-color: #35a372;
}
<\/style>`,
  },
  {
    id: '2',
    name: 'main.js',
    language: 'javascript',
    content: `import { createApp } from 'vue'
import App from './App.vue'
import './style.css'

const app = createApp(App)

app.mount('#app')`,
  },
  {
    id: '3',
    name: 'style.css',
    language: 'css',
    content: `* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Oxygen,
    Ubuntu, Cantarell, 'Open Sans', 'Helvetica Neue', sans-serif;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  min-height: 100vh;
}

#app {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}`,
  },
  {
    id: '4',
    name: 'package.json',
    language: 'json',
    content: `{
  "name": "vue-project",
  "version": "1.0.0",
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview"
  },
  "dependencies": {
    "vue": "^3.3.4"
  },
  "devDependencies": {
    "@vitejs/plugin-vue": "^4.3.4",
    "vite": "^4.4.9"
  }
}`,
  },
  {
    id: '5',
    name: 'vite.config.js',
    language: 'javascript',
    content: `import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 3000,
    open: true
  }
})`,
  },
])

// ========== 左侧文件树宽度调节 ==========
const explorerWidth = ref(248)
const isResizing = ref(false)
const startX = ref(0)
const startWidth = ref(0)

const startResize = (e: MouseEvent) => {
  e.preventDefault()
  isResizing.value = true
  startX.value = e.clientX
  startWidth.value = explorerWidth.value

  // 设置拖拽样式
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'

  // 创建遮罩层防止iframe捕获鼠标事件
  const overlay = document.createElement('div')
  overlay.id = 'code-resize-overlay'
  overlay.style.cssText = `
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 9999;
    cursor: col-resize;
  `
  document.body.appendChild(overlay)

  const onMouseMove = (e: MouseEvent) => {
    if (!isResizing.value) return
    e.preventDefault()
    e.stopPropagation()
    const delta = e.clientX - startX.value
    const newWidth = Math.max(180, Math.min(500, startWidth.value + delta))
    explorerWidth.value = newWidth
  }

  const onMouseUp = (e?: MouseEvent) => {
    if (e) {
      e.preventDefault()
      e.stopPropagation()
    }

    isResizing.value = false
    document.body.style.cursor = ''
    document.body.style.userSelect = ''

    // 移除遮罩层
    const overlay = document.getElementById('code-resize-overlay')
    if (overlay) {
      overlay.remove()
    }

    document.removeEventListener('mousemove', onMouseMove, true)
    document.removeEventListener('mouseup', onMouseUp, true)
  }

  document.addEventListener('mousemove', onMouseMove, true)
  document.addEventListener('mouseup', onMouseUp, true)
}

const resetSize = () => {
  explorerWidth.value = 248
  message.success('已重置为默认宽度')
}

// ========== 文件处理 ==========
const activeFileId = ref('1')

// 项目名称
const projectName = computed(() => {
  if (props.codeGenType === 'html') return 'html-project'
  if (props.codeGenType === 'multi_file') return 'multi-file-project'
  if (props.codeGenType === 'vue_project') return 'vue-project'
  return 'project'
})

// 实际使用的文件列表(优先使用真实数据,否则使用mock)
const displayFiles = computed(() => {
  // HTML 单文件模式：不显示文件树，返回空数组
  // HTML 模式应该只显示 simpleCodeFile，不应该显示文件树
  if (props.codeGenType === 'html') {
    return []
  }

  // 多文件项目：使用真实的多文件数据
  if ((props.codeGenType === 'multi_file' || props.codeGenType === 'vue_project') && props.multiFiles && props.multiFiles.length > 0) {
    return props.multiFiles
  }

  // 如果没有真实数据且不是 HTML 模式,使用 mock 数据（仅用于开发测试）
  // 注意：HTML 模式不应该使用 mock 数据，应该只依赖 simpleCodeFile
  return mockFiles.value
})

// 是否有文件
const hasFiles = computed(() => {
  // HTML 单文件模式：检查是否有 simpleCodeFile
  if (props.codeGenType === 'html') {
    return !!props.simpleCodeFile
  }
  // 多文件项目模式：检查是否有文件
  if (props.codeGenType === 'multi_file' || props.codeGenType === 'vue_project') {
    return displayFiles.value.length > 0
  }
  // 其他情况（兜底）：检查是否有文件
  return displayFiles.value.length > 0
})

// 当前文件
const currentFile = computed(() => {
  // HTML 单文件
  if (props.codeGenType === 'html' && props.simpleCodeFile) {
    return props.simpleCodeFile
  }
  // 多文件项目
  if (props.activeFileKey) {
    return displayFiles.value.find((f) => f.id === props.activeFileKey)
  }
  // 默认返回第一个文件
  return displayFiles.value[0]
})

const handleFileClick = (fileId: string) => {
  emit('update:activeFileKey', fileId)
}

// 获取文件图标
const getFileIcon = (filename: string) => {
  const ext = filename.split('.').pop()?.toLowerCase()
  const iconMap: Record<string, any> = {
    vue: FileTextOutlined,
    js: CodeOutlined,
    ts: CodeOutlined,
    css: FileTextOutlined,
    json: CodeOutlined,
  }
  return iconMap[ext || ''] || FileTextOutlined
}

// 获取文件行数
const getLineCount = (content: string) => {
  return content.split('\n').length
}

// 获取文件大小
const getFileSize = (content: string) => {
  const bytes = new Blob([content]).size
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

// 复制代码
const copyCode = async (code: string) => {
  try {
    await navigator.clipboard.writeText(code)
    message.success('代码已复制到剪贴板')
  } catch (err) {
    message.error('复制失败')
  }
}
</script>

<style scoped>
.code-panel-lovable {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
}

/* ========== 预览模式：全屏独立页面 ========== */
.preview-mode {
  width: 100%;
  height: 100%;
  background: white;
}

.preview-container {
  width: 100%;
  height: 100%;
}

.preview-iframe {
  width: 100%;
  height: 100%;
  border: none;
}

.preview-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #666;
}

.preview-loading p {
  margin-top: 16px;
}

/* ========== 代码模式：VSCode风格左右分栏 ========== */
.code-mode {
  display: flex;
  height: 100%;
  background: #1e1e1e;
  color: #d4d4d4;
}

/* ========== 左侧：文件树 ========== */
.file-explorer {
  display: flex;
  flex-direction: column;
  background: #252526;
  border-right: 1px solid #3e3e42;
  overflow: hidden;
  flex-shrink: 0;
}

.explorer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 35px;
  padding: 0 12px;
  background: #252526;
  border-bottom: 1px solid #3e3e42;
}

.header-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  color: #cccccc;
  letter-spacing: 0.5px;
}

.title-icon {
  font-size: 14px;
  color: #6366f1;
}

.explorer-content {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 8px 0;
}

.project-root {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 28px;
  padding: 0 12px;
  margin-bottom: 4px;
  font-size: 13px;
  font-weight: 600;
  color: #cccccc;
  cursor: pointer;
  user-select: none;
}

.project-root:hover {
  background: #2a2d2e;
}

.root-icon {
  font-size: 16px;
  color: #6366f1;
}

.root-name {
  font-family: 'Consolas', 'Courier New', monospace;
}

.file-list {
  display: flex;
  flex-direction: column;
}

/* HTML单文件样式 */
.file-item {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 28px;
  padding: 0 12px 0 28px;
  cursor: pointer;
  transition: background 0.15s ease;
  user-select: none;
}

.file-item:hover {
  background: #2a2d2e;
}

.file-item.active {
  background: linear-gradient(
    90deg,
    rgba(99, 102, 241, 0.15) 0%,
    rgba(99, 102, 241, 0.08) 100%
  );
  color: #ffffff;
}

.file-icon {
  font-size: 16px;
  color: #cccccc;
  flex-shrink: 0;
}

.file-name {
  flex: 1;
  font-size: 13px;
  font-family: 'Consolas', 'Courier New', monospace;
  color: #cccccc;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.file-item.active .file-name {
  color: #ffffff;
}

/* 空状态样式 */
.explorer-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 32px 16px;
  color: #6a6a6a;
}

.empty-icon-small {
  font-size: 32px;
  margin-bottom: 8px;
  opacity: 0.5;
}

.empty-text-small {
  font-size: 12px;
  color: #858585;
  margin: 0;
}

/* ========== 竖向分隔条 ========== */
.vertical-resizer {
  width: 4px;
  background: #3e3e42;
  cursor: col-resize;
  position: relative;
  transition: all 0.2s ease;
  flex-shrink: 0;
}

.vertical-resizer:hover {
  width: 6px;
  background: linear-gradient(
    180deg,
    rgba(99, 102, 241, 0.3) 0%,
    rgba(99, 102, 241, 0.3) 100%
  );
  box-shadow: 0 0 8px rgba(99, 102, 241, 0.3);
}

.resizer-handle {
  position: absolute;
  top: 0;
  left: -2px;
  right: -2px;
  bottom: 0;
}

/* ========== 右侧：代码编辑器区域 ========== */
.code-editor-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #1e1e1e;
}

/* 文件标签栏 */
.file-tabs {
  display: flex;
  background: #252526;
  border-bottom: 1px solid #3e3e42;
  overflow-x: auto;
  overflow-y: hidden;
  height: 35px;
  flex-shrink: 0;
}

.file-tab {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 35px;
  padding: 0 12px;
  background: #2d2d30;
  color: #969696;
  border-right: 1px solid #3e3e42;
  font-size: 13px;
  font-family: 'Consolas', 'Courier New', monospace;
  cursor: pointer;
  transition: all 0.15s ease;
  white-space: nowrap;
  user-select: none;
  position: relative;
}

.file-tab:hover {
  background: #1e1e1e;
  color: #ffffff;
}

.file-tab.active {
  background: #1e1e1e;
  color: #ffffff;
  border-bottom: 2px solid #6366f1;
}

.tab-icon {
  font-size: 14px;
  flex-shrink: 0;
}

.tab-name {
  font-size: 13px;
}

.tab-close {
  font-size: 12px;
  opacity: 0;
  transition: opacity 0.15s ease;
}

.file-tab:hover .tab-close {
  opacity: 0.7;
}

.tab-close:hover {
  opacity: 1 !important;
}

/* 编辑器主体 */
.editor-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.editor-container {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.editor-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 32px;
  padding: 0 16px;
  background: #252526;
  border-bottom: 1px solid #3e3e42;
  flex-shrink: 0;
}

.file-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.file-path {
  font-size: 12px;
  font-family: 'Consolas', 'Courier New', monospace;
  color: #cccccc;
}

.file-stats {
  font-size: 11px;
  color: #858585;
  font-family: 'Consolas', 'Courier New', monospace;
}

.copy-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 12px;
  background: transparent;
  color: #858585;
  border: 1px solid #3e3e42;
  border-radius: 4px;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.copy-btn:hover {
  background: #2d2d30;
  color: #6366f1;
  border-color: #6366f1;
}

.code-content {
  flex: 1;
  overflow: auto;
  background: #1e1e1e;
  padding: 16px;
}

.code-pre {
  margin: 0;
  font-family: 'Consolas', 'Courier New', monospace;
  font-size: 14px;
  line-height: 1.6;
  color: #d4d4d4;
  white-space: pre-wrap;
  word-wrap: break-word;
}

.code-pre code {
  font-family: inherit;
}

/* 状态栏 */
.status-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 22px;
  padding: 0 12px;
  background: #007acc;
  font-size: 12px;
  color: #ffffff;
  flex-shrink: 0;
}

.status-left,
.status-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.status-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-family: 'Consolas', 'Courier New', monospace;
}

.status-icon {
  font-size: 14px;
}

/* 空状态 */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #6a6a6a;
}

.empty-icon {
  font-size: 64px;
  margin-bottom: 16px;
  opacity: 0.5;
}

.empty-text {
  font-size: 16px;
  font-weight: 500;
  margin-bottom: 8px;
  color: #858585;
}

.empty-hint {
  font-size: 14px;
  color: #6a6a6a;
}

/* 滚动条样式 */
.explorer-content::-webkit-scrollbar,
.file-tabs::-webkit-scrollbar,
.code-content::-webkit-scrollbar {
  width: 10px;
  height: 10px;
}

.explorer-content::-webkit-scrollbar-track,
.file-tabs::-webkit-scrollbar-track,
.code-content::-webkit-scrollbar-track {
  background: #1e1e1e;
}

.explorer-content::-webkit-scrollbar-thumb,
.file-tabs::-webkit-scrollbar-thumb,
.code-content::-webkit-scrollbar-thumb {
  background: #424242;
  border-radius: 5px;
}

.explorer-content::-webkit-scrollbar-thumb:hover,
.file-tabs::-webkit-scrollbar-thumb:hover,
.code-content::-webkit-scrollbar-thumb:hover {
  background: #4e4e4e;
}

/* 暗色主题 */
:global(.theme-dark) .preview-mode {
  background: #0f172a;
}

:global(.theme-dark) .preview-loading {
  color: #94a3b8;
}
</style>
