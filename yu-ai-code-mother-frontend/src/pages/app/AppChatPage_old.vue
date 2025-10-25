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
        <a-button type="default" @click="openVersionDrawer"> 版本 </a-button>
        <a-button type="default" @click="showAppDetail">
          <template #icon>
            <InfoCircleOutlined />
          </template>
          应用详情
        </a-button>
        <a-button
          type="primary"
          ghost
          @click="downloadCode"
          :loading="downloading"
          :disabled="!isOwner"
        >
          <template #icon>
            <DownloadOutlined />
          </template>
          下载代码
        </a-button>
        <a-button type="primary" @click="deployApp" :loading="deploying">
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
      <div class="chat-section">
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
                        @click="regenerateMessage(index)"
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
                      <!-- <LoadingOutlined v-else /> -->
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
      <!-- 右侧网页展示区域 -->
      <div class="preview-section">
        <div class="preview-header">
          <h3>生成后的网页展示</h3>
          <div class="preview-actions">
            <a-button
              v-if="isOwner && previewUrl"
              type="link"
              :danger="isEditMode"
              @click="toggleEditMode"
              :class="{ 'edit-mode-active': isEditMode }"
              style="padding: 0; height: auto; margin-right: 12px"
            >
              <template #icon>
                <EditOutlined />
              </template>
              {{ isEditMode ? '退出编辑' : '编辑模式' }}
            </a-button>
            <a-button v-if="previewUrl" type="link" @click="openInNewTab">
              <template #icon>
                <ExportOutlined />
              </template>
              新窗口打开
            </a-button>
          </div>
        </div>
        <div class="preview-content">
          <!-- 内容区加载历史的覆盖层（右侧） -->
          <div v-if="loadingHistory && !historyLoaded" class="content-loading">
            <a-spin />
            <span class="loading-text">正在准备网页预览…</span>
          </div>
          <!-- 正在生成时显示 -->
          <div v-else-if="isGenerating" class="preview-loading">
            <a-spin size="large" />
            <p>正在生成网站，请稍等...</p>
          </div>
          <!-- 有预览URL时显示iframe -->
          <iframe
            v-else-if="previewUrl"
            :src="previewUrl"
            class="preview-iframe"
            frameborder="0"
            @load="onIframeLoad"
          ></iframe>
          <!-- 没有预览URL时显示占位符 -->
          <div v-else class="preview-placeholder">
            <div class="placeholder-icon">🌐</div>
            <p>请等待 AI生成完成后查看预览效果哦~</p>
          </div>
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
      <a-button type="primary" @click="doPublishVersion">发布当前部署为新版本</a-button>
      <a-button @click="loadVersions">刷新</a-button>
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
                <a-button size="small" @click="doMarkStable(v.versionId)">设为稳定</a-button>
                <a-button size="small" danger @click="doRollback(v.versionId)">回滚</a-button>
              </a-space>
            </div>
          </div>
        </a-timeline-item>
      </a-timeline>
    </a-spin>
  </a-drawer>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick, onUnmounted, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { useLoginUserStore } from '@/stores/loginUser'
import {
  getAppVoById,
  deployApp as deployAppApi,
  deleteApp as deleteAppApi,
} from '@/api/appController'
import { listAppChatHistory } from '@/api/chatHistoryController'
import { CodeGenTypeEnum, formatCodeGenType } from '@/utils/codeGenTypes'
import request from '@/request'
import { listVersions, publishVersion, markStable, rollbackVersion } from '@/api/versionController'

import EnhancedMarkdownRenderer from '@/components/EnhancedMarkdownRenderer.vue'
import AppDetailModal from '@/components/AppDetailModal.vue'
import DeploySuccessModal from '@/components/DeploySuccessModal.vue'
import ImageUploader from '@/components/ImageUploader.vue'
import aiAvatar from '@/assets/aiAvatar.png'
import { API_BASE_URL, getStaticPreviewUrl, getDeployUrl } from '@/config/env'
import { VisualEditor, type ElementInfo } from '@/utils/visualEditor'
import { useImageStore, type ImageItem } from '@/stores/imageStore'
import { useSpeechRecognition } from '@/composables/useSpeechRecognition'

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
  LoadingOutlined,
} from '@ant-design/icons-vue'

const route = useRoute()
const router = useRouter()
const loginUserStore = useLoginUserStore()
const imageStore = useImageStore()

// 应用信息
const appInfo = ref<API.AppVO>()
const appId = ref<string>()

// 对话相关
interface Message {
  type: 'user' | 'ai'
  content: string
  images?: ImageItem[]
  loading?: boolean
  createTime?: string
}

const messages = ref<Message[]>([])
const userInput = ref('')
const isGenerating = ref(false)
const messagesContainer = ref<HTMLElement>()
const currentEventSource = ref<EventSource | null>(null)
const currentAiMessageIndex = ref<number | null>(null)
const showBackToBottom = ref(false)

