<template>
  <div class="image-upload">
    <a-card title="Upload Screenshot" :bordered="false">
      <a-upload-dragger
        v-model:fileList="fileList"
        name="file"
        :before-upload="handleBeforeUpload"
        :custom-request="handleUpload"
        :max-count="1"
        accept="image/png,image/jpeg,image/jpg,image/webp"
        :disabled="uploading"
      >
        <p class="ant-upload-drag-icon">
          <inbox-outlined />
        </p>
        <p class="ant-upload-text">Click or drag image to upload</p>
        <p class="ant-upload-hint">
          Support PNG, JPG, JPEG, WebP (Max 10MB)
        </p>
      </a-upload-dragger>

      <div v-if="imageStore.currentUpload" class="preview-section">
        <a-divider>Preview</a-divider>
        <div class="image-preview">
          <img 
            :src="imageStore.currentUpload.previewUrl" 
            :alt="imageStore.currentUpload.filename"
            style="max-width: 100%; max-height: 400px; object-fit: contain;"
          />
          <div class="image-info">
            <a-descriptions :column="2" size="small">
              <a-descriptions-item label="Filename">
                {{ imageStore.currentUpload.filename }}
              </a-descriptions-item>
              <a-descriptions-item label="Size">
                {{ formatFileSize(imageStore.currentUpload.fileSize) }}
              </a-descriptions-item>
              <a-descriptions-item label="Dimensions">
                {{ imageStore.currentUpload.width }} × {{ imageStore.currentUpload.height }}
              </a-descriptions-item>
              <a-descriptions-item label="Type">
                {{ imageStore.currentUpload.fileType }}
              </a-descriptions-item>
            </a-descriptions>
          </div>
        </div>
        
        <div class="action-buttons">
          <a-button 
            type="primary" 
            size="large"
            :loading="imageStore.loading"
            @click="handleGenerateCode"
          >
            <template #icon><thunderbolt-outlined /></template>
            Generate Code
          </a-button>
          <a-button 
            size="large"
            @click="handleClear"
          >
            <template #icon><delete-outlined /></template>
            Clear
          </a-button>
        </div>
      </div>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { message } from 'ant-design-vue';
import { InboxOutlined, ThunderboltOutlined, DeleteOutlined } from '@ant-design/icons-vue';
import { useImageToCodeStore } from '@/stores/imageToCode';
import type { UploadProps } from 'ant-design-vue';

const imageStore = useImageToCodeStore();
const fileList = ref<any[]>([]);
const uploading = ref(false);

const emit = defineEmits(['code-generated']);

const handleBeforeUpload: UploadProps['beforeUpload'] = (file) => {
  // Validate file type
  const validTypes = ['image/png', 'image/jpeg', 'image/jpg', 'image/webp'];
  if (!validTypes.includes(file.type)) {
    message.error('Please upload PNG, JPG, JPEG, or WebP images only!');
    return false;
  }

  // Validate file size (10MB)
  const maxSize = 10 * 1024 * 1024;
  if (file.size > maxSize) {
    message.error('Image size must be less than 10MB!');
    return false;
  }

  return true;
};

const handleUpload = async (options: any) => {
  const { file, onSuccess, onError } = options;
  uploading.value = true;

  try {
    await imageStore.uploadImage(file);
    message.success(`${file.name} uploaded successfully!`);
    onSuccess();
  } catch (error: any) {
    message.error(error.message || 'Upload failed');
    onError(error);
  } finally {
    uploading.value = false;
  }
};

const handleGenerateCode = async () => {
  try {
    await imageStore.generateCode({
      codeLanguage: 'html',
      includeComments: true,
      responsiveDesign: true,
      accessibility: true,
    });
    message.success('Code generated successfully!');
    emit('code-generated');
  } catch (error: any) {
    message.error(error.message || 'Code generation failed');
  }
};

const handleClear = () => {
  imageStore.clearUpload();
  fileList.value = [];
  message.info('Upload cleared');
};

const formatFileSize = (bytes: number): string => {
  if (bytes === 0) return '0 Bytes';
  const k = 1024;
  const sizes = ['Bytes', 'KB', 'MB', 'GB'];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return Math.round(bytes / Math.pow(k, i) * 100) / 100 + ' ' + sizes[i];
};
</script>

<style scoped>
.image-upload {
  margin-bottom: 24px;
}

.preview-section {
  margin-top: 24px;
}

.image-preview {
  text-align: center;
  margin-bottom: 16px;
}

.image-info {
  margin-top: 16px;
}

.action-buttons {
  display: flex;
  gap: 12px;
  justify-content: center;
  margin-top: 16px;
}
</style>
