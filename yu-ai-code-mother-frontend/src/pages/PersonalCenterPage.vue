<template>
  <div class="personal-center-page">
    <div class="container">
      <!-- 页面标题 -->
      <div class="page-header">
        <h1 class="page-title">个人中心</h1>
        <p class="page-subtitle">管理你的账户信息和积分</p>
      </div>

      <!-- 用户信息卡片 -->
      <div class="user-info-card">
        <a-spin :spinning="loading" tip="加载用户信息中...">
          <div class="user-info">
            <div class="user-avatar">
              <a-avatar :size="80" :style="{ backgroundColor: '#667eea' }">
                {{ userInfo.userName?.charAt(0).toUpperCase() || 'U' }}
              </a-avatar>
            </div>
            <div class="user-details">
              <h2 class="username">{{ userInfo.userName || '未设置用户名' }}</h2>
              <p class="user-handle">@{{ userInfo.userAccount || 'user' }}</p>

              <!-- 用户状态标签 -->
              <div class="user-tags">
                <a-tag color="gold" class="points-tag">
                  <template #icon>
                    <span>💰</span>
                  </template>
                  积分 {{ userInfo.points || 0 }}
                </a-tag>
                <a-tag color="default" class="join-tag">
                  <template #icon>
                    <span>📅</span>
                  </template>
                  已加入 {{ getJoinDays() }}天
                </a-tag>
                <a-tag :color="userInfo.email ? 'green' : 'default'" class="email-tag">
                  <template #icon>
                    <span>📧</span>
                  </template>
                  邮箱 {{ userInfo.email ? '已绑定' : '未绑定' }}
                </a-tag>
                <a-tag color="orange" class="invite-tag">
                  <template #icon>
                    <span>🎁</span>
                  </template>
                  邀请码 {{ userInfo.inviteCode || 'PDag3nGZ' }}
                  <a-button type="text" size="small" @click="copyInviteCode">
                    <template #icon>
                      <span>📋</span>
                    </template>
                  </a-button>
                </a-tag>
              </div>
            </div>
          </div>
        </a-spin>

        <!-- 操作按钮区域 -->
        <div class="action-buttons">
          <div class="button-row">
            <a-button type="primary" size="large" class="points-mall-btn" @click="goToPointsMall">
              <template #icon>
                <span>💰</span>
              </template>
              积分商城 {{ userInfo.points || 0 }}
              <a-badge count="NEW" :offset="[10, -5]" />
            </a-button>
            <a-button type="default" size="large" class="points-details-btn" @click="goToPointsDetails">
              <template #icon>
                <span>📊</span>
              </template>
              积分详情
            </a-button>
          </div>
          <div class="button-row">
            <a-button
              :type="isCheckedInToday ? 'default' : 'primary'"
              size="large"
              :class="['checkin-btn', { 'checked-in': isCheckedInToday }]"
              @click="handleCheckin"
              :loading="checkinLoading"
              :disabled="isCheckedInToday"
            >
              <template #icon>
                <span>{{ isCheckedInToday ? '✅' : '📝' }}</span>
              </template>
              {{ isCheckedInToday ? '今日已签到' : '每日签到' }}
            </a-button>
            <a-button type="default" size="large" class="edit-profile-btn" @click="editProfile">
              <template #icon>
                <span>✏️</span>
              </template>
              编辑资料
            </a-button>
          </div>
        </div>
      </div>

      <!-- 功能模块 -->
      <div class="modules-section">
        <a-spin :spinning="statsLoading" tip="加载统计数据中...">
          <div class="module-grid">
            <!-- 我的应用 -->
            <div class="module-card" @click="goToMyApps">
              <div class="module-icon">📱</div>
              <h3 class="module-title">我的应用</h3>
              <p class="module-desc">查看和管理你创建的应用</p>
              <div class="module-count">{{ userStats.appCount || 0 }} 个应用</div>
            </div>

            <!-- 积分记录 -->
            <div class="module-card" @click="goToPointsHistory">
              <div class="module-icon">📈</div>
              <h3 class="module-title">积分记录</h3>
              <p class="module-desc">查看积分获得和消费记录</p>
              <div class="module-count">{{ userStats.pointsHistory || 0 }} 条记录</div>
            </div>

            <!-- 邀请好友 -->
            <div class="module-card" @click="goToInvite">
              <div class="module-icon">👥</div>
              <h3 class="module-title">邀请好友</h3>
              <p class="module-desc">邀请好友获得积分奖励</p>
              <div class="module-count">{{ userStats.inviteCount || 0 }} 人已邀请</div>
            </div>

            <!-- 设置 -->
            <div class="module-card" @click="goToSettings">
              <div class="module-icon">⚙️</div>
              <h3 class="module-title">账户设置</h3>
              <p class="module-desc">管理账户安全和隐私设置</p>
              <div class="module-count">安全设置</div>
            </div>
          </div>
        </a-spin>
      </div>

      <!-- 我的应用 -->
      <div class="my-apps-section">
        <h2 class="section-title">我的应用</h2>
        <a-spin :spinning="appsLoading" tip="加载应用列表中...">
          <div class="app-grid" v-if="myApps.length > 0">
            <AppCard
              v-for="app in myApps"
              :key="app.id"
              :app="app"
              @view-chat="viewChat"
              @view-work="viewWork"
              @edit="editApp"
              @preview="previewApp"
              @deploy="deployApp"
            />
          </div>
          <div v-else-if="!appsLoading" class="empty-state">
            <div class="empty-icon">📱</div>
            <p class="empty-text">暂无应用，快去创建你的第一个应用吧！</p>
            <a-button type="primary" @click="goToMyApps">创建应用</a-button>
          </div>
          <div class="pagination-wrapper" v-if="myApps.length > 0">
            <a-pagination
              v-model:current="myAppsPage.current"
              v-model:page-size="myAppsPage.pageSize"
              :total="myAppsPage.total"
              :show-size-changer="false"
              :show-total="(total: number) => `共 ${total} 个应用`"
              @change="loadMyApps"
            />
          </div>
        </a-spin>
      </div>

      <!-- 最近活动 -->
      <div class="recent-activity-section">
        <h2 class="section-title">最近活动</h2>
        <a-spin :spinning="activitiesLoading" tip="加载活动记录中...">
          <div class="activity-list">
            <div class="activity-item" v-for="activity in recentActivities" :key="activity.id">
              <div class="activity-icon">{{ activity.icon }}</div>
              <div class="activity-content">
                <h4 class="activity-title">{{ activity.title }}</h4>
                <p class="activity-desc">{{ activity.description }}</p>
                <span class="activity-time">{{ formatTime(activity.time) }}</span>
              </div>
              <div class="activity-points" v-if="activity.points">
                <span class="points-change" :class="{ positive: activity.points > 0 }">
                  {{ activity.points > 0 ? '+' : '' }}{{ activity.points }}
                </span>
              </div>
            </div>
            <div v-if="!activitiesLoading && recentActivities.length === 0" class="empty-state">
              <div class="empty-icon">📝</div>
              <p class="empty-text">暂无活动记录</p>
            </div>
          </div>
        </a-spin>
      </div>
    </div>

  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed, onActivated } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { useLoginUserStore } from '@/stores/loginUser'