// 对话历史相关
const loadingHistory = ref(false)
const hasMoreHistory = ref(false)
const lastCreateTime = ref<string>()
const historyLoaded = ref(false)

// 预览相关
const previewUrl = ref('')
const previewReady = ref(false)

// 部署相关
const deploying = ref(false)
const deployModalVisible = ref(false)
const deployUrl = ref('')

// 下载相关
const downloading = ref(false)

// 可视化编辑相关
const isEditMode = ref(false)
const selectedElementInfo = ref<ElementInfo | null>(null)
const visualEditor = new VisualEditor({
  onElementSelected: (elementInfo: ElementInfo) => {
    selectedElementInfo.value = elementInfo
  },
})

// 权限相关
const isOwner = computed(() => {
  return appInfo.value?.userId === loginUserStore.loginUser.id
})

const isAdmin = computed(() => {
  return loginUserStore.loginUser.userRole === 'admin'
})

// 应用详情相关
const appDetailVisible = ref(false)

// 版本管理
interface VersionItem {
  versionId: string
  versionName?: string
  versionCode?: number
  stable?: boolean
  createdTime?: string
  deployUrl?: string
}
const versionDrawerVisible = ref(false)
const versions = ref<VersionItem[]>([])
const versionsLoading = ref(false)

// 图片上传相关
const imageUploaderRef = ref<InstanceType<typeof ImageUploader>>()
const { isListening, transcript, toggle: toggleListening } = useSpeechRecognition()
watch(transcript, (val) => {
  if (val) {
    userInput.value += val
  }
})

import { useScreenCapture } from '@/composables/useScreenCapture'
const { capture } = useScreenCapture()
const handleScreenshot = async () => {
  const res = await capture()
  if ((res as any)?.url) {
    message.success('已添加一张屏幕截图')
  } else {
    message.info('请使用系统截图工具（如 Command+Shift+4）截图，然后在此处粘贴即可')
  }
}

const openVersionDrawer = async () => {
  versionDrawerVisible.value = true
  await loadVersions()
}

const loadVersions = async () => {
  if (!appId.value) return
  versionsLoading.value = true
  try {
    const res = await listVersions({ appId: String(appId.value) })
    if (res.data.code === 0) {
      versions.value = res.data.data || []
    }
  } finally {
    versionsLoading.value = false
  }
}

const doPublishVersion = async () => {
  if (!appId.value) return
  // 优先使用已部署地址
  let deployUrlToUse = ''
  if (appInfo.value?.deployKey) {
    deployUrlToUse = getDeployUrl(appInfo.value.deployKey)
  } else if (deployUrl.value) {
    deployUrlToUse = deployUrl.value
  }
  if (!deployUrlToUse) {
    message.warning('请先部署后再发布版本')
    return
  }
  // 版本号遵循后端规则（v1、v2...），不在前端生成名称
  const res = await publishVersion({ appId: String(appId.value), deployUrl: deployUrlToUse })
  if (res.data.code === 0) {
    message.success('已发布新版本')
    await loadVersions()
  }
}

const doMarkStable = async (versionId: string) => {
  if (!appId.value) return
  const res = await markStable({ appId: String(appId.value), versionId })
  if (res.data.code === 0) {
    message.success('已设为稳定版')
    await loadVersions()
  }
}

const doRollback = async (versionId: string) => {
  if (!appId.value) return
  const res = await rollbackVersion({ appId: String(appId.value), versionId })
  if (res.data.code === 0) {
    message.success('已回滚到所选版本')
    await loadVersions()
  }
}

// 显示应用详情
const showAppDetail = () => {
  appDetailVisible.value = true
}

// 加载对话历史
const loadChatHistory = async (isLoadMore = false) => {
  if (!appId.value || loadingHistory.value) return
  loadingHistory.value = true
  // const loadStart = Date.now()
  try {
    const params: API.listAppChatHistoryParams = {
      appId: String(appId.value),
      pageSize: 10,
    }
    // 如果是加载更多，传递最后一条消息的创建时间作为游标
    if (isLoadMore && lastCreateTime.value) {
      params.lastCreateTime = lastCreateTime.value
    }
    const res = await listAppChatHistory(params)
    if (res.data.code === 0 && res.data.data) {
      const chatHistories = res.data.data.records || []
      if (chatHistories.length > 0) {
        // 将对话历史转换为消息格式，并按时间正序排列（老消息在前）
        const historyMessages: Message[] = chatHistories
          .map((chat) => ({
            type: (chat.messageType === 'user' ? 'user' : 'ai') as 'user' | 'ai',
            content: chat.message || '',
            createTime: chat.createTime,
          }))
          .reverse() // 反转数组，让老消息在前
        if (isLoadMore) {
          // 加载更多时，将历史消息添加到开头
          messages.value.unshift(...historyMessages)
        } else {
          // 初始加载，直接设置消息列表
          messages.value = historyMessages
        }
        // 更新游标
        lastCreateTime.value = chatHistories[chatHistories.length - 1]?.createTime
        // 检查是否还有更多历史
        hasMoreHistory.value = chatHistories.length === 10
      } else {
        hasMoreHistory.value = false
      }
      nextTick(() => {
        updateBackToBottomVisibility()
        // 初始加载完成后自动滚动到底部
        if (!isLoadMore) {
          scrollToBottom()
        }
      })
    }
  } catch (error) {
    console.error('加载对话历史失败：', error)
    // 检查是否是应用不存在的错误
    if (error && typeof error === 'object' && 'data' in error) {
      const errorData = error.data as { code?: number; message?: string }
      if (errorData?.code === 40400 && errorData?.message === '应用不存在') {
        message.error('应用不存在或已被删除')
        router.push('/')
        return
      }
    }
    message.error('加载对话历史失败')
  } finally {
    historyLoaded.value = true
    loadingHistory.value = false
  }
}

