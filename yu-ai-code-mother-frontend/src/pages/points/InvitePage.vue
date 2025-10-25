<template>
  <div class="invite-page">
    <a-card title="邀请好友" :bordered="false">
      <div class="invite-container">
        <!-- 邀请码卡片 -->
        <a-card class="invite-code-card" :bordered="false">
          <div class="invite-code-content">
            <h3>我的邀请码</h3>
            <div class="code-display">
              <span class="code-text">{{ inviteCode || '加载中...' }}</span>
              <a-button type="primary" @click="copyInviteCode">
                <template #icon><CopyOutlined /></template>
                复制
              </a-button>
            </div>
            <div class="invite-link">
              <a-input
                v-model:value="inviteLink"
                readonly
                addon-before="邀请链接"
              >
                <template #suffix>
                  <a-button type="link" @click="copyInviteLink">复制</a-button>
                </template>
              </a-input>
            </div>
            <div class="invite-stats">
              <div class="stat-item">
                <div class="stat-value">{{ inviteCount }}</div>
                <div class="stat-label">邀请人数</div>
              </div>
              <div class="stat-item">
                <div class="stat-value">{{ totalRewards }}</div>
                <div class="stat-label">累计奖励</div>
              </div>
            </div>
          </div>
        </a-card>

        <!-- 邀请记录 -->
        <a-card title="邀请记录" class="invite-records-card" :bordered="false">
          <a-table
            :columns="columns"
            :data-source="inviteRecords"
            :loading="loading"
            :pagination="pagination"
            @change="handleTableChange"
            row-key="id"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'inviteeUserName'">
                <a-tag color="blue">{{ record.inviteeUserName }}</a-tag>
              </template>
              <template v-if="column.key === 'status'">
                <a-tag :color="record.status === 1 ? 'success' : 'default'">
                  {{ record.status === 1 ? '已奖励' : '待奖励' }}
                </a-tag>
              </template>
              <template v-if="column.key === 'rewardPoints'">
                <span class="points-text">+{{ record.rewardPoints }}</span>
              </template>
              <template v-if="column.key === 'createTime'">
                {{ formatDate(record.createTime) }}
              </template>
            </template>
          </a-table>
        </a-card>

        <!-- 邀请规则 -->
        <a-card title="邀请规则" class="rules-card" :bordered="false">
          <ul class="rules-list">
            <li>每成功邀请一位新用户注册，您将获得 100 积分奖励</li>
            <li>被邀请用户注册时需填写您的邀请码</li>
            <li>被邀请用户首次登录后，奖励自动发放</li>
            <li>邀请码永久有效，可重复使用</li>
            <li>严禁恶意刷邀请，一经发现将取消奖励并封禁账号</li>
          </ul>
        </a-card>
      </div>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { CopyOutlined } from '@ant-design/icons-vue'
import {
  getMyInviteCodeUsingGet,
  getMyInviteRecordsUsingGet
} from '@/api/inviteController'

const inviteCode = ref('')
const inviteCount = ref(0)
const totalRewards = ref(0)
const inviteRecords = ref<any[]>([])
const loading = ref(false)
const pagination = ref({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (total: number) => `共 ${total} 条记录`
})

const inviteLink = computed(() => {
  if (!inviteCode.value) return ''
  const baseUrl = window.location.origin
  return `${baseUrl}/user/register?inviteCode=${inviteCode.value}`
})

const columns = [
  {
    title: '被邀请用户',
    dataIndex: 'inviteeUserName',
    key: 'inviteeUserName',
    width: 150
  },
  {
    title: '注册时间',
    dataIndex: 'createTime',
    key: 'createTime',
    width: 180
  },
  {
    title: '奖励积分',
    dataIndex: 'rewardPoints',
    key: 'rewardPoints',
    width: 120
  },
  {
    title: '状态',
    dataIndex: 'status',
    key: 'status',
    width: 100
  }
]

// 复制邀请码
const copyInviteCode = async () => {
  try {
    await navigator.clipboard.writeText(inviteCode.value)
    message.success('邀请码已复制到剪贴板')
  } catch (error) {
    message.error('复制失败，请手动复制')
  }
}

// 复制邀请链接
const copyInviteLink = async () => {
  try {
    await navigator.clipboard.writeText(inviteLink.value)
    message.success('邀请链接已复制到剪贴板')
  } catch (error) {
    message.error('复制失败，请手动复制')
  }
}

// 格式化日期
const formatDate = (dateStr: string) => {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// 加载邀请码
const loadInviteCode = async () => {
  try {
    const res = await getMyInviteCodeUsingGet()
    if (res.data.code === 0 && res.data.data) {
      inviteCode.value = res.data.data.inviteCode || ''
      inviteCount.value = res.data.data.inviteCount || 0
      totalRewards.value = res.data.data.totalRewards || 0
    }
  } catch (error: any) {
    message.error(error.message || '加载邀请码失败')
  }
}

// 加载邀请记录
const loadInviteRecords = async () => {
  loading.value = true
  try {
    const res = await getMyInviteRecordsUsingGet({
      current: pagination.value.current,
      pageSize: pagination.value.pageSize
    })
    if (res.data.code === 0 && res.data.data) {
      inviteRecords.value = res.data.data.records || []
      pagination.value.total = res.data.data.total || 0
    }
  } catch (error: any) {
    message.error(error.message || '加载邀请记录失败')
  } finally {
    loading.value = false
  }
}

// 表格变化处理
const handleTableChange = (pag: any) => {
  pagination.value.current = pag.current
  pagination.value.pageSize = pag.pageSize
  loadInviteRecords()
}

onMounted(() => {
  loadInviteCode()
  loadInviteRecords()
})
</script>

<style scoped>
.invite-page {
  padding: 24px;
  max-width: 1200px;
  margin: 0 auto;
}

.invite-container {
  display: grid;
  grid-template-columns: 1fr 2fr 1fr;
  gap: 24px;
}

@media (max-width: 1200px) {
  .invite-container {
    grid-template-columns: 1fr;
  }
}

.invite-code-card {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
  color: white;
}

.invite-code-card :deep(.ant-card-body) {
  padding: 32px;
}

.invite-code-content h3 {
  color: white;
  margin-bottom: 24px;
  font-size: 20px;
}

.code-display {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
  padding: 16px;
  background: rgba(255, 255, 255, 0.2);
  border-radius: 8px;
}

.code-text {
  flex: 1;
  font-size: 24px;
  font-weight: bold;
  letter-spacing: 4px;
  font-family: 'Courier New', monospace;
}

.invite-link {
  margin-bottom: 24px;
}

.invite-link :deep(.ant-input-group-wrapper) {
  background: white;
  border-radius: 8px;
}

.invite-stats {
  display: flex;
  justify-content: space-around;
  padding-top: 24px;
  border-top: 1px solid rgba(255, 255, 255, 0.3);
}

.stat-item {
  text-align: center;
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
  margin-bottom: 8px;
}

.stat-label {
  font-size: 14px;
  opacity: 0.9;
}

.invite-records-card {
  min-height: 500px;
}

.points-text {
  color: #52c41a;
  font-weight: bold;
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