import { pointsApi } from '@/api/pointsController'
import { getLoginUser } from '@/api/userController'
import { listMyAppVoByPage } from '@/api/appController'
import AppCard from '@/components/AppCard.vue'
import { getDeployUrl } from '@/config/env'

// 定义活动类型
interface Activity {
  id: number
  icon: string
  title: string
  description: string
  time: Date
  points: number
}

const router = useRouter()
const loginUserStore = useLoginUserStore()

// 用户信息
const userInfo = reactive({
  userName: '',
  userAccount: '',
  email: '',
  points: 0,
  inviteCode: '',
  joinDate: new Date(),
  bio: ''
})

// 用户统计
const userStats = reactive({
  appCount: 0,
  pointsHistory: 0,
  inviteCount: 0
})

// 加载状态
const loading = ref(false)
const statsLoading = ref(false)

// 签到状态
const isCheckedInToday = computed(() => loginUserStore.isCheckedInToday)
const checkinLoading = ref(false)

// 编辑资料相关（已改为页面跳转，保留用于其他功能）

// 最近活动
const recentActivities = ref<Activity[]>([])
const activitiesLoading = ref(false)

// 我的应用数据
const myApps = ref<API.AppVO[]>([])
const myAppsPage = reactive({
  current: 1,
  pageSize: 6,
  total: 0,
})
const appsLoading = ref(false)