// 加载更多历史消息
const loadMoreHistory = async () => {
  await loadChatHistory(true)
}

// 获取应用信息
const fetchAppInfo = async () => {
  const id = route.params.id as string
  if (!id) {
    message.error('应用ID不存在')
    router.push('/')
    return
  }

  appId.value = id

  try {
    const res = await getAppVoById({ id })
    if (res.data.code === 0 && res.data.data) {
      appInfo.value = res.data.data
      // 确保appId与返回的应用ID一致
      appId.value = String(res.data.data.id || id)

      // 先加载对话历史
      await loadChatHistory()
      // 如果有对话记录，尝试展示对应的网站
      if (messages.value.length > 0) {
        updatePreview()
        // 确保滚动到底部显示最新消息
        await nextTick()
        scrollToBottom()
      }
      // 检查是否需要自动发送初始提示词
      // 只有在是自己的应用且没有对话历史时才自动发送
      if (
        appInfo.value.initPrompt &&
        isOwner.value &&
        messages.value.length === 0 &&
        historyLoaded.value
      ) {
        await sendInitialMessage(appInfo.value.initPrompt)
      }
    } else {
      message.error('获取应用信息失败')
      router.push('/')
    }
  } catch (error) {
    console.error('获取应用信息失败：', error)
    message.error('获取应用信息失败')
    router.push('/')
  }
}

// 发送初始消息
const sendInitialMessage = async (prompt: string) => {
  // 添加用户消息
  messages.value.push({
    type: 'user',
    content: prompt,
    createTime: new Date().toISOString(),
  })

  // 添加AI消息占位符
  const aiMessageIndex = messages.value.length
  messages.value.push({
    type: 'ai',
    content: '',
    loading: true,
    createTime: new Date().toISOString(),
  })
  currentAiMessageIndex.value = aiMessageIndex

  await nextTick()
  scrollToBottom()

  // 开始生成
  isGenerating.value = true
  await generateCode(prompt, aiMessageIndex)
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
  // 检查是否有内容或图片
  const hasText = userInput.value.trim()
  const hasImages = imageStore.getImageCount() > 0

  if (!hasText && !hasImages) {
    return
  }

  if (isGenerating.value) {
    return
  }

  // 检查是否有图片正在上传
  if (imageStore.hasUploadingImages()) {
    message.warning('请等待图片上传完成后再发送')
    return
  }

  let messageText = userInput.value.trim() || ''

  // 如果有选中的元素，将元素信息添加到提示词中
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

  // 如果有图片，添加图片信息到提示词
  const uploadedImages = imageStore.getUploadedImages()
  if (uploadedImages.length > 0) {
    if (messageText) {
      messageText += '\n\n'
    }
    messageText += `[用户上传了 ${uploadedImages.length} 张图片，请根据图片内容生成相应的网站代码]`
  }

  // 清空输入框
  const originalText = userInput.value.trim()
  userInput.value = ''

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

  // 添加用户消息
  messages.value.push({
    type: 'user',
    content: displayMessage,
    images: uploadedImages,
    createTime: new Date().toISOString(),
  })

  // 发送消息后，清除选中元素并退出编辑模式
  if (selectedElementInfo.value) {
    clearSelectedElement()
    if (isEditMode.value) {
      toggleEditMode()
    }
  }

  // 清空图片（发送后清除）
  imageUploaderRef.value?.clearImages()
  imageStore.clearImages()

  // 添加AI消息占位符
  const aiMessageIndex = messages.value.length
  messages.value.push({
    type: 'ai',
    content: '',
    loading: true,
    createTime: new Date().toISOString(),
  })
  currentAiMessageIndex.value = aiMessageIndex

  await nextTick()
  scrollToBottom()

  // 开始生成
  isGenerating.value = true
  await generateCodeWithImages(messageText, uploadedImages, aiMessageIndex)
}

