<template>
  <div class="file-tree-node">
    <!-- 文件夹 -->
    <div
      v-if="node.type === 'folder'"
      class="tree-item folder-item"
      :style="{ paddingLeft: `${level * 12 + 12}px` }"
      @click="toggleExpand"
    >
      <RightOutlined
        class="expand-icon"
        :class="{ expanded: isExpanded }"
      />
      <component
        :is="isExpanded ? FolderOpenOutlined : FolderOutlined"
        class="folder-icon"
      />
      <span class="item-name">{{ node.name }}</span>
    </div>

    <!-- 文件 -->
    <div
      v-else
      class="tree-item file-item"
      :class="{ active: isActive }"
      :style="{ paddingLeft: `${level * 12 + 28}px` }"
      @click="handleClick"
    >
      <component :is="getFileIcon(node.name)" class="file-icon" />
      <span class="item-name">{{ node.name }}</span>
    </div>

    <!-- 子节点（文件夹展开时显示） -->
    <div v-if="node.type === 'folder' && isExpanded" class="tree-children">
      <FileTreeNode
        v-for="child in node.children"
        :key="child.path"
        :node="child"
        :active-file-key="activeFileKey"
        :level="level + 1"
        @file-click="$emit('file-click', $event)"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import {
  FolderOutlined,
  FolderOpenOutlined,
  RightOutlined,
  FileTextOutlined,
  CodeOutlined,
  FileImageOutlined,
  FileMarkdownOutlined,
  SettingOutlined,
} from '@ant-design/icons-vue'

interface TreeNode {
  path: string
  name: string
  type: 'file' | 'folder'
  children?: TreeNode[]
  file?: {
    id: string
    name: string
    content: string
    language: string
  }
}

interface Props {
  node: TreeNode
  activeFileKey?: string
  level: number
}

const props = defineProps<Props>()

const emit = defineEmits<{
  'file-click': [fileId: string]
}>()

// 文件夹展开状态
const isExpanded = ref(false) // 默认收起

// 是否为当前激活的文件
const isActive = computed(() => {
  return props.node.file?.id === props.activeFileKey
})

// 切换展开/收起
const toggleExpand = () => {
  isExpanded.value = !isExpanded.value
}

// 处理文件点击
const handleClick = () => {
  if (props.node.file) {
    emit('file-click', props.node.file.id)
  }
}

// 获取文件图标
const getFileIcon = (filename: string) => {
  const ext = filename.split('.').pop()?.toLowerCase()
  
  const iconMap: Record<string, any> = {
    // 代码文件
    vue: FileTextOutlined,
    js: CodeOutlined,
    ts: CodeOutlined,
    jsx: CodeOutlined,
    tsx: CodeOutlined,
    
    // 样式文件
    css: FileTextOutlined,
    scss: FileTextOutlined,
    less: FileTextOutlined,
    
    // 配置文件
    json: SettingOutlined,
    yml: SettingOutlined,
    yaml: SettingOutlined,
    
    // 文档文件
    md: FileMarkdownOutlined,
    txt: FileTextOutlined,
    
    // 图片文件
    png: FileImageOutlined,
    jpg: FileImageOutlined,
    jpeg: FileImageOutlined,
    gif: FileImageOutlined,
    svg: FileImageOutlined,
    
    // HTML
    html: FileTextOutlined,
  }
  
  return iconMap[ext || ''] || FileTextOutlined
}
</script>

<style scoped>
.file-tree-node {
  user-select: none;
}

.tree-item {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 28px;
  cursor: pointer;
  transition: background 0.15s ease;
  font-size: 13px;
  font-family: 'Consolas', 'Courier New', monospace;
}

.tree-item:hover {
  background: #2a2d2e;
}

/* 文件夹样式 */
.folder-item {
  color: #cccccc;
}

.expand-icon {
  font-size: 10px;
  color: #cccccc;
  transition: transform 0.2s ease;
  flex-shrink: 0;
}

.expand-icon.expanded {
  transform: rotate(90deg);
}

.folder-icon {
  font-size: 16px;
  color: #dcb67a;
  flex-shrink: 0;
}

/* 文件样式 */
.file-item {
  color: #cccccc;
}

.file-item.active {
  background: linear-gradient(
    90deg,
    rgba(99, 102, 241, 0.15) 0%,
    rgba(99, 102, 241, 0.08) 100%
  );
  color: #ffffff;
}

.file-icon {
  font-size: 16px;
  color: #cccccc;
  flex-shrink: 0;
}

.file-item.active .file-icon {
  color: #6366f1;
}

.item-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.file-item.active .item-name {
  color: #ffffff;
  font-weight: 500;
}

.tree-children {
  display: flex;
  flex-direction: column;
}
</style>
