<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { useLoginUserStore } from '@/stores/loginUser'
import { addApp, listMyAppVoByPage, listGoodAppVoByPage, deleteApp } from '@/api/appController'
import { useImageStore, type ImageItem } from '@/stores/imageStore'
import { API_BASE_URL } from '@/config/env'
import HeroSection from '@/components/HeroSection.vue'
import ModernAppCard from '@/components/ModernAppCard.vue'
import McpConfigDrawer from '@/components/extension/mcp/McpConfigDrawer.vue'
import { useScreenCapture } from '@/composables/useScreenCapture'
import {
  ThunderboltOutlined,
  SafetyOutlined,
  GlobalOutlined,
  CodeOutlined,
  ArrowRightOutlined,
  ExclamationCircleOutlined
} from '@ant-design/icons-vue'

const router = useRouter()
const loginUserStore = useLoginUserStore()
const imageStore = useImageStore()

// State
const userInput = ref('')
const creating = ref(false)
const myApps = ref<API.AppVO[]>([])
const featuredApps = ref<API.AppVO[]>([])
const deleteModalVisible = ref(false)
const deleteAppData = ref<API.AppVO | null>(null)
const deleteLoading = ref(false)
const selectedCodeGenType = ref('html')
const appName = ref('')

// MCP Config
const mcpConfigVisible = ref(false)

// Screen capture
const { capture } = useScreenCapture()

// Voice input handler
const handleVoiceInput = (transcript: string) => {
  userInput.value += transcript
  message.success('语音输入已添加')
}

// Screenshot handler
const handleScreenshot = async () => {
  const res = await capture()
  if (res.success) {
    message.success('已添加屏幕截图')
  } else if (res.manual) {
    message.info(res.instruction || '请使用系统截图工具截图后粘贴')
  }
}

// App type change handler
const handleAppTypeChange = (type: string, name?: string) => {
  const typeMap: Record<string, string> = {
    'HTML': 'html',
    'MULTI_FILE': 'multi_file',
    'VUE_PROJECT': 'vue_project'
  }
  selectedCodeGenType.value = typeMap[type] || 'html'
  if (name !== undefined) {
    appName.value = name
  }
}

// MCP config handler
const handleOpenMcpConfig = () => {
  mcpConfigVisible.value = true
}

// Features list
const features = [
  {
    icon: ThunderboltOutlined,
    title: '极速生成',
    description: '基于先进的 AI 模型，几分钟内生成完整可用的应用代码'
  },
  {
    icon: CodeOutlined,
    title: '多模式支持',
    description: '支持 HTML 单页、Vue 项目、多文件结构等多种生成模式'
  },
  {
    icon: SafetyOutlined,
    title: '质量保障',
    description: '内置代码质量检查，确保生成的代码规范、可维护'
  },
  {
    icon: GlobalOutlined,
    title: '一键部署',
    description: '生成的应用可一键部署到云端，立即获得可访问链接'
  }
]

// Load apps
const loadMyApps = async () => {
  if (!loginUserStore.loginUser.id) return
  try {
    const res = await listMyAppVoByPage({
      pageNum: 1,
      pageSize: 6,
      sortField: 'createTime',
      sortOrder: 'desc'
    })
    if (res.data.code === 0 && res.data.data) {
      myApps.value = res.data.data.records || []
    }
  } catch (error) {
    console.error('加载我的应用失败:', error)
  }
}

const loadFeaturedApps = async () => {
  try {
    const res = await listGoodAppVoByPage({
      pageNum: 1,
      pageSize: 6,
      sortField: 'createTime',
      sortOrder: 'desc'
    })
    if (res.data.code === 0 && res.data.data) {
      featuredApps.value = res.data.data.records || []
    }
  } catch (error) {
    console.error('加载精选应用失败:', error)
  }
}

// Create app
const createApp = async () => {
  if (!userInput.value.trim()) {
    message.warning('请输入应用描述')
    return
  }

  if (!loginUserStore.loginUser.id) {
    message.warning('请先登录')
    router.push('/user/login')
    return
  }

  creating.value = true
  try {
    const uploadedImages = imageStore.getUploadedImages()
    const imageIds = uploadedImages
      .map(img => img.serverId)
      .filter(id => id != null) as number[]

    const res = await addApp({
      initPrompt: userInput.value.trim(),
      appName: appName.value.trim() || undefined,
      codeGenType: selectedCodeGenType.value,
      imageIds: imageIds.length > 0 ? imageIds : undefined
    })

    if (res.data.code === 0 && res.data.data) {
      message.success('应用创建成功')
      router.push(`/app/chat/${res.data.data}`)
    } else {
      message.error(res.data.message || '创建失败')
    }
  } catch (error) {
    console.error('创建应用失败:', error)
    message.error('创建失败，请重试')
  } finally {
    creating.value = false
  }
}

// Image upload
const handleImageUpload = () => {
  // Trigger image upload - implementation depends on your ImageUploader component
  message.info('图片上传功能')
}

