<script setup lang="ts">
import { ref, reactive, onMounted, watch, computed } from 'vue'
import { useChatInput } from '@/composables/useChatInput'
import { useSpeechRecognition } from '@/composables/useSpeechRecognition'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { ExclamationCircleOutlined, SettingOutlined, AudioOutlined, PaperClipOutlined, ScissorOutlined } from '@ant-design/icons-vue'
import { useLoginUserStore } from '@/stores/loginUser'
import { addApp, listMyAppVoByPage, listGoodAppVoByPage, deleteApp, uploadAppImage } from '@/api/appController'
import { getDeployUrl } from '@/config/env'
import AppCard from '@/components/AppCard.vue'
import ImageUploader from '@/components/ImageUploader.vue'

const router = useRouter()
const loginUserStore = useLoginUserStore()

// 用户提示词
const userPrompt = ref('')
const creating = ref(false)
const userImages = ref<any[]>([]) // 存储用户上传的图片

// 图片上传组件引用
const imageUploaderRef = ref<InstanceType<typeof ImageUploader>>()

const { userInput, isSending, handleKeydown, onImagesChange, onImagesUpload, send, attachedImages } = useChatInput({
  onSend: async (text, images) => {
    userPrompt.value = text
    userImages.value = images
    await createApp()
  }
})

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
  if (res.success) {
    message.success('已添加一张屏幕截图')
  } else if (res.manual) {
    message.info(res.instruction || '请使用系统截图工具（如 Command+Shift+4）截图，然后在此处粘贴即可')
  } else {
    message.info('请使用系统截图工具（如 Command+Shift+4）截图，然后在此处粘贴即可')
  }
}

// 触发图片上传
const triggerImageUpload = () => {
  imageUploaderRef.value?.triggerFileSelect()
}

// ==================== 常量配置 ====================
const DEFAULT_APP_TYPE = 'HTML'
const PAGE_SIZE = 6

const APP_TYPE_DISPLAY_MAP: Record<string, string> = {
  'HTML': 'HTML',
  'MULTI_FILE': '多文件',
  'VUE_PROJECT': 'Vue'
}

const APP_TYPE_API_MAP: Record<string, string> = {
  'HTML': 'html',
  'MULTI_FILE': 'multi_file',
  'VUE_PROJECT': 'vue_project'
}

const CODE_GEN_TYPE_KEYWORDS = {
  vue: ['使用vue', '用vue', 'vue项目', 'vue应用', 'vue3', 'vue.js', '基于vue', '采用vue'],
  multiFile: ['多文件项目', '多个文件结构', '分离的文件', '模块化项目'],
  html: ['使用html', '纯html', '原生html', 'html页面']
}

const APP_LIST_QUERY_CONFIG = {
  sortField: 'createTime',
  sortOrder: 'desc'
} as const

// ==================== 页面数据 ====================
interface PageState {
  current: number
  pageSize: number
  total: number
}

const createPageState = (): PageState => ({
  current: 1,
  pageSize: PAGE_SIZE,
  total: 0
})

// 我的应用
const myApps = ref<API.AppVO[]>([])
const myAppsPage = reactive<PageState>(createPageState())

// 精选应用
const featuredApps = ref<API.AppVO[]>([])
const featuredAppsPage = reactive<PageState>(createPageState())

// 自定义应用配置
const customDropdownVisible = ref(false)
const customAppForm = reactive({
  appName: '',
  appType: DEFAULT_APP_TYPE
})

// 删除确认弹窗
const deleteModalVisible = ref(false)
const deleteAppData = ref<API.AppVO | null>(null)
const deleteLoading = ref(false)

// 设置提示词
const setPrompt = (prompt: string) => {
  userInput.value = prompt
}

// ==================== 工具函数 ====================
/**
 * 智能检测用户输入中的代码生成类型
 * 只检测明确的技术栈指定，不检测模糊的描述性词汇
 */
const detectCodeGenType = (prompt: string): string | null => {
  const lowerPrompt = prompt.toLowerCase()
  
  if (CODE_GEN_TYPE_KEYWORDS.vue.some(keyword => lowerPrompt.includes(keyword))) {
    return 'vue_project'
  }
  
  if (CODE_GEN_TYPE_KEYWORDS.multiFile.some(keyword => lowerPrompt.includes(keyword))) {
    return 'multi_file'
  }
  
  if (CODE_GEN_TYPE_KEYWORDS.html.some(keyword => lowerPrompt.includes(keyword))) {
    return 'html'
  }
  
  return null
}

/**
 * 获取最终的代码生成类型
 * 优先级：用户输入中明确指定 > 左下角选择器
 */
const getFinalCodeGenType = (userPrompt: string, selectedType: string): string => {
  const detectedType = detectCodeGenType(userPrompt)
  
  if (detectedType) {
    return detectedType
  }
  
  return APP_TYPE_API_MAP[selectedType] || selectedType.toLowerCase()
}

