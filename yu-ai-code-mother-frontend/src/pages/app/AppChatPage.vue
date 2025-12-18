<template>
  <div id="appChatPage">
    <!-- 顶部栏 -->
    <div class="header-bar">
      <div class="header-left">
        <h1 class="app-name">{{ appInfo?.appName || '网站生成器' }}</h1>
        <a-tag v-if="appInfo?.codeGenType" color="blue" class="code-gen-type-tag">
          {{ formatCodeGenType(appInfo.codeGenType) }}
        </a-tag>
      </div>
      <div class="header-right">
        <a-button
          type="default"
          @click="openVersionDrawer(appId)"
          :disabled="!hasCodeFiles || isGenerating || !isOwner"
        >
          版本
        </a-button>
        <a-button type="default" @click="showAppDetail">
          <template #icon>
            <InfoCircleOutlined />
          </template>
          应用详情
        </a-button>
        <a-button
          type="primary"
          ghost
          @click="downloadCode(appId)"
          :loading="downloading"
          :disabled="!isOwner || !hasCodeFiles || isGenerating"
        >
          <template #icon>
            <DownloadOutlined />
          </template>
          下载代码
        </a-button>
        <a-button
          type="primary"
          @click="deployApp(appId)"
          :loading="deploying"
          :disabled="!hasCodeFiles || isGenerating || !isOwner"
        >
          <template #icon>
            <CloudUploadOutlined />
          </template>
          部署
        </a-button>
      </div>
    </div>

    <!-- 主要内容区域 -->
    <div class="main-content">
      <!-- 左侧对话区域 -->
      <div class="chat-section" :style="{ width: chatSectionWidth + 'px' }">
        <!-- 消息区域 -->
        <div class="messages-container" ref="messagesContainer">
          <!-- 内容区加载历史的覆盖层 -->
          <div v-if="loadingHistory && !historyLoaded" class="content-loading">
            <a-spin />
            <span class="loading-text">正在加载对话历史⋯</span>
          </div>
          <!-- 加载更多按钮 -->
          <div v-if="hasMoreHistory" class="load-more-container">
            <a-button type="link" @click="loadMoreHistory" :loading="loadingHistory" size="small">
              加载更多历史消息
            </a-button>
          </div>
          <div v-for="(message, index) in messages" :key="index" class="message-item">
            <div v-if="message.type === 'user'" class="user-message">
              <div class="message-wrapper">
                <div v-if="message.images && message.images.length > 0" class="message-images">
                  <a-image-preview-group>
                    <a-image v-for="img in message.images" :key="img.id" :src="img.url" />
                  </a-image-preview-group>
                </div>
                <div class="message-content">{{ message.content }}</div>
                <div class="message-footer">
                  <div class="message-time">{{ formatTime(message.createTime) }}</div>
                  <div class="message-actions">
                    <a-tooltip title="复制">
                      <a-button type="text" size="small" @click="copyMessage(message.content)">
                        <template #icon>
                          <CopyOutlined />
                        </template>
                      </a-button>
                    </a-tooltip>
                  </div>
                </div>
              </div>
              <div class="message-avatar">
                <a-avatar :src="loginUserStore.loginUser.userAvatar">
                  {{ loginUserStore.loginUser.userName?.charAt(0) || 'U' }}
                </a-avatar>
              </div>
            </div>
            <div v-else class="ai-message">
              <div class="message-avatar">
                <a-avatar :src="aiAvatar" />
              </div>
              <div class="message-wrapper">
                <div class="message-content">
                  <EnhancedMarkdownRenderer
                    v-if="message.content"
                    :content="message.content"
                    :show-summary="isLastAiMessage(index)"
                  />
                  <div v-if="message.loading" class="loading-indicator">
                    <a-spin size="small" />
                    <span>AI 正在思考...</span>
                  </div>
                </div>
                <div class="message-footer" v-if="!message.loading">
                  <div class="message-time">{{ formatTime(message.createTime) }}</div>
                  <div class="message-actions" v-if="message.content">
                    <a-tooltip title="复制">
                      <a-button type="text" size="small" @click="copyMessage(message.content)">
                        <template #icon>
                          <CopyOutlined />
                        </template>
                      </a-button>
                    </a-tooltip>
                    <a-tooltip title="重新生成">
                      <a-button
                        type="text"
                        size="small"
                        @click="handleRegenerateMessage(index)"
                        :disabled="isGenerating"
                      >
                        <template #icon>
                          <ReloadOutlined />
                        </template>
                      </a-button>
                    </a-tooltip>
                    <a-tooltip title="删除">
                      <a-button type="text" size="small" @click="deleteMessage(index)" danger>
                        <template #icon>
                          <DeleteOutlined />
                        </template>
                      </a-button>
                    </a-tooltip>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 回到底部按钮 -->
        <div class="back-to-bottom" v-if="showBackToBottom">
          <a-tooltip title="回到底部">
            <a-button
              shape="circle"
              size="large"
              @click="scrollToBottom"
              class="back-to-bottom-btn"
            >
              <template #icon>
                <DownOutlined />
              </template>
            </a-button>
          </a-tooltip>
        </div>

        <!-- 选中元素信息展示 -->
        <a-alert
          v-if="selectedElementInfo"
          class="selected-element-alert"
          type="info"
          closable
          @close="clearSelectedElement"
        >
          <template #message>
            <div class="selected-element-info">
              <div class="element-header">
                <span class="element-tag">
                  选中元素：{{ selectedElementInfo.tagName.toLowerCase() }}
                </span>
                <span v-if="selectedElementInfo.id" class="element-id">
                  #{{ selectedElementInfo.id }}
                </span>
                <span v-if="selectedElementInfo.className" class="element-class">
                  .{{ selectedElementInfo.className.split(' ').join('.') }}
                </span>
              </div>
              <div class="element-details">
                <div v-if="selectedElementInfo.textContent" class="element-item">
                  内容: {{ selectedElementInfo.textContent.substring(0, 50) }}
                  {{ selectedElementInfo.textContent.length > 50 ? '...' : '' }}
                </div>
                <div v-if="selectedElementInfo.pagePath" class="element-item">
                  页面路径: {{ selectedElementInfo.pagePath }}
                </div>
                <div class="element-item">
                  选择器:
                  <code class="element-selector-code">{{ selectedElementInfo.selector }}</code>
                </div>
              </div>
            </div>
          </template>
        </a-alert>

        <!-- 用户消息输入框 -->
        <div class="input-container">
          <!-- 图片上传组件 -->
          <ImageUploader
            ref="imageUploaderRef"
            :disabled="isGenerating || !isOwner"
            :max-count="5"
            :max-size="10"
            @change="handleImagesChange"
            @upload="handleImagesUpload"
            @analyze="handleAnalyzeImages"
          />

          <div class="input-wrapper">
            <a-tooltip v-if="!isOwner" title="无法在别人的作品下对话哦~" placement="top">
              <a-textarea
                v-model:value="userInput"
                :placeholder="getInputPlaceholder()"
                :rows="4"
                :maxlength="1000"
                @keydown="handleKeydown"
                :disabled="isGenerating || !isOwner"
                class="message-input"
              />
            </a-tooltip>
            <a-textarea
              v-else
              v-model:value="userInput"
              :placeholder="getInputPlaceholder()"
              :rows="4"
              :maxlength="1000"
              @keydown="handleKeydown"
              :disabled="isGenerating"
              class="message-input"
            />

            <!-- 输入框工具栏 -->
            <div class="input-toolbar">
              <div class="toolbar-right">
                <a-tooltip title="截图生成前端应用">
                  <a-button
                    type="text"
                    size="small"
                    class="toolbar-btn screenshot-btn"
                    @click="handleScreenshot"
                    :disabled="isGenerating || !isOwner"
                  >
                    <template #icon>
                      <ScissorOutlined />
                    </template>
                  </a-button>
                </a-tooltip>
                <a-tooltip :title="isListening ? '停止语音输入' : '语音输入'">
                  <a-button
                    type="text"
                    size="small"
                    class="toolbar-btn voice-btn"
                    @click="toggleListening"
                    :disabled="isGenerating || !isOwner"
                    :class="{ 'is-listening': isListening }"
                  >
                    <template #icon>
                      <AudioOutlined v-if="!isListening" />
                      <span v-else class="loading-icon">⏹</span>
                    </template>
                  </a-button>
                </a-tooltip>
                <a-tooltip title="添加附件">
                  <a-button
                    type="text"
                    size="small"
                    class="toolbar-btn attach-btn"
                    @click="triggerImageUpload"
                    :disabled="isGenerating || !isOwner"
                  >
                    <template #icon>
                      <PaperClipOutlined />
                    </template>
                  </a-button>
                </a-tooltip>
                <a-tooltip v-if="!isGenerating" title="发送 (Enter)">
                  <a-button
                    type="primary"
                    shape="circle"
                    class="send-btn"
                    @click="sendMessage"
                    :disabled="!isOwner || (!userInput.trim() && imageStore.getImageCount() === 0)"
                  >
                    <template #icon>
                      <SendOutlined />
                    </template>
                  </a-button>
                </a-tooltip>
                <a-tooltip v-else title="停止生成">
                  <a-button danger shape="circle" class="stop-btn" @click="stopGenerating">
                    <template #icon>
                      <PauseCircleOutlined />
                    </template>
                  </a-button>
                </a-tooltip>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 拖拽分隔线 -->
      <div
        class="resize-handle"
        @mousedown="startResize"
        @dblclick="resetSize"
      >
        <div class="resize-handle-line"></div>
      </div>

      <!-- 右侧网页展示区域 -->
      <div class="preview-section">
        <div class="preview-header">
          <h3>{{ currentView === 'preview' ? '生成后的网页展示' : '代码预览' }}</h3>
          <div class="preview-actions">
            <!-- 视图切换按钮组 -->
            <a-button-group v-if="previewUrl" style="margin-right: 12px">
              <a-button
                :type="currentView === 'preview' ? 'primary' : 'default'"
                size="small"
                @click="currentView = 'preview'"
              >
                <template #icon>
                  <EyeOutlined />
                </template>
                预览
              </a-button>
              <a-button
                :type="currentView === 'code' ? 'primary' : 'default'"
                size="small"
                @click="currentView = 'code'"
              >
                <template #icon>
                  <CodeOutlined />
                </template>
                代码
              </a-button>
            </a-button-group>
            <a-button
              v-if="isOwner && previewUrl && currentView === 'preview'"
              type="link"
              :danger="isEditMode"
              @click="toggleEditMode"
              style="padding: 0; height: auto; margin-right: 12px"
            >
              <template #icon>
                <EditOutlined />
              </template>
              {{ isEditMode ? '退出编辑' : '编辑模式' }}
            </a-button>
            <a-button v-if="previewUrl && currentView === 'preview'" type="link" @click="openInNewTab">
              <template #icon>
                <ExportOutlined />
              </template>
              新窗口打开
            </a-button>
          </div>
        </div>
        <div class="preview-content">
          <!-- 内容区加载历史的覆盖层(右侧) -->
          <div v-if="loadingHistory && !historyLoaded" class="content-loading">
            <a-spin />
            <span class="loading-text">正在准备网页预览…</span>
          </div>
          <!-- 使用CodePreviewPanel组件 -->
          <CodePreviewPanel
            v-else
            :current-view="currentView"
            :code-gen-type="appInfo?.codeGenType"
            :show-preview="!!previewUrl"
            :preview-url="previewUrl"
            :is-generating="isGenerating"
            :simple-code-file="simpleCodeFile"
            :multi-files="multiFiles"
            v-model:active-file-key="activeFileKey"
            @preview-loaded="onIframeLoad"
          />
        </div>
      </div>
    </div>

    <!-- 应用详情弹窗 -->
    <AppDetailModal
      v-model:open="appDetailVisible"
      :app="appInfo"
      :show-actions="isOwner || isAdmin"
      @edit="editApp"
      @delete="deleteApp"
    />

    <!-- 部署成功弹窗 -->
    <DeploySuccessModal
      v-model:open="deployModalVisible"
      :deploy-url="deployUrl"
      @open-site="openDeployedSite"
    />
  </div>

  <!-- 版本管理抽屉 -->
  <a-drawer v-model:open="versionDrawerVisible" title="版本管理" placement="right" width="420">
    <div style="margin-bottom: 12px; display: flex; gap: 8px">
      <a-button type="primary" @click="doPublishVersion(appId, appInfo, deployUrl)">发布当前部署为新版本</a-button>
      <a-button @click="loadVersions(appId)">刷新</a-button>
    </div>
    <a-spin :spinning="versionsLoading">
      <div v-if="versions.length === 0" style="color: #888">暂无版本</div>
      <a-timeline v-else>
        <a-timeline-item v-for="v in versions" :key="v.versionId">
          <div style="display: flex; justify-content: space-between; align-items: center; gap: 8px">
            <div>
              <div style="font-weight: 600">
                {{ v.versionName || 'v' + v.versionCode }}
                <a-tag v-if="v.stable" color="green">稳定</a-tag>
              </div>
              <div style="font-size: 12px; color: #666">{{ v.createdTime }}</div>
              <div style="font-size: 12px; color: #666" v-if="v.deployUrl">
                部署：<a :href="normalizeDeployUrl(v.deployUrl)" target="_blank">打开</a>
              </div>
            </div>
            <div>
              <a-space>
                <a-button size="small" @click="doMarkStable(appId, v.versionId)">设为稳定</a-button>
                <a-button size="small" danger @click="doRollback(appId, v.versionId)">回滚</a-button>
              </a-space>
            </div>
          </div>
        </a-timeline-item>
      </a-timeline>
    </a-spin>
  </a-drawer>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick, onUnmounted, watch, computed } from 'vue'
import { useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import { useLoginUserStore } from '@/stores/loginUser'
import { formatCodeGenType } from '@/utils/codeGenTypes'
import { getStaticPreviewUrl, API_BASE_URL } from '@/config/env'
import { VisualEditor, type ElementInfo } from '@/utils/visualEditor'
import { useImageStore, type ImageItem } from '@/stores/imageStore'
import { useSpeechRecognition } from '@/composables/useSpeechRecognition'
import { useScreenCapture } from '@/composables/useScreenCapture'

import EnhancedMarkdownRenderer from '@/components/EnhancedMarkdownRenderer.vue'
import AppDetailModal from '@/components/AppDetailModal.vue'
import DeploySuccessModal from '@/components/DeploySuccessModal.vue'
import ImageUploader from '@/components/ImageUploader.vue'
import CodePreviewPanel from './components/CodePreviewPanel.vue'
import aiAvatar from '@/assets/aiAvatar.png'

import {
  CloudUploadOutlined,
  SendOutlined,
  ExportOutlined,
  InfoCircleOutlined,
  DownloadOutlined,
  EditOutlined,
  CopyOutlined,
  ReloadOutlined,
  DeleteOutlined,
  PauseCircleOutlined,
  DownOutlined,
  PaperClipOutlined,
  ScissorOutlined,
  AudioOutlined,
  EyeOutlined,
  CodeOutlined,
} from '@ant-design/icons-vue'

// 导入composables
import { useChatMessages } from './composables/useChatMessages'
import { useCodeGeneration } from './composables/useCodeGeneration'
import { useAppInfo } from './composables/useAppInfo'
import { useAppDeployment } from './composables/useAppDeployment'
import { useVersionManagement } from './composables/useVersionManagement'

// 导入工具函数和常量
import { parseCodeByType, type GeneratedFile } from '@/utils/codeParser'
import { loadProjectFiles as loadProjectFilesUtil, shouldLoadFiles } from '@/utils/fileLoader'
import {
  DEFAULT_CHAT_WIDTH,
  MIN_CHAT_WIDTH,
  MAX_CHAT_WIDTH_OFFSET,
  TIME_FORMAT_OPTIONS,
  SCROLL_THRESHOLD,
  PREVIEW_UPDATE_DELAY,
} from '@/constants'

const route = useRoute()
const loginUserStore = useLoginUserStore()
const imageStore = useImageStore()

// 使用composables
const {
  messages,
  userInput,
  messagesContainer,
  loadingHistory,
  hasMoreHistory,
  historyLoaded,
  loadChatHistory,
  scrollToBottom,
  addUserMessage,
  addAiMessagePlaceholder,
  updateAiMessage,
  deleteMessage: deleteChatMessage,
  regenerateMessage,
} = useChatMessages()

const {
  isGenerating,
  generateCode,
  stopGenerating: stopCodeGeneration,
} = useCodeGeneration()

const {
  appInfo,
  appId,
  appDetailVisible,
  isOwner,
  isAdmin,
  fetchAppInfo,
  showAppDetail,
  editApp,
  deleteApp,
} = useAppInfo()

const {
  deploying,
  deployModalVisible,
  deployUrl,
  downloading,
  deployApp: deployApplication,
  downloadCode: downloadAppCode,
  openDeployedSite,
  normalizeDeployUrl,
} = useAppDeployment()

const {
  versionDrawerVisible,
  versions,
  versionsLoading,
  openVersionDrawer,
  loadVersions,
  doPublishVersion,
  doMarkStable,
  doRollback,
} = useVersionManagement()

// 预览相关
const previewUrl = ref('')
const previewReady = ref(false)
const currentView = ref<'preview' | 'code'>('preview')
const showBackToBottom = ref(false)

// 文件数据
const simpleCodeFile = ref<GeneratedFile | null>(null)
const multiFiles = ref<GeneratedFile[]>([])
const activeFileKey = ref('')

// 判断是否有代码文件（用于控制按钮状态）
const hasCodeFiles = computed(() => {
  const codeGenType = appInfo.value?.codeGenType
  if (!codeGenType) return false

  // HTML 模式：检查是否有 simpleCodeFile
  if (codeGenType === 'html') {
    return !!simpleCodeFile.value && !!simpleCodeFile.value.content
  }

  // 多文件模式：检查是否有文件
  if (codeGenType === 'multi_file' || codeGenType === 'vue_project') {
    return multiFiles.value.length > 0 && multiFiles.value.some(f => f.content)
  }

  return false
})

// 加载项目文件列表
const loadProjectFiles = async () => {
  if (!appId.value) return

  const files = await loadProjectFilesUtil(appId.value)
  if (files.length > 0) {
    multiFiles.value = files
    // 默认选中第一个文件
    activeFileKey.value = files[0].id
  }
}

// 拖拽调整宽度相关
const chatSectionWidth = ref(DEFAULT_CHAT_WIDTH)
const isResizing = ref(false)
const startX = ref(0)
const startWidth = ref(0)

// 可视化编辑相关
const isEditMode = ref(false)
const selectedElementInfo = ref<ElementInfo | null>(null)
const visualEditor = new VisualEditor({
  onElementSelected: (elementInfo: ElementInfo) => {
    selectedElementInfo.value = elementInfo
  },
})

// 图片上传相关
const imageUploaderRef = ref<InstanceType<typeof ImageUploader>>()
const { isListening, transcript, toggle: toggleListening } = useSpeechRecognition()
watch(transcript, (val) => {
  if (val) {
    userInput.value += val
  }
})

const { capture } = useScreenCapture()
const handleScreenshot = async () => {
  const res = await capture()
  if ((res as any)?.url) {
    message.success('已添加一张屏幕截图')
  } else {
    message.info('请使用系统截图工具(如 Command+Shift+4)截图,然后在此处粘贴即可')
  }
}

// 加载更多历史消息
const loadMoreHistory = async () => {
  await loadChatHistory(appId.value, appInfo.value?.codeGenType, true)
}

// 从URL参数加载图片ID
const loadImagesFromIds = async (imageIdsParam: string) => {
  try {
    const imageIds = imageIdsParam.split(',').map(id => parseInt(id.trim())).filter(id => !isNaN(id))
    console.log('从URL参数加载图片:', imageIds)

    // TODO: 这里需要根据imageIds获取图片信息并添加到imageStore
    // 目前图片已经上传到服务器，可以通过API获取图片列表
    // 暂时先记录，后续需要实现图片信息获取接口

    if (imageIds.length > 0) {
      // 可以调用后端接口 /app/images/{appId} 获取应用的图片列表
      // 或者直接使用imageIds构建图片对象
      message.info(`已加载 ${imageIds.length} 张图片`)
    }
  } catch (error) {
    console.error('加载图片失败:', error)
  }
}

// 初始化应用
const initializeApp = async () => {
  const id = route.params.id as string
  const info = await fetchAppInfo(id)
  if (info) {
    // 加载对话历史
    await loadChatHistory(appId.value, appInfo.value?.codeGenType)

    // 如果有对话记录,尝试恢复代码数据
    if (messages.value.length > 0 && info.codeGenType) {
      // 从最后一条 AI 消息中恢复代码数据
      const lastAiMessage = [...messages.value].reverse().find(msg => msg.type === 'ai' && msg.rawContent)
      if (lastAiMessage && lastAiMessage.rawContent) {
        const parsed = parseCodeByType(lastAiMessage.rawContent, info.codeGenType)
        if (parsed.simpleFile) {
          simpleCodeFile.value = parsed.simpleFile
        }
        if (parsed.multiFiles && parsed.multiFiles.length > 0) {
          multiFiles.value = parsed.multiFiles
          activeFileKey.value = parsed.multiFiles[0].id
        }
      }

      // 尝试展示对应的网站
      updatePreview()
      await nextTick()
      scrollToBottom()
    }

    // 如果需要加载文件列表（多文件项目从后端加载）
    if (info.codeGenType && shouldLoadFiles(info.codeGenType)) {
      await loadProjectFiles()
    }

    // 检查URL参数是否需要自动发送消息（从HomePage跳转过来）
    const autoSend = route.query.autoSend as string
    const imageIdsParam = route.query.imageIds as string

    // 如果URL中有autoSend标记且有初始提示词
    if (
      autoSend === '1' &&
      info.initPrompt &&
      isOwner.value &&
      messages.value.length === 0 &&
      historyLoaded.value
    ) {
      console.log('自动发送初始消息 (带图片)', imageIdsParam)
      // 如果有图片ID，需要先加载图片到imageStore
      if (imageIdsParam) {
        await loadImagesFromIds(imageIdsParam)
      }
      await sendInitialMessage(info.initPrompt)
    }
    // 否则检查是否需要自动发送初始提示词（原逻辑）
    else if (
      info.initPrompt &&
      isOwner.value &&
      messages.value.length === 0 &&
      historyLoaded.value &&
      !autoSend  // 没有autoSend标记时才执行原逻辑
    ) {
      await sendInitialMessage(info.initPrompt)
    }
  }
}

// 发送初始消息
const sendInitialMessage = async (prompt: string, imageIds: number[] = []) => {
  addUserMessage(prompt)
  const aiMessageIndex = addAiMessagePlaceholder()
  isGenerating.value = true
  await startGeneration(prompt, imageIds, aiMessageIndex)
}

// 处理键盘事件
const handleKeydown = (event: KeyboardEvent) => {
  if (event.key === 'Enter') {
    if (event.shiftKey) {
      return
    }
    event.preventDefault()
    sendMessage()
  }
}

// 发送消息
const sendMessage = async () => {
  const hasText = userInput.value.trim()
  const hasImages = imageStore.getImageCount() > 0

  if (!hasText && !hasImages) {
    return
  }

  if (isGenerating.value) {
    return
  }

  if (imageStore.hasUploadingImages()) {
    message.warning('请等待图片上传完成后再发送')
    return
  }

  let messageText = userInput.value.trim() || ''

  // 如果有选中的元素,将元素信息添加到提示词中
  if (selectedElementInfo.value) {
    let elementContext = `\n\n选中元素信息：`
    if (selectedElementInfo.value.pagePath) {
      elementContext += `\n- 页面路径: ${selectedElementInfo.value.pagePath}`
    }
    elementContext += `\n- 标签: ${selectedElementInfo.value.tagName.toLowerCase()}\n- 选择器: ${selectedElementInfo.value.selector}`
    if (selectedElementInfo.value.textContent) {
      elementContext += `\n- 当前内容: ${selectedElementInfo.value.textContent.substring(0, 100)}`
    }
    messageText += elementContext
  }

  // 如果有图片,添加图片信息到提示词
  const uploadedImages = imageStore.getUploadedImages()
  if (uploadedImages.length > 0) {
    if (messageText) {
      messageText += '\n\n'
    }
    messageText += `[用户上传了 ${uploadedImages.length} 张图片,请根据图片内容生成相应的网站代码]`
  }

  // 保存原始输入内容
  const originalText = userInput.value.trim()

  // 构建显示用的消息内容
  let displayMessage = hasText ? originalText : '[发送了图片]'
  if (selectedElementInfo.value) {
    let elementContext = `\n\n选中元素信息：`
    if (selectedElementInfo.value.pagePath) {
      elementContext += `\n- 页面路径: ${selectedElementInfo.value.pagePath}`
    }
    elementContext += `\n- 标签: ${selectedElementInfo.value.tagName.toLowerCase()}\n- 选择器: ${selectedElementInfo.value.selector}`
    if (selectedElementInfo.value.textContent) {
      elementContext += `\n- 当前内容: ${selectedElementInfo.value.textContent.substring(0, 100)}`
    }
    displayMessage += elementContext
  }

  // 确保图片使用COS URLs（而不是blob URLs）
  const imagesWithCosUrls = uploadedImages.map(img => ({
    ...img,
    id: String(img.serverId || img.id), // 使用服务器ID
    url: img.cosUrl || img.url, // 优先使用COS URL
  }))

  // 添加用户消息
  addUserMessage(displayMessage, imagesWithCosUrls)

  // 发送消息后,清除选中元素并退出编辑模式
  if (selectedElementInfo.value) {
    clearSelectedElement()
    if (isEditMode.value) {
      toggleEditMode()
    }
  }

  // 清空输入框和图片（在添加消息后立即清空，让用户看到消息已发送）
  // 使用 nextTick 确保 Vue 响应式更新完成后再清空
  await nextTick()
  userInput.value = ''
  imageUploaderRef.value?.clearImages()
  imageStore.clearImages()

  // 添加AI消息占位符
  const aiMessageIndex = addAiMessagePlaceholder()
  isGenerating.value = true

  try {
    await startGeneration(messageText, uploadedImages, aiMessageIndex)
  } catch (error) {
    // 如果发送失败，恢复输入框内容
    userInput.value = originalText
    // 移除失败的AI消息占位符
    if (messages.value[aiMessageIndex] && messages.value[aiMessageIndex].loading) {
      messages.value.splice(aiMessageIndex, 1)
    }
    isGenerating.value = false
    throw error
  }
}

// 注意：代码解析函数已移至 utils/codeParser.ts

// 开始生成
const startGeneration = async (userMessage: string, images: ImageItem[], aiMessageIndex: number) => {
  // 使用requestAnimationFrame节流滚动
  let scrollPending = false
  const throttledScroll = () => {
    if (!scrollPending) {
      scrollPending = true
      requestAnimationFrame(() => {
        scrollToBottom()
        scrollPending = false
      })
    }
  }

  await generateCode(
    appId.value,
    userMessage,
    images,
    aiMessageIndex,
    // onChunk - 实时更新内容
    (content: string) => {
      updateAiMessage(aiMessageIndex, content, true)

      // 实时解析代码（用于HTML模式，确保代码预览能及时显示）
      const codeGenType = appInfo.value?.codeGenType
      if (codeGenType === 'html') {
        const parsed = parseCodeByType(content, codeGenType)
        if (parsed.simpleFile && parsed.simpleFile.content) {
          simpleCodeFile.value = parsed.simpleFile
        }
      }

      throttledScroll()
    },
    // onComplete
    async () => {
      const message = messages.value[aiMessageIndex]
      const content = message.content
      updateAiMessage(aiMessageIndex, content, false)

      // 解析生成的代码文件（使用原始内容，确保包含代码块）
      const codeGenType = appInfo.value?.codeGenType

      if (codeGenType) {
        // 使用 rawContent（如果存在）或 content 来解析代码
        const rawContent = message.rawContent || content
        const parsed = parseCodeByType(rawContent, codeGenType)
        if (parsed.simpleFile) {
          simpleCodeFile.value = parsed.simpleFile
        }
        if (parsed.multiFiles && parsed.multiFiles.length > 0) {
          multiFiles.value = parsed.multiFiles
          activeFileKey.value = parsed.multiFiles[0].id
        }
      }

      // 延迟更新预览,确保后端已完成处理
      setTimeout(async () => {
        await fetchAppInfo(appId.value!)
        updatePreview()
        // 如果需要加载文件列表
        if (codeGenType && shouldLoadFiles(codeGenType)) {
          await loadProjectFiles()
        }
      }, PREVIEW_UPDATE_DELAY)
    },
    // onError
    (error: unknown) => {
      console.error('生成代码失败:', error)
      updateAiMessage(aiMessageIndex, '抱歉,生成过程中出现了错误,请重试。', false)
      message.error('生成失败,请重试')
      isGenerating.value = false
    }
  )
}

// 停止生成
const stopGenerating = () => {
  stopCodeGeneration((index: number) => {
    if (messages.value[index]) {
      messages.value[index].loading = false
      if (!messages.value[index].content) {
        messages.value[index].content = '(已停止)'
      } else {
        messages.value[index].content += '\n(已停止)'
      }
    }
  })
}

// 更新预览
const updatePreview = () => {
  if (appId.value) {
    const codeGenType = appInfo.value?.codeGenType || 'HTML'
    const newPreviewUrl = getStaticPreviewUrl(codeGenType, String(appId.value))
    previewUrl.value = newPreviewUrl
    previewReady.value = true
  }
}

// 在新窗口打开预览
const openInNewTab = () => {
  if (previewUrl.value) {
    window.open(previewUrl.value, '_blank')
  }
}

// iframe加载完成
const onIframeLoad = () => {
  previewReady.value = true
  // 使用 nextTick 确保 DOM 已更新
  nextTick(() => {
    const iframe = document.querySelector('.preview-iframe') as HTMLIFrameElement
    if (iframe) {
      visualEditor.init(iframe)
      visualEditor.onIframeLoad()
    }
  })
}

// 可视化编辑相关函数
const toggleEditMode = () => {
  const iframe = document.querySelector('.preview-iframe') as HTMLIFrameElement
  if (!iframe) {
    message.warning('请等待页面加载完成')
    return
  }
  if (!previewReady.value) {
    message.warning('请等待页面加载完成')
    return
  }
  const newEditMode = visualEditor.toggleEditMode()
  isEditMode.value = newEditMode
}

const clearSelectedElement = () => {
  selectedElementInfo.value = null
  visualEditor.clearSelection()
}

// 拖拽调整宽度相关函数
const startResize = (e: MouseEvent) => {
  e.preventDefault()
  isResizing.value = true
  startX.value = e.clientX
  startWidth.value = chatSectionWidth.value

  // 设置拖拽样式
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'

  // 创建遮罩层防止iframe捕获鼠标事件
  const overlay = document.createElement('div')
  overlay.id = 'resize-overlay'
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

  // 在document上监听事件
  document.addEventListener('mousemove', handleResize, true)
  document.addEventListener('mouseup', stopResize, true)
}

const handleResize = (e: MouseEvent) => {
  if (!isResizing.value) return
  e.preventDefault()
  e.stopPropagation()

  const deltaX = e.clientX - startX.value
  const newWidth = startWidth.value + deltaX

  // 限制最小和最大宽度
  const maxWidth = window.innerWidth - MAX_CHAT_WIDTH_OFFSET
  chatSectionWidth.value = Math.max(MIN_CHAT_WIDTH, Math.min(newWidth, maxWidth))
}

const stopResize = (e?: MouseEvent) => {
  if (e) {
    e.preventDefault()
    e.stopPropagation()
  }

  isResizing.value = false
  document.body.style.cursor = ''
  document.body.style.userSelect = ''

  // 移除遮罩层
  const overlay = document.getElementById('resize-overlay')
  if (overlay) {
    overlay.remove()
  }

  // 移除事件监听
  document.removeEventListener('mousemove', handleResize, true)
  document.removeEventListener('mouseup', stopResize, true)
}

const resetSize = () => {
  chatSectionWidth.value = DEFAULT_CHAT_WIDTH
  message.success('已重置为默认宽度')
}

const getInputPlaceholder = () => {
  if (selectedElementInfo.value) {
    return `正在编辑 ${selectedElementInfo.value.tagName.toLowerCase()} 元素,描述您想要的修改...`
  }
  if (imageStore.getImageCount() > 0) {
    return '请描述您想要基于这些图片生成的网站功能...'
  }
  return '请描述你想生成的网站,越详细效果越好哦。支持上传图片或 Ctrl+V 粘贴图片'
}

// 处理图片变化
const handleImagesChange = () => {
  // 图片列表已经在ImageUploader组件内部管理
}

// 处理图片上传
const handleImagesUpload = async (newImages: ImageItem[]) => {
  imageStore.addImages(newImages)
  for (const image of newImages) {
    try {
      imageStore.updateImageStatus(image.id, 'uploading', 0)
      await uploadImageToServer(image)
    } catch (error) {
      console.error('图片上传失败:', error)
      imageStore.updateImageStatus(image.id, 'error')
      message.error(`图片 ${image.name} 上传失败`)
    }
  }
}

// 触发图片上传
const triggerImageUpload = () => {
  imageUploaderRef.value?.triggerFileSelect()
}

// 处理图片分析
const handleAnalyzeImages = (images: ImageItem[]) => {
  if (images.length > 0) {
    userInput.value = '请分析这些图片的内容,并根据图片生成相应的网站代码。'
    sendMessage()
  }
}

// 上传图片到服务器
const uploadImageToServer = async (image: ImageItem) => {
  const formData = new FormData()
  formData.append('file', image.file)
  formData.append('appId', String(appId.value))

  try {
    const response = await fetch(`${API_BASE_URL}/app/upload/image`, {
      method: 'POST',
      body: formData,
      credentials: 'include',
    })

    if (!response.ok) {
      throw new Error(`上传失败: ${response.status}`)
    }

    const result = await response.json()
    if (result.code === 0 && result.data) {
      const { id: serverId, url: cosUrl } = result.data
      // 更新图片为COS URL
      imageStore.updateImageUrl(image.id, cosUrl, serverId)
      console.log(`[ImageUpload] Updated image URL: ${image.id} -> ${cosUrl} (serverId: ${serverId})`)
    } else {
      throw new Error(result.message || '上传失败')
    }
  } catch (error) {
    console.error('[ImageUpload] Upload failed:', error)
    imageStore.updateImageStatus(image.id, 'error')
    throw error
  }
}

// 格式化时间戳
const formatTime = (timeStr?: string) => {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  return date.toLocaleTimeString('zh-CN', TIME_FORMAT_OPTIONS)
}

// 复制消息内容
const copyMessage = async (content: string) => {
  try {
    await navigator.clipboard.writeText(content)
    message.success('已复制到剪贴板')
  } catch (error) {
    console.error('复制失败:', error)
    message.error('复制失败')
  }
}

// 重新生成消息
const handleRegenerateMessage = async (messageIndex: number) => {
  if (messageIndex <= 0) return

  const userMessage = messages.value[messageIndex - 1]
  if (!userMessage || userMessage.type !== 'user') return

  regenerateMessage(messageIndex)

  const newAiMessageIndex = messageIndex
  messages.value.splice(newAiMessageIndex, 0, {
    type: 'ai',
    content: '',
    loading: true,
    createTime: new Date().toISOString(),
  })

  await nextTick()
  scrollToBottom()

  isGenerating.value = true
  await startGeneration(userMessage.content, [], newAiMessageIndex)
}

// 删除消息
const deleteMessage = (messageIndex: number) => {
  deleteChatMessage(messageIndex)
}

// 判断是否为最后一条AI消息(用于显示总结报告)
const isLastAiMessage = (index: number): boolean => {
  const message = messages.value[index]
  if (!message || message.type !== 'ai' || message.loading) return false

  for (let i = index + 1; i < messages.value.length; i++) {
    if (messages.value[i].type === 'ai') {
      return false
    }
  }

  return message.content.includes('```')
}

const updateBackToBottomVisibility = () => {
  const el = messagesContainer.value
  if (!el) return
  const distance = el.scrollHeight - el.scrollTop - el.clientHeight
  showBackToBottom.value = distance > SCROLL_THRESHOLD
}

// 部署应用
const deployApp = async (id: string | undefined) => {
  await deployApplication(id)
}

// 下载代码
const downloadCode = async (id: string | undefined) => {
  await downloadAppCode(id)
}

// 页面加载时获取应用信息
onMounted(() => {
  initializeApp()

  // 监听iframe消息
  window.addEventListener('message', (event) => {
    visualEditor.handleIframeMessage(event)
  })

  // 监听消息列表滚动,控制回到底部按钮显示
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.addEventListener('scroll', updateBackToBottomVisibility)
      updateBackToBottomVisibility()
    }
  })
})

// 清理资源
onUnmounted(() => {
  if (messagesContainer.value) {
    messagesContainer.value.removeEventListener('scroll', updateBackToBottomVisibility)
  }
})
</script>

<style scoped src="./styles/AppChatPage.css"></style>