// App actions
const viewChat = (app: API.AppVO) => {
  router.push(`/app/chat/${app.id}?view=1`)
}

const previewApp = (app: API.AppVO) => {
  if (app.deployKey) {
    window.open(`https://your-deploy-domain.com/${app.deployKey}`, '_blank')
  }
}

const editApp = (app: API.AppVO) => {
  router.push(`/app/edit/${app.id}`)
}

const deployApp = (app: API.AppVO) => {
  router.push(`/app/edit/${app.id}`)
}

const deleteAppAction = (app: API.AppVO) => {
  deleteAppData.value = app
  deleteModalVisible.value = true
}

const confirmDeleteApp = async () => {
  if (!deleteAppData.value) return
  deleteLoading.value = true
  try {
    const res = await deleteApp({ id: deleteAppData.value.id })
    if (res.data.code === 0) {
      message.success('删除成功')
      deleteModalVisible.value = false
      loadMyApps()
    } else {
      message.error(res.data.message || '删除失败')
    }
  } catch (error) {
    message.error('删除失败')
  } finally {
    deleteLoading.value = false
  }
}

onMounted(() => {
  loadMyApps()
  loadFeaturedApps()
})
</script>

<template>
  <div class="modern-home">
    <!-- Hero Section -->
    <HeroSection
      v-model:user-input="userInput"
      :creating="creating"
      @submit="createApp"
      @image-upload="handleImageUpload"
      @screenshot="handleScreenshot"
      @voice-input="handleVoiceInput"
      @app-type-change="handleAppTypeChange"
      @open-mcp-config="handleOpenMcpConfig"
    />

    <!-- MCP Config Drawer -->
    <McpConfigDrawer v-model:visible="mcpConfigVisible" />

    <!-- Features Section -->
    <section class="features-section">
      <div class="container">
        <div class="section-header">
          <h2 class="section-title">
            为什么选择 <span class="gradient-text">Idea</span>
          </h2>
          <p class="section-subtitle">
            强大的 AI 能力，让应用开发变得简单高效
          </p>
        </div>
        
        <div class="features-grid">
          <div 
            v-for="(feature, index) in features" 
            :key="index"
            class="feature-card"
            :style="{ animationDelay: `${index * 0.1}s` }"
          >
            <div class="feature-icon">
              <component :is="feature.icon" />
            </div>
            <h3 class="feature-title">{{ feature.title }}</h3>
            <p class="feature-desc">{{ feature.description }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- My Apps Section -->
    <section v-if="myApps.length > 0" class="apps-section">
      <div class="container">
        <div class="section-header row">
          <div>
            <h2 class="section-title">我的作品</h2>
            <p class="section-subtitle">你创建的所有应用</p>
          </div>
          <router-link to="/personal" class="view-all-link">
            查看全部 <ArrowRightOutlined />
          </router-link>
        </div>
        
        <div class="apps-grid">
          <ModernAppCard
            v-for="app in myApps"
            :key="app.id"
            :app="app"
            @view-chat="viewChat"
            @preview="previewApp"
            @edit="editApp"
            @deploy="deployApp"
            @delete="deleteAppAction"
          />
        </div>
      </div>
    </section>

    <!-- Featured Apps Section -->
    <section v-if="featuredApps.length > 0" class="apps-section featured">
      <div class="container">
        <div class="section-header">
          <h2 class="section-title">
            <span class="gradient-text">精选案例</span>
          </h2>
          <p class="section-subtitle">社区优秀的应用作品</p>
        </div>
        
        <div class="apps-grid">
          <ModernAppCard
            v-for="app in featuredApps"
            :key="app.id"
            :app="app"
            :featured="true"
            @view-chat="viewChat"
            @preview="previewApp"
          />
        </div>
      </div>
    </section>

    <!-- CTA Section -->
    <section class="cta-section">
      <div class="container">
        <div class="cta-card">
          <div class="cta-content">
            <h2 class="cta-title">准备好开始了吗？</h2>
            <p class="cta-desc">
              立即体验 AI 代码生成的魅力，让你的创意快速变为现实
            </p>
            <button class="cta-btn" @click="$el.querySelector('.hero-section')?.scrollIntoView({ behavior: 'smooth' })">
              立即开始创作
              <ArrowRightOutlined />
            </button>
          </div>
          <div class="cta-decoration">
            <div class="decoration-circle"></div>
            <div class="decoration-circle"></div>
            <div class="decoration-circle"></div>
          </div>
        </div>
      </div>
    </section>

    <!-- Delete Modal -->
    <a-modal
      v-model:open="deleteModalVisible"
      title="确认删除"
      :width="400"
      @ok="confirmDeleteApp"
      :confirm-loading="deleteLoading"
      ok-text="确定删除"
      cancel-text="取消"
      ok-button-props="{ danger: true }"
    >
      <div class="delete-modal-content">
        <ExclamationCircleOutlined class="delete-icon" />
        <div>
          <p>确定要删除应用"{{ deleteAppData?.appName || '未命名应用' }}"吗？</p>
          <p class="delete-warning">此操作不可恢复</p>
        </div>
      </div>
    </a-modal>
  </div>
</template>

<style scoped>
.modern-home {
  background: var(--bg-primary);
}

/* Container */
.container {
  max-width: 1280px;
  margin: 0 auto;
  padding: 0 var(--space-6);
}

/* Section Header */
.section-header {
  text-align: center;
  margin-bottom: var(--space-12);
}

.section-header.row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  text-align: left;
}