// ==================== 计算属性 ====================
const appTypeLabel = computed(() => {
  return APP_TYPE_DISPLAY_MAP[customAppForm.appType] || DEFAULT_APP_TYPE
})

// ==================== 自定义应用配置 ====================
const confirmCustomApp = () => {
  customDropdownVisible.value = false
  message.success('配置已保存')
}

const cancelCustomApp = () => {
  customDropdownVisible.value = false
  customAppForm.appName = ''
  customAppForm.appType = DEFAULT_APP_TYPE
}

// ==================== 应用创建 ====================
/**
 * 构建应用创建请求参数
 */
const buildCreateAppRequest = (imageIds?: number[]) => {
  const requestData: {
    initPrompt: string
    appName?: string
    codeGenType: string
    imageIds?: number[]
  } = {
    initPrompt: userPrompt.value.trim(),
    codeGenType: getFinalCodeGenType(userPrompt.value, customAppForm.appType)
  }

  if (customAppForm.appName?.trim()) {
    requestData.appName = customAppForm.appName.trim()
  }

  // 如果有图片ID,添加到请求中
  if (imageIds && imageIds.length > 0) {
    requestData.imageIds = imageIds
    // 如果有图片且用户没有明确指定类型,强制使用vue_project类型
    const detectedType = detectCodeGenType(userPrompt.value)
    if (!detectedType && requestData.codeGenType === APP_TYPE_API_MAP[DEFAULT_APP_TYPE]) {
      requestData.codeGenType = 'vue_project'
    }
  }

  return requestData
}

/**
 * 创建应用
 */
const createApp = async () => {
  if (!userPrompt.value.trim() && userImages.value.length === 0) {
    message.warning('请输入应用描述或上传图片')
    return
  }

  if (!loginUserStore.loginUser.id) {
    message.warning('请先登录')
    await router.push('/user/login')
    return
  }

  creating.value = true
  try {
    let imageIds: number[] = []
    
    // 1. 如果有图片，先上传图片（使用临时appId=0）
    if (userImages.value.length > 0) {
      console.log('开始上传图片...', userImages.value.length, '张')
      const uploadResults = await uploadImagesBeforeCreate(userImages.value)
      imageIds = uploadResults.filter(id => id !== null) as number[]
      console.log('图片上传完成，获得', imageIds.length, '个图片ID:', imageIds)
    }
    
    // 2. 创建应用（包含imageIds）
    const requestData = buildCreateAppRequest(imageIds)
    console.log('创建应用请求参数:', requestData)
    const res = await addApp(requestData)

    if (res.data.code === 0 && res.data.data) {
      const appId = String(res.data.data)
      console.log('应用创建成功，ID:', appId)
      
      message.success('应用创建成功')
      
      // 3. 跳转到对话页面，携带参数指示自动发送
      const query: Record<string, string> = {}
      if (imageIds.length > 0) {
        query.imageIds = imageIds.join(',')
        query.autoSend = '1'
      }
      
      await router.push({
        path: `/app/chat/${appId}`,
        query
      })
    } else {
      message.error('创建失败：' + res.data.message)
    }
  } catch (error) {
    console.error('创建应用失败：', error)
    message.error('创建失败，请重试')
  } finally {
    creating.value = false
  }
}

/**
 * 在创建应用前上传图片（使用临时appId）
 */
const uploadImagesBeforeCreate = async (images: any[]): Promise<(number | null)[]> => {
  try {
    const uploadPromises = images.map(async (img) => {
      // 如果图片已经有serverId，说明已经上传过了
      if (img.serverId) {
        return img.serverId
      }
      
      // 需要上传新图片，使用appId=0表示临时上传
      if (img.file) {
        try {
          const uploadRes = await uploadAppImage(img.file, '0', img.name)
          if (uploadRes.data.code === 0 && uploadRes.data.data) {
            console.log('图片上传成功:', img.name, '-> ID:', uploadRes.data.data.id)
            return parseInt(uploadRes.data.data.id)
          } else {
            console.error('图片上传失败:', img.name, uploadRes.data.message)
            return null
          }
        } catch (error) {
          console.error('上传图片异常:', img.name, error)
          return null
        }
      }
      return null
    })
    
    return await Promise.all(uploadPromises)
  } catch (error) {
    console.error('批量上传图片失败:', error)
    message.warning('部分图片上传失败')
    return []
  }
}

/**
 * 上传图片到应用
 */
const uploadImagesForApp = async (appId: string, images: any[]) => {
  try {
    const uploadPromises = images.map(async (img) => {
      // 如果图片已经有serverId，说明已经上传过了
      if (img.serverId) {
        return img.serverId
      }
      
      // 需要上传新图片
      if (img.file) {
        const uploadRes = await uploadAppImage(img.file, appId, img.name)
        if (uploadRes.data.code === 0 && uploadRes.data.data) {
          return uploadRes.data.data.id
        }
      }
      return null
    })
    
    const imageIds = await Promise.all(uploadPromises)
    const validImageIds = imageIds.filter(id => id !== null)
    
    console.log(`已为应用 ${appId} 上传 ${validImageIds.length} 张图片`)
    return validImageIds
  } catch (error) {
    console.error('上传图片失败：', error)
    message.warning('部分图片上传失败，但应用已创建')
    return []
  }
}

