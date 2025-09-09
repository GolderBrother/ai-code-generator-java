<template>
  <div class="points-history-page">
    <div class="container">
      <!-- 页面标题 -->
      <div class="page-header">
        <h1 class="page-title">积分变化详情</h1>
        <p class="page-subtitle">查看您的积分收支明细</p>
      </div>

      <!-- 积分统计卡片 -->
      <div class="stats-section">
        <div class="stats-grid">
          <div class="stat-card">
            <div class="stat-icon">💰</div>
            <div class="stat-content">
              <div class="stat-label">当前积分</div>
              <div class="stat-value">{{ userPoints }}</div>
            </div>
          </div>
          <div class="stat-card">
            <div class="stat-icon">📈</div>
            <div class="stat-content">
              <div class="stat-label">总获得</div>
              <div class="stat-value positive">{{ totalEarned }}</div>
            </div>
          </div>
          <div class="stat-card">
            <div class="stat-icon">📉</div>
            <div class="stat-content">
              <div class="stat-label">总消耗</div>
              <div class="stat-value negative">{{ totalConsumed }}</div>
            </div>
          </div>
        </div>
      </div>

      <!-- 筛选条件 -->
      <div class="filter-section">
        <div class="filter-card">
          <div class="filter-row">
            <div class="filter-item">
              <label>变化类型：</label>
              <a-select v-model:value="filterType" placeholder="全部类型" style="width: 150px">
                <a-select-option value="">全部类型</a-select-option>
                <a-select-option value="SIGN_IN">每日签到</a-select-option>
                <a-select-option value="CREATE_APP">创建应用</a-select-option>
                <a-select-option value="APP_CHAT">应用对话</a-select-option>
                <a-select-option value="INVITE">邀请好友</a-select-option>
                <a-select-option value="REGISTER">用户注册</a-select-option>
                <a-select-option value="CONSUME">积分消费</a-select-option>
              </a-select>
            </div>
            <div class="filter-item">
              <label>时间范围：</label>
              <a-range-picker v-model:value="dateRange" />
            </div>
            <div class="filter-item">
              <a-button type="primary" @click="handleSearch">查询</a-button>
              <a-button @click="handleReset">重置</a-button>
            </div>
          </div>
        </div>
      </div>

      <!-- 积分记录列表 -->
      <div class="records-section">
        <div class="records-card">
          <div class="records-header">
            <h2 class="records-title">积分记录</h2>
            <div class="records-count">共 {{ totalRecords }} 条记录</div>
          </div>

          <div class="records-table">
            <div class="table-header">
              <div class="table-cell">变化描述</div>
              <div class="table-cell">积分变化</div>
              <div class="table-cell">变化时间</div>
            </div>

            <div class="table-body">
              <div class="table-row" v-for="record in records" :key="record.id">
                <div class="table-cell">
                  <div class="record-info">
                    <div class="record-icon">{{ getRecordIcon(record.changeType) }}</div>
                    <div class="record-details">
                      <div class="record-title">{{ record.description }}</div>
                      <div class="record-type">{{ getRecordTypeName(record.changeType) }}</div>
                    </div>
                  </div>
                </div>
                <div class="table-cell">
                  <div class="points-change" :class="{ positive: record.pointsChange > 0, negative: record.pointsChange < 0 }">
                    {{ record.pointsChange > 0 ? '+' : '' }}{{ record.pointsChange }}
                  </div>
                </div>
                <div class="table-cell">
                  <div class="record-time">{{ formatTime(record.createTime) }}</div>
                </div>
              </div>

              <div v-if="records.length === 0" class="empty-state">
                <div class="empty-icon">📊</div>
                <div class="empty-text">暂无积分记录</div>
              </div>
            </div>
          </div>

          <!-- 分页 -->
          <div class="pagination-wrapper" v-if="totalRecords > 0">
            <a-pagination
              v-model:current="currentPage"
              v-model:page-size="pageSize"
              :total="totalRecords"
              :show-size-changer="true"
              :show-quick-jumper="true"
              :show-total="(total, range) => `第 ${range[0]}-${range[1]} 条，共 ${total} 条`"
              @change="handlePageChange"
              @show-size-change="handlePageSizeChange"
            />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { message } from 'ant-design-vue'
