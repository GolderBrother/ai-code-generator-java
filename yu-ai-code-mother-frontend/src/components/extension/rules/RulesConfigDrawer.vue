<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue'
import { SearchOutlined, PlusOutlined, ReloadOutlined, CloseOutlined } from '@ant-design/icons-vue'
import { Spin, Empty } from 'ant-design-vue'
import { useRulesStore } from '@/stores/rulesStore'
import RuleCard from './RuleCard.vue'

const props = defineProps<{
  visible: boolean
}>()

const emit = defineEmits<{
  'update:visible': [value: boolean]
}>()

const rulesStore = useRulesStore()

// 本地搜索关键词（防抖处理）
const localSearchKeyword = ref('')
let searchTimeout: ReturnType<typeof setTimeout> | null = null

// 监听本地搜索关键词变化，防抖更新 store
watch(localSearchKeyword, (newValue) => {
  if (searchTimeout) {
    clearTimeout(searchTimeout)
  }
  searchTimeout = setTimeout(() => {
    rulesStore.searchKeyword = newValue
  }, 300)
})

// 计算属性
const isLoading = computed(() => rulesStore.loading)
const rules = computed(() => rulesStore.filteredRules)
const selectedCount = computed(() => rulesStore.selectedCount)
const selectedTags = computed(() => rulesStore.selectedTags)
const availableTags = computed(() => rulesStore.availableTags)

// 判断某个 Rule 是否正在操作中
const isRuleOperating = (ruleName: string) => {
  return rulesStore.operatingRuleName === ruleName
}

// 处理关闭
const handleClose = () => {
  emit('update:visible', false)
}

// 处理刷新
const handleRefresh = async () => {
  await rulesStore.fetchRules()
}

// 处理添加（暂时只显示提示）
const handleAdd = () => {
  // TODO: 实现自定义规则添加功能
  console.log('添加自定义规则功能待实现')
}

// 处理选择
const handleSelect = async (rule: API.RuleVO) => {
  await rulesStore.select(rule)
}

// 处理取消选择
const handleUnselect = async (rule: API.RuleVO) => {
  await rulesStore.unselect(rule)
}

// 处理标签点击
const handleTagClick = (tag: string) => {
  rulesStore.toggleTag(tag)
}

// 判断标签是否被选中
const isTagSelected = (tag: string) => {
  return selectedTags.value.includes(tag)
}

// 初始化加载数据
onMounted(() => {
  if (rulesStore.rules.length === 0) {
    rulesStore.fetchRules()
  }
})

// 监听 visible 变化，重新获取数据
watch(() => props.visible, (newVisible) => {
  if (newVisible && rulesStore.rules.length === 0) {
    rulesStore.fetchRules()
  }
})
</script>

<template>
  <Teleport to="body">
    <Transition name="drawer">
      <div v-if="visible" class="drawer-overlay" @click.self="handleClose">
        <div class="drawer-container">
          <!-- 头部 -->
          <div class="drawer-header">
            <div class="header-left">
              <h3 class="drawer-title">选择 Rules</h3>
              <span v-if="selectedCount > 0" class="selected-count">
                已选择 {{ selectedCount }} 个
              </span>
            </div>
            <div class="header-right">
              <button class="icon-btn" title="刷新" @click="handleRefresh">
                <ReloadOutlined :spin="isLoading" />
              </button>
              <button class="icon-btn" title="关闭" @click="handleClose">
                <CloseOutlined />
              </button>
            </div>
          </div>

          <!-- 搜索栏 -->
          <div class="search-bar">
            <div class="search-input-wrapper">
              <SearchOutlined class="search-icon" />
              <input
                v-model="localSearchKeyword"
                type="text"
                class="search-input"
                placeholder="搜索 Rules"
              />
            </div>
            <button class="add-btn" @click="handleAdd">
              <PlusOutlined />
              <span>添加</span>
            </button>
          </div>

          <!-- 标签筛选区 -->
          <div class="tags-filter">
            <div class="tags-wrapper">
              <button
                v-for="tag in availableTags"
                :key="tag"
                class="tag-btn"
                :class="{ 'is-selected': isTagSelected(tag) }"
                @click="handleTagClick(tag)"
              >
                {{ tag }}
              </button>
            </div>
          </div>

          <!-- 内容区 -->
          <div class="drawer-content">
            <!-- 加载状态 -->
            <div v-if="isLoading && rules.length === 0" class="loading-state">
              <Spin size="large" />
              <p class="loading-text">加载中...</p>
            </div>

            <!-- 空状态 -->
            <div v-else-if="rules.length === 0" class="empty-state">
              <Empty description="暂无 Rules" />
            </div>

            <!-- Rule 列表 -->
            <div v-else class="rules-list">
              <RuleCard
                v-for="rule in rules"
                :key="rule.name"
                :rule="rule"
                :loading="isRuleOperating(rule.name || '')"
                @select="handleSelect(rule)"
                @unselect="handleUnselect(rule)"
              />
            </div>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