// 计算加入天数
const getJoinDays = () => {
  const now = new Date()
  const joinDate = userInfo.joinDate
  const diffTime = Math.abs(now.getTime() - joinDate.getTime())
  const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24))
  return diffDays
}

// 格式化时间
const formatTime = (time: Date) => {
  const now = new Date()
  const diff = now.getTime() - time.getTime()
  const minutes = Math.floor(diff / (1000 * 60))
  const hours = Math.floor(diff / (1000 * 60 * 60))
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))

  if (minutes < 60) {
    return `${minutes}分钟前`
  } else if (hours < 24) {
    return `${hours}小时前`
  } else {
    return `${days}天前`
  }
}

// 复制邀请码
const copyInviteCode = () => {
  navigator.clipboard.writeText(userInfo.inviteCode)
  message.success('邀请码已复制到剪贴板')
}

// 签到功能
const handleCheckin = async () => {
  if (isCheckedInToday.value) {
    message.info('今日已签到，明天再来吧！')
    return
  }

  checkinLoading.value = true
  try {
    const response = await pointsApi.checkIn()
    if (response.data.code === 0) {
      const points = response.data.data
      if (points > 0) {
        // 签到成功
        loginUserStore.setCheckinStatus(true)
        loginUserStore.addPoints(points)

        // 同步更新页面显示的积分数量
        userInfo.points += points

        // 刷新最近活动列表
        await loadRecentActivities()

        message.success(`签到成功！获得${points}积分`)
      } else {
        message.info('今日已签到，明天再来吧！')
      }
    } else {
      message.error(response.data.message || '签到失败')
    }
  } catch {
    message.error('签到失败，请重试')
  } finally {
    checkinLoading.value = false
  }
}

// 编辑资料
const editProfile = () => {
  router.push('/edit-profile')
}

// 保存资料（已改为页面跳转，此函数不再需要）

// 取消编辑（已改为页面跳转，此函数不再需要）

// 导航功能
const goToPointsMall = () => {
  router.push('/points-mall')
}

const goToPointsDetails = () => {
  router.push('/points-history')
}

const goToMyApps = () => {
  router.push('/')
}

const goToPointsHistory = () => {
  router.push('/points-history')
}

const goToInvite = () => {
  message.info('邀请好友功能开发中...')
}

const goToSettings = () => {
  router.push('/edit-profile')
}

