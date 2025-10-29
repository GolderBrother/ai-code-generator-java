<template>
  <div class="code-actions-bar">
    <div class="actions-left">
      <span class="code-stats">
        <FileTextOutlined class="stats-icon" />
        {{ codeBlockCount }} 个代码块，共 {{ totalLines }} 行
      </span>
    </div>
    
    <div class="actions-right">
      <a-tooltip title="复制全部代码">
        <a-button type="primary" ghost @click="copyAllCode" :loading="copying">
          <template #icon>
            <CopyOutlined v-if="!copied" />
            <CheckOutlined v-if="copied" style="color: #52c41a" />
          </template>
          复制全部
        </a-button>
      </a-tooltip>
      
      <a-tooltip title="下载为压缩包">
        <a-button @click="downloadAsZip" :loading="downloading">
          <template #icon>
            <DownloadOutlined />
          </template>
          下载代码
        </a-button>
      </a-tooltip>
      
      <a-tooltip title="生成项目文档">
        <a-button @click="generateDocs">
          <template #icon>
            <FileMarkdownOutlined />
          </template>
          生成文档
        </a-button>
      </a-tooltip>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { message } from 'ant-design-vue'
import JSZip from 'jszip'
import { saveAs } from 'file-saver'
import {
  FileTextOutlined,
  CopyOutlined,
  CheckOutlined,
  DownloadOutlined,
  FileMarkdownOutlined
} from '@ant-design/icons-vue'

interface CodeBlock {
  filename: string
  language: string
  content: string
}

interface Props {
  codeBlocks: CodeBlock[]
  projectName?: string
}

const props = withDefaults(defineProps<Props>(), {
  projectName: 'generated-project'
})

const emit = defineEmits<{
  generateDocs: [codeBlocks: CodeBlock[]]
}>()

const copying = ref(false)
const copied = ref(false)
const downloading = ref(false)

// 计算统计信息
const codeBlockCount = computed(() => props.codeBlocks.length)
const totalLines = computed(() => {
  return props.codeBlocks.reduce((sum, block) => {
    return sum + block.content.split('\n').length
  }, 0)
})

// 复制全部代码
const copyAllCode = async () => {
  if (props.codeBlocks.length === 0) {
    message.warning('没有可复制的代码')
    return
  }

  copying.value = true
  try {
    // 格式化所有代码块
    const allCodeText = props.codeBlocks
      .map(block => {
        let header = `// ${block.filename}`
        if (block.language) {
          header += ` (${block.language})`
        }
        return `${header}\n${'='.repeat(50)}\n${block.content}\n\n`
      })
      .join('')

    await navigator.clipboard.writeText(allCodeText)
    copied.value = true
    message.success(`已复制 ${props.codeBlocks.length} 个代码块到剪贴板`)
    
    setTimeout(() => {
      copied.value = false
    }, 2000)
  } catch (error) {
    message.error('复制失败')
    console.error('Copy failed:', error)
  } finally {
    copying.value = false
  }
}

// 下载为压缩包
const downloadAsZip = async () => {
  if (props.codeBlocks.length === 0) {
    message.warning('没有可下载的代码')
    return
  }

  downloading.value = true
  try {
    const zip = new JSZip()
    
    // 添加代码文件
    props.codeBlocks.forEach(block => {
      const filename = block.filename || getMeaningfulFileName(block.content, block.language)
      zip.file(filename, block.content)
    })
    
    // 生成 README.md
    const readme = generateReadme()
    zip.file('README.md', readme)
    
    // 生成 package.json (如果是前端项目)
    if (hasWebTechnologies()) {
      const packageJson = generatePackageJson()
      zip.file('package.json', JSON.stringify(packageJson, null, 2))
    }
    
    // 生成压缩包
    const content = await zip.generateAsync({ type: 'blob' })
    saveAs(content, `${props.projectName}.zip`)
    
    message.success('代码包下载成功')
  } catch (error) {
    message.error('下载失败')
    console.error('Download failed:', error)
  } finally {
    downloading.value = false
  }
}

// 生成项目文档
const generateDocs = () => {
  emit('generateDocs', props.codeBlocks)
}

// 获取文件扩展名
const getFileExtension = (language: string): string => {
  const extensions: Record<string, string> = {
    'javascript': 'js',
    'typescript': 'ts',
    'vue': 'vue',
    'html': 'html',
    'css': 'css',
    'scss': 'scss',
    'json': 'json',
    'python': 'py',
    'java': 'java',
    'go': 'go',
    'rust': 'rs',
    'php': 'php',
    'sql': 'sql'
  }
  return extensions[language.toLowerCase()] || 'txt'
}