// ==================== 应用列表加载 ====================
/**
 * 加载我的应用列表
 */
const loadMyApps = async () => {
  if (!loginUserStore.loginUser.id) return

  try {
    const res = await listMyAppVoByPage({
      pageNum: myAppsPage.current,
      pageSize: myAppsPage.pageSize,
      ...APP_LIST_QUERY_CONFIG
    })

    if (res.data.code === 0 && res.data.data) {
      myApps.value = res.data.data.records || []
      myAppsPage.total = res.data.data.totalRow || 0
    }
  } catch (error) {
    console.error('加载我的应用失败：', error)
  }
}

/**
 * 加载精选应用列表
 */
const loadFeaturedApps = async () => {
  try {
    const res = await listGoodAppVoByPage({
      pageNum: featuredAppsPage.current,
      pageSize: featuredAppsPage.pageSize,
      ...APP_LIST_QUERY_CONFIG
    })

    if (res.data.code === 0 && res.data.data) {
      featuredApps.value = res.data.data.records || []
      featuredAppsPage.total = res.data.data.totalRow || 0
    }
  } catch (error) {
    console.error('加载精选应用失败：', error)
  }
}

// ==================== 应用操作 ====================
/**
 * 打开部署的应用
 */
const openDeployedApp = (deployKey: string) => {
  const url = getDeployUrl(deployKey)
  window.open(url, '_blank')
}

/**
 * 查看对话
 */
const viewChat = (appId: string | number | undefined) => {
  if (appId) {
    router.push(`/app/chat/${appId}?view=1`)
  }
}

/**
 * 查看作品
 */
const viewWork = (app: API.AppVO) => {
  if (app.deployKey) {
    openDeployedApp(app.deployKey)
  }
}

/**
 * 编辑应用
 */
const editApp = (app: API.AppVO) => {
  router.push(`/app/edit/${app.id}`)
}

/**
 * 预览应用
 */
const previewApp = (app: API.AppVO) => {
  if (app.deployKey) {
    openDeployedApp(app.deployKey)
  }
}

/**
 * 跳转到部署页面
 */
const deployApp = (app: API.AppVO) => {
  router.push(`/app/edit/${app.id}`)
}

// ==================== 应用删除 ====================
/**
 * 显示删除确认弹窗
 */
const deleteAppAction = (app: API.AppVO) => {
  deleteAppData.value = app
  deleteModalVisible.value = true
}

/**
 * 确认删除应用
 */
const confirmDeleteApp = async () => {
  if (!deleteAppData.value) return

  deleteLoading.value = true
  try {
    const res = await deleteApp({ id: deleteAppData.value.id })
    if (res.data.code === 0) {
      message.success('应用删除成功')
      deleteModalVisible.value = false
      deleteAppData.value = null
      await loadMyApps()
    } else {
      message.error('删除失败：' + res.data.message)
    }
  } catch (error) {
    console.error('删除应用失败：', error)
    message.error('删除失败，请重试')
  } finally {
    deleteLoading.value = false
  }
}

/**
 * 取消删除
 */
const cancelDeleteApp = () => {
  deleteModalVisible.value = false
  deleteAppData.value = null
}

// ==================== 页面初始化 ====================
/**
 * 鼠标跟随光效处理
 */
const setupMouseFollowEffect = () => {
  const handleMouseMove = (e: MouseEvent) => {
    const { clientX, clientY } = e
    const { innerWidth, innerHeight } = window
    const x = (clientX / innerWidth) * 100
    const y = (clientY / innerHeight) * 100

    document.documentElement.style.setProperty('--mouse-x', `${x}%`)
    document.documentElement.style.setProperty('--mouse-y', `${y}%`)
  }

  document.addEventListener('mousemove', handleMouseMove)

  return () => {
    document.removeEventListener('mousemove', handleMouseMove)
  }
}

/**
 * 页面挂载时初始化
 */
onMounted(() => {
  loadMyApps()
  loadFeaturedApps()
  setupMouseFollowEffect()
})
</script>

