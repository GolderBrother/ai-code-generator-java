// @ts-ignore
/* eslint-disable */
import request from '@/request'

// ==================== Skill 列表管理 ====================

/** 获取所有 Skill 列表 GET /skill/list */
export async function getSkillList(
  params?: { keyword?: string },
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListSkillVO>('/skill/list', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 获取用户已选择的 Skill 列表 GET /skill/selected */
export async function getSelectedSkills(options?: { [key: string]: any }) {
  return request<API.BaseResponseListSkillVO>('/skill/selected', {
    method: 'GET',
    ...(options || {}),
  })
}

// ==================== Skill 选择管理 ====================

/** 选择 Skill POST /skill/select */
export async function selectSkill(
  body: API.SkillSelectRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/skill/select', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 取消选择 Skill POST /skill/unselect */
export async function unselectSkill(
  params: { skillName: string },
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/skill/unselect', {
    method: 'POST',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

// ==================== Skill 导入管理 ====================

/** 导入 Skill POST /skill/import */
export async function importSkill(
  body: API.SkillImportRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseString>('/skill/import', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

// ==================== Skill 详情管理 ====================

/** 获取 Skill 详情 GET /skill/detail */
export async function getSkillDetail(
  params: { skillName: string },
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListSkillVO>('/skill/detail', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 获取 Skill 完整内容 GET /skill/content */
export async function getSkillContent(
  params: { skillName: string },
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseString>('/skill/content', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

// ==================== 缓存管理 ====================

/** 刷新 GitHub Skill 缓存 POST /skill/refresh-cache */
export async function refreshSkillCache(options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean>('/skill/refresh-cache', {
    method: 'POST',
    ...(options || {}),
  })
}
