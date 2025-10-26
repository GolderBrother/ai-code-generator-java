<template>
  <div class="enhanced-markdown-content">
    <!-- 渲染普通内容、代码块和工具消息 -->
    <template v-for="(block, index) in parsedBlocks" :key="index">
      <!-- 多文件代码块 -->
      <MultiFileCodeBlock
        v-if="block.type === 'multifile'"
        :files="block.files"
        :project-name="block.projectName"
        :default-collapsed="true"
        class="markdown-multifile-block"
      />
      <!-- 单文件代码块 -->
      <EnhancedCodeBlock
        v-else-if="block.type === 'code'"
        :code="block.content"
        :language="block.language"
        :filename="block.filename"
        :show-line-numbers="true"
        class="markdown-code-block"
      />
      <!-- 工具消息 -->
      <MessageRenderer
        v-else-if="block.type === 'tool'"
        :type="block.messageType"
        :data="block.data"
        class="markdown-tool-message"
      />
      <!-- 普通内容 -->
      <div
        v-else
        class="markdown-text-block"
        v-html="block.content"
      ></div>
    </template>

    <!-- 生成总结报告 -->
    <div v-if="showSummary && summaryData" class="generation-summary">
      <div class="summary-header">
        <h3>
          <FileTextOutlined class="summary-icon" />
          生成总结报告
        </h3>
        <a-button type="text" size="small" @click="copySummary">
          <template #icon>
            <CopyOutlined />
          </template>
          复制报告
        </a-button>
      </div>

      <div class="summary-content">
        <div class="summary-section">
          <h4>📊 项目概览</h4>
          <div class="summary-stats">
            <div class="stat-item">
              <span class="stat-label">文件数量：</span>
              <span class="stat-value">{{ summaryData.fileCount }} 个</span>
            </div>
            <div class="stat-item">
              <span class="stat-label">代码行数：</span>
              <span class="stat-value">{{ summaryData.totalLines }} 行</span>
            </div>
            <div class="stat-item">
              <span class="stat-label">主要语言：</span>
              <span class="stat-value">{{ summaryData.primaryLanguage }}</span>
            </div>
          </div>
        </div>

        <div class="summary-section" v-if="summaryData.techStack.length > 0">
          <h4>🛠️ 技术栈</h4>
          <div class="tech-stack">
            <a-tag v-for="tech in summaryData.techStack" :key="tech" color="blue">
              {{ tech }}
            </a-tag>
          </div>
        </div>

        <div class="summary-section" v-if="summaryData.fileStructure.length > 0">
          <h4>📁 文件结构</h4>
          <div class="file-structure">
            <div v-for="file in summaryData.fileStructure" :key="file.name" class="file-item">
              <FileTextOutlined class="file-icon" />
              <span class="file-name">{{ file.name }}</span>
              <span class="file-description">{{ file.description }}</span>
            </div>
          </div>
        </div>

        <div class="summary-section" v-if="summaryData.features.length > 0">
          <h4>✨ 主要功能</h4>
          <ul class="feature-list">
            <li v-for="feature in summaryData.features" :key="feature">{{ feature }}</li>
          </ul>
        </div>

        <div class="summary-section" v-if="summaryData.deploymentSteps.length > 0">
          <h4>🚀 部署指南</h4>
          <ol class="deployment-steps">
            <li v-for="step in summaryData.deploymentSteps" :key="step">{{ step }}</li>
          </ol>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { message } from 'ant-design-vue'
import MarkdownIt from 'markdown-it'
import hljs from 'highlight.js'
import EnhancedCodeBlock from './EnhancedCodeBlock.vue'
import MultiFileCodeBlock from './MultiFileCodeBlock.vue'
import MessageRenderer from './message/MessageRenderer.vue'
import { FileTextOutlined, CopyOutlined } from '@ant-design/icons-vue'

interface Props {
  content: string
  showSummary?: boolean
}

interface CodeBlock {
  type: 'code'
  content: string
  language?: string
  filename?: string
}

interface MultiFileBlock {
  type: 'multifile'
  files: Array<{
    id: string
    name: string
    content: string
    language: string
  }>
  projectName?: string
}

