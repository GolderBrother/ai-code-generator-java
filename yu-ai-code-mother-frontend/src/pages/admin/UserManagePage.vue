<template>
  <div id="userManagePage">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2 class="page-title">用户管理</h2>
      <p class="page-description">管理系统用户账户和权限</p>
      
      <!-- 统计卡片 -->
      <div class="stat-cards">
        <div class="stat-card">
          <div class="stat-icon" style="background: #e6f7ff;">
            <TeamOutlined style="color: #1890ff;" />
          </div>
          <div class="stat-content">
            <div class="stat-number">{{ userStats.total || 0 }}</div>
            <div class="stat-label">总用户数</div>
          </div>
        </div>
        
        <div class="stat-card">
          <div class="stat-icon" style="background: #f6ffed;">
            <CrownOutlined style="color: #52c41a;" />
          </div>
          <div class="stat-content">
            <div class="stat-number">{{ userStats.admin || 0 }}</div>
            <div class="stat-label">管理员</div>
          </div>
        </div>
        
        <div class="stat-card">
          <div class="stat-icon" style="background: #fff7e6;">
            <UserOutlined style="color: #fa8c16;" />
          </div>
          <div class="stat-content">
            <div class="stat-number">{{ userStats.normal || 0 }}</div>
            <div class="stat-label">普通用户</div>
          </div>
        </div>
      </div>
    </div>
    
    <!-- 内容卡片 -->
    <div class="content-card">
      <!-- 搜索和操作区域 -->
      <div class="toolbar">
        <!-- 搜索表单 -->
        <div class="search-section">
          <a-form layout="inline" :model="searchParams" @finish="doSearch" class="search-form">
            <a-form-item>
              <a-input
                v-model:value="searchParams.userAccount"
                placeholder="输入账号"
                allow-clear
                style="width: 180px"
                size="middle"
              >
                <template #prefix>
                  <UserOutlined style="color: #8c8c8c;" />
                </template>
              </a-input>
            </a-form-item>
            
            <a-form-item>
              <a-input
                v-model:value="searchParams.userName"
                placeholder="输入用户名"
                allow-clear
                style="width: 180px"
                size="middle"
              >
                <template #prefix>
                  <IdcardOutlined style="color: #8c8c8c;" />
                </template>
              </a-input>
            </a-form-item>
            
            <a-form-item>
              <a-select
                v-model:value="searchParams.userRole"
                placeholder="用户角色"
                style="width: 140px"
                size="middle"
                allow-clear
                @change="handleRoleChange"
              >
                <a-select-option value="">全部角色</a-select-option>
                <a-select-option value="admin">管理员</a-select-option>
                <a-select-option value="user">普通用户</a-select-option>
              </a-select>
            </a-form-item>
            
            <a-form-item>
              <a-space>
                <a-button type="primary" html-type="submit" size="middle">
                  搜索
                </a-button>
                <a-button @click="resetSearch" size="middle">重置</a-button>
              </a-space>
            </a-form-item>
          </a-form>
        </div>
        
        <!-- 操作按钮 -->
        <div class="action-section">
          <a-button type="primary" @click="addUser" size="middle">
            添加用户
          </a-button>
          <a-button @click="fetchData" size="middle" :loading="loading">
            刷新
          </a-button>
        </div>
      </div>
      
      <!-- 数据表格 -->
      <a-table
        :columns="columns"
        :data-source="data"
        :pagination="pagination"
        :loading="loading"
        @change="doTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'userAvatar'">
            <div style="display: flex; justify-content: center; align-items: center;">
              <a-avatar 
                v-if="record.userAvatar" 
                :size="40" 
                :src="record.userAvatar" 
              />
              <a-avatar 
                v-else 
                :size="40" 
                style="background-color: #1890ff;"
              >
                {{ record.userName?.charAt(0)?.toUpperCase() || 'U' }}
              </a-avatar>
            </div>
          </template>
          
          <template v-else-if="column.dataIndex === 'userProfile'">
            <span v-if="record.userProfile" style="color: #374151;">
              {{ record.userProfile }}
            </span>
            <span v-else style="color: #9ca3af; font-style: italic;">
              暂无简介
            </span>
          </template>
          
          <template v-else-if="column.dataIndex === 'userRole'">
            <a-tag 
              :color="record.userRole === 'admin' ? 'green' : 'blue'"
              style="margin: 0; font-weight: 500;"
            >
              {{ record.userRole === 'admin' ? '管理员' : '普通用户' }}
            </a-tag>
          </template>
          
          <template v-else-if="column.dataIndex === 'createTime'">
            <span style="color: #6b7280; font-size: 12px;">
              {{ dayjs(record.createTime).format('YYYY-MM-DD HH:mm') }}
            </span>
          </template>
          
          <template v-else-if="column.key === 'action'">
            <a-space>
              <a-button 
                type="primary" 
                size="small" 
                @click="editUser(record)"
                style="border-radius: 6px"
              >
                编辑
              </a-button>
              <a-popconfirm 
                title="确定要删除这个用户吗？" 
                @confirm="doDelete(record.id)"
                ok-text="确定"
                cancel-text="取消"
              >
                <a-button 
                  danger 
                  size="small"
                  style="border-radius: 6px"
                >
                  删除
                </a-button>
              </a-popconfirm>
            </a-space>
          </template>
        </template>
      </a-table>
    </div>
  </div>
