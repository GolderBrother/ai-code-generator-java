<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import {
  ThunderboltOutlined,
  PictureOutlined,
  CodeOutlined,
  RocketOutlined,
  ArrowRightOutlined,
  ScissorOutlined,
  AudioOutlined,
  SettingOutlined,
  DownOutlined,
  ApiOutlined
} from '@ant-design/icons-vue'
import ExtensionMenu from './extension/ExtensionMenu.vue'
import SkillConfigDrawer from './extension/skill/SkillConfigDrawer.vue'
import RulesConfigDrawer from './extension/rules/RulesConfigDrawer.vue'

const props = defineProps<{
  userInput: string
  creating: boolean
}>()

const emit = defineEmits<{
  'update:userInput': [value: string]
  'submit': []
  'imageUpload': []
  'screenshot': []
  'voiceInput': [transcript: string]
  'appTypeChange': [type: string, appName?: string]
  'openMcpConfig': []
}>()

const isFocused = ref(false)
const heroRef = ref<HTMLElement>()
const isListening = ref(false)
const customDropdownVisible = ref(false)
const extensionMenuVisible = ref(false)
const skillDrawerVisible = ref(false)
const rulesDrawerVisible = ref(false)
const selectedAppType = ref('HTML')
const appName = ref('')

const appTypes = [
  { value: 'HTML', label: '原生 HTML 模式' },
  { value: 'MULTI_FILE', label: '原生 多文件 模式' },
  { value: 'VUE_PROJECT', label: 'Vue 项目模式' }
]

const appTypeLabel = computed(() => {
  return appTypes.find(t => t.value === selectedAppType.value)?.label || '原生 HTML 模式'
})

const quickPrompts = [
  {
    icon: ThunderboltOutlined,
    label: '个人博客',
    prompt: '创建一个现代化的个人博客网站，包含文章列表、详情页、分类标签、搜索功能、评论系统和个人简介页面。采用简洁的设计风格，支持响应式布局。'
  },
  {
    icon: RocketOutlined,
    label: '企业官网',
    prompt: '设计一个专业的企业官网，包含公司介绍、产品服务展示、新闻资讯、联系我们等页面。采用商务风格的设计，包含轮播图、产品展示卡片、团队介绍。'
  },
  {
    icon: CodeOutlined,
    label: '在线商城',
    prompt: '构建一个功能完整的在线商城，包含商品展示、购物车、用户注册登录、订单管理、支付结算等功能。设计现代化的商品卡片布局，支持商品搜索筛选。'
  },
  {
    icon: PictureOutlined,
    label: '作品展示',
    prompt: '制作一个精美的作品展示网站，适合设计师、摄影师、艺术家等创作者。包含作品画廊、项目详情页、个人简历、联系方式等模块。'
  }
]

const setPrompt = (prompt: string) => {
  emit('update:userInput', prompt)
}

const handleSubmit = () => {
  if (props.userInput.trim()) {
    emit('submit')
  }
}

// Voice input
const toggleVoiceInput = () => {
  if (!isListening.value) {
    startVoiceInput()
  } else {
    stopVoiceInput()
  }
}

let recognition: any = null

const startVoiceInput = () => {
  if (!('webkitSpeechRecognition' in window) && !('SpeechRecognition' in window)) {
    alert('您的浏览器不支持语音输入')
    return
  }

  const SpeechRecognition = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition
  recognition = new SpeechRecognition()
  recognition.lang = 'zh-CN'
  recognition.continuous = false
  recognition.interimResults = false

  recognition.onstart = () => {
    isListening.value = true
  }

  recognition.onresult = (event: any) => {
    const transcript = event.results[0][0].transcript
    emit('voiceInput', transcript)
  }

  recognition.onerror = () => {
    isListening.value = false
  }

  recognition.onend = () => {
    isListening.value = false
  }

  recognition.start()
}

const stopVoiceInput = () => {
  if (recognition) {
    recognition.stop()
  }
  isListening.value = false
}

// Screenshot
const handleScreenshot = () => {
  emit('screenshot')
}