// 生成代码（支持图片） - 使用 EventSource 处理流式响应
const generateCodeWithImages = async (userMessage: string, images: ImageItem[], aiMessageIndex: number) => {
  let eventSource: EventSource | null = null
  let streamCompleted = false

  try {
    // 获取 axios 配置的 baseURL
    const baseURL = request.defaults.baseURL || API_BASE_URL

    // 构建URL参数
    const params = new URLSearchParams({
      appId: String(appId.value || ''),
      message: userMessage,
    })

    // 如果有图片，添加图片ID参数
    if (images.length > 0) {
      const imageIds = images.map(img => img.serverId).filter(Boolean)
      if (imageIds.length > 0) {
        params.append('imageIds', imageIds.join(','))
      }
    }

    const url = `${baseURL}/app/chat/gen/code?${params}`

    // 创建 EventSource 连接
    eventSource = new EventSource(url, {
      withCredentials: true,
    })
    currentEventSource.value = eventSource

    let fullContent = ''

    // 处理接收到的消息
    eventSource.onmessage = function (event) {
      if (streamCompleted) return

      try {
        // 解析JSON包装的数据
        const parsed = JSON.parse(event.data)
        const content = parsed.d

        // 拼接内容
        if (content !== undefined && content !== null) {
          console.log('[SSE] 收到chunk:', JSON.stringify(content).substring(0, 150))
          
          // 确保JSON消息能被正确识别（检查是否是工具消息JSON）
          const trimmedContent = content.trim()
          if (trimmedContent.startsWith('{"') && trimmedContent.includes('"type":"tool_')) {
            console.log('[SSE] 检测到工具消息JSON')
            // 工具消息JSON - 确保前后有换行
            if (fullContent && !fullContent.endsWith('\n')) {
              fullContent += '\n'
            }
            fullContent += trimmedContent + '\n'
          } else {
            // 普通文本内容
            fullContent += content
          }
          
          messages.value[aiMessageIndex].content = fullContent
          scrollToBottom()
        }
      } catch (error) {
        console.error('解析消息失败:', error)
        handleError(error, aiMessageIndex)
      }
    }

    // 处理done事件
    eventSource.addEventListener('done', function () {
      if (streamCompleted) return

      streamCompleted = true
      isGenerating.value = false
      messages.value[aiMessageIndex].loading = false
      eventSource?.close()
      currentEventSource.value = null

      // 延迟更新预览，确保后端已完成处理
      setTimeout(async () => {
        await fetchAppInfo()
        updatePreview()
      }, 1000)
    })

    // 处理business-error事件（后端限流等错误）
    eventSource.addEventListener('business-error', function (event: MessageEvent) {
      if (streamCompleted) return

      try {
        const errorData = JSON.parse(event.data)
        console.error('SSE业务错误事件:', errorData)

        // 显示具体的错误信息
        const errorMessage = errorData.message || '生成过程中出现错误'
        messages.value[aiMessageIndex].content = `❌ ${errorMessage}`
        messages.value[aiMessageIndex].loading = false
        message.error(errorMessage)

        streamCompleted = true
        isGenerating.value = false
        eventSource?.close()
        currentEventSource.value = null
      } catch (parseError) {
        console.error('解析错误事件失败:', parseError, '原始数据:', event.data)
        handleError(new Error('服务器返回错误'), aiMessageIndex)
      }
    })

    // 处理错误
    eventSource.onerror = function () {
      if (streamCompleted || !isGenerating.value) return
      // 检查是否是正常的连接关闭
      if (eventSource?.readyState === EventSource.CONNECTING) {
        streamCompleted = true
        isGenerating.value = false
        eventSource?.close()
        currentEventSource.value = null

        setTimeout(async () => {
          await fetchAppInfo()
          updatePreview()
        }, 1000)
      } else {
        handleError(new Error('SSE连接错误'), aiMessageIndex)
      }
    }
  } catch (error) {
    console.error('创建 EventSource 失败：', error)
    handleError(error, aiMessageIndex)
  }
}

// 生成代码 - 使用 EventSource 处理流式响应（兼容旧版本）
const generateCode = async (userMessage: string, aiMessageIndex: number) => {
  return generateCodeWithImages(userMessage, [], aiMessageIndex)
}

// 停止生成
const stopGenerating = () => {
  if (!isGenerating.value) return
  try {
    currentEventSource.value?.close()
  } catch {
    // ignore
  }
  currentEventSource.value = null
  isGenerating.value = false
  if (currentAiMessageIndex.value !== null && messages.value[currentAiMessageIndex.value]) {
    messages.value[currentAiMessageIndex.value].loading = false
    if (!messages.value[currentAiMessageIndex.value].content) {
      messages.value[currentAiMessageIndex.value].content = '（已停止）'
    } else {
      messages.value[currentAiMessageIndex.value].content += '\n（已停止）'
    }
  }
}

// 错误处理函数
const handleError = (error: unknown, aiMessageIndex: number) => {
  console.error('生成代码失败：', error)
  messages.value[aiMessageIndex].content = '抱歉，生成过程中出现了错误，请重试。'
  messages.value[aiMessageIndex].loading = false
  message.error('生成失败，请重试')
  isGenerating.value = false
}