</template>
<script lang="ts" setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { 
  UserOutlined, 
  TeamOutlined, 
  CrownOutlined,
  IdcardOutlined,
  EditOutlined,
  DeleteOutlined,
  ReloadOutlined
} from '@ant-design/icons-vue'
import { deleteUser, listUserVoByPage } from '@/api/userController.ts'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'

const columns = [
  {
    title: 'ID',
    dataIndex: 'id',
    width: 80,
    align: 'center',
  },
  {
    title: '账号',
    dataIndex: 'userAccount',
    width: 150,
  },
  {
    title: '用户名',
    dataIndex: 'userName',
    width: 150,
  },
  {
    title: '头像',
    dataIndex: 'userAvatar',
    width: 80,
    align: 'center',
  },
  {
    title: '简介',
    dataIndex: 'userProfile',
    width: 200,
    ellipsis: true,
  },
  {
    title: '角色',
    dataIndex: 'userRole',
    width: 100,
    align: 'center',
  },
  {
    title: '创建时间',
    dataIndex: 'createTime',
    width: 160,
  },
  {
    title: '操作',
    key: 'action',
    width: 140,
    align: 'center',
    fixed: 'right',
  },
]

// 展示的数据
const router = useRouter()
const data = ref<API.UserVO[]>([])
const total = ref(0)
const loading = ref(false)
const userStats = reactive({
  total: 0,
  admin: 0,
  normal: 0
})

// 搜索条件
const searchParams = reactive<API.UserQueryRequest>({
  pageNum: 1,
  pageSize: 10,
})

// 获取数据
const fetchData = async () => {
  loading.value = true
  try {
    const res = await listUserVoByPage({
      ...searchParams,
    })
    if (res.data.data) {
      data.value = res.data.data.records ?? []
      total.value = res.data.data.totalRow ?? 0
      
      // 更新统计数据
      userStats.total = total.value
      userStats.admin = data.value.filter(user => user.userRole === 'admin').length
      userStats.normal = data.value.filter(user => user.userRole === 'user').length
    } else {
      message.error('获取数据失败，' + res.data.message)
    }
  } catch (error) {
    message.error('网络错误，请稍后重试')
  } finally {
    loading.value = false
  }
}

// 分页参数
const pagination = computed(() => {
  return {
    current: searchParams.pageNum ?? 1,
    pageSize: searchParams.pageSize ?? 10,
    total: total.value,
    showSizeChanger: true,
    showTotal: (total: number) => `共 ${total} 条`,
  }
})

