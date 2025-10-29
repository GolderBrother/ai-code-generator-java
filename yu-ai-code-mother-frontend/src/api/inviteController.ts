import request from '@/request'

/**
 * 邀请相关API
 */

/**
 * 获取我的邀请码
 */
export const getMyInviteCodeUsingGet = () => {
  return request.get('/api/invite/myCode')
}

/**
 * 获取我的邀请记录
 */
export const getMyInviteRecordsUsingGet = (params: { current: number; pageSize: number }) => {
  return request.get('/api/invite/myRecords', { params })
}

/**
 * 绑定邀请码（注册时使用）
 */
export const bindInviteCodeUsingPost = (data: { inviteCode: string }) => {
  return request.post('/api/invite/bind', data)
}
