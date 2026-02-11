import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import {
  getRuleList,
  getSelectedRules,
  selectRule,
  unselectRule,
} from '@/api/rulesController'
import { message } from 'ant-design-vue'

/**
 * Rules 状态管理
 */
export const useRulesStore = defineStore('rules', () => {
  // ==================== 状态定义 ====================

  /** 所有 Rule 列表 */
  const rules = ref<API.RuleVO[]>([])

  /** 搜索关键词 */
  const searchKeyword = ref('')

  /** 选中的标签 */
  const selectedTags = ref<string[]>([])

  /** 加载状态 */
  const loading = ref(false)

  /** 错误信息 */
  const error = ref<string | null>(null)

  /** 操作中的 Rule 名称 */
  const operatingRuleName = ref<string | null>(null)

  // ==================== 预定义标签列表 ====================

  const availableTags = [
    '公司代码规范',
    '单元测试',
    'Go',
    'Java',
    'Python',
    'TypeScript',
    'JavaScript',
    'C++',
    'React',
    'SQL',
    'Kotlin',
    'CSS',
    'Scala',
    'Swift',
    'Flask',
    'Vue',
    'Spring Boot',
    'API',
    'REST',
  ]

  // ==================== 计算属性 ====================

  /** 已选择的 Rule 数量 */
  const selectedCount = computed(() => {
    return rules.value.filter((r) => r.selected).length
  })

  /** 已选择的 Rule 列表 */
  const selectedRules = computed(() => {
    return rules.value.filter((r) => r.selected)
  })

  /** 根据搜索关键词和标签筛选后的 Rule 列表 */
  const filteredRules = computed(() => {
    let result = [...rules.value]

    // 关键词筛选
    if (searchKeyword.value) {
      const keyword = searchKeyword.value.toLowerCase()
      result = result.filter(
        (r) =>
          r.name?.toLowerCase().includes(keyword) ||
          r.description?.toLowerCase().includes(keyword)
      )
    }

    // 标签筛选
    if (selectedTags.value.length > 0) {
      result = result.filter((r) => {
        if (!r.tags) return false
        const ruleTags = r.tags.split(',').map((t) => t.trim().toLowerCase())
        return selectedTags.value.some((tag) =>
          ruleTags.includes(tag.toLowerCase())
        )
      })
    }

    return result
  })

  // ==================== 方法定义 ====================

  /** 获取 Rule 列表 */
  async function fetchRules() {
    loading.value = true
    error.value = null

    try {
      const res = await getRuleList()
      if (res.code === 0 && res.data) {
        rules.value = res.data
      } else {
        error.value = res.message || '获取 Rule 列表失败'
      }
    } catch (err: any) {
      error.value = err.message || '获取 Rule 列表失败'
      console.error('获取 Rule 列表失败:', err)
    } finally {
      loading.value = false
    }
  }

  /** 选择 Rule */
  async function select(rule: API.RuleVO) {
    if (!rule.name) return false
    
    operatingRuleName.value = rule.name

    try {
      const res = await selectRule({
        ruleName: rule.name,
        ruleDescription: rule.description,
        ruleContent: rule.content,
        ruleCategory: rule.category,
        ruleTags: rule.tags,
      })

      if (res.code === 0) {
        // 更新本地状态
        const index = rules.value.findIndex((r) => r.name === rule.name)
        if (index !== -1) {
          rules.value[index].selected = true
        }
        message.success(`已选择 "${rule.name}"`)
        return true
      } else {
        message.error(res.message || '选择失败')
        return false
      }
    } catch (err: any) {
      message.error(err.message || '选择失败')
      console.error('选择 Rule 失败:', err)
      return false
    } finally {
      operatingRuleName.value = null
    }
  }

  /** 取消选择 Rule */
  async function unselect(rule: API.RuleVO) {
    if (!rule.name) return false

    operatingRuleName.value = rule.name

    try {
      const res = await unselectRule({ ruleName: rule.name })

      if (res.code === 0) {
        // 更新本地状态
        const index = rules.value.findIndex((r) => r.name === rule.name)
        if (index !== -1) {
          rules.value[index].selected = false
        }
        message.success(`已取消选择 "${rule.name}"`)
        return true
      } else {
        message.error(res.message || '取消选择失败')
        return false
      }
    } catch (err: any) {
      message.error(err.message || '取消选择失败')
      console.error('取消选择 Rule 失败:', err)
      return false
    } finally {
      operatingRuleName.value = null
    }
  }

  /** 切换标签选择 */
  function toggleTag(tag: string) {
    const index = selectedTags.value.indexOf(tag)
    if (index === -1) {
      selectedTags.value.push(tag)
    } else {
      selectedTags.value.splice(index, 1)
    }
  }

  /** 清空所有标签选择 */
  function clearTags() {
    selectedTags.value = []
  }

  /** 重置搜索条件 */
  function resetSearch() {
    searchKeyword.value = ''
    selectedTags.value = []
  }

  return {
    // 状态
    rules,
    searchKeyword,
    selectedTags,
    loading,
    error,
    operatingRuleName,
    availableTags,
    // 计算属性
    selectedCount,
    selectedRules,
    filteredRules,
    // 方法
    fetchRules,
    select,
    unselect,
    toggleTag,
    clearTags,
    resetSearch,
  }
})
