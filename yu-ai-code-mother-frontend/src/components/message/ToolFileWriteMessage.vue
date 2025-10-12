<template>
  <div class="tool-message file-write-message">
    <div class="tool-icon">✍️</div>
    <div class="tool-content">
      <span class="tool-label">正在写入文件：</span>
      <code class="file-path">{{ data.filePath }}</code>
    </div>
  </div>
</template>

<script setup lang="ts">
interface Props {
  data: {
    toolName: string
    displayName: string
    filePath: string
    status: string
    extraData?: any
  }
}

defineProps<Props>()
</script>

<style scoped>
.tool-message {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-radius: 8px;
  margin: 1em 0;
  font-weight: 500;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.file-write-message {
  background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);
  color: white;
}

.tool-icon {
  font-size: 20px;
  flex-shrink: 0;
}

.tool-content {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
}

.tool-label {
  font-weight: 500;
}

.file-path {
  background: rgba(255, 255, 255, 0.2);
  padding: 3px 8px;
  border-radius: 4px;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 13px;
  font-weight: normal;
}
</style>
