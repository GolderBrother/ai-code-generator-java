<template>
  <div class="multi-file-code-block">
    <!-- 多文件代码块头部 -->
    <div class="multi-file-header">
      <div class="header-info">
        <FolderOpenOutlined class="folder-icon" />
        <span class="project-name">{{ projectName || '项目文件' }}</span>
        <span class="file-count">{{ files.length }} 个文件</span>
      </div>
      <div class="header-actions">
        <a-tooltip :title="allCollapsed ? '展开全部' : '折叠全部'">
          <a-button type="text" size="small" @click="toggleAllFiles">
            <template #icon>
              <DownOutlined v-if="allCollapsed" />
              <UpOutlined v-else />
            </template>
            {{ allCollapsed ? '展开全部' : '折叠全部' }}
          </a-button>
        </a-tooltip>
      </div>
    </div>

    <!-- 文件列表 -->
    <div class="file-list">
      <div
        v-for="(file, index) in files"
        :key="file.id || index"
        class="file-block"
        :class="{ collapsed: collapsedFiles[index] }"
      >
        <!-- 文件头部 -->
        <div class="file-header" @click="toggleFile(index)">
          <div class="file-info">
            <RightOutlined
              class="expand-icon"
              :class="{ expanded: !collapsedFiles[index] }"
            />
            <component :is="getFileIcon(file.name)" class="file-type-icon" />
            <span class="file-name">{{ file.name }}</span>
            <span v-if="file.language" class="language-tag" :data-lang="file.language.toLowerCase()">
              {{ formatLanguage(file.language) }}
            </span>
            <span class="line-count">{{ getLineCount(file.content) }} 行</span>
          </div>
          <div class="file-actions" @click.stop>
            <a-tooltip :title="collapsedFiles[index] ? '展开' : '折叠'">
              <a-button type="text" size="small" @click="toggleFile(index)">
                <template #icon>
                  <DownOutlined v-if="collapsedFiles[index]" />
                  <UpOutlined v-else />
                </template>
              </a-button>
            </a-tooltip>
            <a-tooltip title="复制代码">
              <a-button
                type="text"
                size="small"
                @click="copyFileCode(file.content, index)"
                :loading="copyingFiles[index]"
              >
                <template #icon>
                  <CopyOutlined v-if="!copiedFiles[index]" />
                  <CheckOutlined v-if="copiedFiles[index]" style="color: #52c41a" />
                </template>
              </a-button>
            </a-tooltip>
            <a-tooltip title="全屏查看">
              <a-button type="text" size="small" @click="openFullscreen(file, index)">
                <template #icon>
                  <ExpandOutlined />
                </template>
              </a-button>
            </a-tooltip>
          </div>
        </div>

        <!-- 折叠时的预览 -->
        <div v-if="collapsedFiles[index]" class="file-preview">
          <div class="preview-lines">
            <span
              v-for="(line, lineIndex) in getPreviewLines(file.content)"
              :key="lineIndex"
              class="preview-line"
            >
              {{ line }}
            </span>
            <span v-if="getLineCount(file.content) > 3" class="more-lines">
              ... 还有 {{ getLineCount(file.content) - 3 }} 行
            </span>
          </div>
        </div>

        <!-- 展开时的代码内容 -->
        <div v-else class="file-content">
          <div class="code-wrapper">
            <pre class="hljs"><code v-html="highlightCode(file.content, file.language)"></code></pre>
            <!-- 行号 -->
            <div class="line-numbers">
              <span
                v-for="n in getLineCount(file.content)"
                :key="n"
                class="line-number"
              >
                {{ n }}
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 全屏模态框 -->
    <a-modal
      v-model:open="fullscreenVisible"
      :title="fullscreenFile?.name || '代码预览'"
      width="90%"
      class="code-fullscreen-modal"
    >
      <div class="fullscreen-code-content" v-if="fullscreenFile">
        <!-- 全屏模式下的操作栏 -->
        <div class="fullscreen-actions">
          <div class="fullscreen-info">
            <span v-if="fullscreenFile.language" class="fullscreen-language-tag" :data-lang="fullscreenFile.language.toLowerCase()">
              {{ formatLanguage(fullscreenFile.language) }}
            </span>
            <span class="fullscreen-stats">{{ getLineCount(fullscreenFile.content) }} 行</span>
          </div>
          <div class="fullscreen-buttons">
            <a-tooltip title="复制代码">
              <a-button
                type="text"
                size="small"
                @click="copyFileCode(fullscreenFile.content, fullscreenFileIndex)"
                :loading="copyingFiles[fullscreenFileIndex]"
              >
                <template #icon>
                  <CopyOutlined v-if="!copiedFiles[fullscreenFileIndex]" />
                  <CheckOutlined v-if="copiedFiles[fullscreenFileIndex]" style="color: #52c41a" />
                </template>
                复制
              </a-button>
            </a-tooltip>
          </div>
        </div>
        <!-- 代码内容 -->
        <div class="fullscreen-code-wrapper">
          <pre class="hljs"><code v-html="highlightCode(fullscreenFile.content, fullscreenFile.language)"></code></pre>
          <!-- 行数显示 -->
          <div class="fullscreen-line-numbers">
            <span
              v-for="n in getLineCount(fullscreenFile.content)"
              :key="n"
              class="line-number"
            >
              {{ n }}
            </span>
          </div>
        </div>
      </div>

      <template #footer>
        <div class="fullscreen-footer">
          <div class="footer-info">
            <span v-if="fullscreenFile">
              {{ fullscreenFile.content.length }} 字符 • {{ getLineCount(fullscreenFile.content) }} 行
            </span>
          </div>
          <div class="footer-actions">
            <a-button @click="fullscreenVisible = false">关闭</a-button>
            <a-button
              type="primary"
              @click="copyFileCode(fullscreenFile?.content || '', fullscreenFileIndex)"
              :loading="copyingFiles[fullscreenFileIndex]"
            >
              <template #icon>
                <CopyOutlined v-if="!copiedFiles[fullscreenFileIndex]" />
                <CheckOutlined v-if="copiedFiles[fullscreenFileIndex]" />
              </template>
              {{ copiedFiles[fullscreenFileIndex] ? '已复制' : '复制代码' }}
            </a-button>
          </div>
        </div>
      </template>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, reactive } from 'vue'
