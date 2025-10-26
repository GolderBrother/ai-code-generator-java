<template>
  <div class="file-tree">
    <FileTreeNode
      v-for="node in treeData"
      :key="node.path"
      :node="node"
      :active-file-key="activeFileKey"
      :level="0"
      @file-click="handleFileClick"
    />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import FileTreeNode from './FileTreeNode.vue'

interface GeneratedFile {
  id: string
  name: string
  content: string
  language: string
}

interface TreeNode {
  path: string
  name: string
  type: 'file' | 'folder'
  children?: TreeNode[]
  file?: GeneratedFile
}

interface Props {
  files: GeneratedFile[]
  activeFileKey?: string
}

const props = defineProps<Props>()

const emit = defineEmits<{
  'file-click': [fileId: string]
}>()

/**
 * 将扁平的文件列表转换为树形结构
 */
const treeData = computed(() => {
  const root: TreeNode[] = []
  const folderMap = new Map<string, TreeNode>()

  // 排序文件：文件夹在前，文件在后，同类型按字母排序
  const sortedFiles = [...props.files].sort((a, b) => {
    const aParts = a.name.split('/')
    const bParts = b.name.split('/')
    
    // 比较每一层路径
    const minLen = Math.min(aParts.length, bParts.length)
    for (let i = 0; i < minLen; i++) {
      if (aParts[i] !== bParts[i]) {
        return aParts[i].localeCompare(bParts[i])
      }
    }
    
    // 路径长度不同，短的在前
    return aParts.length - bParts.length
  })

  sortedFiles.forEach((file) => {
    const parts = file.name.split('/')
    let currentLevel = root
    let currentPath = ''

    // 处理路径中的每一部分
    parts.forEach((part, index) => {
      currentPath = currentPath ? `${currentPath}/${part}` : part
      const isFile = index === parts.length - 1

      if (isFile) {
        // 是文件，直接添加
        currentLevel.push({
          path: currentPath,
          name: part,
          type: 'file',
          file: file,
        })
      } else {
        // 是文件夹，检查是否已存在
        let folder = folderMap.get(currentPath)
        
        if (!folder) {
          folder = {
            path: currentPath,
            name: part,
            type: 'folder',
            children: [],
          }
          folderMap.set(currentPath, folder)
          currentLevel.push(folder)
        }
        
        currentLevel = folder.children!
      }
    })
  })

  // 对每个文件夹的子节点进行排序：文件夹在前，文件在后
  const sortNodes = (nodes: TreeNode[]) => {
    nodes.sort((a, b) => {
      if (a.type !== b.type) {
        return a.type === 'folder' ? -1 : 1
      }
      return a.name.localeCompare(b.name)
    })
    
    nodes.forEach(node => {
      if (node.children) {
        sortNodes(node.children)
      }
    })
  }
  
  sortNodes(root)

  return root
})

const handleFileClick = (fileId: string) => {
  emit('file-click', fileId)
}
</script>

<style scoped>
.file-tree {
  display: flex;
  flex-direction: column;
}
</style>
