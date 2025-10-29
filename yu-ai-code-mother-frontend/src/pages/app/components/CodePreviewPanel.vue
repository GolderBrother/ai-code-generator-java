<template>
  <div class="code-preview-panel">
    <CodePanelLovable
      :current-view="currentView"
      :code-gen-type="codeGenType"
      :show-preview="showPreview"
      :preview-url="previewUrl"
      :is-generating="isGenerating"
      :simple-code-file="simpleCodeFile"
      :multi-files="multiFiles"
      v-model:active-file-key="activeFileKeyModel"
      @preview-loaded="onPreviewLoaded"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, watch } from 'vue'
import CodePanelLovable from './lovable/CodePanelLovable.vue'

interface GeneratedFile {
  id: string
  name: string
  content: string
  language: string
}

interface Props {
  currentView: 'preview' | 'code'
  codeGenType?: string
  showPreview: boolean
  previewUrl?: string
  isGenerating: boolean
  simpleCodeFile?: GeneratedFile | null
  multiFiles?: GeneratedFile[]
  activeFileKey?: string
}

const props = defineProps<Props>()

const emit = defineEmits<{
  'preview-loaded': []
  'update:activeFileKey': [key: string]
}>()

// 监听文件变化
watch(() => props.multiFiles, () => {
  // 文件列表变化时的处理
}, { immediate: true, deep: true })

watch(() => props.simpleCodeFile, () => {
  // 单文件变化时的处理
}, { immediate: true })

const onPreviewLoaded = () => {
  emit('preview-loaded')
}

// 双向绑定 activeFileKey
const activeFileKeyModel = computed({
  get: () => props.activeFileKey,
  set: (value) => emit('update:activeFileKey', value || ''),
})
</script>

<style scoped>
.code-preview-panel {
  width: 100%;
  height: 100%;
  background: var(--bg-primary, white);
  overflow: hidden;
}
</style>
