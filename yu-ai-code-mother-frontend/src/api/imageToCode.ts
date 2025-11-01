/**
 * Image to Code API Client
 * Generated from OpenAPI specification
 */

import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8083/api/v1';

export interface ImageUploadResponse {
  imageId: number;
  filename: string;
  fileSize: number;
  fileType: string;
  previewUrl: string;
  width: number;
  height: number;
  uploadStatus: string;
  uploadedAt: string;
}

export interface GenerateCodeRequest {
  codeLanguage?: string;
  includeComments?: boolean;
  responsiveDesign?: boolean;
  accessibility?: boolean;
}

export interface CodeGenerationResponse {
  generationId: number;
  status: string;
  estimatedTime?: number;
}

export interface GenerationDetailResponse {
  generationId: number;
  imageId: number;
  imageUrl?: string;
  generatedCode: string;
  codeLanguage: string;
  status: string;
  aiProvider: string;
  processingTimeMs?: number;
  qualityScore?: number;
  errorMessage?: string;
  createdAt: string;
}

export interface QuotaResponse {
  dailyLimit: number;
  usedToday: number;
  remaining: number;
  resetAt: string;
}

export interface BaseResponse<T> {
  success: boolean;
  data?: T;
  errorCode?: string;
  message?: string;
  timestamp?: string;
}

/**
 * Upload single image
 */
export async function uploadImage(file: File): Promise<BaseResponse<ImageUploadResponse>> {
  const formData = new FormData();
  formData.append('file', file);

  const response = await axios.post<BaseResponse<ImageUploadResponse>>(
    `${API_BASE_URL}/image-to-code/upload`,
    formData,
    {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
      withCredentials: true,
    }
  );

  return response.data;
}

/**
 * Generate code from uploaded image
 */
export async function generateCode(
  imageId: number,
  request?: GenerateCodeRequest
): Promise<BaseResponse<CodeGenerationResponse>> {
  const response = await axios.post<BaseResponse<CodeGenerationResponse>>(
    `${API_BASE_URL}/image-to-code/generate/${imageId}`,
    request || {},
    {
      withCredentials: true,
    }
  );

  return response.data;
}

/**
 * Get generation result
 */
export async function getGeneration(
  generationId: number
): Promise<BaseResponse<GenerationDetailResponse>> {
  const response = await axios.get<BaseResponse<GenerationDetailResponse>>(
    `${API_BASE_URL}/image-to-code/generation/${generationId}`,
    {
      withCredentials: true,
    }
  );

  return response.data;
}

/**
 * Delete generation
 */
export async function deleteGeneration(generationId: number): Promise<BaseResponse<string>> {
  const response = await axios.delete<BaseResponse<string>>(
    `${API_BASE_URL}/image-to-code/generation/${generationId}`,
    {
      withCredentials: true,
    }
  );

  return response.data;
}

/**
 * Get user's daily quota
 */
export async function getQuota(): Promise<BaseResponse<QuotaResponse>> {
  const response = await axios.get<BaseResponse<QuotaResponse>>(
    `${API_BASE_URL}/image-to-code/quota`,
    {
      withCredentials: true,
    }
  );

  return response.data;
}
