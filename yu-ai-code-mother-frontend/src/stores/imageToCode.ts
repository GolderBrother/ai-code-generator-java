/**
 * Image to Code Store
 * Pinia store for managing image upload and code generation state
 */

import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import type {
  ImageUploadResponse,
  CodeGenerationResponse,
  GenerationDetailResponse,
  QuotaResponse,
  GenerateCodeRequest,
} from '@/api/imageToCode';
import * as imageToCodeApi from '@/api/imageToCode';

export const useImageToCodeStore = defineStore('imageToCode', () => {
  // State
  const currentUpload = ref<ImageUploadResponse | null>(null);
  const currentGeneration = ref<GenerationDetailResponse | null>(null);
  const quota = ref<QuotaResponse | null>(null);
  const loading = ref(false);
  const error = ref<string | null>(null);

  // Computed
  const hasUpload = computed(() => currentUpload.value !== null);
  const hasGeneration = computed(() => currentGeneration.value !== null);
  const isGenerating = computed(() => 
    currentGeneration.value?.status === 'PROCESSING' || 
    currentGeneration.value?.status === 'PENDING'
  );

  // Actions
  async function uploadImage(file: File) {
    loading.value = true;
    error.value = null;

    try {
      const response = await imageToCodeApi.uploadImage(file);
      
      if (response.success && response.data) {
        currentUpload.value = response.data;
        return response.data;
      } else {
        throw new Error(response.message || 'Upload failed');
      }
    } catch (err: any) {
      error.value = err.response?.data?.message || err.message || 'Failed to upload image';
      throw err;
    } finally {
      loading.value = false;
    }
  }

  async function generateCode(request?: GenerateCodeRequest) {
    if (!currentUpload.value) {
      throw new Error('No image uploaded');
    }

    loading.value = true;
    error.value = null;

    try {
      const response = await imageToCodeApi.generateCode(
        currentUpload.value.imageId,
        request
      );

      if (response.success && response.data) {
        // Immediately fetch the generation result
        await fetchGeneration(response.data.generationId);
        return response.data;
      } else {
        throw new Error(response.message || 'Code generation failed');
      }
    } catch (err: any) {
      error.value = err.response?.data?.message || err.message || 'Failed to generate code';
      throw err;
    } finally {
      loading.value = false;
    }
  }

  async function fetchGeneration(generationId: number) {
    loading.value = true;
    error.value = null;

    try {
      const response = await imageToCodeApi.getGeneration(generationId);

      if (response.success && response.data) {
        currentGeneration.value = response.data;
        return response.data;
      } else {
        throw new Error(response.message || 'Failed to fetch generation');
      }
    } catch (err: any) {
      error.value = err.response?.data?.message || err.message || 'Failed to fetch generation';
      throw err;
    } finally {
      loading.value = false;
    }
  }

  async function fetchQuota() {
    try {
      const response = await imageToCodeApi.getQuota();

      if (response.success && response.data) {
        quota.value = response.data;
        return response.data;
      }
    } catch (err: any) {
      console.error('Failed to fetch quota:', err);
    }
  }

  async function deleteGeneration(generationId: number) {
    try {
      await imageToCodeApi.deleteGeneration(generationId);
      if (currentGeneration.value?.generationId === generationId) {
        currentGeneration.value = null;
      }
    } catch (err: any) {
      error.value = err.response?.data?.message || err.message || 'Failed to delete generation';
      throw err;
    }
  }

  function clearUpload() {
    currentUpload.value = null;
    currentGeneration.value = null;
    error.value = null;
  }

  function clearError() {
    error.value = null;
  }

  return {
    // State
    currentUpload,
    currentGeneration,
    quota,
    loading,
    error,

    // Computed
    hasUpload,
    hasGeneration,
    isGenerating,

    // Actions
    uploadImage,
    generateCode,
    fetchGeneration,
    fetchQuota,
    deleteGeneration,
    clearUpload,
    clearError,
  };
});
