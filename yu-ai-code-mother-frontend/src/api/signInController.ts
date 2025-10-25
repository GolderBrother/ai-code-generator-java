import request from '@/request'

/**
 * 签到相关API
 */

/**
 * 每日签到
 */
export const signInUsingPost = () => {
  return request.post('/api/signin/sign')
}

/**
 * 获取今日签到状态
 */
export const getTodaySignInUsingGet = () => {
  return request.get('/api/signin/today')
}

/**
 * 获取签到记录
 */
export const getSignInRecordsUsingGet = (params: { year: number; month: number }) => {
  return request.get('/api/signin/records', { params })
}