// Confirm settings
const confirmSettings = () => {
  emit('appTypeChange', selectedAppType.value, appName.value)
  customDropdownVisible.value = false
}

// Reset settings
const resetSettings = () => {
  appName.value = ''
  selectedAppType.value = 'HTML'
}

// Extension menu
const toggleExtensionMenu = () => {
  extensionMenuVisible.value = !extensionMenuVisible.value
}

const handleExtensionSelect = (type: 'mcp' | 'knowledge' | 'rules' | 'skills') => {
  extensionMenuVisible.value = false
  if (type === 'mcp') {
    emit('openMcpConfig')
  } else if (type === 'skills') {
    skillDrawerVisible.value = true
  } else if (type === 'rules') {
    rulesDrawerVisible.value = true
  }
  // 其他扩展类型后续实现
}

// 点击外部关闭扩展菜单
const handleClickOutside = (event: MouseEvent) => {
  const target = event.target as HTMLElement
  if (!target.closest('.extension-btn-wrapper')) {
    extensionMenuVisible.value = false
  }
}

// Mouse follow effect for gradient
onMounted(() => {
  const hero = heroRef.value
  if (!hero) return

  const handleMouseMove = (e: MouseEvent) => {
    const rect = hero.getBoundingClientRect()
    const x = ((e.clientX - rect.left) / rect.width) * 100
    const y = ((e.clientY - rect.top) / rect.height) * 100
    hero.style.setProperty('--mouse-x', `${x}%`)
    hero.style.setProperty('--mouse-y', `${y}%`)
  }

  hero.addEventListener('mousemove', handleMouseMove, { passive: true })
  
  // 添加点击外部关闭菜单
  document.addEventListener('click', handleClickOutside)
})
</script>

