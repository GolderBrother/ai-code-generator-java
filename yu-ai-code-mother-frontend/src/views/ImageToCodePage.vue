<template>
  <div class="image-to-code-page">
    <div class="page-header">
      <h1>Image to Code Generator</h1>
      <p class="page-description">
        Upload a screenshot and generate frontend code instantly
      </p>
    </div>

    <a-row :gutter="24">
      <a-col :xs="24" :lg="12">
        <div class="left-panel">
          <QuotaDisplay />
          <ImageUpload />
        </div>
      </a-col>

      <a-col :xs="24" :lg="12">
        <div class="right-panel">
          <CodeDisplay />
        </div>
      </a-col>
    </a-row>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue';
import ImageUpload from '@/components/imageToCode/ImageUpload.vue';
import CodeDisplay from '@/components/imageToCode/CodeDisplay.vue';
import QuotaDisplay from '@/components/imageToCode/QuotaDisplay.vue';
import { useImageToCodeStore } from '@/stores/imageToCode';

const store = useImageToCodeStore();

onMounted(() => {
  // Clear any previous state when entering the page
  store.clearUpload();
});
</script>

<style scoped>
.image-to-code-page {
  padding: 24px;
  max-width: 1400px;
  margin: 0 auto;
}

.page-header {
  margin-bottom: 32px;
  text-align: center;
}

.page-header h1 {
  font-size: 32px;
  font-weight: 600;
  margin-bottom: 8px;
  color: #262626;
}

.page-description {
  font-size: 16px;
  color: #8c8c8c;
  margin: 0;
}

.left-panel,
.right-panel {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

@media (max-width: 991px) {
  .image-to-code-page {
    padding: 16px;
  }

  .page-header h1 {
    font-size: 24px;
  }

  .page-description {
    font-size: 14px;
  }

  .left-panel {
    margin-bottom: 24px;
  }
}
</style>
