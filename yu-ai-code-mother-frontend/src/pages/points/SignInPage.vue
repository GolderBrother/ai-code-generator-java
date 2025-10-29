<template>
  <div class="sign-in-page">
    <a-card title="每日签到" :bordered="false">
      <div class="sign-in-container">
        <!-- 签到状态卡片 -->
        <a-card class="status-card" :bordered="false">
          <div class="status-content">
            <div class="status-item">
              <div class="status-label">连续签到</div>
              <div class="status-value">{{ continuousDays }} 天</div>
            </div>
            <div class="status-item">
              <div class="status-label">累计签到</div>
              <div class="status-value">{{ totalDays }} 天</div>
            </div>
            <div class="status-item">
              <div class="status-label">今日积分</div>
              <div class="status-value">+{{ todayPoints }}</div>
            </div>
          </div>
          <a-button
            type="primary"
            size="large"
            :loading="signing"
            :disabled="hasSigned"
            @click="handleSignIn"
            class="sign-in-button"
          >
            {{ hasSigned ? '今日已签到' : '立即签到' }}
          </a-button>
        </a-card>

        <!-- 签到日历 -->
        <a-card title="签到日历" class="calendar-card" :bordered="false">
          <div class="calendar-container">
            <div class="calendar-header">
              <a-button @click="changeMonth(-1)" type="text">
                <template #icon><LeftOutlined /></template>
              </a-button>
              <span class="current-month">{{ currentMonthText }}</span>
              <a-button @click="changeMonth(1)" type="text" :disabled="isCurrentMonth">
                <template #icon><RightOutlined /></template>
              </a-button>
            </div>
            <div class="calendar-grid">
              <div class="weekday-header">
                <div v-for="day in weekdays" :key="day" class="weekday">{{ day }}</div>
              </div>
              <div class="days-grid">
                <div
                  v-for="day in calendarDays"
                  :key="day.date"
                  class="day-cell"
                  :class="{
                    'other-month': !day.isCurrentMonth,
                    'signed': day.isSigned,
                    'today': day.isToday
                  }"
                >
                  <div class="day-number">{{ day.day }}</div>
                  <div v-if="day.isSigned" class="sign-mark">✓</div>
                </div>
              </div>
            </div>
          </div>
        </a-card>

        <!-- 签到规则 -->
        <a-card title="签到规则" class="rules-card" :bordered="false">
          <ul class="rules-list">
            <li>每日签到可获得 10 积分</li>
            <li>连续签到 7 天额外奖励 50 积分</li>
            <li>连续签到 30 天额外奖励 200 积分</li>
            <li>中断签到后连续天数重新计算</li>
          </ul>
        </a-card>
      </div>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { LeftOutlined, RightOutlined } from '@ant-design/icons-vue'
import { signInUsingPost, getTodaySignInUsingGet, getSignInRecordsUsingGet } from '@/api/signInController'

const signing = ref(false)
const hasSigned = ref(false)
const continuousDays = ref(0)
const totalDays = ref(0)
const todayPoints = ref(10)
const currentMonth = ref(new Date())
const signedDates = ref<string[]>([])

const weekdays = ['日', '一', '二', '三', '四', '五', '六']

// 当前月份文本
const currentMonthText = computed(() => {
  const year = currentMonth.value.getFullYear()
  const month = currentMonth.value.getMonth() + 1
  return `${year}年${month}月`
})

// 是否是当前月份
const isCurrentMonth = computed(() => {
  const now = new Date()
  return currentMonth.value.getFullYear() === now.getFullYear() &&
         currentMonth.value.getMonth() === now.getMonth()
})

// 生成日历数据
const calendarDays = computed(() => {
  const year = currentMonth.value.getFullYear()
  const month = currentMonth.value.getMonth()
  const firstDay = new Date(year, month, 1)
  const lastDay = new Date(year, month + 1, 0)
  const prevLastDay = new Date(year, month, 0)
  
  const days: any[] = []
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  
  // 上个月的日期
  const firstDayWeek = firstDay.getDay()
  for (let i = firstDayWeek - 1; i >= 0; i--) {
    const day = prevLastDay.getDate() - i
    const date = new Date(year, month - 1, day)
    days.push({
      day,
      date: formatDate(date),
      isCurrentMonth: false,
      isSigned: false,
      isToday: false
    })
  }
  
  // 当前月的日期
  for (let i = 1; i <= lastDay.getDate(); i++) {
    const date = new Date(year, month, i)
    const dateStr = formatDate(date)
    days.push({
      day: i,
      date: dateStr,
      isCurrentMonth: true,
      isSigned: signedDates.value.includes(dateStr),
      isToday: date.getTime() === today.getTime()
    })
  }
  
  // 下个月的日期
  const remainingDays = 42 - days.length
  for (let i = 1; i <= remainingDays; i++) {
    const date = new Date(year, month + 1, i)
    days.push({
      day: i,
      date: formatDate(date),
      isCurrentMonth: false,
      isSigned: false,
      isToday: false
    })
  }
  
  return days
})