<template>
  <section ref="heroRef" class="hero-section">
    <!-- Animated Background -->
    <div class="hero-bg">
      <div class="gradient-orb orb-1"></div>
      <div class="gradient-orb orb-2"></div>
      <div class="gradient-orb orb-3"></div>
      <div class="grid-pattern"></div>
    </div>

    <div class="hero-content">
      <!-- Badge -->
      <div class="hero-badge animate-fade-in">
        <span class="badge-dot"></span>
        <span>AI 驱动的代码生成平台</span>
      </div>

      <!-- Title -->
      <h1 class="hero-title animate-fade-in stagger-1">
        用一句话
        <span class="gradient-text">生成完整应用</span>
      </h1>

      <!-- Subtitle -->
      <p class="hero-subtitle animate-fade-in stagger-2">
        输入你的创意描述，AI 将在几分钟内为你生成可运行的网站和应用
        <br>
        支持 HTML、Vue 项目，还可通过图片生成代码
      </p>

      <!-- Input Area -->
      <div class="input-container animate-fade-in stagger-3">
        <div
          class="input-wrapper"
          :class="{ 'focused': isFocused }"
        >
          <textarea
            :value="userInput"
            @input="e => emit('update:userInput', (e.target as HTMLTextAreaElement).value)"
            @focus="isFocused = true"
            @blur="isFocused = false"
            @keydown.enter.prevent="handleSubmit"
            placeholder="描述你想创建的应用，例如：创建一个现代化的个人博客网站..."
            class="hero-input"
            rows="3"
          />

          <!-- Bottom Left Actions -->
          <div class="input-actions-left">
            <!-- Extension Menu -->
            <div class="extension-btn-wrapper">
              <button
                class="action-btn extension-btn"
                :class="{ active: extensionMenuVisible }"
                @click.stop="toggleExtensionMenu"
                title="扩展能力"
              >
                <ApiOutlined />
              </button>
              <ExtensionMenu
                :visible="extensionMenuVisible"
                @select="handleExtensionSelect"
              />
            </div>

            <!-- Image Upload -->
            <button
              class="action-btn"
              @click="emit('imageUpload')"
              title="上传图片"
            >
              <PictureOutlined />
            </button>

            <!-- Screenshot -->
            <button
              class="action-btn"
              @click="handleScreenshot"
              title="截图生成"
            >
              <ScissorOutlined />
            </button>

            <!-- Voice Input -->
            <button
              class="action-btn"
              :class="{ 'listening': isListening }"
              @click="toggleVoiceInput"
              :title="isListening ? '停止语音输入' : '语音输入'"
            >
              <AudioOutlined />
            </button>

            <!-- Custom Dropdown -->
            <a-dropdown
              v-model:open="customDropdownVisible"
              :trigger="['click']"
              placement="topLeft"
              :overlay-style="{ width: '280px' }"
            >
              <button
                class="action-btn custom-btn"
                title="自定义设置"
              >
                <SettingOutlined />
                <span class="custom-label">自定义</span>
              </button>
              <template #overlay>
                <div class="custom-dropdown-panel">
                  <div class="custom-form">
                    <div class="form-item">
                      <label class="form-label">应用名称（可选）</label>
                      <a-input
                        v-model:value="appName"
                        placeholder="请输入应用名称"
                        class="form-input"
                        size="middle"
                      />
                    </div>
                    <div class="form-item">
                      <label class="form-label">应用类型</label>
                      <a-select
                        v-model:value="selectedAppType"
                        placeholder="请选择生成类型"
                        class="form-select"
                        size="middle"
                      >
                        <a-select-option value="HTML">原生 HTML 模式</a-select-option>
                        <a-select-option value="MULTI_FILE">原生 多文件 模式</a-select-option>
                        <a-select-option value="VUE_PROJECT">Vue 项目模式</a-select-option>
                      </a-select>
                    </div>
                  </div>
                  <div class="dropdown-actions">
                    <a-button @click="resetSettings" class="reset-btn">
                      重置
                    </a-button>
                    <a-button type="primary" @click="confirmSettings" class="confirm-btn">
                      确定
                    </a-button>
                  </div>
                </div>
              </template>
            </a-dropdown>
          </div>

          <!-- Bottom Right Submit -->
          <div class="input-actions-right">
            <button
              class="submit-btn"
              :class="{ 'loading': creating }"
              :disabled="!userInput.trim() || creating"
              @click="handleSubmit"
              title="生成应用"
            >
              <span v-if="!creating">
                <ArrowRightOutlined />
              </span>
              <span v-else class="spinner"></span>
            </button>
          </div>
        </div>
      </div>

      <!-- Quick Prompts -->
      <div class="quick-prompts animate-fade-in stagger-4">
        <div
          v-for="(item, index) in quickPrompts"
          :key="index"
          class="prompt-chip"
          @click="setPrompt(item.prompt)"
        >
          <component :is="item.icon" class="chip-icon" />
          <span>{{ item.label }}</span>
        </div>
      </div>

      <!-- Stats -->
      <div class="hero-stats animate-fade-in stagger-5">
        <div class="stat-item">
          <span class="stat-value">10K+</span>
          <span class="stat-label">应用生成</span>
        </div>
        <div class="stat-divider"></div>
        <div class="stat-item">
          <span class="stat-value">50K+</span>
          <span class="stat-label">代码文件</span>
        </div>
        <div class="stat-divider"></div>
        <div class="stat-item">
          <span class="stat-value">99%</span>
          <span class="stat-label">满意度</span>
        </div>
      </div>
    </div>

    <!-- Skill Config Drawer -->
    <SkillConfigDrawer v-model:visible="skillDrawerVisible" />
    
    <!-- Rules Config Drawer -->
    <RulesConfigDrawer v-model:visible="rulesDrawerVisible" />
  </section>
</template>

<style scoped>
.hero-section {
  position: relative;
  min-height: 90vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 80px 24px;
  overflow: hidden;
  background: var(--bg-primary);
}

/* Background */
.hero-bg {
  position: absolute;
  inset: 0;
  z-index: 0;
}

.gradient-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  opacity: 0.5;
  animation: float 8s ease-in-out infinite;
}

.orb-1 {
  width: 600px;
  height: 600px;
  background: linear-gradient(135deg, var(--primary-500), var(--primary-700));
  top: -200px;
  right: -100px;
  animation-delay: 0s;
}

.orb-2 {
  width: 400px;
  height: 400px;
  background: linear-gradient(135deg, var(--secondary-400), var(--secondary-600));
  bottom: -100px;
  left: -100px;
  animation-delay: -2s;
}