.section-title {
  font-size: 2.25rem;
  font-weight: 700;
  color: var(--text-primary);
  margin: 0 0 var(--space-3);
}

.section-subtitle {
  font-size: 1.125rem;
  color: var(--text-secondary);
  margin: 0;
}

.gradient-text {
  background: linear-gradient(135deg, var(--primary-500) 0%, var(--secondary-400) 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.view-all-link {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--primary-500);
  text-decoration: none;
  font-weight: 500;
  transition: gap 0.2s ease;
}

.view-all-link:hover {
  gap: var(--space-3);
}

/* Features Section */
.features-section {
  padding: var(--space-24) 0;
  background: var(--bg-secondary);
}

.features-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
  gap: var(--space-6);
}

.feature-card {
  background: var(--bg-elevated);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-2xl);
  padding: var(--space-8);
  text-align: center;
  transition: all 0.3s ease;
  animation: fadeInUp 0.6s ease-out forwards;
  opacity: 0;
}

.feature-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-lg);
  border-color: var(--border-medium);
}

.feature-icon {
  width: 64px;
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, var(--primary-500), var(--primary-600));
  border-radius: var(--radius-xl);
  color: white;
  font-size: 28px;
  margin: 0 auto var(--space-5);
  box-shadow: 0 8px 24px rgba(99, 102, 241, 0.3);
}

.feature-title {
  font-size: 1.25rem;
  font-weight: 600;
  color: var(--text-primary);
  margin: 0 0 var(--space-2);
}

.feature-desc {
  font-size: 0.9375rem;
  color: var(--text-secondary);
  margin: 0;
  line-height: 1.6;
}

/* Apps Section */
.apps-section {
  padding: var(--space-24) 0;
}

.apps-section.featured {
  background: linear-gradient(180deg, var(--bg-secondary) 0%, var(--bg-primary) 100%);
}

.apps-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: var(--space-6);
}

/* CTA Section */
.cta-section {
  padding: var(--space-16) 0 var(--space-24);
}

.cta-card {
  position: relative;
  background: linear-gradient(135deg, var(--primary-500) 0%, var(--primary-700) 100%);
  border-radius: var(--radius-3xl);
  padding: var(--space-12) var(--space-10);
  overflow: hidden;
  text-align: center;
}

.cta-content {
  position: relative;
  z-index: 1;
}

.cta-title {
  font-size: 2rem;
  font-weight: 700;
  color: white;
  margin: 0 0 var(--space-3);
}

.cta-desc {
  font-size: 1.125rem;
  color: rgba(255, 255, 255, 0.8);
  margin: 0 0 var(--space-8);
}

.cta-btn {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-4) var(--space-8);
  background: white;
  color: var(--primary-600);
  font-size: 1rem;
  font-weight: 600;
  border: none;
  border-radius: var(--radius-xl);
  cursor: pointer;
  transition: all 0.2s ease;
  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.2);
}

.cta-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.3);
}

.cta-decoration {
  position: absolute;
  inset: 0;
  overflow: hidden;
}

.decoration-circle {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
}

.decoration-circle:nth-child(1) {
  width: 300px;
  height: 300px;
  top: -150px;
  right: -100px;
}

.decoration-circle:nth-child(2) {
  width: 200px;
  height: 200px;
  bottom: -100px;
  left: 10%;
}

.decoration-circle:nth-child(3) {
  width: 150px;
  height: 150px;
  top: 20%;
  left: -50px;
}

/* Delete Modal */
.delete-modal-content {
  display: flex;
  align-items: flex-start;
  gap: var(--space-4);
  padding: var(--space-2) 0;
}

.delete-icon {
  font-size: 24px;
  color: var(--warning-500);
  flex-shrink: 0;
}

.delete-warning {
  color: var(--text-muted);
  font-size: 0.875rem;
  margin-top: var(--space-2);
}

/* Animations */
@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Responsive */
@media (max-width: 768px) {
  .container {
    padding: 0 var(--space-4);
  }

  .section-title {
    font-size: 1.75rem;
  }

  .section-header.row {
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-4);
  }

  .features-grid {
    grid-template-columns: 1fr;
  }

  .apps-grid {
    grid-template-columns: 1fr;
  }

  .cta-card {
    padding: var(--space-8) var(--space-6);
  }

  .cta-title {
    font-size: 1.5rem;
  }

  .cta-desc {
    font-size: 1rem;
  }
}
</style>