// 格式化日期
const formatDate = (date: Date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

// 切换月份
const changeMonth = (offset: number) => {
  const newMonth = new Date(currentMonth.value)
  newMonth.setMonth(newMonth.getMonth() + offset)
  currentMonth.value = newMonth
  loadSignInRecords()
}

// 签到
const handleSignIn = async () => {
  signing.value = true
  try {
    const res = await signInUsingPost()
    if (res.data.code === 0) {
      message.success('签到成功！')
      hasSigned.value = true
      continuousDays.value = res.data.data.continuousDays || 0
      todayPoints.value = res.data.data.points || 10
      await loadTodaySignIn()
      await loadSignInRecords()
    } else {
      message.error(res.data.message || '签到失败')
    }
  } catch (error: any) {
    message.error(error.message || '签到失败')
  } finally {
    signing.value = false
  }
}

// 加载今日签到状态
const loadTodaySignIn = async () => {
  try {
    const res = await getTodaySignInUsingGet()
    if (res.data.code === 0 && res.data.data) {
      hasSigned.value = true
      continuousDays.value = res.data.data.continuousDays || 0
      todayPoints.value = res.data.data.points || 10
    }
  } catch (error) {
    console.error('加载今日签到状态失败', error)
  }
}

// 加载签到记录
const loadSignInRecords = async () => {
  try {
    const year = currentMonth.value.getFullYear()
    const month = currentMonth.value.getMonth() + 1
    const res = await getSignInRecordsUsingGet({
      year,
      month
    })
    if (res.data.code === 0 && res.data.data) {
      signedDates.value = res.data.data.signedDates || []
      totalDays.value = res.data.data.totalDays || 0
    }
  } catch (error) {
    console.error('加载签到记录失败', error)
  }
}

onMounted(() => {
  loadTodaySignIn()
  loadSignInRecords()
})
</script>

<style scoped>
.sign-in-page {
  padding: 24px;
  max-width: 1200px;
  margin: 0 auto;
}

.sign-in-container {
  display: grid;
  grid-template-columns: 1fr 2fr 1fr;
  gap: 24px;
}

@media (max-width: 1200px) {
  .sign-in-container {
    grid-template-columns: 1fr;
  }
}

.status-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.status-card :deep(.ant-card-body) {
  padding: 32px;
}

.status-content {
  display: flex;
  justify-content: space-around;
  margin-bottom: 32px;
}

.status-item {
  text-align: center;
}

.status-label {
  font-size: 14px;
  opacity: 0.9;
  margin-bottom: 8px;
}

.status-value {
  font-size: 32px;
  font-weight: bold;
}

.sign-in-button {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: bold;
}

.calendar-card {
  min-height: 500px;
}

.calendar-container {
  padding: 16px;
}

.calendar-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.current-month {
  font-size: 18px;
  font-weight: bold;
}

.weekday-header {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 8px;
  margin-bottom: 8px;
}

.weekday {
  text-align: center;
  font-weight: bold;
  color: #666;
  padding: 8px;
}

.days-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 8px;
}

.day-cell {
  aspect-ratio: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  border: 1px solid #f0f0f0;
  border-radius: 8px;
  position: relative;
  cursor: pointer;
  transition: all 0.3s;
}

.day-cell:hover {
  border-color: #1890ff;
  transform: scale(1.05);
}

.day-cell.other-month {
  opacity: 0.3;
}

.day-cell.signed {
  background: #52c41a;
  color: white;
  border-color: #52c41a;
}

.day-cell.today {
  border: 2px solid #1890ff;
  font-weight: bold;
}

.day-number {
  font-size: 16px;
}

.sign-mark {
  position: absolute;
  top: 4px;
  right: 4px;
  font-size: 12px;
}

.rules-card {
  background: #f6f8fa;
}

.rules-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.rules-list li {
  padding: 12px 0;
  border-bottom: 1px solid #e8e8e8;
  line-height: 1.6;
}

.rules-list li:last-child {
  border-bottom: none;
}

.rules-list li::before {
  content: '✓';
  color: #52c41a;
  font-weight: bold;
  margin-right: 8px;
}
</style>