<template>
  <div id="homePage">
    <div class="container">
      <!-- 网站标题和描述 -->
      <div class="hero-section">
        <h1 class="hero-title">AI 应用生成平台</h1>
        <p class="hero-description">让创意瞬间变为现实，AI助力你的每一个想法</p>
      </div>

      <!-- 用户提示词输入框 -->
      <div class="input-section">
        <div class="input-wrapper">
          <ImageUploader 
            ref="imageUploaderRef"
            :max-count="5" 
            :max-size="10" 
            @change="onImagesChange" 
            @upload="onImagesUpload" 
          />
          <a-textarea
            v-model:value="userInput"
            placeholder="请描述你想生成的网站，支持上传或粘贴图片"
            :rows="4"
            :maxlength="1000"
            class="prompt-input"
            @keydown="handleKeydown"
          />
          <div class="input-bottom">
            <div class="left-actions">
              <a-tooltip title="添加附件">
                <a-button type="text" shape="circle" class="action-btn" @click="triggerImageUpload">
                  <template #icon>
                    <PaperClipOutlined />
                  </template>
                </a-button>
              </a-tooltip>
              <a-tooltip title="截图生成前端应用">
                <a-button type="text" shape="circle" class="action-btn screenshot-btn" @click="handleScreenshot">
                  <template #icon>
                    <ScissorOutlined />
                  </template>
                </a-button>
              </a-tooltip>
              <a-tooltip :title="isListening ? '停止语音输入' : '语音输入'">
                <a-button
                  type="text"
                  shape="circle"
                  class="action-btn voice-btn"
                  :class="{ 'listening': isListening }"
                  @click="toggleListening"
                >
                  <template #icon>
                    <AudioOutlined v-if="!isListening" />
                    <span v-else class="loading-icon">⏹</span>
                  </template>
                </a-button>
              </a-tooltip>
              <a-dropdown
                v-model:open="customDropdownVisible"
                :trigger="['click']"
                placement="bottomLeft"
                :overlay-style="{ width: '320px' }"
              >
                <a-button type="text" class="custom-btn">
                  <template #icon>
                    <SettingOutlined />
                  </template>
                  {{ appTypeLabel }}
                </a-button>
                <template #overlay>
                  <div class="custom-dropdown-content">
                    <div class="custom-form">
                      <div class="form-item">
                        <label class="form-label">应用名称（可选）</label>
                        <a-input
                          v-model:value="customAppForm.appName"
                          placeholder="请输入应用名称"
                          class="form-input"
                        />
                      </div>
                      <div class="form-item">
                        <label class="form-label">应用类型</label>
                        <a-select
                          v-model:value="customAppForm.appType"
                          placeholder="请选择生成类型"
                          class="form-select"
                        >
                          <a-select-option value="HTML">原生 HTML 模式</a-select-option>
                          <a-select-option value="MULTI_FILE">原生 多文件 模式</a-select-option>
                          <a-select-option value="VUE_PROJECT">Vue 项目模式</a-select-option>
                        </a-select>
                      </div>
                    </div>
                    <div class="dropdown-actions">
                      <a-button @click="cancelCustomApp" class="reset-btn">
                        重置
                      </a-button>
                      <a-button type="primary" @click="confirmCustomApp" class="confirm-btn">
                        确定
                      </a-button>
                    </div>
                  </div>
                </template>
              </a-dropdown>
            </div>
          </div>
        </div>
        <div class="input-actions">
          <a-button type="primary" size="large" @click="send" :loading="creating || isSending">
            <template #icon>
              <span>↑</span>
            </template>
          </a-button>
        </div>
      </div>

      <!-- 快捷按钮 -->
      <div class="quick-actions">
        <a-button
          type="default"
          @click="
            setPrompt(
              '创建一个现代化的个人博客网站，包含文章列表、详情页、分类标签、搜索功能、评论系统和个人简介页面。采用简洁的设计风格，支持响应式布局，文章支持Markdown格式，首页展示最新文章和热门推荐。',
            )
          "
          >个人博客网站</a-button
        >
        <a-button
          type="default"
          @click="
            setPrompt(
              '设计一个专业的企业官网，包含公司介绍、产品服务展示、新闻资讯、联系我们等页面。采用商务风格的设计，包含轮播图、产品展示卡片、团队介绍、客户案例展示，支持多语言切换和在线客服功能。',
            )
          "
          >企业官网</a-button
        >
        <a-button
          type="default"
          @click="
            setPrompt(
              '构建一个功能完整的在线商城，包含商品展示、购物车、用户注册登录、订单管理、支付结算等功能。设计现代化的商品卡片布局，支持商品搜索筛选、用户评价、优惠券系统和会员积分功能。',
            )
          "
          >在线商城</a-button
        >
        <a-button
          type="default"
          @click="
            setPrompt(
              '制作一个精美的作品展示网站，适合设计师、摄影师、艺术家等创作者。包含作品画廊、项目详情页、个人简历、联系方式等模块。采用瀑布流或网格布局展示作品，支持图片放大预览和作品分类筛选。',
            )
          "
          >作品展示网站</a-button
        >
        <a-button
          type="default"
          @click="
            setPrompt(
              '创建一个功能完整的待办事项列表单文件应用，包含添加任务、标记完成、删除任务和本地存储功能。',
            )
          "
          >待办事项列表</a-button
        >
      </div>

      <!-- 我的作品 -->
      <div class="section">
        <h2 class="section-title">我的作品</h2>
        <div class="app-grid">
          <AppCard
            v-for="app in myApps"
            :key="app.id"
            :app="app"
            @view-chat="viewChat"
            @view-work="viewWork"
            @edit="editApp"
            @preview="previewApp"
            @deploy="deployApp"
            @delete="deleteAppAction"
          />
        </div>
        <div class="pagination-wrapper">
          <a-pagination
            v-model:current="myAppsPage.current"
            v-model:page-size="myAppsPage.pageSize"
            :total="myAppsPage.total"
            :show-size-changer="false"
            :show-total="(total: number) => `共 ${total} 个应用`"
            @change="loadMyApps"
          />
        </div>
      </div>

      <!-- 精选案例 -->
      <div class="section">
        <h2 class="section-title">精选案例</h2>
        <div class="featured-grid">
          <AppCard
            v-for="app in featuredApps"
            :key="app.id"
            :app="app"
            :featured="true"
            @view-chat="viewChat"
            @view-work="viewWork"
          />
        </div>
        <div class="pagination-wrapper">
          <a-pagination
            v-model:current="featuredAppsPage.current"
            v-model:page-size="featuredAppsPage.pageSize"
            :total="featuredAppsPage.total"
            :show-size-changer="false"
            :show-total="(total: number) => `共 ${total} 个案例`"
            @change="loadFeaturedApps"
          />
        </div>
      </div>
    </div>


    <!-- 删除确认弹窗 -->
    <a-modal
      v-model:open="deleteModalVisible"
      title="确认删除"
      :width="400"
      @ok="confirmDeleteApp"
      @cancel="cancelDeleteApp"
      :confirm-loading="deleteLoading"
      ok-text="确定删除"
      cancel-text="取消"
    >
      <div class="delete-modal-content">
        <div class="delete-icon">
          <ExclamationCircleOutlined style="font-size: 24px; color: #faad14;" />
        </div>
        <div class="delete-message">
          <p>确定要删除应用"{{ deleteAppData?.appName || '未命名应用' }}"吗？</p>
          <p class="delete-warning">此操作不可恢复。</p>
        </div>
      </div>
    </a-modal>
  </div>
