<template>
  <div class="quota-display">
    <a-card title="Daily Quota" size="small">
      <div class="quota-info">
        <div class="quota-stats">
          <span class="quota-used">{{ quota?.used || 0 }}</span>
          <span class="quota-separator">/</span>
          <span class="quota-total">{{ quota?.dailyLimit || 100 }}</span>
          <span class="quota-label">generations used</span>
        </div>
        
        <a-progress 
          :percent="quotaPercent" 
          :status="quotaStatus"
          :show-info="false"
        />
        
        <div class="quota-reset">
          <clock-circle-outlined />
          <span>Resets at {{ resetTimeFormatted }}</span>
        </div>
      </div>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, watch } from 'vue';
import { ClockCircleOutlined } from '@ant-design/icons-vue';
import { useImageToCodeStore } from '@/stores/imageToCode';

const store = useImageToCodeStore();
const quota = computed(() => store.quota);

const quotaPercent = computed(() => {
  if (!quota.value) return 0;
  return Math.round((quota.value.used / quota.value.dailyLimit) * 100);
});

const quotaStatus = computed(() => {
  const percent = quotaPercent.value;
  if (percent >= 90) return 'exception';
  if (percent >= 70) return 'normal';
  return 'success';
});

const resetTimeFormatted = computed(() => {
  if (!quota.value?.resetTime) return 'Unknown';
  const date = new Date(quota.value.resetTime);
  return date.toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit' });
});

// Fetch quota on mount
onMounted(() => {
  store.fetchQuota();
});

// Refresh quota after each generation
watch(() => store.currentGeneration, (newGeneration) => {
  if (newGeneration?.generationStatus === 'COMPLETED') {
    store.fetchQuota();
  }
});
</script>

<style scoped>
.quota-display {
  margin-bottom: 24px;
}

.quota-info {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.quota-stats {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.quota-used {
  font-size: 32px;
  font-weight: bold;
  color: #1890ff;
}

.quota-separator {
  font-size: 24px;
  color: #d9d9d9;
}

.quota-total {
  font-size: 24px;
  color: #8c8c8c;
}

.quota-label {
  font-size: 14px;
  color: #8c8c8c;
  margin-left: 8px;
}

.quota-reset {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #8c8c8c;
}
</style>