// 表格分页变化时的操作
const doTableChange = (page: { current: number; pageSize: number }) => {
  searchParams.pageNum = page.current
  searchParams.pageSize = page.pageSize
  fetchData()
}

// 搜索数据
const doSearch = () => {
  // 重置页码
  searchParams.pageNum = 1
  fetchData()
}

// 处理角色变化
const handleRoleChange = (value: string) => {
  console.log('角色变化:', value)
  doSearch()
}

// 重置搜索
const resetSearch = () => {
  searchParams.userAccount = ''
  searchParams.userName = ''
  searchParams.userRole = ''
  searchParams.pageNum = 1
  fetchData()
}

// 添加用户
const addUser = () => {
  // 跳转到用户添加页面
  router.push('/admin/user/add')
}

// 编辑用户
const editUser = (user: API.UserVO) => {
  // 跳转到用户编辑页面
  router.push(`/admin/user/edit/${user.id}`)
}

// 删除数据
const doDelete = async (id: string) => {
  if (!id) {
    return
  }
  const res = await deleteUser({ id })
  if (res.data.code === 0) {
    message.success('删除成功')
    // 刷新数据
    fetchData()
  } else {
    message.error('删除失败')
  }
}

// 页面加载时请求一次
onMounted(() => {
  fetchData()
})
</script>

<style scoped>
#userManagePage {
  padding: 24px;
  background: transparent;
  min-height: calc(100vh - 64px);
}

.page-header {
  margin-bottom: 24px;
  background: white;
  padding: 24px;
  border-radius: 12px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.page-title {
  font-size: 24px;
  font-weight: 700;
  color: #1f2937;
  margin: 0 0 8px 0;
}

.page-description {
  color: #6b7280;
  font-size: 14px;
  margin: 0 0 24px 0;
}

.stat-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 16px;
  margin-bottom: 24px;
}

.stat-card {
  background: white;
  padding: 20px;
  border-radius: 12px;
  border: 1px solid #e5e7eb;
  display: flex;
  align-items: center;
  gap: 16px;
  transition: all 0.3s ease;
}

.stat-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}

.stat-content {
  flex: 1;
}

.stat-number {
  font-size: 24px;
  font-weight: 700;
  color: #1f2937;
  line-height: 1.2;
}

.stat-label {
  font-size: 14px;
  color: #6b7280;
  margin-top: 4px;
}

.content-card {
  background: white;
  border-radius: 12px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.toolbar {
  padding: 24px;
  border-bottom: 1px solid #f3f4f6;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 16px;
}

.search-section {
  flex: 1;
  min-width: 300px;
}

.search-form {
  margin-bottom: 0;
}

.search-form :deep(.ant-form-item) {
  margin-bottom: 0;
}

.action-section {
  display: flex;
  gap: 12px;
}

/* 表格样式 */
:deep(.ant-table) {
  border-radius: 0 0 12px 12px;
  overflow: hidden;
}

:deep(.ant-table-thead > tr > th) {
  background: #f9fafb !important;
  font-weight: 600;
  color: #374151;
  padding: 16px;
  border-bottom: 1px solid #e5e7eb;
}

:deep(.ant-table-tbody > tr > td) {
  padding: 16px;
  border-bottom: 1px solid #f3f4f6;
  vertical-align: middle;
}

:deep(.ant-table-tbody > tr:last-child > td) {
  border-bottom: none;
}

:deep(.ant-table-tbody > tr:hover > td) {
  background: #f8fafc !important;
}

:deep(.ant-table-pagination) {
  padding: 20px 24px;
  margin: 0;
  background: #f9fafb;
  border-top: 1px solid #e5e7eb;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .toolbar {
    flex-direction: column;
    align-items: stretch;
  }
  
  .search-section {
    min-width: auto;
  }
  
  .action-section {
    justify-content: flex-end;
  }
  
  .stat-cards {
    grid-template-columns: 1fr;
  }
}
</style>