import { useLoginUserStore } from '@/stores/loginUser'
import { pointsApi } from '@/api/pointsController'
import dayjs from 'dayjs'

const loginUserStore = useLoginUserStore()

// 用户积分
const userPoints = computed(() => loginUserStore.userPoints)

// 筛选条件
const filterType = ref('')
const dateRange = ref([])

// 分页
const currentPage = ref(1)
const pageSize = ref(10)
const totalRecords = ref(0)

// 积分记录
const records = ref([
  {
    id: 1,
    description: '每日签到',
    pointsChange: 10,
    changeType: 'SIGN_IN',
    createTime: '2025-09-06T13:55:58'
  },
  {
    id: 2,
    description: '应用对话',
    pointsChange: -2,
    changeType: 'APP_CHAT',
    createTime: '2025-09-05T21:10:54'
  },
  {
    id: 3,
    description: '应用对话',
    pointsChange: -2,
    changeType: 'APP_CHAT',
    createTime: '2025-09-05T20:52:35'
  },
  {
    id: 4,
    description: '创建应用',
    pointsChange: -5,
    changeType: 'CREATE_APP',
    createTime: '2025-09-05T20:30:09'
  },
  {
    id: 5,
    description: '应用对话',
    pointsChange: -2,
    changeType: 'APP_CHAT',
    createTime: '2025-09-05T20:30:09'
  },
  {
    id: 6,
    description: '应用对话',
    pointsChange: -2,
    changeType: 'APP_CHAT',
    createTime: '2025-09-05T20:25:33'
  },
  {
    id: 7,
    description: '应用对话',
    pointsChange: -2,
    changeType: 'APP_CHAT',
    createTime: '2025-09-05T20:22:38'
  },
  {
    id: 8,
    description: '创建应用',
    pointsChange: -5,
    changeType: 'CREATE_APP',
    createTime: '2025-09-05T20:16:17'
  }
])

// 统计数据
const totalEarned = computed(() => {
  return records.value
    .filter(record => record.pointsChange > 0)
    .reduce((sum, record) => sum + record.pointsChange, 0)
})

const totalConsumed = computed(() => {
  return Math.abs(records.value
    .filter(record => record.pointsChange < 0)
    .reduce((sum, record) => sum + record.pointsChange, 0))
})

// 获取记录图标
const getRecordIcon = (changeType: string) => {
  const iconMap = {
    'SIGN_IN': '📅',
    'CREATE_APP': '📱',
    'APP_CHAT': '💬',
    'INVITE': '👥',
    'REGISTER': '🎉',
    'CONSUME': '💸'
  }
  return iconMap[changeType] || '💰'
}

// 获取记录类型名称
const getRecordTypeName = (changeType: string) => {
  const nameMap = {
    'SIGN_IN': '每日签到',
    'CREATE_APP': '创建应用',
    'APP_CHAT': '应用对话',
    'INVITE': '邀请好友',
    'REGISTER': '用户注册',
    'CONSUME': '积分消费'
  }
  return nameMap[changeType] || '其他'
}

// 格式化时间
const formatTime = (time: string) => {
  return dayjs(time).format('YYYY-MM-DD HH:mm:ss')
}

// 搜索
const handleSearch = () => {
  currentPage.value = 1
  loadRecords()
}

// 重置
const handleReset = () => {
  filterType.value = ''
  dateRange.value = []
  currentPage.value = 1
  loadRecords()
}

// 加载记录
const loadRecords = async () => {
  try {
    const params = {
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      changeType: filterType.value || undefined,
      startTime: dateRange.value[0]?.format('YYYY-MM-DD HH:mm:ss'),
      endTime: dateRange.value[1]?.format('YYYY-MM-DD HH:mm:ss')
    }

    const response = await pointsApi.getPointsRecordPage(params)
    if (response.data.code === 0) {
      const data = response.data.data
      records.value = data.records || []
      totalRecords.value = data.totalRow || 0
    } else {
      message.error(response.data.message || '加载积分记录失败')
    }
  } catch (error) {
    message.error('加载积分记录失败')
  }
}

