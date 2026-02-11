<script setup lang="ts">
import { computed, onMounted } from 'vue'
import {
  ApiOutlined,
  BookOutlined,
  SettingOutlined,
  ThunderboltOutlined,
  RightOutlined,
  CloseOutlined,
  BugOutlined
} from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import { useMcpStore } from '@/stores/mcpStore'
import { useSkillStore } from '@/stores/skillStore'
import { useRulesStore } from '@/stores/rulesStore'

const emit = defineEmits<{
  'select': [type: 'mcp' | 'knowledge' | 'rules' | 'skills']
}>()

defineProps<{
  visible: boolean
}>()

const mcpStore = useMcpStore()
const skillStore = useSkillStore()
const rulesStore = useRulesStore()

// 已选择的 MCP Server（显示所有已添加的Server，不管连接状态）
const selectedMcpServers = computed(() => {
  return mcpStore.servers
})

// 已选择的 Skills
const selectedSkills = computed(() => {
  return skillStore.skills.filter(s => s.selected)
})

// 已选择的 Rules
const selectedRules = computed(() => {
  return rulesStore.rules.filter(r => r.selected)
})

// 选择的总数
const mcpCount = computed(() => selectedMcpServers.value.length)
const skillCount = computed(() => selectedSkills.value.length)
const rulesCount = computed(() => selectedRules.value.length)

const extensions = [
  {
    id: 'mcp' as const,
    name: 'MCP',
    description: '连接更多工具，拓展AI能力',
    icon: ApiOutlined,
    color: 'from-purple-500 to-violet-600',
    bgColor: 'bg-purple-500/10',
    borderColor: 'border-purple-500/30',
    available: true,
    countValue: computed(() => mcpCount.value),
  },
  {
    id: 'knowledge' as const,
    name: '知识库',
    description: '提供业务专属知识，提升回答质量',
    icon: BookOutlined,
    color: 'from-blue-500 to-cyan-500',
    bgColor: 'bg-blue-500/10',
    borderColor: 'border-blue-500/30',
    available: false,
    countValue: computed(() => 0),
  },
  {
    id: 'rules' as const,
    name: 'Rules',
    description: '设定规则偏好，规范模型输出',
    icon: SettingOutlined,
    color: 'from-violet-500 to-purple-600',
    bgColor: 'bg-violet-500/10',
    borderColor: 'border-violet-500/30',
    available: true,
    countValue: computed(() => rulesCount.value),
  },
  {
    id: 'skills' as const,
    name: 'Skills',
    description: '扩展专业技能，增强AI能力',
    icon: ThunderboltOutlined,
    color: 'from-orange-500 to-amber-500',
    bgColor: 'bg-orange-500/10',
    borderColor: 'border-orange-500/30',
    available: true,
    countValue: computed(() => skillCount.value),
  }
]

const handleSelect = (id: 'mcp' | 'knowledge' | 'rules' | 'skills') => {
  emit('select', id)
}

const handleRemoveSkill = (skillName: string | undefined) => {
  if (skillName) {
    skillStore.unselect(skillName)
  }
}

const handleRemoveMcp = async (serverId: number | undefined) => {
  if (serverId) {
    const success = await mcpStore.removeServer(serverId)
    if (success) {
      message.success('已删除')
    } else {
      message.error(mcpStore.error || '删除失败')
    }
  }
}

const handleRemoveRule = (rule: any) => {
  if (rule) {
    rulesStore.unselect(rule)
  }
}

onMounted(async () => {
  await mcpStore.init()
  await skillStore.init()
  // 初始化 Rules
  if (rulesStore.rules.length === 0) {
    await rulesStore.fetchRules()
  }
})
</script>