interface TextBlock {
  type: 'text'
  content: string
}

interface ToolBlock {
  type: 'tool'
  messageType: string
  data: any
}

interface SummaryData {
  fileCount: number
  totalLines: number
  primaryLanguage: string
  techStack: string[]
  fileStructure: Array<{ name: string; description: string }>
  features: string[]
  deploymentSteps: string[]
}

const props = withDefaults(defineProps<Props>(), {
  showSummary: false
})

// 配置 markdown-it 实例
const md: MarkdownIt = new MarkdownIt({
  html: true,
  linkify: true,
  typographer: true,
})

// 解析内容块
const parsedBlocks = computed((): (CodeBlock | MultiFileBlock | TextBlock | ToolBlock)[] => {
  const blocks: (CodeBlock | MultiFileBlock | TextBlock | ToolBlock)[] = []
  const content = props.content
  
  const lines = content.split('\n')
  let textBuffer: string[] = []
  let inCodeBlock = false
  let codeBuffer: string[] = []
  let codeLanguage = ''
  let codeFilename = ''
  
  const flushTextBuffer = () => {
    if (textBuffer.length > 0) {
      const text = textBuffer.join('\n').trim()
      if (text) {
        blocks.push({
          type: 'text',
          content: md.render(text)
        })
      }
      textBuffer = []
    }
  }
  
  const flushCodeBlock = () => {
    if (codeBuffer.length > 0) {
      const code = codeBuffer.join('\n')
      
      // 检查是否为多文件格式（Vue项目）
      const multiFiles = parseMultiFileContent(code, codeLanguage)
      if (multiFiles.length > 1) {
        // 多文件代码块
        blocks.push({
          type: 'multifile',
          files: multiFiles,
          projectName: detectProjectName(code, codeLanguage)
        })
      } else {
        // 单文件代码块
        blocks.push({
          type: 'code',
          content: code,
          language: codeLanguage,
          filename: codeFilename || detectFilename(code, codeLanguage)
        })
      }
      
      codeBuffer = []
      codeLanguage = ''
      codeFilename = ''
    }
  }
  
  for (let i = 0; i < lines.length; i++) {
    const line = lines[i]
    const trimmedLine = line.trim()
    
    if (trimmedLine.startsWith('{"') && trimmedLine.includes('"type":"tool_')) {
      // 目的：保证 SSE 完成后工具消息仍按组件渲染，而不是退化为纯文本
      // 背景：模型在流式结束时可能输出轻微不规范的 JSON（尾逗号/多余空白），导致解析失败
      flushTextBuffer()
      try {
        const messageObj = JSON.parse(trimmedLine)
        if (messageObj.type && messageObj.type.startsWith('tool_') && messageObj.data) {
          blocks.push({
            type: 'tool',
            messageType: messageObj.type,
            data: messageObj.data
          })
        } else {
          textBuffer.push(line)
        }
      } catch (e) {
        // 容错修复：去掉尾逗号与尾空白再重试
        const safe = trimmedLine.replace(/,\s*}$/,'}').replace(/\s+$/, '')
        try {
          const messageObj2 = JSON.parse(safe)
          if (messageObj2.type && messageObj2.type.startsWith('tool_') && messageObj2.data) {
            blocks.push({ type: 'tool', messageType: messageObj2.type, data: messageObj2.data })
          } else {
            textBuffer.push(line)
          }
        } catch (e2) {
          console.warn('[EnhancedMarkdownRenderer] JSON解析失败:', e2, safe.substring(0, 100))
          textBuffer.push(line)
        }
      }
      continue
    }
    
    if (line.startsWith('```')) {
      if (!inCodeBlock) {
        flushTextBuffer()
        inCodeBlock = true
        const match = line.match(/```(\w+)?\s*(.*)/)
        codeLanguage = match?.[1] || ''
        const firstLineContent = match?.[2]?.trim() || ''
        if (firstLineContent && (firstLineContent.includes('.') || firstLineContent.startsWith('//'))) {
          codeFilename = firstLineContent.replace(/^\/\/\s*/, '').trim()
        }
      } else {
        inCodeBlock = false
        flushCodeBlock()
      }
      continue
    }
    
    if (inCodeBlock) {
      codeBuffer.push(line)
    } else {
      textBuffer.push(line)
    }
  }
  
  flushTextBuffer()
  flushCodeBlock()
  
  return blocks
})



// 检测文件名
const detectFilename = (code: string, language: string): string => {
  const lines = code.split('\n')

  // 检查是否有明显的文件名模式
  for (const line of lines.slice(0, 5)) {
    const trimmed = line.trim()

    // 检查注释中的文件名
    if (trimmed.match(/^(\/\/|#|<!--)\s*[\w.-]+\.(js|ts|vue|html|css|scss|json|py|java|go|rs|php)$/)) {
      return trimmed.replace(/^(\/\/|#|<!--)\s*/, '').replace(/\s*-->$/, '')
    }

    // 检查 import/export 语句
    if (trimmed.includes('from \'') || trimmed.includes('from "')) {
      const match = trimmed.match(/from\s+['"]\.\/([^'"]+)['"]/)
      if (match) return match[1]
    }
  }

  // 根据语言和内容特征推断文件名
  const languageExtensions: Record<string, string> = {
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
    'php': 'php'
  }

  const ext = languageExtensions[language.toLowerCase()]
  if (ext) {
    // 根据内容特征推断文件名
    if (code.includes('export default') && ext === 'vue') return 'Component.vue'
    if (code.includes('function App') && ext === 'js') return 'App.js'
    if (code.includes('class ') && ext === 'java') return 'Main.java'
    if (code.includes('package main') && ext === 'go') return 'main.go'
    if (code.includes('def main') && ext === 'py') return 'main.py'

    return `${getMeaningfulFileName(code, ext)}`
  }

  return ''
}

// 生成有意义的文件名
const getMeaningfulFileName = (code: string, language: string): string => {
  const ext = language.toLowerCase()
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

  if (ext === 'js' || ext === 'javascript' || ext === 'ts' || ext === 'typescript') {
    // 尝试提取函数名或类名
    const functionMatch = code.match(/function\s+(\w+)\s*\(/)
    if (functionMatch) return `${functionMatch[1]}.${ext === 'ts' || ext === 'typescript' ? 'ts' : 'js'}`

    const classMatch = code.match(/class\s+(\w+)\s*(?:extends|{)/)
    if (classMatch) return `${classMatch[1]}.${ext === 'ts' || ext === 'typescript' ? 'ts' : 'js'}`

    const exportMatch = code.match(/export\s+(?:default\s+)?(?:function|class)\s+(\w+)/)
    if (exportMatch) return `${exportMatch[1]}.${ext === 'ts' || ext === 'typescript' ? 'ts' : 'js'}`

    return `App.${ext === 'ts' || ext === 'typescript' ? 'ts' : 'js'}`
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

  // 对于 txt 文件，尝试从内容中提取有意义的名称
  if (ext === 'txt') {
    const lines = code.split('\n');
    // 检查是否有标题行
    for (const line of lines.slice(0, 3)) {
      const trimmed = line.trim();
      if (trimmed.length > 5 && trimmed.length < 50 && !trimmed.includes('=') && !trimmed.includes('{')) {
        return `${trimmed.replace(/[^a-zA-Z0-9\u4e00-\u9fff\s]/g, '_')}.txt`;
      }
    }
    // 如果没找到标题，使用内容摘要
    const contentStart = lines[0]?.trim().substring(0, 20);
    if (contentStart && contentStart.length > 3) {
      return `${contentStart.replace(/[^a-zA-Z0-9\u4e00-\u9fff\s]/g, '_')}.txt`;
    }
    return 'document.txt';
  }

  // 默认使用有意义的文件名而不是 code.xxx
  const meaningfulNames: Record<string, string> = {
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

// 生成总结数据
const summaryData = computed((): SummaryData | null => {
  if (!props.showSummary) return null

  const codeBlocks = parsedBlocks.value.filter(block => block.type === 'code') as CodeBlock[]

  if (codeBlocks.length === 0) return null

  // 统计信息
  const fileCount = codeBlocks.length
  const totalLines = codeBlocks.reduce((sum, block) => sum + block.content.split('\n').length, 0)

  // 统计语言使用频率
  const languageCount: Record<string, number> = {}
  codeBlocks.forEach(block => {
    if (block.language) {
      languageCount[block.language] = (languageCount[block.language] || 0) + 1
    }
  })

  const primaryLanguage = Object.keys(languageCount).reduce((a, b) =>
    languageCount[a] > languageCount[b] ? a : b, 'Unknown'
  )

  // 推断技术栈
  const techStack: string[] = []
  const allCode = codeBlocks.map(b => b.content).join('\n')

  if (allCode.includes('vue') || codeBlocks.some(b => b.language === 'vue')) techStack.push('Vue.js')
  if (allCode.includes('react') || allCode.includes('React')) techStack.push('React')
  if (allCode.includes('angular') || allCode.includes('Angular')) techStack.push('Angular')
  if (allCode.includes('express') || allCode.includes('Express')) techStack.push('Express.js')
  if (allCode.includes('spring') || allCode.includes('Spring')) techStack.push('Spring Boot')
  if (allCode.includes('typescript') || codeBlocks.some(b => b.language === 'typescript')) techStack.push('TypeScript')
  if (allCode.includes('tailwind') || allCode.includes('Tailwind')) techStack.push('Tailwind CSS')
  if (allCode.includes('bootstrap') || allCode.includes('Bootstrap')) techStack.push('Bootstrap')
  if (allCode.includes('mysql') || allCode.includes('MySQL')) techStack.push('MySQL')
  if (allCode.includes('mongodb') || allCode.includes('MongoDB')) techStack.push('MongoDB')

  // 文件结构
  const fileStructure = codeBlocks.map(block => ({
    name: block.filename || `${getMeaningfulFileName(block.content, block.language || 'txt')}`,
    description: getFileDescription(block.content, block.language || '')
  }))

  // 主要功能（从代码中推断）
  const features: string[] = []
  if (allCode.includes('login') || allCode.includes('Login')) features.push('用户登录功能')
  if (allCode.includes('register') || allCode.includes('Register')) features.push('用户注册功能')
  if (allCode.includes('dashboard') || allCode.includes('Dashboard')) features.push('仪表板界面')
  if (allCode.includes('api') || allCode.includes('API')) features.push('API 接口')
  if (allCode.includes('database') || allCode.includes('Database')) features.push('数据库操作')
  if (allCode.includes('router') || allCode.includes('Router')) features.push('路由管理')
  if (allCode.includes('component') || allCode.includes('Component')) features.push('组件化开发')

  // 部署步骤
  const deploymentSteps: string[] = [
    '克隆或下载项目代码',
    '安装项目依赖 (npm install 或 yarn install)',
    '配置环境变量和数据库连接',
    '运行项目 (npm run dev 或 yarn dev)',
    '构建生产版本 (npm run build)',
    '部署到服务器或云平台'
  ]

  return {
    fileCount,
    totalLines,
    primaryLanguage,
    techStack,
    fileStructure,
    features,
    deploymentSteps
  }
})

// 获取文件描述
const getFileDescription = (code: string, language: string): string => {
  const lines = code.split('\n').slice(0, 10)

  // 查找注释中的描述
  for (const line of lines) {
    const trimmed = line.trim()
    if (trimmed.startsWith('//') || trimmed.startsWith('#') || trimmed.startsWith('/*')) {
      const comment = trimmed.replace(/^(\/\/|#|\/\*)\s*/, '').replace(/\*\/$/, '').trim()
      if (comment.length > 10 && !comment.includes('TODO') && !comment.includes('FIXME')) {
        return comment
      }
    }
  }

  // 根据语言和内容推断
  if (language === 'vue' && code.includes('<template>')) return 'Vue 组件文件'
  if (language === 'javascript' && code.includes('export default')) return 'JavaScript 模块'
  if (language === 'typescript' && code.includes('interface')) return 'TypeScript 类型定义'
  if (language === 'css' || language === 'scss') return '样式文件'
  if (language === 'html') return 'HTML 页面文件'
  if (language === 'json') return 'JSON 配置文件'
  if (language === 'java' && code.includes('class')) return 'Java 类文件'
  if (language === 'python' && code.includes('def')) return 'Python 脚本文件'

  return '代码文件'
}

// 复制总结报告
const copySummary = async () => {
  if (!summaryData.value) return

  const summary = `
# 生成总结报告

## 📊 项目概览
- 文件数量：${summaryData.value.fileCount} 个
- 代码行数：${summaryData.value.totalLines} 行
- 主要语言：${summaryData.value.primaryLanguage}

## 🛠️ 技术栈
${summaryData.value.techStack.map(tech => `- ${tech}`).join('\n')}

## 📁 文件结构
${summaryData.value.fileStructure.map(file => `- ${file.name}: ${file.description}`).join('\n')}

## ✨ 主要功能
${summaryData.value.features.map(feature => `- ${feature}`).join('\n')}

## 🚀 部署指南
${summaryData.value.deploymentSteps.map((step, index) => `${index + 1}. ${step}`).join('\n')}
  `.trim()

  try {
    await navigator.clipboard.writeText(summary)
    message.success('总结报告已复制到剪贴板')
  } catch (error) {
    message.error('复制失败')
  }
}


// 解析多文件内容
const parseMultiFileContent = (code: string, language: string): Array<{id: string, name: string, content: string, language: string}> => {
  const files: Array<{id: string, name: string, content: string, language: string}> = []
  
  // 匹配代码块格式：```语言:文件路径 或 ```文件路径
  const codeBlockRegex = /```(?:(\w+):)?([^\n]+)\n([\s\S]*?)```/g
  let match
  let fileIndex = 0

  while ((match = codeBlockRegex.exec(code)) !== null) {
    const fileLang = match[1] || language || ''
    const filePath = match[2].trim()
    const fileContent = match[3].trim()

    // 过滤掉纯语言标识的代码块（如 ```javascript）
    if (!filePath || filePath === fileLang) {
      continue
    }

    files.push({
      id: `file-${fileIndex++}`,
      name: filePath,
      content: fileContent,
      language: fileLang || getFileLanguageFromExt(filePath)
    })
  }

  return files
}

// 根据文件扩展名获取语言
const getFileLanguageFromExt = (filename: string): string => {
  const ext = filename.split('.').pop()?.toLowerCase()
  const langMap: Record<string, string> = {
    vue: 'vue',
    js: 'javascript',
    ts: 'typescript',
    jsx: 'javascript',
    tsx: 'typescript',
    css: 'css',
    scss: 'scss',
    less: 'less',
    html: 'html',
    json: 'json',
  }
  return langMap[ext || ''] || 'plaintext'
}

// 检测项目名称
const detectProjectName = (code: string, language: string): string => {
  // 尝试从package.json中提取项目名
  const packageJsonMatch = code.match(/```(?:json:)?package\.json\n[\s\S]*?"name":\s*"([^"]+)"/i)
  if (packageJsonMatch) {
    return packageJsonMatch[1]
  }

  // 根据语言推断
  if (language === 'vue' || code.includes('.vue')) {
    return 'Vue 项目'
  }

  return '项目文件'
}

</script>

<style scoped>
.enhanced-markdown-content {
  line-height: 1.6;
  color: #333;
  word-wrap: break-word;
}

.markdown-text-block {
  margin: 0.8em 0;
}

.markdown-code-block {
  margin: 1.2em 0;
}

.markdown-tool-message {
  margin: 1em 0;
}

/* 生成总结报告样式 */
.generation-summary {
  margin-top: 2em;
  padding: 1.5em;
  background: linear-gradient(135deg, #f8f9fa 0%, #e9ecef 100%);
  border: 1px solid #dee2e6;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.summary-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1.5em;
  padding-bottom: 0.8em;
  border-bottom: 2px solid #e9ecef;
}

.summary-header h3 {
  margin: 0;
  color: #495057;
  font-size: 1.3em;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 0.5em;
}

.summary-icon {
  color: #6c757d;
  font-size: 1.2em;
}

.summary-content {
  display: grid;
  gap: 1.5em;
}

.summary-section {
  background: white;
  padding: 1.2em;
  border-radius: 8px;
  border: 1px solid #e9ecef;
}

.summary-section h4 {
  margin: 0 0 1em 0;
  color: #495057;
  font-size: 1.1em;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 0.5em;
}

.summary-stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 1em;
}

.stat-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.8em;
  background: #f8f9fa;
  border-radius: 6px;
  border-left: 4px solid #007bff;
}

.stat-label {
  font-weight: 500;
  color: #6c757d;
}

.stat-value {
  font-weight: 600;
  color: #495057;
  font-size: 1.1em;
}

.tech-stack {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5em;
}

.file-structure {
  display: grid;
  gap: 0.8em;
}

.file-item {
  display: flex;
  align-items: center;
  gap: 0.8em;
  padding: 0.8em;
  background: #f8f9fa;
  border-radius: 6px;
  border: 1px solid #e9ecef;
}

.file-icon {
  color: #6c757d;
  font-size: 1.1em;
}

.file-name {
  font-weight: 600;
  color: #495057;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  min-width: 120px;
}

.file-description {
  color: #6c757d;
  font-size: 0.9em;
}

.feature-list,
.deployment-steps {
  margin: 0;
  padding-left: 1.5em;
}

.feature-list li,
.deployment-steps li {
  margin: 0.5em 0;
  color: #495057;
}

.deployment-steps li {
  font-weight: 500;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .generation-summary {
    padding: 1em;
  }

  .summary-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 1em;
  }

  .summary-stats {
    grid-template-columns: 1fr;
  }

  .stat-item {
    flex-direction: column;
    align-items: flex-start;
    gap: 0.5em;
  }

  .file-item {
    flex-direction: column;
    align-items: flex-start;
  }
}

/* 全局样式，影响 v-html 内容 */
.markdown-text-block :deep(h1),
.markdown-text-block :deep(h2),
.markdown-text-block :deep(h3),
.markdown-text-block :deep(h4),
.markdown-text-block :deep(h5),
.markdown-text-block :deep(h6) {
  margin: 1.5em 0 0.5em 0;
  font-weight: 600;
  line-height: 1.25;
}

.markdown-text-block :deep(h1) {
  font-size: 1.5em;
  border-bottom: 1px solid #eee;
  padding-bottom: 0.3em;
}

.markdown-text-block :deep(h2) {
  font-size: 1.3em;
  border-bottom: 1px solid #eee;
  padding-bottom: 0.3em;
}

.markdown-text-block :deep(h3) {
  font-size: 1.1em;
}

.markdown-text-block :deep(p) {
  margin: 0.8em 0;
}

.markdown-text-block :deep(ul),
.markdown-text-block :deep(ol) {
  margin: 0.8em 0;
  padding-left: 1.5em;
}

.markdown-text-block :deep(li) {
  margin: 0.3em 0;
}

.markdown-text-block :deep(blockquote) {
  margin: 1em 0;
  padding: 0.5em 1em;
  border-left: 4px solid #ddd;
  background-color: #f9f9f9;
  color: #666;
}

.markdown-text-block :deep(code) {
  background-color: #f1f1f1;
  padding: 0.2em 0.4em;
  border-radius: 3px;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 0.9em;
}

.markdown-text-block :deep(a) {
  color: #1890ff;
  text-decoration: none;
}

.markdown-text-block :deep(a:hover) {
  text-decoration: underline;
}

.markdown-text-block :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 4px;
  margin: 0.5em 0;
}

.markdown-text-block :deep(hr) {
  border: none;
  border-top: 1px solid #eee;
  margin: 1.5em 0;
}

.markdown-text-block :deep(table) {
  border-collapse: collapse;
  margin: 1em 0;
  width: 100%;
}

.markdown-text-block :deep(table th),
.markdown-text-block :deep(table td) {
  border: 1px solid #ddd;
  padding: 0.5em 0.8em;
  text-align: left;
}

.markdown-text-block :deep(table th) {
  background-color: #f5f5f5;
  font-weight: 600;
}

.markdown-text-block :deep(table tr:nth-child(even)) {
  background-color: #f9f9f9;
}
</style>
