<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import {
  PlusOutlined,
  ReloadOutlined,
  CloseOutlined,
  SearchOutlined,
  LinkOutlined,
  LoadingOutlined
} from '@ant-design/icons-vue'
import { message, Modal } from 'ant-design-vue'
import { useSkillStore } from '@/stores/skillStore'
import SkillCard from './SkillCard.vue'

const props = defineProps<{
  visible: boolean
}>()

const emit = defineEmits<{
  'update:visible': [value: boolean]
}>()

const skillStore = useSkillStore()

// 搜索关键词
const searchKeyword = ref('')

// 添加弹窗状态
const importModalVisible = ref(false)
const importUrl = ref('')
const importing = ref(false)

// 操作中的 Skill
const operatingSkills = ref<Set<string>>(new Set())

// 初始化数据
onMounted(async () => {
  if (!skillStore.skills.length) {
    await skillStore.fetchSkills()
  }
})

// 监听抽屉打开
watch(() => props.visible, async (val) => {
  if (val) {
    await skillStore.fetchSkills()
  }
})

// 计算属性：筛选后的 Skill 列表
const filteredSkills = computed(() => {
  if (!searchKeyword.value) return skillStore.skills
  const keyword = searchKeyword.value.toLowerCase()
  return skillStore.skills.filter(s =>
    s.name?.toLowerCase().includes(keyword) ||
    s.description?.toLowerCase().includes(keyword)
  )
})

// 已选择数量
const selectedCount = computed(() => skillStore.selectedSkills.length)

// 刷新列表
const handleRefresh = async () => {
  await skillStore.fetchSkills(searchKeyword.value || undefined)
}

// 选择 Skill
const handleSelect = async (skill: API.SkillVO) => {
  if (!skill.name) return
  
  operatingSkills.value.add(skill.name)
  
  try {
    await skillStore.select(
      skill.name,
      skill.description,
      skill.url,
      skill.sourceType
    )
    message.success(`已选择 ${skill.name}`)
  } catch (err: any) {
    message.error(err.message || '选择失败')
  } finally {
    operatingSkills.value.delete(skill.name)
  }
}

// 取消选择 Skill
const handleUnselect = async (skill: API.SkillVO) => {
  if (!skill.name) return
  
  operatingSkills.value.add(skill.name)
  
  try {
    await skillStore.unselect(skill.name)
    message.success(`已取消选择 ${skill.name}`)
  } catch (err: any) {
    message.error(err.message || '取消失败')
  } finally {
    operatingSkills.value.delete(skill.name)
  }
}

// 打开导入弹窗
const handleOpenImportModal = () => {
  importUrl.value = ''
  importModalVisible.value = true
}

// 处理导入
const handleImport = async () => {
  if (!importUrl.value.trim()) {
    message.warning('请输入有效的 URL')
    return
  }
  
  importing.value = true
  
  try {
    await skillStore.importByUrl(importUrl.value.trim())
    message.success('导入成功')
    importModalVisible.value = false
    importUrl.value = ''
  } catch (err: any) {
    message.error(err.message || '导入失败')
  } finally {
    importing.value = false
  }
}

// 关闭抽屉
const handleClose = () => {
  emit('update:visible', false)
}

// 搜索处理
const handleSearch = () => {
  skillStore.setSearchKeyword(searchKeyword.value)
}
</script>