// 生成有意义的文件名
const getMeaningfulFileName = (code: string, language: string): string => {
  const ext = getFileExtension(language)
  const lines = code.split('\n')
  
  // 尝试从代码内容推断文件名
  if (ext === 'vue') {
    if (code.includes('export default')) {
      // 尝试提取组件名
      const exportMatch = code.match(/export default\s+{\s*name:\s*['"]([^'"]+)['"]/)
      if (exportMatch) return `${exportMatch[1]}.vue`
      
      const componentMatch = code.match(/<script.*>\s*export default\s+{\s*name:\s*['"]([^'"]+)['"]/)
      if (componentMatch) return `${componentMatch[1]}.vue`
      
      return 'Component.vue'
    }
    return 'App.vue'
  }
  
  if (ext === 'js' || ext === 'ts') {
    // 尝试提取函数名或类名
    const functionMatch = code.match(/function\s+(\w+)\s*\(/)
    if (functionMatch) return `${functionMatch[1]}.${ext}`
    
    const classMatch = code.match(/class\s+(\w+)\s*(?:extends|{)/)
    if (classMatch) return `${classMatch[1]}.${ext}`
    
    const exportMatch = code.match(/export\s+(?:default\s+)?(?:function|class)\s+(\w+)/)
    if (exportMatch) return `${exportMatch[1]}.${ext}`
    
    return `App.${ext}`
  }
  
  if (ext === 'java') {
    const classMatch = code.match(/class\s+(\w+)\s*(?:extends|implements|{)/)
    if (classMatch) return `${classMatch[1]}.java`
    
    const interfaceMatch = code.match(/interface\s+(\w+)\s*{/)
    if (interfaceMatch) return `${interfaceMatch[1]}.java`
    
    return 'Main.java'
  }
  
  if (ext === 'py') {
    const defMatch = code.match(/def\s+(\w+)\s*\(/)
    if (defMatch) return `${defMatch[1]}.py`
    
    const classMatch = code.match(/class\s+(\w+)\s*(?:\(|:)/)
    if (classMatch) return `${classMatch[1]}.py`
    
    return 'main.py'
  }
  
  if (ext === 'go') {
    const packageMatch = code.match(/package\s+(\w+)/)
    if (packageMatch) return `${packageMatch[1]}.go`
    
    const funcMatch = code.match(/func\s+(\w+)\s*\(/)
    if (funcMatch) return `${funcMatch[1]}.go`
    
    return 'main.go'
  }
  
  if (ext === 'html') {
    const titleMatch = code.match(/<title>([^<]+)<\/title>/)
    if (titleMatch) return `${titleMatch[1].trim().replace(/[^\w\d]/g, '_')}.html`
    
    return 'index.html'
  }
  
  if (ext === 'css' || ext === 'scss') {
    return `styles.${ext}`
  }
  
  if (ext === 'json') {
    return 'config.json'
  }
  
  // 默认使用有意义的文件名而不是 code.xxx
  const meaningfulNames: Record<string, string> = {
    'txt': 'document.txt',
    'md': 'README.md',
    'xml': 'config.xml',
    'yaml': 'config.yaml',
    'yml': 'config.yml',
    'sql': 'query.sql',
    'sh': 'script.sh',
    'bat': 'script.bat',
    'ps1': 'script.ps1'
  }
  
  return meaningfulNames[ext] || `file.${ext}`
}

// 检查是否包含Web技术
const hasWebTechnologies = (): boolean => {
  return props.codeBlocks.some(block => 
    ['javascript', 'typescript', 'vue', 'html', 'css', 'scss'].includes(block.language.toLowerCase())
  )
}

// 生成 README.md
const generateReadme = (): string => {
  const languages = [...new Set(props.codeBlocks.map(b => b.language).filter(Boolean))]
  const files = props.codeBlocks.map(b => b.filename).filter(Boolean)
  
  return `# ${props.projectName}

## 项目概述

这是一个由 AI 生成的项目，包含 ${props.codeBlocks.length} 个文件，共 ${totalLines.value} 行代码。

## 技术栈

${languages.map(lang => `- ${lang}`).join('\n')}

## 文件结构

${files.map(file => `- ${file}`).join('\n')}

## 快速开始

### 安装依赖

\`\`\`bash
npm install
\`\`\`

### 运行项目

\`\`\`bash
npm run dev
\`\`\`

### 构建项目

\`\`\`bash
npm run build
\`\`\`

## 注意事项

- 这是 AI 生成的代码，请在使用前仔细检查
- 建议根据实际需求进行调整和优化
- 确保所有依赖项都已正确安装

## 许可证

MIT License
`
}

// 生成 package.json
const generatePackageJson = () => {
  const hasVue = props.codeBlocks.some(b => b.language === 'vue' || b.content.includes('vue'))
  const hasReact = props.codeBlocks.some(b => b.content.includes('react') || b.content.includes('React'))
  const hasTypeScript = props.codeBlocks.some(b => b.language === 'typescript')
  
  const dependencies: Record<string, string> = {}
  const devDependencies: Record<string, string> = {}
  
  if (hasVue) {
    dependencies['vue'] = '^3.3.0'
    devDependencies['@vitejs/plugin-vue'] = '^4.0.0'
    devDependencies['vite'] = '^4.0.0'
  }
  
  if (hasReact) {
    dependencies['react'] = '^18.2.0'
    dependencies['react-dom'] = '^18.2.0'
    devDependencies['@vitejs/plugin-react'] = '^4.0.0'
    devDependencies['vite'] = '^4.0.0'
  }
  
  if (hasTypeScript) {
    devDependencies['typescript'] = '^5.0.0'
    devDependencies['@types/node'] = '^20.0.0'
  }
  
  return {
    name: props.projectName,
    version: '1.0.0',
    description: 'AI generated project',
    main: 'index.js',
    scripts: {
      dev: 'vite',
      build: 'vite build',
      preview: 'vite preview'
    },
    dependencies,
    devDependencies
  }
}
</script>

<style scoped>
.code-actions-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: #f8f9fa;
  border: 1px solid #e9ecef;
  border-radius: 8px;
  margin: 16px 0;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.actions-left {
  display: flex;
  align-items: center;
}

.code-stats {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #6c757d;
  font-size: 14px;
  font-weight: 500;
}

.stats-icon {
  color: #6c757d;
}

.actions-right {
  display: flex;
  gap: 8px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .code-actions-bar {
    flex-direction: column;
    gap: 12px;
    align-items: stretch;
  }
  
  .actions-left {
    justify-content: center;
  }
  
  .actions-right {
    justify-content: center;
    flex-wrap: wrap;
  }
}
</style>