// 分页变化
const handlePageChange = (page: number) => {
  currentPage.value = page
  loadRecords()
}

const handlePageSizeChange = (current: number, size: number) => {
  currentPage.value = current
  pageSize.value = size
  loadRecords()
}

onMounted(() => {
  loadRecords()
})
</script>

<style scoped>
.points-history-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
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

.stats-section {
  margin-bottom: 40px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 24px;
}

.stat-card {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 16px;
  padding: 24px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.stat-icon {
  font-size: 32px;
}

.stat-content {
  flex: 1;
}

.stat-label {
  font-size: 14px;
  color: #6b7280;
  margin-bottom: 4px;
}

.stat-value {
  font-size: 24px;
  font-weight: 700;
  color: #1a202c;
}

.stat-value.positive {
  color: #16a34a;
}

.stat-value.negative {
  color: #dc2626;
}

.filter-section {
  margin-bottom: 40px;
}

.filter-card {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.filter-row {
  display: flex;
  align-items: center;
  gap: 24px;
  flex-wrap: wrap;
}

.filter-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.filter-item label {
  font-size: 14px;
  color: #374151;
  font-weight: 500;
}

.records-section {
  margin-bottom: 40px;
}

.records-card {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 20px;
  padding: 40px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.records-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.records-title {
  font-size: 24px;
  font-weight: 600;
  color: #1a202c;
  margin: 0;
}

.records-count {
  font-size: 14px;
  color: #6b7280;
}

.records-table {
  border-radius: 12px;
  overflow: hidden;
  border: 1px solid #e5e7eb;
}

.table-header {
  display: grid;
  grid-template-columns: 2fr 1fr 1fr;
  background: #f8fafc;
  border-bottom: 1px solid #e5e7eb;
}

.table-cell {
  padding: 16px 20px;
  font-size: 14px;
  font-weight: 600;
  color: #374151;
  border-right: 1px solid #e5e7eb;
}

.table-cell:last-child {
  border-right: none;
}

.table-body {
  background: white;
}

.table-row {
  display: grid;
  grid-template-columns: 2fr 1fr 1fr;
  border-bottom: 1px solid #f3f4f6;
  transition: background-color 0.2s;
}

.table-row:hover {
  background: #f9fafb;
}

.table-row:last-child {
  border-bottom: none;
}

.table-row .table-cell {
  border-right: 1px solid #f3f4f6;
  font-weight: normal;
}

.table-row .table-cell:last-child {
  border-right: none;
}

.record-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.record-icon {
  font-size: 20px;
  flex-shrink: 0;
}

.record-details {
  flex: 1;
}

.record-title {
  font-size: 14px;
  color: #1a202c;
  margin-bottom: 2px;
}

.record-type {
  font-size: 12px;
  color: #6b7280;
}

.points-change {
  font-size: 16px;
  font-weight: 600;
  padding: 4px 12px;
  border-radius: 16px;
  text-align: center;
}

.points-change.positive {
  background: #f0fdf4;
  color: #16a34a;
}

.points-change.negative {
  background: #fef2f2;
  color: #dc2626;
}

.record-time {
  font-size: 14px;
  color: #6b7280;
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: #9ca3af;
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 16px;
}

.empty-text {
  font-size: 16px;
}

.pagination-wrapper {
  margin-top: 24px;
  display: flex;
  justify-content: center;
}

@media (max-width: 768px) {
  .page-title {
    font-size: 32px;
  }

  .page-subtitle {
    font-size: 16px;
  }

  .stats-grid {
    grid-template-columns: 1fr;
  }

  .filter-row {
    flex-direction: column;
    align-items: flex-start;
  }

  .table-header,
  .table-row {
    grid-template-columns: 1fr;
  }

  .table-cell {
    border-right: none;
    border-bottom: 1px solid #e5e7eb;
  }

  .table-cell:last-child {
    border-bottom: none;
  }
}
</style>