// 加载用户数据
const loadUserData = async () => {
  loading.value = true
  try {
    // 获取用户信息
    const response = await getLoginUser()
    if (response.data.code === 0 && response.data.data) {
      // eslint-disable-next-line @typescript-eslint/no-explicit-any
      const userData = response.data.data as any
      userInfo.userName = userData.userName || '未设置用户名'
      userInfo.userAccount = userData.userAccount || 'user'
      userInfo.points = userData.points || 0
      userInfo.email = userData.email || ''
      userInfo.inviteCode = userData.inviteCode || ''
      userInfo.joinDate = userData.createTime ? new Date(userData.createTime) : new Date()

      // 更新store中的用户信息
      loginUserStore.setLoginUser({
        ...loginUserStore.loginUser,
        userName: userInfo.userName,
        userAccount: userInfo.userAccount,
        points: userInfo.points,
        email: userInfo.email,
        inviteCode: userInfo.inviteCode
      })
    }
  } catch (error) {
    console.error('获取用户信息失败:', error)
    // 如果API调用失败，使用store中的数据
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    const storeUser = loginUserStore.loginUser as any
    if (storeUser.id) {
      userInfo.userName = storeUser.userName || '未设置用户名'
      userInfo.userAccount = storeUser.userAccount || 'user'
      userInfo.points = storeUser.points || 0
      userInfo.email = storeUser.email || ''
      userInfo.inviteCode = storeUser.inviteCode || ''
      userInfo.joinDate = storeUser.createTime ? new Date(storeUser.createTime) : new Date()
    }
  } finally {
    loading.value = false
  }
}

// 加载用户统计数据
const loadUserStats = async () => {
  statsLoading.value = true
  try {
    // 获取积分记录数量
    const pointsResponse = await pointsApi.getPointsRecordPage({
      current: 1,
      pageSize: 1
    })
    if (pointsResponse.data.code === 0) {
      userStats.pointsHistory = pointsResponse.data.data?.total || 0
    }

    // TODO: 获取应用数量和邀请数量（需要后端提供相应API）
    // 暂时使用模拟数据
    userStats.appCount = 0
    userStats.inviteCount = 0
  } catch (error) {
    console.error('获取用户统计失败:', error)
    // 使用默认值
    userStats.appCount = 0
    userStats.pointsHistory = 0
    userStats.inviteCount = 0
  } finally {
    statsLoading.value = false
  }
}

// 加载最近活动
const loadRecentActivities = async () => {
  activitiesLoading.value = true
  try {
    const response = await pointsApi.getPointsRecordPage({
      current: 1,
      pageSize: 5
    })
    if (response.data.code === 0 && response.data.data?.records) {
      recentActivities.value = response.data.data.records.map((record: Record<string, unknown>, index: number): Activity => ({
        id: (record.id as number) || index,
        icon: getActivityIcon(record.type as string),
        title: getActivityTitle(record.type as string),
        description: (record.description as string) || '积分变动',
        time: new Date(record.createTime as string),
        points: record.points as number
      }))
    } else {
      // 如果没有数据，显示默认活动
      recentActivities.value = [
        {
          id: 1,
          icon: '🎉',
          title: '欢迎使用',
          description: '欢迎来到AI代码生成平台',
          time: new Date(),
          points: 0
        } as Activity
      ]
    }
  } catch (error) {
    console.error('获取最近活动失败:', error)
    // 显示默认活动
    recentActivities.value = [
      {
        id: 1,
        icon: '🎉',
        title: '欢迎使用',
        description: '欢迎来到AI代码生成平台',
        time: new Date(),
        points: 0
      } as Activity
    ]
  } finally {
    activitiesLoading.value = false
  }
}

// 获取活动图标
const getActivityIcon = (type: string) => {
  const iconMap: Record<string, string> = {
    'CHECKIN': '📝',
    'CREATE_APP': '📱',
    'INVITE': '👥',
    'TASK': '🎯',
    'CONSUME': '💸',
    'REWARD': '🎁'
  }
  return iconMap[type] || '📊'
}

// 获取活动标题
const getActivityTitle = (type: string) => {
  const titleMap: Record<string, string> = {
    'CHECKIN': '每日签到',
    'CREATE_APP': '创建应用',
    'INVITE': '邀请好友',
    'TASK': '完成任务',
    'CONSUME': '消费积分',
    'REWARD': '获得奖励'
  }
  return titleMap[type] || '积分变动'
}