<template>
  <a-drawer
    :open="visible"
    :width="520"
    placement="right"
    :closable="false"
    :mask-style="{ background: 'rgba(0, 0, 0, 0.7)' }"
    class="skill-config-drawer"
    @close="handleClose"
  >
    <!-- Header -->
    <div class="drawer-header">
      <div class="header-left">
        <h3 class="drawer-title">选择 Skills</h3>
        <span class="skill-count">{{ selectedCount }} 已选择</span>
      </div>
      <div class="header-actions">
        <button class="icon-btn" title="刷新" @click="handleRefresh">
          <ReloadOutlined :class="{ spinning: skillStore.loading.skills }" />
        </button>
        <button class="icon-btn" title="关闭" @click="handleClose">
          <CloseOutlined />
        </button>
      </div>
    </div>

    <!-- Search Bar -->
    <div class="search-bar">
      <SearchOutlined class="search-icon" />
      <input
        v-model="searchKeyword"
        type="text"
        placeholder="搜索 Skills"
        class="search-input"
        @keyup.enter="handleSearch"
      />
      <button class="add-btn" @click="handleOpenImportModal">
        <PlusOutlined />
        <span>添加</span>
      </button>
    </div>

    <!-- Content -->
    <div class="drawer-content">
      <!-- Loading State -->
      <div v-if="skillStore.loading.skills" class="loading-state">
        <LoadingOutlined class="spinner" />
        <span>加载中...</span>
      </div>

      <!-- Empty State -->
      <div v-else-if="!filteredSkills.length" class="empty-state">
        <div class="empty-icon-wrapper">
          <LinkOutlined class="empty-icon" />
        </div>
        <h4 class="empty-title">暂无 Skills</h4>
        <p class="empty-desc">
          {{ searchKeyword ? '未找到匹配的 Skill，请尝试其他关键词' : '点击添加按钮导入自定义 Skill' }}
        </p>
      </div>

      <!-- Skill List -->
      <div v-else class="skill-list">
        <SkillCard
          v-for="skill in filteredSkills"
          :key="skill.name"
          :skill="skill"
          :loading="operatingSkills.has(skill.name || '')"
          @select="handleSelect(skill)"
          @unselect="handleUnselect(skill)"
        />
      </div>
    </div>

    <!-- Import Modal -->
    <a-modal
      v-model:open="importModalVisible"
      title="导入 Skill"
      :confirm-loading="importing"
      class="skill-import-modal"
      @ok="handleImport"
    >
      <div class="import-form">
        <p class="import-hint">
          请输入 Skill 的 GitHub URL（例如：https://github.com/user/repo/tree/main/skill-name）
        </p>
        <a-input
          v-model:value="importUrl"
          placeholder="输入 GitHub URL 或文件路径"
          size="large"
          :disabled="importing"
        />
      </div>
    </a-modal>
  </a-drawer>
</template>

<style scoped>
/* ===== Header ===== */
.drawer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 24px;
  background: #FFFFFF;
  border-bottom: 1px solid #E4E4E7;
}

.header-left {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.drawer-title {
  font-size: 18px;
  font-weight: 600;
  color: #18181B;
  margin: 0;
  letter-spacing: -0.01em;
}

.skill-count {
  font-size: 12px;
  color: #A1A1AA;
}

.header-actions {
  display: flex;
  gap: 8px;
}

.icon-btn {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #F4F4F5;
  border: 1px solid #E4E4E7;
  border-radius: 8px;
  color: #71717A;
  cursor: pointer;
  transition: all 0.2s ease;
  font-size: 14px;
}

.icon-btn:hover {
  background: #E4E4E7;
  color: #18181B;
  border-color: #D4D4D8;
}

.spinning {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* ===== Search Bar ===== */
.search-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  margin: 12px 16px;
  background: #F4F4F5;
  border: 1px solid #E4E4E7;
  border-radius: 8px;
  transition: all 0.2s;
}

.search-bar:focus-within {
  border-color: rgba(99, 102, 241, 0.5);
  box-shadow: 0 0 0 2px rgba(99, 102, 241, 0.08);
}

.search-icon {
  color: #A1A1AA;
  font-size: 14px;
  flex-shrink: 0;
}

.search-input {
  flex: 1;
  background: transparent;
  border: none;
  outline: none;
  font-size: 13px;
  color: #18181B;
}

.search-input::placeholder {
  color: #A1A1AA;
}

.add-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 6px 12px;
  background: linear-gradient(135deg, #A855F7 0%, #7C3AED 100%);
  border: none;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  color: white;
  cursor: pointer;
  transition: all 0.2s;
  flex-shrink: 0;
  white-space: nowrap;
}

.add-btn:hover {
  filter: brightness(1.1);
  box-shadow: 0 2px 8px rgba(168, 85, 247, 0.35);
  transform: translateY(-0.5px);
}

.add-btn:active {
  filter: brightness(0.95);
  transform: translateY(0);
}

/* ===== Content ===== */
.drawer-content {
  flex: 1;
  overflow-y: auto;
  padding: 2px 16px 20px;
}

.drawer-content::-webkit-scrollbar {
  width: 5px;
}

.drawer-content::-webkit-scrollbar-track {
  background: transparent;
}

.drawer-content::-webkit-scrollbar-thumb {
  background: #3F3F46;
  border-radius: 2px;
}

.drawer-content::-webkit-scrollbar-thumb:hover {
  background: #52525B;
}

/* ===== Skill List ===== */
.skill-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

/* ===== Loading State ===== */
.loading-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 20px;
  color: #71717A;
  gap: 16px;
}