.orb-3 {
  width: 300px;
  height: 300px;
  background: linear-gradient(135deg, #8b5cf6, #a855f7);
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  animation-delay: -4s;
}

.grid-pattern {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(var(--border-light) 1px, transparent 1px),
    linear-gradient(90deg, var(--border-light) 1px, transparent 1px);
  background-size: 60px 60px;
  opacity: 0.5;
  mask-image: radial-gradient(ellipse at center, black 0%, transparent 70%);
}

/* Content */
.hero-content {
  position: relative;
  z-index: 1;
  max-width: 900px;
  width: 100%;
  text-align: center;
}

/* Badge */
.hero-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background: var(--bg-glass);
  backdrop-filter: blur(12px);
  border: 1px solid var(--border-light);
  border-radius: 9999px;
  font-size: 14px;
  color: var(--text-secondary);
  margin-bottom: 32px;
}

.badge-dot {
  width: 8px;
  height: 8px;
  background: var(--success-500);
  border-radius: 50%;
  animation: pulse 2s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.5; transform: scale(1.1); }
}

/* Title */
.hero-title {
  font-size: clamp(2.5rem, 6vw, 4.5rem);
  font-weight: 800;
  line-height: 1.1;
  letter-spacing: -0.02em;
  margin-bottom: 24px;
  color: var(--text-primary);
}

.gradient-text {
  background: linear-gradient(135deg, var(--primary-500) 0%, var(--secondary-400) 50%, var(--primary-600) 100%);
  background-size: 200% 200%;
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  animation: gradient-shift 4s ease infinite;
}

@keyframes gradient-shift {
  0% { background-position: 0% 50%; }
  50% { background-position: 100% 50%; }
  100% { background-position: 0% 50%; }
}

/* Subtitle */
.hero-subtitle {
  font-size: 18px;
  color: var(--text-secondary);
  line-height: 1.8;
  margin-bottom: 40px;
  max-width: 600px;
  margin-left: auto;
  margin-right: auto;
}

/* Input Container */
.input-container {
  margin-bottom: 32px;
}

.input-wrapper {
  position: relative;
  background: var(--bg-elevated);
  border: 1px solid var(--border-medium);
  border-radius: 24px;
  padding: 8px;
  transition: all 0.3s ease;
  box-shadow: var(--shadow-lg);
}

.input-wrapper.focused {
  border-color: var(--primary-500);
  box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.1), var(--shadow-xl);
}

.hero-input {
  width: 100%;
  padding: 20px;
  padding-bottom: 70px;
  font-size: 16px;
  line-height: 1.6;
  background: transparent;
  border: none;
  outline: none;
  color: var(--text-primary);
  resize: none;
  font-family: inherit;
}

.hero-input::placeholder {
  color: var(--text-muted);
}

/* Input Actions Left */
.input-actions-left {
  position: absolute;
  bottom: 12px;
  left: 12px;
  display: flex;
  align-items: center;
  gap: 8px;
}

/* Input Actions Right */
.input-actions-right {
  position: absolute;
  bottom: 12px;
  right: 12px;
}

.action-btn {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: transparent;
  border: none;
  border-radius: 8px;
  color: var(--primary-500);
  cursor: pointer;
  transition: all 0.2s ease;
  font-size: 18px;
}

.action-btn:hover {
  background: rgba(99, 102, 241, 0.1);
  transform: translateY(-1px);
}

.action-btn.extension-btn {
  color: var(--primary-500);
}

.action-btn.extension-btn.active {
  background: rgba(139, 92, 246, 0.15);
  color: #a855f7;
}

.extension-btn-wrapper {
  position: relative;
}

.action-btn.custom-btn {
  width: auto;
  padding: 0 10px;
  gap: 4px;
  font-size: 14px;
}

.custom-label {
  font-size: 13px;
  color: var(--text-secondary);
  margin-left: 2px;
}

.action-btn.listening {
  color: var(--error-500);
  animation: pulse-listen 1.5s ease-in-out infinite;
}

