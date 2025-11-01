<template>
  <div class="code-display">
    <a-card title="Generated Code" :bordered="false">
      <template #extra>
        <a-space>
          <a-tag :color="statusColor">{{ generation.status }}</a-tag>
          <a-button 
            type="primary" 
            @click="handleCopy"
            :disabled="!generation.generatedCode"
          >
            <template #icon><copy-outlined /></template>
            Copy Code
          </a-button>
        </a-space>
      </template>

      <div v-if="generation.status === 'PROCESSING'" class="loading-section">
        <a-spin size="large">
          <template #tip>
            <p>Generating code from your screenshot...</p>
            <p class="hint">This may take up to 30 seconds</p>
          </template>
        </a-spin>
      </div>

      <div v-else-if="generation.status === 'COMPLETED'" class="code-section">
        <a-descriptions :column="2" size="small" style="margin-bottom: 16px;">
          <a-descriptions-item label="Language">
            {{ generation.codeLanguage.toUpperCase() }}
          </a-descriptions-item>
          <a-descriptions-item label="Processing Time">
            {{ generation.processingTimeMs }}ms
          </a-descriptions-item>
          <a-descriptions-item label="AI Provider">
            {{ generation.aiProvider }}
          </a-descriptions-item>
          <a-descriptions-item label="Generated At">
            {{ formatDateTime(generation.createdAt) }}
          </a-descriptions-item>
        </a-descriptions>

        <div class="code-container">
          <pre><code ref="codeElement" :class="`language-${generation.codeLanguage}`">{{ generation.generatedCode }}</code></pre>
        </div>
      </div>

      <div v-else-if="generation.status === 'FAILED'" class="error-section">
        <a-result
          status="error"
          title="Code Generation Failed"
          :sub-title="generation.errorMessage || 'An error occurred during code generation'"
        >
          <template #extra>
            <a-button type="primary" @click="$emit('retry')">
              Try Again
            </a-button>
          </template>
        </a-result>
      </div>

      <a-alert
        v-if="copySuccess"
        message="Code copied to clipboard!"
        type="success"
        closable
        show-icon
        style="margin-top: 16px;"
        @close="copySuccess = false"
      />
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue';
import { message } from 'ant-design-vue';
import { CopyOutlined } from '@ant-design/icons-vue';
import hljs from 'highlight.js';
import 'highlight.js/styles/github.css';
import type { GenerationDetailResponse } from '@/api/imageToCode';

interface Props {
  generation: GenerationDetailResponse;
}

const props = defineProps<Props>();
const emit = defineEmits(['retry']);

const codeElement = ref<HTMLElement | null>(null);
const copySuccess = ref(false);

const statusColor = computed(() => {
  const colorMap: Record<string, string> = {
    PENDING: 'blue',
    PROCESSING: 'orange',
    COMPLETED: 'green',
    FAILED: 'red',
    TIMEOUT: 'red',
  };
  return colorMap[props.generation.status] || 'default';
});

const handleCopy = async () => {
  try {
    await navigator.clipboard.writeText(props.generation.generatedCode);
    copySuccess.value = true;
    message.success('Code copied to clipboard!');
    
    setTimeout(() => {
      copySuccess.value = false;
    }, 3000);
  } catch (error) {
    message.error('Failed to copy code');
  }
};

const formatDateTime = (dateStr: string): string => {
  const date = new Date(dateStr);
  return date.toLocaleString();
};

const highlightCode = () => {
  if (codeElement.value && props.generation.status === 'COMPLETED') {
    hljs.highlightElement(codeElement.value);
  }
};

onMounted(() => {
  highlightCode();
});

watch(() => props.generation.status, () => {
  if (props.generation.status === 'COMPLETED') {
    setTimeout(highlightCode, 100);
  }
});
</script>

<style scoped>
.code-display {
  margin-bottom: 24px;
}

.loading-section {
  text-align: center;
  padding: 60px 0;
}

.loading-section .hint {
  color: #666;
  font-size: 14px;
  margin-top: 8px;
}

.code-section {
  /* Code display styles */
}

.code-container {
  background-color: #f6f8fa;
  border: 1px solid #e1e4e8;
  border-radius: 6px;
  overflow: auto;
  max-height: 600px;
}

.code-container pre {
  margin: 0;
  padding: 16px;
}

.code-container code {
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 14px;
  line-height: 1.6;
}

.error-section {
  padding: 20px 0;
}
</style>