</template>

<style scoped>
#homePage {
  width: 100%;
  margin: 0;
  padding: 0;
  min-height: 100vh;
  background:
    linear-gradient(180deg, #fafdff 0%, #f3f7fa 8%, #e8eef3 20%, #dbe6ee 100%),
    radial-gradient(circle at 20% 80%, rgba(59, 130, 246, 0.08) 0%, transparent 50%),
    radial-gradient(circle at 80% 20%, rgba(139, 92, 246, 0.06) 0%, transparent 50%),
    radial-gradient(circle at 40% 40%, rgba(16, 185, 129, 0.04) 0%, transparent 50%);
  position: relative;
  overflow-x: hidden;
  overflow-y: auto;
}

/* 科技感网格背景 */
#homePage::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-image:
    linear-gradient(rgba(59, 130, 246, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(59, 130, 246, 0.05) 1px, transparent 1px),
    linear-gradient(rgba(139, 92, 246, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(139, 92, 246, 0.04) 1px, transparent 1px);
  background-size:
    100px 100px,
    100px 100px,
    20px 20px,
    20px 20px;
  pointer-events: none;
  animation: gridFloat 20s ease-in-out infinite;
}

/* 动态光效 */
#homePage::after {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background:
    radial-gradient(
      600px circle at var(--mouse-x, 50%) var(--mouse-y, 50%),
      rgba(59, 130, 246, 0.08) 0%,
      rgba(139, 92, 246, 0.06) 40%,
      transparent 80%
    ),
    linear-gradient(45deg, transparent 30%, rgba(59, 130, 246, 0.04) 50%, transparent 70%),
    linear-gradient(-45deg, transparent 30%, rgba(139, 92, 246, 0.04) 50%, transparent 70%);
  pointer-events: none;
  animation: lightPulse 8s ease-in-out infinite alternate;
}

@keyframes gridFloat {
  0%,
  100% {
    transform: translate(0, 0);
  }
  50% {
    transform: translate(5px, 5px);
  }
}

@keyframes lightPulse {
  0% {
    opacity: 0.3;
  }
  100% {
    opacity: 0.7;
  }
}

.container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
  position: relative;
  z-index: 2;
  width: 100%;
  box-sizing: border-box;
}

/* 移除居中光束效果 */

/* 英雄区域 */
.hero-section {
  text-align: center;
  padding: 80px 0 60px;
  margin-bottom: 28px;
  color: #1e293b;
  position: relative;
  overflow: hidden;
}

.hero-section::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  /* background:
    radial-gradient(ellipse 800px 400px at center, rgba(99, 102, 241, 0.12) 0%, transparent 70%),
    linear-gradient(45deg, transparent 30%, rgba(139, 92, 246, 0.06) 50%, transparent 70%),
    linear-gradient(-45deg, transparent 30%, rgba(168, 85, 247, 0.04) 50%, transparent 70%); */
  animation: heroGlow 10s ease-in-out infinite alternate;
}