// 更新预览
const updatePreview = () => {
  if (appId.value) {
    const codeGenType = appInfo.value?.codeGenType || CodeGenTypeEnum.HTML
    const newPreviewUrl = getStaticPreviewUrl(codeGenType, String(appId.value))
    previewUrl.value = newPreviewUrl
    previewReady.value = true
  }
}

// 滚动到底部（平滑）
const scrollToBottom = () => {
  if (messagesContainer.value) {
    messagesContainer.value.scrollTo({
      top: messagesContainer.value.scrollHeight,
      behavior: 'smooth',
    })
  }
}

const updateBackToBottomVisibility = () => {
  const el = messagesContainer.value
  if (!el) return
  const distance = el.scrollHeight - el.scrollTop - el.clientHeight
  showBackToBottom.value = distance > 50
}

// 下载代码
const downloadCode = async () => {
  if (!appId.value) {
    message.error('应用ID不存在')
    return
  }
  downloading.value = true
  try {
    const API_BASE_URL = request.defaults.baseURL || ''
    const url = `${API_BASE_URL}/app/download/${appId.value}`
    const response = await fetch(url, {
      method: 'GET',
      credentials: 'include',
    })
    if (!response.ok) {
      throw new Error(`下载失败: ${response.status}`)
    }
    // 获取文件名
    const contentDisposition = response.headers.get('Content-Disposition')
    const fileName = contentDisposition?.match(/filename="(.+)"/)?.[1] || `app-${appId.value}.zip`
    // 下载文件
    const blob = await response.blob()
    const downloadUrl = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = downloadUrl
    link.download = fileName
    link.click()
    // 清理
    URL.revokeObjectURL(downloadUrl)
    message.success('代码下载成功')
  } catch (error) {
    console.error('下载失败：', error)
    message.error('下载失败，请重试')
  } finally {
    downloading.value = false
  }
}

// 部署应用
const deployApp = async () => {
  if (!appId.value) {
    message.error('应用ID不存在')
    return
  }

  deploying.value = true
  try {
    const res = await deployAppApi({
      appId: appId.value as unknown as number,
    })

    if (res.data.code === 0 && res.data.data) {
      // 后端返回的是完整的部署URL，直接使用
      // 如果后端返回的是完整URL，直接使用；如果是相对路径，则拼接当前origin
      const backendUrl = res.data.data
      if (backendUrl.startsWith('http')) {
        // 后端返回完整URL，但需要替换为当前前端的origin
        const url = new URL(backendUrl)
        deployUrl.value = `${window.location.origin}${url.pathname}`
      } else {
        // 后端返回相对路径，直接拼接
        deployUrl.value = `${window.location.origin}${backendUrl}`
      }
      deployModalVisible.value = true
      message.success('部署成功')
    } else {
      message.error('部署失败：' + res.data.message)
    }
  } catch (error) {
    console.error('部署失败：', error)
    message.error('部署失败，请重试')
  } finally {
    deploying.value = false
  }
}

// 在新窗口打开预览
const openInNewTab = () => {
  if (previewUrl.value) {
    window.open(previewUrl.value, '_blank')
  }
}

// 标准化部署URL，确保使用当前origin
const normalizeDeployUrl = (url: string) => {
  if (!url) return url
  
  if (url.startsWith('http')) {
    // 完整URL，提取路径并使用当前origin
    try {
      const urlObj = new URL(url)
      return `${window.location.origin}${urlObj.pathname}`
    } catch {
      return url
    }
  } else {
    // 相对路径，直接拼接
    return `${window.location.origin}${url}`
  }
}

// 打开部署的网站
const openDeployedSite = () => {
  if (deployUrl.value) {
    const relative = deployUrl.value.replace(/^https?:\/\/[^/]+/, '')
    window.open(relative, '_blank')
  }
}

// iframe加载完成
const onIframeLoad = () => {
  previewReady.value = true
  const iframe = document.querySelector('.preview-iframe') as HTMLIFrameElement
  if (iframe) {
    visualEditor.init(iframe)
    visualEditor.onIframeLoad()
  }
}

// 编辑应用
const editApp = () => {
  if (appInfo.value?.id) {
    router.push(`/app/edit/${appInfo.value.id}`)
  }
}

// 删除应用
const deleteApp = async () => {
  if (!appInfo.value?.id) return

  try {
    const res = await deleteAppApi({ id: appInfo.value.id })
    if (res.data.code === 0) {
      message.success('删除成功')
      appDetailVisible.value = false
      router.push('/')
    } else {
      message.error('删除失败：' + res.data.message)
    }
  } catch (error) {
    console.error('删除失败：', error)
    message.error('删除失败')
  }
}

