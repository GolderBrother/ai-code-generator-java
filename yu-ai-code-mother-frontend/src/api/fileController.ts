// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 上传图片文件 POST /file/upload/image */
export async function uploadImage(file: File, options?: { [key: string]: any }) {
  const formData = new FormData()
  formData.append('file', file)
  
  return request<API.BaseResponseString>('/file/upload/image', {
    method: 'POST',
    data: formData,
    requestType: 'form',
    ...(options || {}),
  })
}