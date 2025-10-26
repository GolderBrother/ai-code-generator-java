<template>
  <div class="tool-message file-write-message">
    <!-- 文件头部 -->
    <div class="file-header" @click="toggleCollapse">
      <div class="header-left">
        <span class="collapse-icon" :class="{ collapsed: isCollapsed }">▼</span>
        <div class="tool-icon">✍️</div>
        <div class="tool-content">
          <span class="tool-label">{{ data.displayName }}：</span>
          <code class="file-path">{{ data.filePath }}</code>
          <span v-if="fileLanguage" class="language-tag">{{ fileLanguage }}</span>
          <span v-if="lineCount > 0" class="line-count">{{ lineCount }} 行</span>
        </div>
      </div>
      <div class="header-actions" @click.stop>
        <button
          v-if="hasContent"
          class="action-btn"
          :title="isCollapsed ? '展开' : '折叠'"
          @click="toggleCollapse"
        >
          {{ isCollapsed ? '↓' : '↑' }}
        </button>
        <button
          v-if="hasContent"
          class="action-btn"
          title="复制代码"
          @click="copyCode"
        >
          📋
        </button>
        <button
          v-if="hasContent"
          class="action-btn"
          title="全屏预览"
          @click="openFullscreen"
        >
          ⛶
        </button>
      </div>
    </div>

    <!-- 代码内容 -->
    <div v-if="hasContent && !isCollapsed" class="file-content">
      <div class="code-divider"></div>
      <CodeHighlight
        :code="fileContent"
        :language="fileLanguage"
        :show-line-numbers="true"
      />
    </div>

    <!-- 折叠时的预览 -->
    <div v-if="hasContent && isCollapsed" class="file-preview">
      <div class="preview-lines">
        <div v-for="(line, index) in previewLines" :key="index" class="preview-line">
          {{ line }}
        </div>
        <div v-if="lineCount > 3" class="preview-more">
          ... 还有 {{ lineCount - 3 }} 行
        </div>
      </div>
    </div>

    <!-- 全屏弹窗 -->
    <a-modal
      v-model:open="showFullscreen"
      :title="data.filePath"
      width="90%"
      :footer="null"
      class="code-fullscreen-modal"
    >
      <CodeHighlight
        :code="fileContent"
        :language="fileLanguage"
        :show-line-numbers="true"
      />
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { message } from 'ant-design-vue'
import CodeHighlight from '@/components/CodeHighlight.vue'

interface Props {
  data: {
    toolName: string
    displayName: string
    filePath: string
    status: string
    extraData?: string
  }
}

const props = defineProps<Props>()

// 状态
const isCollapsed = ref(true) // 默认折叠
const showFullscreen = ref(false)

// 计算属性
const hasContent = computed(() => {
  return !!props.data.extraData && props.data.extraData.trim().length > 0
})

const fileContent = computed(() => {
  return props.data.extraData || ''
})

const fileLanguage = computed(() => {
  const path = props.data.filePath || ''
  const ext = path.split('.').pop()?.toLowerCase()
  const langMap: Record<string, string> = {
    vue: 'vue',
    js: 'javascript',
    ts: 'typescript',
    jsx: 'javascript',
    tsx: 'typescript',
    css: 'css',
    scss: 'scss',
    less: 'less',
    html: 'html',
    json: 'json',
    md: 'markdown',
    py: 'python',
    java: 'java',
    go: 'go',
    rs: 'rust',
  }
  return langMap[ext || ''] || 'plaintext'
})

const lineCount = computed(() => {
  if (!hasContent.value) return 0
  return fileContent.value.split('\n').length
})

const previewLines = computed(() => {
  if (!hasContent.value) return []
  return fileContent.value.split('\n').slice(0, 3)
})

// 方法
const toggleCollapse = () => {
  if (!hasContent.value) return
  isCollapsed.value = !isCollapsed.value
}

const copyCode = async () => {
  if (!hasContent.value) return
  try {
    await navigator.clipboard.writeText(fileContent.value)
    message.success('代码已复制到剪贴板')
  } catch (error) {
    message.error('复制失败')
  }
}

const openFullscreen = () => {
  if (!hasContent.value) return
  showFullscreen.value = true
}
</script>

<style scoped>
.tool-message {
  border-radius: 8px;
  margin: 1em 0;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.file-write-message {
  background: #ffffff;
  border: 1px solid #e0e0e0;
}

/* 文件头部 */
.file-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);
  color: white;
  cursor: pointer;
  user-select: none;
  transition: background 0.2s;
}

.file-header:hover {
  background: linear-gradient(135deg, #3dd670 0%, #2ee8cc 100%);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
}

.collapse-icon {
  font-size: 12px;
  transition: transform 0.2s;
  flex-shrink: 0;
}

.collapse-icon.collapsed {
  transform: rotate(-90deg);
}

.tool-icon {
  font-size: 18px;
  flex-shrink: 0;
}

.tool-content {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  flex: 1;
  min-width: 0;
}

.tool-label {
  font-weight: 500;
  flex-shrink: 0;
}

.file-path {
  background: rgba(255, 255, 255, 0.2);
  padding: 3px 8px;
  border-radius: 4px;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 13px;
  font-weight: normal;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.language-tag {
  background: rgba(255, 255, 255, 0.3);
  padding: 2px 6px;
  border-radius: 3px;
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  flex-shrink: 0;
}

.line-count {
  background: rgba(255, 255, 255, 0.2);
  padding: 2px 6px;
  border-radius: 3px;
  font-size: 11px;
  flex-shrink: 0;
}

.header-actions {
  display: flex;
  gap: 6px;
  flex-shrink: 0;
}

.action-btn {
  background: rgba(255, 255, 255, 0.2);
  border: none;
  color: white;
  padding: 4px 8px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;
}

.action-btn:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: scale(1.05);
}

/* 代码内容 */
.file-content {
  background: #1e1e1e;
}

.code-divider {
  height: 1px;
  background: linear-gradient(90deg, #43e97b 0%, #38f9d7 100%);
}

/* 预览区域 */
.file-preview {
  padding: 12px 16px;
  background: #f5f5f5;
  border-top: 1px solid #e0e0e0;
}

.preview-lines {
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 12px;
  color: #666;
}

.preview-line {
  padding: 2px 0;
  white-space: pre-wrap;
  word-break: break-all;
}

.preview-more {
  padding: 4px 0;
  color: #999;
  font-style: italic;
}

/* 全屏弹窗 */
:deep(.code-fullscreen-modal .ant-modal-body) {
  padding: 0;
  max-height: 80vh;
  overflow: auto;
}
</style>
