<template>
  <div class="tool-message general-message">
    <div class="tool-icon">⚙️</div>
    <div class="tool-content">
      <span class="tool-label">{{ data.displayName }}</span>
      <span v-if="data.filePath" class="tool-detail">{{ data.filePath }}</span>
      <span v-if="data.message" class="tool-detail">{{ data.message }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
interface Props {
  data: {
    toolName: string
    displayName: string
    filePath?: string
    status?: string
    message?: string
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

.general-message {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.tool-icon {
  font-size: 20px;
  flex-shrink: 0;
}

.tool-content {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  flex-wrap: wrap;
}

.tool-label {
  font-weight: 600;
}

.tool-detail {
  background: rgba(255, 255, 255, 0.2);
  padding: 3px 8px;
  border-radius: 4px;
  font-size: 13px;
  font-weight: normal;
}
</style>
