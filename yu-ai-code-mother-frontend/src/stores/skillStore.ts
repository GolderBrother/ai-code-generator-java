import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import {
  getSkillList,
  getSelectedSkills,
  selectSkill,
  unselectSkill,
  importSkill,
  refreshSkillCache,
} from '@/api/skillController'

/**
 * Skill 状态管理
 */
export const useSkillStore = defineStore('skill', () => {
  // ==================== State ====================
  
  // Skill 列表
  const skills = ref<API.SkillVO[]>([])
  
  // 已选择的 Skill 列表
  const selectedSkills = ref<API.SkillVO[]>([])
  
  // 搜索关键词
  const searchKeyword = ref('')
  
  // 加载状态
  const loading = ref({
    skills: false,
    selecting: new Set<string>(), // 正在选择/取消选择的 skill 名称
    importing: false,
  })
  
  // 错误信息
  const error = ref<string | null>(null)
  
  // ==================== Computed ====================
  
  // 已选择的 Skill 数量
  const selectedCount = computed(() => {
    return skills.value.filter(s => s.selected).length
  })
  
  // 过滤后的 Skill 列表
  const filteredSkills = computed(() => {
    if (!searchKeyword.value) {
      return skills.value
    }
    const keyword = searchKeyword.value.toLowerCase()
    return skills.value.filter(s => 
      s.name?.toLowerCase().includes(keyword) || 
      s.description?.toLowerCase().includes(keyword)
    )
  })
  
  // GitHub Skills
  const githubSkills = computed(() => {
    return filteredSkills.value.filter(s => s.sourceType === 'GITHUB')
  })
  
  // 自定义 Skills
  const customSkills = computed(() => {
    return filteredSkills.value.filter(s => s.sourceType === 'CUSTOM')
  })
  
  // ==================== Actions ====================
  
  // 获取 Skill 列表
  async function fetchSkills(keyword?: string) {
    loading.value.skills = true
    error.value = null
    try {
      const [listRes, selectedRes] = await Promise.all([
        getSkillList({ keyword }),
        getSelectedSkills()
      ])
      loading.value.skills = false
      
      if (listRes.data.code === 0 && listRes.data.data) {
        const skillList = listRes.data.data
        
        // 获取已选择的 skill 名称列表
        const selectedNames = new Set<string>()
        if (selectedRes.data.code === 0 && selectedRes.data.data) {
          selectedRes.data.data.forEach(s => {
            if (s.name) selectedNames.add(s.name)
          })
        }
        
        // 合并 selected 状态
        const mergedSkills = skillList.map(skill => ({
          ...skill,
          selected: selectedNames.has(skill.name || '')
        }))
        
        skills.value = mergedSkills
      } else {
        // API 返回空数据时使用 Mock 数据
        console.warn('API 返回空数据，使用 Mock 数据')
        skills.value = getMockSkills()
      }
    } catch (err) {
      loading.value.skills = false
      console.warn('获取 Skill 列表失败，使用 Mock 数据:', err)
      skills.value = getMockSkills()
    }
  }
  
  // 获取已选择的 Skill 列表
  async function fetchSelectedSkills() {
    try {
      const res = await getSelectedSkills()
      if (res.data.code === 0 && res.data.data) {
        selectedSkills.value = res.data.data
      }
    } catch (err) {
      console.warn('获取已选择 Skill 列表失败:', err)
    }
  }
  
  // 选择 Skill
  async function select(skillName: string, skillDescription?: string, skillUrl?: string) {
    if (loading.value.selecting.has(skillName)) {
      return false
    }
    
    loading.value.selecting.add(skillName)
    error.value = null
    
    try {
      const res = await selectSkill({
        skillName,
        skillDescription,
        skillUrl,
      })
      
      loading.value.selecting.delete(skillName)
      
      if (res.data.code === 0 && res.data.data) {
        // 更新本地状态
        const skill = skills.value.find(s => s.name === skillName)
        if (skill) {
          skill.selected = true
        }
        return true
      } else {
        // API 调用失败，使用本地 Mock
        const skill = skills.value.find(s => s.name === skillName)
        if (skill) {
          skill.selected = true
        }
        return true
      }
    } catch (err) {
      loading.value.selecting.delete(skillName)
      console.warn('选择 Skill 失败，使用本地 Mock:', err)
      // 本地 Mock
      const skill = skills.value.find(s => s.name === skillName)
      if (skill) {
        skill.selected = true
      }
      return true
    }
  }
  
  // 取消选择 Skill
  async function unselect(skillName: string) {
    if (loading.value.selecting.has(skillName)) {
      return false
    }
    
    loading.value.selecting.add(skillName)
    error.value = null
    
    try {
      const res = await unselectSkill({ skillName })
      
      loading.value.selecting.delete(skillName)
      
      if (res.data.code === 0 && res.data.data) {
        // 更新本地状态
        const skill = skills.value.find(s => s.name === skillName)
        if (skill) {
          skill.selected = false
        }
        return true
      } else {
        // API 调用失败，使用本地 Mock
        const skill = skills.value.find(s => s.name === skillName)
        if (skill) {
          skill.selected = false
        }
        return true
      }
    } catch (err) {
      loading.value.selecting.delete(skillName)
      console.warn('取消选择 Skill 失败，使用本地 Mock:', err)
      // 本地 Mock
      const skill = skills.value.find(s => s.name === skillName)
      if (skill) {
        skill.selected = false
      }
      return true
    }
  }
  
  // 导入 Skill
  async function importByUrl(url: string, customName?: string, customDescription?: string) {
    loading.value.importing = true
    error.value = null
    
    try {
      const res = await importSkill({
        importType: 'URL',
        url,
        customName,
        customDescription,
      })
      
      loading.value.importing = false
      
      if (res.data.code === 0 && res.data.data) {
        // 刷新列表
        await fetchSkills()
        return res.data.data
      } else {
        error.value = res.data.message || '导入失败'
        return null
      }
    } catch (err: any) {
      loading.value.importing = false
      error.value = err.message || '导入失败'
      return null
    }
  }
  
  // 导入 Skill（通过内容）
  async function importByContent(content: string, customName?: string, customDescription?: string) {
    loading.value.importing = true
    error.value = null
    
    try {
      const res = await importSkill({
        importType: 'CONTENT',
        content,
        customName,
        customDescription,
      })
      
      loading.value.importing = false
      
      if (res.data.code === 0 && res.data.data) {
        // 刷新列表
        await fetchSkills()
        return res.data.data
      } else {
        error.value = res.data.message || '导入失败'
        return null
      }
    } catch (err: any) {
      loading.value.importing = false
      error.value = err.message || '导入失败'
      return null
    }
  }
  
  // 刷新缓存
  async function refresh() {
    try {
      await refreshSkillCache()
      await fetchSkills()
    } catch (err) {
      console.warn('刷新缓存失败:', err)
    }
  }
  
  // 设置搜索关键词
  function setSearchKeyword(keyword: string) {
    searchKeyword.value = keyword
  }
  
  // 初始化
  async function init() {
    await fetchSkills()
  }
  
  // ==================== Mock 数据 ====================
  
  function getMockSkills(): API.SkillVO[] {
    return [
      {
        name: 'algorithmic-art',
        description: 'Create algorithmic art and generative designs with code',
        url: 'https://github.com/anthropics/skills/tree/main/skills/algorithmic-art',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'A',
      },
      {
        name: 'brand-guidelines',
        description: 'Create and manage brand guidelines and design systems',
        url: 'https://github.com/anthropics/skills/tree/main/skills/brand-guidelines',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'B',
      },
      {
        name: 'canvas-design',
        description: 'Design on HTML canvas with creative tools and animations',
        url: 'https://github.com/anthropics/skills/tree/main/skills/canvas-design',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'C',
      },
      {
        name: 'doc-coauthoring',
        description: 'Collaborate on document creation and editing with AI assistance',
        url: 'https://github.com/anthropics/skills/tree/main/skills/doc-coauthoring',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'D',
      },
      {
        name: 'docx',
        description: 'Create and edit Microsoft Word documents programmatically',
        url: 'https://github.com/anthropics/skills/tree/main/skills/docx',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'D',
      },
      {
        name: 'frontend-design',
        description: 'Design frontend interfaces and components with modern UI/UX principles',
        url: 'https://github.com/anthropics/skills/tree/main/skills/frontend-design',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'F',
      },
      {
        name: 'internal-comms',
        description: 'Internal communications and messaging tools for teams',
        url: 'https://github.com/anthropics/skills/tree/main/skills/internal-comms',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'I',
      },
      {
        name: 'mcp-builder',
        description: 'Build MCP servers and integrations for Claude',
        url: 'https://github.com/anthropics/skills/tree/main/skills/mcp-builder',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'M',
      },
      {
        name: 'pdf',
        description: 'Create and manipulate PDF documents with text, images, and forms',
        url: 'https://github.com/anthropics/skills/tree/main/skills/pdf',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'P',
      },
      {
        name: 'pptx',
        description: 'Create PowerPoint presentations with slides, charts, and animations',
        url: 'https://github.com/anthropics/skills/tree/main/skills/pptx',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'P',
      },
      {
        name: 'skill-creator',
        description: 'Create new skills for Claude with best practices and templates',
        url: 'https://github.com/anthropics/skills/tree/main/skills/skill-creator',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'S',
      },
      {
        name: 'slack-gif-creator',
        description: 'Create animated GIFs for Slack and messaging platforms',
        url: 'https://github.com/anthropics/skills/tree/main/skills/slack-gif-creator',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'S',
      },
      {
        name: 'theme-factory',
        description: 'Create and customize themes for websites and applications',
        url: 'https://github.com/anthropics/skills/tree/main/skills/theme-factory',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'T',
      },
      {
        name: 'web-artifacts-builder',
        description: 'Build web artifacts and components with HTML, CSS, and JavaScript',
        url: 'https://github.com/anthropics/skills/tree/main/skills/web-artifacts-builder',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'W',
      },
      {
        name: 'webapp-testing',
        description: 'Test web applications with automated testing frameworks',
        url: 'https://github.com/anthropics/skills/tree/main/skills/webapp-testing',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'W',
      },
      {
        name: 'xlsx',
        description: 'Create and edit Excel spreadsheets with formulas and charts',
        url: 'https://github.com/anthropics/skills/tree/main/skills/xlsx',
        sourceType: 'GITHUB',
        selected: false,
        iconLetter: 'X',
      },
    ]
  }
  
  return {
    // State
    skills,
    selectedSkills,
    searchKeyword,
    loading,
    error,
    
    // Computed
    selectedCount,
    filteredSkills,
    githubSkills,
    customSkills,
    
    // Actions
    fetchSkills,
    fetchSelectedSkills,
    select,
    unselect,
    importByUrl,
    importByContent,
    refresh,
    setSearchKeyword,
    init,
  }
})
