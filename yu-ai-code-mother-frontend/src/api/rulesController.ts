// @ts-ignore
/* eslint-disable */
import request from '@/request'

// ==================== Rule 列表管理 ====================

/** 获取所有 Rule 列表 GET /rule/list */
export async function getRuleList(
  params?: { keyword?: string; tags?: string },
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListRuleVO>('/rule/list', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 获取用户已选择的 Rule 列表 GET /rule/selected */
export async function getSelectedRules(options?: { [key: string]: any }) {
  return request<API.BaseResponseListRuleVO>('/rule/selected', {
    method: 'GET',
    ...(options || {}),
  })
}

// ==================== Rule 选择管理 ====================

/** 选择 Rule POST /rule/select */
export async function selectRule(
  body: API.RuleSelectRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/rule/select', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 取消选择 Rule POST /rule/unselect */
export async function unselectRule(
  params: { ruleName: string },
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/rule/unselect', {
    method: 'POST',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

// ==================== Rule 详情管理 ====================

/** 获取 Rule 详情 GET /rule/detail */
export async function getRuleDetail(
  params: { ruleName: string },
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseRuleVO>('/rule/detail', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}