@keyframes heroGlow {
  0% {
    opacity: 0.6;
    transform: scale(1);
  }
  100% {
    opacity: 1;
    transform: scale(1.02);
  }
}

@keyframes rotate {
  0% {
    transform: translate(-50%, -50%) rotate(0deg);
  }
  100% {
    transform: translate(-50%, -50%) rotate(360deg);
  }
}

.hero-title {
  font-size: 64px;
  font-weight: 800;
  margin: 0 0 24px;
  line-height: 1.1;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 50%, #a855f7 100%);
  background-size: 200% 200%;
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  letter-spacing: -2px;
  position: relative;
  z-index: 2;
  animation: titleShimmer 4s ease-in-out infinite;
  text-shadow: 0 8px 32px rgba(99, 102, 241, 0.3);
}

@keyframes titleShimmer {
  0%,
  100% {
    background-position: 0% 50%;
  }
  50% {
    background-position: 100% 50%;
  }
}

.hero-description {
  font-size: 22px;
  margin: 0 0 40px;
  opacity: 0.85;
  color: var(--text-muted);
  position: relative;
  z-index: 2;
  font-weight: 500;
  line-height: 1.6;
  max-width: 600px;
  margin-left: auto;
  margin-right: auto;
}

/* 输入区域 */
.input-section {
  position: relative;
  margin: 0 auto 24px;
  max-width: 800px;
}

.prompt-input {
  border-radius: 20px;
  border: 2px solid rgba(99, 102, 241, 0.1);
  font-size: 16px;
  padding: 24px 70px 24px 24px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(20px);
  box-shadow: 0 12px 48px rgba(99, 102, 241, 0.15);
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  line-height: 1.5;
}

.prompt-input:focus {
  background: rgba(255, 255, 255, 1);
  box-shadow: 0 20px 60px rgba(99, 102, 241, 0.25);
  border-color: rgba(99, 102, 241, 0.3);
  transform: translateY(-4px) scale(1.01);
}

.input-wrapper {
  position: relative;
}

.input-bottom {
  position: absolute;
  bottom: 12px;
  left: 12px;
  display: flex;
  align-items: center;
}

.left-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.action-btn {
  color: #6366f1;
  font-size: 16px;
  padding: 4px;
  height: auto;
  border: none;
  background: transparent;
  transition: all 0.3s;
}

.action-btn.voice-btn.listening {
  color: #ff4d4f;
  background: rgba(255, 77, 79, 0.1);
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
  font-size: 14px;
  animation: blink 1s ease-in-out infinite;
}

@keyframes blink {
  0%, 50% { opacity: 1; }
  51%, 100% { opacity: 0.3; }
}

.action-btn:hover {
  color: #4f46e5;
  background: rgba(99, 102, 241, 0.1);
  border-radius: 50%;
}

.custom-btn {
  color: #6366f1;
  font-size: 14px;
  padding: 4px 8px;
  height: auto;
  border: none;
  background: transparent;
  transition: all 0.3s;
}

.custom-btn:hover {
  color: #4f46e5;
  background: rgba(99, 102, 241, 0.1);
  border-radius: 6px;
}

.input-actions {
  position: absolute;
  bottom: 12px;
  right: 12px;
  display: flex;
  gap: 8px;
  align-items: center;
}

/* 快捷按钮 */
.quick-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
  margin-bottom: 60px;
  flex-wrap: wrap;
}

.quick-actions .ant-btn {
  border-radius: 25px;
  padding: 8px 20px;
  height: auto;
  background: rgba(255, 255, 255, 0.85);
  border: 1px solid rgba(99, 102, 241, 0.25);
  color: #6366f1;
  backdrop-filter: blur(15px);
  transition: all 0.3s;
  position: relative;
  overflow: hidden;
}

.quick-actions .ant-btn::before {
  content: '';
  position: absolute;
  top: 0;
  left: -100%;
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, transparent, rgba(99, 102, 241, 0.08), transparent);
  transition: left 0.5s;
}

.quick-actions .ant-btn:hover::before {
  left: 100%;
}

.quick-actions .ant-btn:hover {
  background: rgba(255, 255, 255, 0.95);
  border-color: rgba(99, 102, 241, 0.4);
  color: #6366f1;
  transform: translateY(-2px);
  box-shadow: 0 8px 25px rgba(99, 102, 241, 0.2);
}

/* 区域标题 */
.section {
  margin-bottom: 60px;
}

.section-title {
  font-size: 32px;
  font-weight: 600;
  margin-bottom: 32px;
  color: var(--text);
}

/* 我的作品网格 */
.app-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 24px;
  margin-bottom: 32px;
}

/* 精选案例网格 */
.featured-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 24px;
  margin-bottom: 32px;
}

/* 分页 */
.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 32px;
}

/* 响应式设计 */