import { message } from 'ant-design-vue'
import hljs from 'highlight.js'
import {
  FolderOpenOutlined,
  RightOutlined,
  DownOutlined,
  UpOutlined,
  CopyOutlined,
  CheckOutlined,
  ExpandOutlined,
  FileTextOutlined,
  CodeOutlined,
  FileImageOutlined,
  SettingOutlined,
} from '@ant-design/icons-vue'

interface FileData {
  id?: string
  name: string
  content: string
  language: string
}

interface Props {
  files: FileData[]
  projectName?: string
  defaultCollapsed?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  defaultCollapsed: true,
})

// 折叠状态
const collapsedFiles = reactive<Record<number, boolean>>({})
const copyingFiles = reactive<Record<number, boolean>>({})
const copiedFiles = reactive<Record<number, boolean>>({})

// 全屏相关
const fullscreenVisible = ref(false)
const fullscreenFile = ref<FileData | null>(null)
const fullscreenFileIndex = ref(0)

// 初始化折叠状态
props.files.forEach((_, index) => {
  collapsedFiles[index] = props.defaultCollapsed
  copyingFiles[index] = false
  copiedFiles[index] = false
})

// 是否全部折叠
const allCollapsed = computed(() => {
  return Object.values(collapsedFiles).every((collapsed) => collapsed)
})

// 切换单个文件
const toggleFile = (index: number) => {
  collapsedFiles[index] = !collapsedFiles[index]
}

// 切换全部文件
const toggleAllFiles = () => {
  const newState = !allCollapsed.value
  props.files.forEach((_, index) => {
    collapsedFiles[index] = newState
  })
}

// 获取文件图标
const getFileIcon = (filename: string) => {
  const ext = filename.split('.').pop()?.toLowerCase()
  const iconMap: Record<string, any> = {
    vue: FileTextOutlined,
    js: CodeOutlined,
    ts: CodeOutlined,
    jsx: CodeOutlined,
    tsx: CodeOutlined,
    css: FileTextOutlined,
    scss: FileTextOutlined,
    less: FileTextOutlined,
    json: SettingOutlined,
    html: FileTextOutlined,
    png: FileImageOutlined,
    jpg: FileImageOutlined,
    svg: FileImageOutlined,
  }
  return iconMap[ext || ''] || FileTextOutlined
}

// 格式化语言显示
const formatLanguage = (lang: string) => {
  const langMap: Record<string, string> = {
    javascript: 'JavaScript',
    typescript: 'TypeScript',
    vue: 'Vue',
    html: 'HTML',
    css: 'CSS',
    scss: 'SCSS',
    json: 'JSON',
    js: 'JavaScript',
    ts: 'TypeScript',
  }
  return langMap[lang.toLowerCase()] || lang.toUpperCase()
}

// 获取行数
const getLineCount = (content: string) => {
  return content.split('\n').length
}

// 获取预览行（前3行）
const getPreviewLines = (content: string) => {
  return content.split('\n').slice(0, 3).filter((line) => line.trim())
}

// 代码高亮
const highlightCode = (code: string, language: string) => {
  const languageAliases: Record<string, string> = {
    js: 'javascript',
    ts: 'typescript',
    jsx: 'javascript',
    tsx: 'typescript',
  }

  const actualLanguage = languageAliases[language] || language

  if (actualLanguage && hljs.getLanguage(actualLanguage)) {
    try {
      return hljs.highlight(code, {
        language: actualLanguage,
        ignoreIllegals: true,
      }).value
    } catch (error) {
      console.warn('Code highlighting failed:', error)
      return hljs.highlightAuto(code).value
    }
  } else {
    return hljs.highlightAuto(code, [
      'javascript',
      'typescript',
      'vue',
      'html',
      'css',
      'scss',
      'json',
    ]).value
  }
}