// 加载我的应用
const loadMyApps = async () => {
  if (!loginUserStore.loginUser.id) {
    return
  }

  appsLoading.value = true
  try {
    const res = await listMyAppVoByPage({
      pageNum: myAppsPage.current,
      pageSize: myAppsPage.pageSize,
      sortField: 'createTime',
      sortOrder: 'desc',
    })

    if (res.data.code === 0 && res.data.data) {
      myApps.value = res.data.data.records || []
      myAppsPage.total = res.data.data.totalRow || 0
      // 更新应用数量统计
      userStats.appCount = res.data.data.totalRow || 0
    }
  } catch (error) {
    console.error('加载我的应用失败：', error)
  } finally {
    appsLoading.value = false
  }
}

// 查看对话
const viewChat = (appId: string | number | undefined) => {
  if (appId) {
    router.push(`/app/chat/${appId}?view=1`)
  }
}

// 查看作品
const viewWork = (app: API.AppVO) => {
  if (app.deployKey) {
    const url = getDeployUrl(app.deployKey)
    window.open(url, '_blank')
  }
}

// 编辑应用
const editApp = (app: API.AppVO) => {
  router.push(`/app/edit/${app.id}`)
}

// 预览应用
const previewApp = (app: API.AppVO) => {
  if (app.deployKey) {
    const url = getDeployUrl(app.deployKey)
    window.open(url, '_blank')
  }
}

// 跳转到部署页面
const deployApp = (app: API.AppVO) => {
  router.push(`/app/edit/${app.id}`)
}


// 页面加载时初始化用户数据
onMounted(async () => {
  // 并行加载所有数据
  await Promise.all([
    loadUserData(),
    loadUserStats(),
    loadRecentActivities(),
    loadMyApps()
  ])

  loginUserStore.initUserData()

  // 检查签到状态
  try {
    const response = await pointsApi.getCheckInStatus()
    if (response.data.code === 0) {
      loginUserStore.setCheckinStatus(response.data.data)
    }
  } catch (error) {
    console.error('获取签到状态失败:', error)
  }
})

// 页面激活时重新加载数据（从其他页面返回时）
onActivated(async () => {
  await Promise.all([
    loadUserData(),
    loadUserStats(),
    loadRecentActivities(),
    loadMyApps()
  ])
})
</script>

<style scoped>
.personal-center-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 30%, #a855f7 60%, #c084fc 100%);
  padding: 40px 0;
}

.container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

.page-header {
  text-align: center;
  margin-bottom: 40px;
  color: white;
}

.page-title {
  font-size: 48px;
  font-weight: 700;
  margin: 0 0 16px;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
}

.page-subtitle {
  font-size: 20px;
  margin: 0;
  opacity: 0.9;
}

.user-info-card {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 20px;
  padding: 40px;
  margin-bottom: 40px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 40px;
}

.user-info {
  display: flex;
  align-items: flex-start;
  gap: 24px;
}

.user-avatar {
  flex-shrink: 0;
}

.user-details {
  flex: 1;
}

.username {
  font-size: 28px;
  font-weight: 700;
  color: #1a202c;
  margin: 0 0 8px;
}

.user-handle {
  font-size: 16px;
  color: #6b7280;
  margin: 0 0 20px;
}

.user-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.user-tags .ant-tag {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border-radius: 20px;
  font-size: 14px;
  font-weight: 500;
}

.points-tag {
  background: #fff3cd !important;
  color: #856404 !important;
  border: 1px solid #ffeaa7 !important;
}

.action-buttons {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 200px;
}

.button-row {
  display: flex;
  gap: 12px;
}

