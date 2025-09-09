import request from '@/request'

/**
 * 积分相关API
 */
export const pointsApi = {
  /**
   * 用户签到
   */
  checkIn: () => {
    return request.post('/points/checkin')
  },

  /**
   * 检查今日是否已签到
   */
  getCheckInStatus: () => {
    return request.get('/points/checkin/status')
  },

  /**
   * 获取积分记录分页列表
   */
  getPointsRecordPage: (params) => {
    return request.post('/points/record/page', params)
  },

  /**
   * 获取用户总积分
   */
  getUserTotalPoints: () => {
    return request.get('/points/total')
  },

  /**
   * 获取积分规则说明
   */
  getPointsRules: () => {
    return request.get('/points/rules')
  }
}