// 可视化编辑相关函数
const toggleEditMode = () => {
  // 检查 iframe 是否已经加载
  const iframe = document.querySelector('.preview-iframe') as HTMLIFrameElement
  if (!iframe) {
    message.warning('请等待页面加载完成')
    return
  }
  // 确保 visualEditor 已初始化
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

const getInputPlaceholder = () => {
  if (selectedElementInfo.value) {
    return `正在编辑 ${selectedElementInfo.value.tagName.toLowerCase()} 元素，描述您想要的修改...`
  }
  if (imageStore.getImageCount() > 0) {
    return '请描述您想要基于这些图片生成的网站功能...'
  }
  return '请描述你想生成的网站，越详细效果越好哦。支持上传图片或 Ctrl+V 粘贴图片'
}

// 处理图片变化
const handleImagesChange = (images: ImageItem[]) => {
  // 图片列表已经在 ImageUploader 组件内部管理
  // 这里可以添加额外的逻辑，比如更新UI状态
}

// 处理图片上传
const handleImagesUpload = async (newImages: ImageItem[]) => {
  // 将新图片添加到store
  imageStore.addImages(newImages)

  // 上传图片到服务器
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
    // 自动填充分析提示词
    userInput.value = '请分析这些图片的内容，并根据图片生成相应的网站代码。'
    // 直接发送消息
    sendMessage()
  }
}

// 上传图片到服务器
const uploadImageToServer = async (image: ImageItem) => {
  const formData = new FormData()
  formData.append('file', image.file)
  formData.append('appId', String(appId.value))

  try {
    // 这里需要实现图片上传API
    const response = await fetch(`${API_BASE_URL}/app/upload/image`, {
      method: 'POST',
      body: formData,
      credentials: 'include'
    })

    if (!response.ok) {
      throw new Error(`上传失败: ${response.status}`)
    }

    const result = await response.json()
    if (result.code === 0 && result.data) {
      // 更新图片服务器信息
      imageStore.updateImageServerInfo(image.id, result.data.id, result.data.url)
      imageStore.updateImageStatus(image.id, 'success', 100)
    } else {
      throw new Error(result.message || '上传失败')
    }
  } catch (error) {
    imageStore.updateImageStatus(image.id, 'error')
    throw error
  }
}