// 复制文件代码
const copyFileCode = async (content: string, index: number) => {
  copyingFiles[index] = true
  try {
    await navigator.clipboard.writeText(content)
    copiedFiles[index] = true
    message.success('代码已复制到剪贴板')

    setTimeout(() => {
      copiedFiles[index] = false
    }, 2000)
  } catch (error) {
    message.error('复制失败')
    console.error('Copy failed:', error)
  } finally {
    copyingFiles[index] = false
  }
}

// 打开全屏
const openFullscreen = (file: FileData, index: number) => {
  fullscreenFile.value = file
  fullscreenFileIndex.value = index
  fullscreenVisible.value = true
}
</script>

<style scoped>
.multi-file-code-block {
  margin: 1em 0;
  border: 1px solid #e1e4e8;
  border-radius: 8px;
  overflow: hidden;
  background: #f8f9fa;
}

/* 多文件头部 */
.multi-file-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  font-size: 14px;
}

.header-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.folder-icon {
  font-size: 18px;
}

.project-name {
  font-weight: 600;
  font-size: 15px;
}

.file-count {
  background: rgba(255, 255, 255, 0.2);
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 12px;
}

.header-actions :deep(.ant-btn) {
  color: white;
  border-color: rgba(255, 255, 255, 0.3);
}

.header-actions :deep(.ant-btn:hover) {
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(255, 255, 255, 0.5);
}

/* 文件列表 */
.file-list {
  display: flex;
  flex-direction: column;
}

.file-block {
  border-bottom: 1px solid #e1e4e8;
  background: white;
}

.file-block:last-child {
  border-bottom: none;
}

/* 文件头部 */
.file-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 16px;
  background: #fafbfc;
  cursor: pointer;
  transition: background-color 0.2s ease;
}

.file-header:hover {
  background: #f3f4f6;
}

.file-info {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
}

.expand-icon {
  font-size: 10px;
  color: #6a737d;
  transition: transform 0.2s ease;
}

.expand-icon.expanded {
  transform: rotate(90deg);
}

.file-type-icon {
  font-size: 16px;
  color: #6a737d;
}

.file-name {
  font-weight: 600;
  color: #24292e;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 13px;
}

.language-tag {
  color: white;
  padding: 2px 6px;
  border-radius: 3px;
  font-size: 10px;
  font-weight: 600;
  text-transform: uppercase;
  background: #0366d6;
}

/* 语言标签颜色 */
.language-tag[data-lang="vue"] { background: #42b883; }
.language-tag[data-lang="javascript"] { background: #f7df1e; color: #323330; }
.language-tag[data-lang="typescript"] { background: #3178c6; }
.language-tag[data-lang="html"] { background: #e34c26; }
.language-tag[data-lang="css"] { background: #1572b6; }
.language-tag[data-lang="scss"] { background: #cf649a; }
.language-tag[data-lang="json"] { background: #292929; }

.line-count {
  color: #6a737d;
  font-size: 11px;
  background: #e1e4e8;
  padding: 2px 6px;
  border-radius: 10px;
}

.file-actions {
  display: flex;
  gap: 4px;
}

/* 文件预览（折叠状态） */
.file-preview {
  padding: 12px 16px 12px 48px;
  background: #f8f9fa;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 12px;
  color: #586069;
  border-top: 1px solid #e1e4e8;
}

.preview-lines {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.preview-line {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  line-height: 1.4;
}

.more-lines {
  font-style: italic;
  color: #6a737d;
  margin-top: 4px;
  font-size: 11px;
}

/* 文件内容（展开状态） */
.file-content {
  background: #ffffff;
  border-top: 1px solid #e1e4e8;
}

.code-wrapper {
  position: relative;
  overflow-x: auto;
}

.code-wrapper pre {
  margin: 0;
  padding: 16px 16px 16px 50px;
  background: transparent !important;
  border: none;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 13px;
  line-height: 1.45;
}

.code-wrapper code {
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

/* 全屏样式 */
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
  background: #0366d6;
}

.fullscreen-language-tag[data-lang="vue"] { background: #42b883; }
.fullscreen-language-tag[data-lang="javascript"] { background: #f7df1e; color: #323330; }
.fullscreen-language-tag[data-lang="typescript"] { background: #3178c6; }
.fullscreen-language-tag[data-lang="html"] { background: #e34c26; }
.fullscreen-language-tag[data-lang="css"] { background: #1572b6; }
.fullscreen-language-tag[data-lang="scss"] { background: #cf649a; }
.fullscreen-language-tag[data-lang="json"] { background: #292929; }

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

/* 响应式设计 */
@media (max-width: 768px) {
  .multi-file-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .header-actions {
    align-self: flex-end;
  }

  .file-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .file-actions {
    align-self: flex-end;
  }

  .file-preview {
    padding-left: 16px;
  }

  .fullscreen-actions {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .fullscreen-buttons {
    align-self: flex-end;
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