/* 桌面端 - 大屏幕 */
@media (min-width: 1200px) {
  .container {
    max-width: 1800px;
    padding: 24px;
  }

  .hero-title {
    font-size: 64px;
  }

  .hero-description {
    font-size: 22px;
  }

  .app-grid,
  .featured-grid {
    grid-template-columns: repeat(auto-fill, minmax(380px, 1fr));
  }
}

/* 平板端 - 横屏 */
@media (max-width: 1024px) and (min-width: 769px) {
  .container {
    max-width: 100%;
    padding: 20px;
  }

  .hero-title {
    font-size: 48px;
  }

  .hero-description {
    font-size: 18px;
  }

  .app-grid,
  .featured-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 20px;
  }

  .quick-actions {
    flex-wrap: wrap;
    gap: 10px;
  }

  .quick-actions .ant-btn {
    font-size: 14px;
    padding: 6px 16px;
  }
}

/* 平板端 - 竖屏 */
@media (max-width: 768px) and (min-width: 481px) {
  .container {
    padding: 16px;
  }

  .hero-title {
    font-size: 40px;
  }

  .hero-description {
    font-size: 17px;
  }

  .app-grid,
  .featured-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 16px;
  }

  .quick-actions {
    justify-content: center;
    flex-wrap: wrap;
    gap: 8px;
  }

  .quick-actions .ant-btn {
    font-size: 13px;
    padding: 6px 14px;
  }

  .input-section {
    margin: 0 auto 20px;
    max-width: 90%;
  }

  .prompt-input {
    font-size: 16px;
    padding: 16px 50px 16px 16px;
  }

  .hero-section {
    padding: 50px 0 45px;
  }

  .section-title {
    font-size: 28px;
  }
}

/* 移动端 - 大屏手机 */
@media (max-width: 480px) {
  .container {
    padding: 12px;
  }

  .hero-title {
    font-size: 32px;
    line-height: 1.1;
  }

  .hero-description {
    font-size: 15px;
  }

  .hero-section {
    padding: 40px 0 35px;
  }

  .app-grid,
  .featured-grid {
    grid-template-columns: 1fr;
    gap: 12px;
  }

  .quick-actions {
    flex-direction: column;
    align-items: center;
    gap: 8px;
  }

  .quick-actions .ant-btn {
    width: 100%;
    max-width: 280px;
    font-size: 14px;
    padding: 10px 16px;
  }

  .input-section {
    max-width: 100%;
  }

  .prompt-input {
    font-size: 16px;
    padding: 14px 45px 14px 14px;
    rows: 3;
  }

  .section-title {
    font-size: 24px;
  }

  .input-bottom {
    bottom: 8px;
    left: 8px;
  }

  .input-actions {
    bottom: 8px;
    right: 8px;
  }

  .action-btn {
    width: 28px;
    height: 28px;
    font-size: 14px;
  }
}

/* 移动端 - 小屏手机 */
@media (max-width: 360px) {
  .container {
    padding: 8px;
  }

  .hero-title {
    font-size: 28px;
  }

  .hero-description {
    font-size: 14px;
  }

  .hero-section {
    padding: 30px 0 25px;
  }

  .section-title {
    font-size: 20px;
  }

  .quick-actions .ant-btn {
    font-size: 13px;
    padding: 8px 12px;
  }

  .prompt-input {
    padding: 12px 40px 12px 12px;
  }
}

/* 自定义应用下拉菜单样式 */
.custom-dropdown-content {
  background: white;
  border-radius: 12px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.12);
  padding: 20px;
  border: 1px solid #f0f0f0;
}

.custom-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-bottom: 16px;
}

.form-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form-label {
  font-size: 13px;
  font-weight: 500;
  color: #374151;
  margin: 0;
}

.form-input,
.form-select {
  border-radius: 6px;
  border: 1px solid #d1d5db;
  font-size: 13px;
  transition: all 0.2s;
}

.form-input:focus,
.form-select:focus {
  border-color: #6366f1;
  box-shadow: 0 0 0 2px rgba(99, 102, 241, 0.1);
  outline: none;
}

/* 修复下拉选择框的边框问题 */
.custom-dropdown-content :deep(.ant-select) {
  border: none !important;
  box-shadow: none !important;
}

.custom-dropdown-content :deep(.ant-select .ant-select-selector) {
  border: 1px solid #d1d5db !important;
  border-radius: 6px !important;
  box-shadow: none !important;
}

.custom-dropdown-content :deep(.ant-select-focused .ant-select-selector) {
  border-color: #6366f1 !important;
  box-shadow: 0 0 0 2px rgba(99, 102, 241, 0.1) !important;
}

.dropdown-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding-top: 12px;
  border-top: 1px solid #f3f4f6;
}

.reset-btn {
  border-radius: 6px;
  height: 32px;
  padding: 0 16px;
  font-size: 13px;
  font-weight: 500;
  border: 1px solid #d1d5db;
  background: white;
  color: #6b7280;
}

.reset-btn:hover {
  border-color: #9ca3af;
  color: #374151;
}