<template>
  <Transition name="menu-fade">
    <div v-if="visible" class="extension-menu">
      <!-- 
      <div class="menu-header">
        <span class="menu-title">扩展能力</span>
        <span class="menu-subtitle">增强 AI 的工具和知识</span>
      </div>
      -->
      
      <div class="menu-list">
        <div
          v-for="ext in extensions"
          :key="ext.id"
          class="menu-item-group"
        >
          <!-- 分类标题 + 操作 -->
          <div class="menu-item" :class="{ disabled: !ext.available }" @click="ext.available && handleSelect(ext.id)">
            <div class="item-icon-wrapper" :class="ext.bgColor">
              <div class="item-icon" :class="`bg-gradient-to-br ${ext.color}`">
                <component :is="ext.icon" class="text-white" style="font-size: 18px;" />
              </div>
            </div>
            
            <div class="item-content">
              <div class="item-header">
                <span class="item-name">{{ ext.name }}</span>
                <span v-if="ext.countValue.value > 0" class="count-badge">{{ ext.countValue.value }}</span>
                <span v-if="!ext.available" class="coming-soon">即将推出</span>
              </div>
              <span class="item-desc">{{ ext.description }}</span>
            </div>
            
            <div class="item-action">
              <button class="action-btn select-btn">选择</button>
            </div>
          </div>

          <!-- 该分类下的已选择项目 -->
          <template v-if="ext.id === 'mcp' && selectedMcpServers.length > 0">
            <div class="selected-items-container">
              <div
                v-for="server in selectedMcpServers"
                :key="`mcp-${server.id}`"
                class="selected-item mcp-item"
              >
                <div class="item-icon-small">
                  <BugOutlined class="icon" />
                </div>
                <span class="item-name-text">{{ server.name }}</span>
                <CloseOutlined class="item-close" @click.stop="handleRemoveMcp(server.id)" />
              </div>
            </div>
          </template>

          <template v-if="ext.id === 'skills' && selectedSkills.length > 0">
            <div class="selected-items-container">
              <div
                v-for="skill in selectedSkills"
                :key="`skill-${skill.name}`"
                class="selected-item skill-item"
              >
                <div class="item-icon-small">
                  <BugOutlined class="icon" />
                </div>
                <span class="item-name-text">{{ skill.name }}</span>
                <CloseOutlined class="item-close" @click.stop="handleRemoveSkill(skill.name)" />
              </div>
            </div>
          </template>

          <template v-if="ext.id === 'rules' && selectedRules.length > 0">
            <div class="selected-items-container">
              <div
                v-for="rule in selectedRules"
                :key="`rule-${rule.id}`"
                class="selected-item rule-item"
              >
                <div class="item-icon-small">
                  <SettingOutlined class="icon" />
                </div>
                <span class="item-name-text">{{ rule.name }}</span>
                <CloseOutlined class="item-close" @click.stop="handleRemoveRule(rule)" />
              </div>
            </div>
          </template>
        </div>
      </div>
    </div>
  </Transition>
</template>

<style scoped>
.extension-menu {
  position: absolute;
  bottom: calc(100% + 8px);
  left: 0;
  width: 300px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(20px);
  border: 1px solid rgba(139, 92, 246, 0.15);
  border-radius: 16px;
  box-shadow: 
    0 25px 50px -12px rgba(0, 0, 0, 0.1),
    0 0 0 1px rgba(139, 92, 246, 0.1),
    0 0 80px -20px rgba(139, 92, 246, 0.15);
  overflow: hidden;
  z-index: 100;
  max-height: 600px;
  overflow-y: auto;
}

/* .menu-header {
  padding: 12px 14px 10px;
  border-bottom: 1px solid rgba(139, 92, 246, 0.1);
}

.menu-title {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: #18181b;
  margin-bottom: 2px;
}

.menu-subtitle {
  font-size: 11px;
  color: #71717a;
} */