.loading-state .spinner {
  font-size: 32px;
  color: #6366F1;
  animation: spin 1s linear infinite;
}

/* ===== Empty State ===== */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 20px;
  text-align: center;
}

.empty-icon-wrapper {
  width: 80px;
  height: 80px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(99, 102, 241, 0.1);
  border-radius: 20px;
  margin-bottom: 20px;
}

.empty-icon {
  font-size: 36px;
  color: #6366F1;
}

.empty-title {
  font-size: 18px;
  font-weight: 600;
  color: #18181B;
  margin: 0 0 8px 0;
}

.empty-desc {
  font-size: 14px;
  color: #71717A;
  margin: 0;
  max-width: 280px;
  line-height: 1.5;
}

/* ===== Import Form ===== */
.import-form {
  padding: 8px 0;
}

.import-hint {
  font-size: 13px;
  color: #71717A;
  margin: 0 0 16px 0;
  line-height: 1.5;
}
</style>

<style>
/* Drawer 全局样式覆盖 */
.skill-config-drawer .ant-drawer-content {
  background: linear-gradient(180deg, #ffffff 0%, #f9fafb 100%) !important;
}

.skill-config-drawer .ant-drawer-body {
  padding: 0;
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #ffffff 0%, #f9fafb 100%) !important;
}

.skill-config-drawer .ant-drawer-content-wrapper {
  box-shadow: -8px 0 32px rgba(0, 0, 0, 0.1) !important;
}

/* Import Modal 样式 */
.skill-import-modal .ant-modal-content {
  background: #FFFFFF;
  border: 1px solid #E4E4E7;
}

.skill-import-modal .ant-modal-header {
  background: transparent;
  border-bottom: 1px solid #E4E4E7;
}

.skill-import-modal .ant-modal-title {
  color: #18181B;
}

.skill-import-modal .ant-modal-close {
  color: #71717A;
}

.skill-import-modal .ant-modal-close:hover {
  color: #18181B;
}

.skill-import-modal .ant-modal-footer {
  border-top: 1px solid #E4E4E7;
}

.skill-import-modal .ant-input {
  background: #F4F4F5;
  border-color: #E4E4E7;
  color: #18181B;
}

.skill-import-modal .ant-input:hover,
.skill-import-modal .ant-input:focus {
  border-color: #6366F1;
}

.skill-import-modal .ant-input::placeholder {
  color: #A1A1AA;
}

.skill-import-modal .ant-btn-primary {
  background: linear-gradient(135deg, #6366F1 0%, #4F46E5 100%);
  border: none;
}

.skill-import-modal .ant-btn-primary:hover {
  background: linear-gradient(135deg, #4F46E5 0%, #4338CA 100%);
}

.skill-import-modal .ant-btn-default {
  background: #F4F4F5;
  border-color: #E4E4E7;
  color: #71717A;
}

.skill-import-modal .ant-btn-default:hover {
  background: #E4E4E7;
  border-color: #D4D4D8;
  color: #18181B;
}
</style>