.confirm-btn {
  border-radius: 6px;
  height: 32px;
  padding: 0 16px;
  font-size: 13px;
  font-weight: 500;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  border: none;
  color: white;
}

.confirm-btn:hover {
  background: linear-gradient(135deg, #5b5bd6 0%, #7c3aed 100%);
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(99, 102, 241, 0.3);
}

/* 删除确认弹窗样式 */
.delete-modal-content {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 8px 0;
}

.delete-icon {
  flex-shrink: 0;
  margin-top: 2px;
}

.delete-message {
  flex: 1;
}

.delete-message p {
  margin: 0 0 8px 0;
  font-size: 14px;
  color: var(--text);
}

.delete-warning {
  color: #718096 !important;
  font-size: 13px !important;
}

/* 暗色主题样式 */
:global(.theme-dark) #homePage {
  background:
    linear-gradient(180deg, #111827 0%, #0f172a 8%, #0b1220 100%);
}

:global(.theme-dark) #homePage::before {
  background-image:
    linear-gradient(rgba(59, 130, 246, 0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(59, 130, 246, 0.08) 1px, transparent 1px),
    linear-gradient(rgba(139, 92, 246, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(139, 92, 246, 0.06) 1px, transparent 1px);
}

:global(.theme-dark) #homePage::after {
  background:
    radial-gradient(
      600px circle at var(--mouse-x, 50%) var(--mouse-y, 50%),
      rgba(59, 130, 246, 0.12) 0%,
      rgba(139, 92, 246, 0.08) 40%,
      transparent 80%
    ),
    linear-gradient(45deg, transparent 30%, rgba(59, 130, 246, 0.06) 50%, transparent 70%),
    linear-gradient(-45deg, transparent 30%, rgba(139, 92, 246, 0.06) 50%, transparent 70%);
}

:global(.theme-dark) .hero-title {
  background: linear-gradient(135deg, #60a5fa 0%, #a78bfa 50%, #c084fc 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

:global(.theme-dark) .hero-description {
  color: #94a3b8;
}

:global(.theme-dark) .section-title {
  color: #f1f5f9;
}

:global(.theme-dark) .prompt-input {
  background: rgba(30, 41, 59, 0.95);
  color: #f1f5f9;
  border: 1px solid #334155;
}

:global(.theme-dark) .prompt-input:focus {
  background: rgba(30, 41, 59, 1);
  border-color: #60a5fa;
  box-shadow: 0 0 0 2px rgba(96, 165, 250, 0.2);
}

:global(.theme-dark) .prompt-input::placeholder {
  color: #64748b;
}

:global(.theme-dark) .action-btn {
  color: #94a3b8;
}

:global(.theme-dark) .action-btn:hover {
  color: #60a5fa;
  background: rgba(96, 165, 250, 0.1);
}

:global(.theme-dark) .custom-btn {
  color: #94a3b8;
}

:global(.theme-dark) .custom-btn:hover {
  color: #60a5fa;
  background: rgba(96, 165, 250, 0.1);
}





:global(.theme-dark) .custom-dropdown-content {
  background: #1e293b;
  border-color: #334155;
}

:global(.theme-dark) .form-label {
  color: #e2e8f0;
}

:global(.theme-dark) .form-input,
:global(.theme-dark) .form-select {
  background: #334155;
  border-color: #475569;
  color: #f1f5f9;
}

:global(.theme-dark) .form-input:focus,
:global(.theme-dark) .form-select:focus {
  border-color: #60a5fa;
  box-shadow: 0 0 0 2px rgba(96, 165, 250, 0.1);
}

:global(.theme-dark) .custom-dropdown-content :deep(.ant-select .ant-select-selector) {
  background: #334155 !important;
  border-color: #475569 !important;
  color: #f1f5f9 !important;
}

:global(.theme-dark) .custom-dropdown-content :deep(.ant-select-focused .ant-select-selector) {
  border-color: #60a5fa !important;
  box-shadow: 0 0 0 2px rgba(96, 165, 250, 0.1) !important;
}

:global(.theme-dark) .dropdown-actions {
  border-color: #334155;
}

:global(.theme-dark) .reset-btn {
  background: #334155;
  border-color: #475569;
  color: #94a3b8;
}

:global(.theme-dark) .reset-btn:hover {
  border-color: #64748b;
  color: #e2e8f0;
}

:global(.theme-dark) .confirm-btn {
  background: linear-gradient(135deg, #60a5fa 0%, #a78bfa 100%);
}

:global(.theme-dark) .confirm-btn:hover {
  background: linear-gradient(135deg, #3b82f6 0%, #8b5cf6 100%);
}

:global(.theme-dark) .delete-modal-content {
  color: #f1f5f9;
}

:global(.theme-dark) .delete-message p {
  color: #e2e8f0;
}

:global(.theme-dark) .delete-warning {
  color: #94a3b8 !important;
}



:global(.theme-dark) .app-grid,
:global(.theme-dark) .featured-grid {
  /* 确保卡片在暗色模式下也正常显示 */
}
</style>