.action-buttons .ant-btn {
  flex: 1;
  height: 48px;
  border-radius: 24px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.points-mall-btn {
  background: #f8f9fa !important;
  border: 1px solid #e9ecef !important;
  color: #495057 !important;
}

.points-mall-btn:hover {
  background: #e9ecef !important;
  border-color: #dee2e6 !important;
}

.points-details-btn {
  background: #f8f9fa !important;
  border: 1px solid #e9ecef !important;
  color: #495057 !important;
}

.points-details-btn:hover {
  background: #e9ecef !important;
  border-color: #dee2e6 !important;
}

.checkin-btn {
  background: #28a745 !important;
  border: 1px solid #28a745 !important;
  color: white !important;
}

.checkin-btn:hover {
  background: #218838 !important;
  border-color: #1e7e34 !important;
}

.checkin-btn.checked-in {
  background: #6c757d !important;
  border-color: #6c757d !important;
  color: white !important;
  cursor: not-allowed !important;
}

.checkin-btn.checked-in:hover {
  background: #6c757d !important;
  border-color: #6c757d !important;
}

.edit-profile-btn {
  background: #f8f9fa !important;
  border: 1px solid #e9ecef !important;
  color: #495057 !important;
}

.edit-profile-btn:hover {
  background: #e9ecef !important;
  border-color: #dee2e6 !important;
}

.modules-section {
  margin-bottom: 40px;
}

.my-apps-section {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 20px;
  padding: 40px;
  margin-bottom: 40px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.app-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 24px;
  margin-bottom: 24px;
}

.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}

.module-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: 24px;
}

.module-card {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 16px;
  padding: 32px 24px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.module-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
}

.module-icon {
  font-size: 48px;
  margin-bottom: 16px;
}

.module-title {
  font-size: 20px;
  font-weight: 600;
  color: #1a202c;
  margin: 0 0 8px;
}

.module-desc {
  font-size: 14px;
  color: #6b7280;
  margin: 0 0 16px;
  line-height: 1.5;
}

.module-count {
  font-size: 16px;
  font-weight: 600;
  color: #667eea;
}

.recent-activity-section {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 20px;
  padding: 40px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.section-title {
  font-size: 24px;
  font-weight: 600;
  color: #1a202c;
  margin: 0 0 24px;
}

.activity-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.activity-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background: #f8fafc;
  border-radius: 12px;
  transition: all 0.3s ease;
}

.activity-item:hover {
  background: #e6f3ff;
}

.activity-icon {
  font-size: 24px;
  flex-shrink: 0;
}

.activity-content {
  flex: 1;
}

.activity-title {
  font-size: 16px;
  font-weight: 600;
  color: #1a202c;
  margin: 0 0 4px;
}

.activity-desc {
  font-size: 14px;
  color: #6b7280;
  margin: 0 0 4px;
}

.activity-time {
  font-size: 12px;
  color: #9ca3af;
}

.activity-points {
  flex-shrink: 0;
}

.points-change {
  font-size: 16px;
  font-weight: 600;
  padding: 4px 12px;
  border-radius: 16px;
  background: #f0fdf4;
  color: #16a34a;
}

.points-change.positive {
  background: #f0fdf4;
  color: #16a34a;
}

.empty-state {
  text-align: center;
  padding: 40px 20px;
  color: #6b7280;
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 16px;
  opacity: 0.5;
}

.empty-text {
  font-size: 16px;
  margin: 0;
}

@media (max-width: 768px) {

  .container {
    padding: 0 16px;
  }


  .page-title {
    font-size: 28px;
  }

  .page-subtitle {
    font-size: 14px;
  }

  .user-info-card {
    flex-direction: column;
    text-align: center;
    padding: 20px;
  }

  .user-info {
    flex-direction: column;
    align-items: center;
    text-align: center;
  }

  .action-buttons {
    width: 100%;
  }

  .button-row {
    flex-direction: column;
  }

  .module-grid {
    grid-template-columns: 1fr;
  }

  .app-grid {
    grid-template-columns: 1fr;
  }

  .my-apps-section {
    padding: 20px;
  }

  .user-tags {
    justify-content: center;
  }
}

@media (max-width: 480px) {

  .container {
    padding: 0 12px;
  }

  .page-title {
    font-size: 24px;
  }

  .user-info-card {
    padding: 16px;
  }

  .my-apps-section {
    padding: 16px;
  }
}
</style>