/* ===== 遮罩层 ===== */
.drawer-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.45);
  z-index: 1000;
  display: flex;
  justify-content: flex-end;
}

/* ===== 抽屉容器 ===== */
.drawer-container {
  width: 480px;
  max-width: 100%;
  height: 100%;
  background: #FFFFFF;
  display: flex;
  flex-direction: column;
  box-shadow: -4px 0 24px rgba(0, 0, 0, 0.1);
}

/* ===== 头部 ===== */
.drawer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #E4E4E7;
  flex-shrink: 0;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.drawer-title {
  font-size: 18px;
  font-weight: 600;
  color: #18181B;
  margin: 0;
}

.selected-count {
  font-size: 12px;
  color: #8B5CF6;
  background: rgba(139, 92, 246, 0.1);
  padding: 2px 8px;
  border-radius: 10px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.icon-btn {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: transparent;
  border: 1px solid #E4E4E7;
  border-radius: 6px;
  color: #71717A;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.icon-btn:hover {
  border-color: #8B5CF6;
  color: #8B5CF6;
  background: rgba(139, 92, 246, 0.05);
}

/* ===== 搜索栏 ===== */
.search-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 20px;
  border-bottom: 1px solid #E4E4E7;
  flex-shrink: 0;
}

.search-input-wrapper {
  flex: 1;
  position: relative;
  display: flex;
  align-items: center;
}

.search-icon {
  position: absolute;
  left: 12px;
  color: #A1A1AA;
  font-size: 14px;
}

.search-input {
  width: 100%;
  height: 36px;
  padding: 0 12px 0 36px;
  border: 1px solid #E4E4E7;
  border-radius: 8px;
  font-size: 14px;
  color: #18181B;
  background: #F9FAFB;
  transition: all 0.2s ease;
  outline: none;
}

.search-input::placeholder {
  color: #A1A1AA;
}

.search-input:focus {
  border-color: #8B5CF6;
  background: #FFFFFF;
  box-shadow: 0 0 0 3px rgba(139, 92, 246, 0.1);
}

.add-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  background: linear-gradient(135deg, #8B5CF6 0%, #7C3AED 100%);
  color: #FFFFFF;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.add-btn:hover {
  filter: brightness(1.1);
  box-shadow: 0 2px 8px rgba(139, 92, 246, 0.3);
  transform: translateY(-0.5px);
}

/* ===== 标签筛选区 ===== */
.tags-filter {
  padding: 12px 20px;
  border-bottom: 1px solid #E4E4E7;
  flex-shrink: 0;
}

.tags-wrapper {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tag-btn {
  padding: 4px 12px;
  background: transparent;
  border: 1px solid #E4E4E7;
  border-radius: 16px;
  font-size: 12px;
  color: #71717A;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.tag-btn:hover {
  border-color: #8B5CF6;
  color: #8B5CF6;
}

.tag-btn.is-selected {
  background: rgba(139, 92, 246, 0.1);
  border-color: #8B5CF6;
  color: #8B5CF6;
  font-weight: 500;
}

/* ===== 内容区 ===== */
.drawer-content {
  flex: 1;
  overflow-y: auto;
  padding: 16px 20px;
}

.loading-state,
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
}

.loading-text {
  margin-top: 16px;
  color: #71717A;
  font-size: 14px;
}

/* ===== Rule 列表 ===== */
.rules-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

/* ===== 动画 ===== */
.drawer-enter-active,
.drawer-leave-active {
  transition: all 0.3s ease;
}

.drawer-enter-active .drawer-container,
.drawer-leave-active .drawer-container {
  transition: transform 0.3s ease;
}

.drawer-enter-from,
.drawer-leave-to {
  opacity: 0;
}

.drawer-enter-from .drawer-container,
.drawer-leave-to .drawer-container {
  transform: translateX(100%);
}

/* ===== 滚动条样式 ===== */
.drawer-content::-webkit-scrollbar {
  width: 6px;
}

.drawer-content::-webkit-scrollbar-track {
  background: transparent;
}

.drawer-content::-webkit-scrollbar-thumb {
  background: #E4E4E7;
  border-radius: 3px;
}

.drawer-content::-webkit-scrollbar-thumb:hover {
  background: #D4D4D8;
}

/* ===== 响应式 ===== */
@media (max-width: 520px) {
  .drawer-container {
    width: 100%;
  }
}
</style>