.menu-list {
  padding: 6px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.menu-item-group {
  display: flex;
  flex-direction: column;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s ease;
  position: relative;
}

.menu-item:hover:not(.disabled) {
  background: rgba(139, 92, 246, 0.08);
}

.menu-item.disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.item-icon-wrapper {
  width: 36px;
  height: 36px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.item-icon {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.item-content {
  flex: 1;
  min-width: 0;
}

.item-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 1px;
  flex-wrap: wrap;
}

.item-name {
  font-size: 13px;
  font-weight: 500;
  color: #18181b;
}

.count-badge {
  font-size: 10px;
  font-weight: 600;
  padding: 1px 5px;
  background: rgba(139, 92, 246, 0.2);
  color: #7c3aed;
  border-radius: 3px;
  min-width: 18px;
  text-align: center;
}

.coming-soon {
  font-size: 9px;
  padding: 1px 5px;
  background: rgba(139, 92, 246, 0.1);
  border-radius: 3px;
  color: #71717a;
}

.item-desc {
  font-size: 11px;
  color: #71717a;
  line-height: 1.3;
}

.item-action {
  display: flex;
  gap: 6px;
  flex-shrink: 0;
}

.action-btn {
  padding: 3px 10px;
  border-radius: 5px;
  font-size: 11px;
  font-weight: 500;
  border: none;
  cursor: pointer;
  transition: all 0.2s ease;
}

.select-btn {
  background: rgba(139, 92, 246, 0.15);
  color: #7c3aed;
}

.select-btn:hover {
  background: rgba(139, 92, 246, 0.25);
}

/* 已选择项目容器 */
.selected-items-container {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 4px 10px;
  margin-top: 2px;
}

.selected-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  border-radius: 6px;
  border: 1px solid rgba(139, 92, 246, 0.2);
  background: rgba(139, 92, 246, 0.05);
  transition: all 0.2s ease;
}

.selected-item:hover {
  background: rgba(139, 92, 246, 0.1);
  border-color: rgba(139, 92, 246, 0.3);
}

.mcp-item {
  border-color: rgba(139, 92, 246, 0.3);
}

.skill-item {
  border-color: rgba(249, 115, 22, 0.3);
  background: rgba(249, 115, 22, 0.05);
}

.skill-item:hover {
  background: rgba(249, 115, 22, 0.1);
}

.rule-item {
  border-color: rgba(139, 92, 246, 0.3);
  background: rgba(139, 92, 246, 0.05);
}

.rule-item:hover {
  background: rgba(139, 92, 246, 0.1);
}

.item-icon-small {
  width: 20px;
  height: 20px;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(139, 92, 246, 0.15);
  flex-shrink: 0;
}

.mcp-item .item-icon-small {
  background: rgba(139, 92, 246, 0.2);
}

.skill-item .item-icon-small {
  background: rgba(249, 115, 22, 0.2);
}

.rule-item .item-icon-small {
  background: rgba(139, 92, 246, 0.2);
}

.icon {
  font-size: 10px;
  color: #7c3aed;
}

.skill-item .icon {
  color: #f97316;
}

.rule-item .icon {
  color: #8b5cf6;
}

.item-name-text {
  font-size: 11px;
  font-weight: 500;
  color: #18181b;
  flex: 1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.item-close {
  font-size: 10px;
  color: #a3a3a3;
  cursor: pointer;
  flex-shrink: 0;
  transition: all 0.2s ease;
}

.item-close:hover {
  color: #7c3aed;
  transform: scale(1.2);
}

.skill-item .item-close:hover {
  color: #f97316;
}

.rule-item .item-close:hover {
  color: #8b5cf6;
}

/* Transition */
.menu-fade-enter-active,
.menu-fade-leave-active {
  transition: all 0.2s ease;
}

.menu-fade-enter-from,
.menu-fade-leave-to {
  opacity: 0;
  transform: translateY(8px) scale(0.96);
}

/* Tailwind-like utility classes */
.bg-purple-500\/10 {
  background-color: rgba(168, 85, 247, 0.1);
}
.bg-blue-500\/10 {
  background-color: rgba(59, 130, 246, 0.1);
}
.bg-cyan-500\/10 {
  background-color: rgba(6, 182, 212, 0.1);
}
.bg-orange-500\/10 {
  background-color: rgba(249, 115, 22, 0.1);
}
.bg-violet-500\/10 {
  background-color: rgba(139, 92, 246, 0.1);
}
.from-purple-500 {
  --tw-gradient-from: #a855f7;
}
.to-violet-600 {
  --tw-gradient-to: #7c3aed;
}
.from-blue-500 {
  --tw-gradient-from: #3b82f6;
}
.to-cyan-500 {
  --tw-gradient-to: #06b6d4;
}
.from-cyan-500 {
  --tw-gradient-from: #06b6d4;
}
.to-teal-500 {
  --tw-gradient-to: #14b8a6;
}
.from-orange-500 {
  --tw-gradient-from: #f97316;
}
.to-amber-500 {
  --tw-gradient-to: #f59e0b;
}
.from-violet-500 {
  --tw-gradient-from: #8b5cf6;
}
.to-purple-600 {
  --tw-gradient-to: #9333ea;
}
.bg-gradient-to-br {
  background-image: linear-gradient(to bottom right, var(--tw-gradient-from), var(--tw-gradient-to));
}
.text-white {
  color: white;
}
</style>