@keyframes pulse-listen {
  0%, 100% {
    background: rgba(239, 68, 68, 0.1);
    transform: scale(1);
  }
  50% {
    background: rgba(239, 68, 68, 0.2);
    transform: scale(1.05);
  }
}

/* Custom Dropdown Panel */
:global(.custom-dropdown-panel) {
  background: var(--bg-primary);
  border-radius: 12px;
  box-shadow: var(--shadow-xl);
  padding: 16px;
  border: 1px solid var(--border-light);
}

:global(.custom-form) {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 12px;
}

:global(.form-item) {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

:global(.form-label) {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
  margin: 0;
}

:global(.form-input),
:global(.form-select) {
  border-radius: 8px;
}

:global(.form-input .ant-input),
:global(.form-select .ant-select-selector) {
  border-radius: 8px !important;
  border-color: var(--border-medium) !important;
}

:global(.form-input .ant-input:focus),
:global(.form-select.ant-select-focused .ant-select-selector) {
  border-color: var(--primary-500) !important;
  box-shadow: 0 0 0 2px rgba(99, 102, 241, 0.1) !important;
}

:global(.dropdown-actions) {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding-top: 12px;
  border-top: 1px solid var(--border-light);
}

:global(.reset-btn) {
  border-radius: 6px;
  height: 32px;
  padding: 0 16px;
  font-size: 13px;
  font-weight: 500;
}

:global(.confirm-btn) {
  border-radius: 6px;
  height: 32px;
  padding: 0 16px;
  font-size: 13px;
  font-weight: 500;
}

/* Submit Button */
.submit-btn {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, var(--primary-500), var(--primary-600));
  border: none;
  border-radius: 8px;
  color: white;
  cursor: pointer;
  transition: all 0.2s ease;
  box-shadow: 0 4px 14px rgba(99, 102, 241, 0.4);
}

.submit-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(99, 102, 241, 0.5);
}

.submit-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.submit-btn.loading {
  cursor: wait;
}

.spinner {
  width: 18px;
  height: 18px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* Quick Prompts */
.quick-prompts {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 12px;
  margin-bottom: 48px;
}

.prompt-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background: var(--bg-glass);
  backdrop-filter: blur(12px);
  border: 1px solid var(--border-light);
  border-radius: 9999px;
  font-size: 14px;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.2s ease;
}

.prompt-chip:hover {
  background: var(--bg-elevated);
  border-color: var(--border-medium);
  color: var(--text-primary);
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.chip-icon {
  font-size: 14px;
  color: var(--primary-500);
}

/* Stats */
.hero-stats {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 32px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  background: linear-gradient(135deg, var(--primary-500), var(--secondary-400));
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.stat-label {
  font-size: 14px;
  color: var(--text-tertiary);
}

.stat-divider {
  width: 1px;
  height: 40px;
  background: var(--border-medium);
}

/* Animations */
.animate-fade-in {
  opacity: 0;
  animation: fadeIn 0.6s ease-out forwards;
}

.stagger-1 { animation-delay: 0.1s; }
.stagger-2 { animation-delay: 0.2s; }
.stagger-3 { animation-delay: 0.3s; }
.stagger-4 { animation-delay: 0.4s; }
.stagger-5 { animation-delay: 0.5s; }

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes float {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-10px);
  }
}

/* Responsive */
@media (max-width: 768px) {
  .hero-section {
    min-height: auto;
    padding: 64px 16px;
  }

  .hero-title {
    font-size: 36px;
  }

  .hero-subtitle {
    font-size: 16px;
  }

  .hero-input {
    padding-bottom: 80px;
  }

  .input-actions-left {
    flex-wrap: wrap;
    max-width: 70%;
  }

  .custom-label {
    display: none;
  }

  :global(.custom-dropdown-panel) {
    width: 260px !important;
  }

  .quick-prompts {
    gap: 8px;
  }

  .prompt-chip {
    padding: 6px 12px;
    font-size: 13px;
  }

  .hero-stats {
    flex-direction: column;
    gap: 16px;
  }

  .stat-divider {
    width: 60px;
    height: 1px;
  }
}
</style>
