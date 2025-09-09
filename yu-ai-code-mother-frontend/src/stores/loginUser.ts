import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getLoginUser } from '@/api/userController.ts'

/**
 * 登录用户信息
 */
export const useLoginUserStore = defineStore('loginUser', () => {
  // 默认值
  const loginUser = ref<API.LoginUserVO>({
    userName: '未登录',
  })

  // 用户积分
  const userPoints = ref(38)

  // 签到状态
  const isCheckedInToday = ref(false)

  // 获取登录用户信息
  async function fetchLoginUser() {
    const res = await getLoginUser()
    if (res.data.code === 0 && res.data.data) {
      loginUser.value = res.data.data
    }
  }

  // 更新登录用户信息
  function setLoginUser(newLoginUser: any) {
    loginUser.value = newLoginUser
  }

  // 更新积分
  function updatePoints(points: number) {
    userPoints.value = points
    localStorage.setItem('userPoints', points.toString())
  }

  // 增加积分
  function addPoints(points: number) {
    userPoints.value += points
    localStorage.setItem('userPoints', userPoints.value.toString())
  }

  // 扣除积分
  function deductPoints(points: number) {
    if (userPoints.value >= points) {
      userPoints.value -= points
      localStorage.setItem('userPoints', userPoints.value.toString())
      return true
    }
    return false
  }

  // 设置签到状态
  function setCheckinStatus(checked: boolean) {
    isCheckedInToday.value = checked
    if (checked) {
      localStorage.setItem('lastCheckin', new Date().toDateString())
    }
  }

  // 检查今日是否已签到
  function checkTodayCheckin() {
    const lastCheckin = localStorage.getItem('lastCheckin')
    const today = new Date().toDateString()
    isCheckedInToday.value = lastCheckin === today
  }

  // 初始化用户数据
  function initUserData() {
    const savedPoints = localStorage.getItem('userPoints')
    if (savedPoints) {
      userPoints.value = parseInt(savedPoints)
    }
    checkTodayCheckin()
  }

  return {
    loginUser,
    userPoints,
    isCheckedInToday,
    fetchLoginUser,
    setLoginUser,
    updatePoints,
    addPoints,
    deductPoints,
    setCheckinStatus,
    checkTodayCheckin,
    initUserData
  }
})
