import request from '@/request'

/**
 * 签到相关API
 */

/**
 * 每日签到
 */
export const signInUsingPost = () => {
  return request.post('/signin/daily')
}

/**
 * 获取今日签到状态
 */
export const getTodaySignInUsingGet = () => {
  return request.get('/signin/status')
}

/**
 * 获取签到记录（暂未实现）
 */
export const getSignInRecordsUsingGet = (params: { year: number; month: number }) => {
  return request.get('/signin/records', { params })
}