// 格式化时间戳
const formatTime = (timeStr?: string) => {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  return date.toLocaleTimeString('zh-CN', {
    hour12: false,
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  })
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
const regenerateMessage = async (messageIndex: number) => {
  if (messageIndex <= 0) return

  // 找到对应的用户消息
  const userMessage = messages.value[messageIndex - 1]
  if (!userMessage || userMessage.type !== 'user') return

  // 删除当前AI消息
  messages.value.splice(messageIndex, 1)

  // 添加新的AI消息占位符
  const newAiMessageIndex = messageIndex
  messages.value.splice(newAiMessageIndex, 0, {
    type: 'ai',
    content: '',
    loading: true,
    createTime: new Date().toISOString(),
  })

  await nextTick()
  scrollToBottom()

  // 开始重新生成
  isGenerating.value = true
  await generateCode(userMessage.content, newAiMessageIndex)
}

// 删除消息
const deleteMessage = (messageIndex: number) => {
  messages.value.splice(messageIndex, 1)
}

// 判断是否为最后一条AI消息（用于显示总结报告）
const isLastAiMessage = (index: number): boolean => {
  const message = messages.value[index]
  if (!message || message.type !== 'ai' || message.loading) return false

  // 检查这是否是最后一条AI消息
  for (let i = index + 1; i < messages.value.length; i++) {
    if (messages.value[i].type === 'ai') {
      return false
    }
  }

  // 确保消息包含代码块
  return message.content.includes('```')
}

// 页面加载时获取应用信息
onMounted(() => {
  fetchAppInfo()

  // 监听 iframe 消息
  window.addEventListener('message', (event) => {
    visualEditor.handleIframeMessage(event)
  })

  // 监听消息列表滚动，控制回到底部按钮显示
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

<style scoped>
#appChatPage {
  height: 100vh;
  display: flex;
  flex-direction: column;
  padding: 16px;
  background: #fdfdfd;
}

/* 顶部栏 */
.header-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.code-gen-type-tag {
  font-size: 12px;
}

.app-name {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #1a1a1a;
}

.header-right {
  display: flex;
  gap: 12px;
}

/* 主要内容区域 */
.main-content {
  flex: 1;
  display: flex;
  gap: 16px;
  padding: 8px;
  overflow: hidden;
}

/* 左侧对话区域 */
.chat-section {
  flex: 2;
  display: flex;
  flex-direction: column;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.messages-container {
  flex: 1;
  padding: 16px;
  overflow-y: auto;
  scroll-behavior: smooth;
  position: relative; /* 仅在左侧内容区内显示加载蒙层 */
}

/* 内容区加载覆盖层样式（左右通用） */
.content-loading {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(2px);
  z-index: 2;
}

.loading-text {
  color: #666;
}

.message-images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 8px;
}

.message-images :deep(.ant-image) {
  width: 60px;
  height: 60px;
  border-radius: 6px;
  overflow: hidden;
  cursor: pointer;
}

.message-images :deep(.ant-image-img) {
  object-fit: cover;
}

.message-item {
  margin-bottom: 12px;
}

.user-message {
  display: flex;
  justify-content: flex-end;
  align-items: flex-start;
  gap: 8px;
}

.ai-message {
  display: flex;
  justify-content: flex-start;
  align-items: flex-start;
  gap: 8px;
}

.message-wrapper {
  position: relative;
}

.message-content {
  padding: 12px 16px;
  border-radius: 12px;
  line-height: 1.5;
  word-wrap: break-word;
}

.user-message .message-content {
  background: #1890ff;
  color: white;
}

.ai-message .message-content {
  background: #f5f5f5;
  color: #1a1a1a;
  padding: 8px 12px;
}

.message-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 4px;
  opacity: 0;
  transition: opacity 0.2s ease;
}

.message-item:hover .message-footer {
  opacity: 1;
}

.message-time {
  font-size: 11px;
  color: #999;
  opacity: 0.7;
}

.message-actions {
  display: flex;
  gap: 4px;
}

.message-actions .ant-btn {
  padding: 2px 6px;
  height: 24px;
  font-size: 12px;
  border: none;
  background: transparent;
}

.message-actions .ant-btn:hover {
  background: rgba(0, 0, 0, 0.06);
}

.message-avatar {
  flex-shrink: 0;
}

.loading-indicator {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #666;
}

/* 加载更多按钮 */
.load-more-container {
  text-align: center;
  padding: 8px 0;
  margin-bottom: 16px;
}

/* 回到底部按钮容器 */
.back-to-bottom {
  display: flex;
  justify-content: center;
  width: 100%;
  margin: 8px 0 4px;
}

.back-to-bottom-btn {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

/* 输入区域 */
.input-container {
  padding: 16px;
  background: white;
}

.input-wrapper {
  position: relative;
  background: #ffffff;
  border-radius: 12px;
  border: 1px solid #e8eaed;
  transition: all 0.2s ease;
  overflow: hidden;
}

.input-wrapper:hover {
  border-color: #dadce0;
}

.input-wrapper:focus-within {
  border-color: #4285f4;
  box-shadow: 0 0 0 2px rgba(66, 133, 244, 0.1);
}

.message-input {
  background: transparent;
  border: none;
  box-shadow: none;
  padding: 12px 16px 50px 16px;
  resize: none;
  font-size: 14px;
  line-height: 1.5;
  color: #1f2328;
}
/* 强制 a-textarea 内部 textarea 保持白底（聚焦/悬浮也不变） */
.message-input :deep(.ant-input) {
  background-color: #ffffff;
  color: #1f2328;
}
.message-input :deep(.ant-input:hover),
.message-input :deep(.ant-input:focus),
.message-input :deep(.ant-input-focused) {
  background-color: #ffffff;
  box-shadow: none;
}
.message-input :deep(textarea) {
  background-color: #ffffff;
}

.message-input:focus {
  background: transparent !important;
  border: none !important;
  box-shadow: none !important;
}

.message-input::placeholder {
  color: #9aa0a6 !important;
}

.input-toolbar {
  position: absolute;
  bottom: 8px;
  left: 12px;
  right: 12px;
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 8px;
}
.input-toolbar,
.input-toolbar :deep(.ant-btn),
.input-toolbar :deep(.anticon),
.input-toolbar .loading-icon {
  color: var(--text-secondary);
}
:global(.theme-dark) .input-toolbar,
:global(.theme-dark) .input-toolbar :deep(.ant-btn),
:global(.theme-dark) .input-toolbar :deep(.anticon),
:global(.theme-dark) .input-toolbar .loading-icon {
  color: var(--text);
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 4px;
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.toolbar-btn {
  color: var(--text-secondary);
  border: none;
  background: transparent;
  padding: 6px;
  border-radius: 6px;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s ease;
}
:global(.theme-dark) .toolbar-btn {
  color: var(--text);
}

.toolbar-btn:hover {
  color: var(--primary);
  background: rgba(99, 102, 241, 0.08);
}


.toolbar-btn:hover:not(:disabled) {
  color: var(--primary) !important;
  background: rgba(99, 102, 241, 0.08) !important;
}

.toolbar-btn:disabled {
  color: #cbd5e1 !important;
  cursor: not-allowed !important;
}
:global(.theme-dark) .toolbar-btn:disabled {
  color: #475569 !important;
}

.voice-btn.is-listening {
  color: #ff4d4f !important;
  background: rgba(255, 77, 79, 0.1) !important;
  animation: voicePulse 1.5s ease-in-out infinite;
}

@keyframes voicePulse {
  0%, 100% {
    transform: scale(1);
    box-shadow: 0 0 0 0 rgba(255, 77, 79, 0.4);
  }
  50% {
    transform: scale(1.05);
    box-shadow: 0 0 0 8px rgba(255, 77, 79, 0);
  }
}

.loading-icon {
  font-size: 12px;
  animation: blink 1s ease-in-out infinite;
}

@keyframes blink {
  0%, 50% { opacity: 1; }
  51%, 100% { opacity: 0.3; }
}

.send-btn {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s ease;
  padding: 0;
}

.send-btn:enabled:hover {
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(99, 102, 241, 0.3);
}

.stop-btn {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s ease;
}

.stop-btn .anticon {
  font-size: 18px;
}


/* 响应式设计 */
@media (max-width: 768px) {
  .input-wrapper {
    border-radius: 8px;
  }

  .message-input {
    padding: 10px 12px 45px 12px !important;
    font-size: 16px !important; /* 防止iOS缩放 */
  }

  .input-toolbar {
    bottom: 6px;
    left: 6px;
    right: 6px;
    padding: 0 6px;
  }

  .toolbar-btn {
    width: 28px !important;
    height: 28px !important;
    padding: 4px !important;
  }

  .send-btn, .stop-btn {
    height: 28px !important;
    padding: 0 10px !important;
    font-size: 13px !important;
  }
}

/* 暗色主题适配（统一使用 .theme-dark 而非系统偏好） */
:global(.theme-dark) .input-wrapper {
  background: #334155;
  border-color: #475569;
}
:global(.theme-dark) .input-wrapper:hover {
  border-color: #64748b;
}
:global(.theme-dark) .input-wrapper:focus-within {
  border-color: #60a5fa;
  box-shadow: 0 0 0 2px rgba(96, 165, 250, 0.2);
}
:global(.theme-dark) .message-input::placeholder {
  color: #94a3b8 !important;
}



:global(.theme-dark) .send-btn:disabled {
  background: #475569 !important;
  border-color: #475569 !important;
  color: #94a3b8 !important;
}

/* 右侧预览区域 */
.preview-section {
  flex: 3;
  display: flex;
  flex-direction: column;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.preview-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid #e8e8e8;
}

.preview-header h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
}

.preview-actions {
  display: flex;
  gap: 8px;
}

.preview-content {
  flex: 1;
  position: relative;
  overflow: hidden;
}

.preview-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #666;
}

.placeholder-icon {
  font-size: 48px;
  margin-bottom: 16px;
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

.preview-iframe {
  width: 100%;
  height: 100%;
  border: none;
}

.selected-element-alert {
  margin: 0 16px;
}

/* 响应式设计 */
@media (max-width: 1024px) {
  .main-content {
    flex-direction: column;
  }

  .chat-section,
  .preview-section {
    flex: none;
    height: 50vh;
  }
}

@media (max-width: 768px) {
  .header-bar {
    padding: 12px 16px;
  }

  .app-name {
    font-size: 16px;
  }

  .main-content {
    padding: 8px;
    gap: 8px;
  }

  .message-content {
    max-width: 85%;
  }

  /* 选中元素信息样式 */
  .selected-element-alert {
    margin: 0 16px;
  }

  .selected-element-info {
    line-height: 1.4;
  }

  .element-header {
    margin-bottom: 8px;
  }

  .element-details {
    margin-top: 8px;
  }

  .element-item {
    margin-bottom: 4px;
    font-size: 13px;
  }

  .element-item:last-child {
    margin-bottom: 0;
  }

  .element-tag {
    font-family: 'Monaco', 'Menlo', monospace;
    font-size: 14px;
    font-weight: 600;
    color: #007bff;
  }

  .element-id {
    color: #28a745;
    margin-left: 4px;
  }

  .element-class {
    color: #ffc107;
    margin-left: 4px;
  }

  .element-selector-code {
    font-family: 'Monaco', 'Menlo', monospace;
    background: #f6f8fa;
    padding: 2px 4px;
    border-radius: 3px;
    font-size: 12px;
    color: #d73a49;
    border: 1px solid #e1e4e8;
  }

  /* 编辑模式按钮样式 */
  .edit-mode-active {
    background-color: #52c41a !important;
    border-color: #52c41a !important;
    color: white !important;
  }

  .edit-mode-active:hover {
    background-color: #73d13d !important;
    border-color: #73d13d !important;
  }
}

/* 暗色主题样式 */
:global(.theme-dark) #appChatPage {
  background: #111827;
}

:global(.theme-dark) .chat-section {
  background: #0f172a;
}

:global(.theme-dark) .preview-section {
  background: #0f172a;
}

:global(.theme-dark) .app-name {
  color: #f1f5f9;
}

:global(.theme-dark) .input-wrapper {
  background: #334155;
  border-color: #475569;
}

:global(.theme-dark) .message-input {
  background: transparent !important;
  color: #f1f5f9 !important;
}

:global(.theme-dark) .toolbar-btn {
  color: #94a3b8 !important;
}

:global(.theme-dark) .toolbar-btn:hover:not(:disabled) {
  color: #60a5fa !important;
  background: rgba(96, 165, 250, 0.15) !important;
}
</style>
