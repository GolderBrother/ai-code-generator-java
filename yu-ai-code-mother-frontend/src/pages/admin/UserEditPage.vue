<template>
  <div id="userEditPage">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2 class="page-title">编辑用户</h2>
      <p class="page-description">修改用户信息和权限</p>
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-container">
      <a-spin size="large" />
      <p style="margin-top: 16px; color: #666;">加载用户信息中...</p>
    </div>

    <!-- 用户信息表单 -->
    <div v-else class="form-container">
      <a-form
        :model="formData"
        :rules="formRules"
        :label-col="{ span: 4 }"
        :wrapper-col="{ span: 16 }"
        @finish="handleSubmit"
      >
        <!-- 用户ID -->
        <a-form-item label="用户ID">
          <span class="readonly-field">{{ userId }}</span>
        </a-form-item>

        <!-- 账号 -->
        <a-form-item label="账号" name="userAccount" required>
          <a-input
            v-model:value="formData.userAccount"
            placeholder="请输入用户账号"
            :maxlength="20"
          />
        </a-form-item>

        <!-- 密码 -->
        <a-form-item label="密码">
          <a-input-password
            v-model:value="formData.userPassword"
            placeholder="请输入新密码（留空不修改）"
            :maxlength="20"
          />
          <div class="form-tip">留空表示不修改密码</div>
        </a-form-item>

        <!-- 用户名 -->
        <a-form-item label="用户名" name="userName" required>
          <a-input
            v-model:value="formData.userName"
            placeholder="请输入用户名"
            :maxlength="20"
          />
        </a-form-item>

        <!-- 头像 -->
        <a-form-item label="头像">
          <a-input
            v-model:value="formData.userAvatar"
            placeholder="请输入头像URL"
          />
          <div v-if="formData.userAvatar" class="avatar-preview">
            <a-avatar :size="60" :src="formData.userAvatar" />
          </div>
        </a-form-item>

        <!-- 简介 -->
        <a-form-item label="用户简介">
          <a-textarea
            v-model:value="formData.userProfile"
            placeholder="请输入用户简介"
            :rows="3"
            :maxlength="200"
          />
        </a-form-item>

        <!-- 用户角色 -->
        <a-form-item label="用户角色" name="userRole" required>
          <a-select
            v-model:value="formData.userRole"
            placeholder="请选择用户角色"
          >
            <a-select-option value="user">普通用户</a-select-option>
            <a-select-option value="admin">管理员</a-select-option>
          </a-select>
        </a-form-item>

        <!-- 表单操作按钮 -->
        <a-form-item :wrapper-col="{ offset: 4, span: 16 }">
          <a-space>
            <a-button type="primary" html-type="submit" :loading="submitting">
              保存修改
            </a-button>
            <a-button @click="handleCancel">取消</a-button>
          </a-space>
        </a-form-item>
      </a-form>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { reactive, ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { getUserVoById, updateUser } from '@/api/userController.ts'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const submitting = ref(false)
const userId = ref(route.params.id as string)

// 表单数据
const formData = reactive({
  userAccount: '',
  userPassword: '',
  userName: '',
  userAvatar: '',
  userProfile: '',
  userRole: 'user'
})

// 表单验证规则
const formRules = {
  userAccount: [
    { required: true, message: '请输入用户账号', trigger: 'blur' },
    { min: 4, max: 20, message: '账号长度在4-20个字符之间', trigger: 'blur' }
  ],
  userName: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 20, message: '用户名长度在2-20个字符之间', trigger: 'blur' }
  ],
  userRole: [
    { required: true, message: '请选择用户角色', trigger: 'change' }
  ]
}

// 加载用户信息
const loadUserInfo = async () => {
  loading.value = true
  try {
    const res = await getUserVoById({ id: userId.value })
    if (res.data.code === 0 && res.data.data) {
      const userData = res.data.data
      formData.userAccount = userData.userAccount || ''
      formData.userName = userData.userName || ''
      formData.userAvatar = userData.userAvatar || ''
      formData.userProfile = userData.userProfile || ''
      formData.userRole = userData.userRole || 'user'
    } else {
      message.error(res.data.message || '获取用户信息失败')
      router.push('/admin/userManage')
    }
  } catch (error) {
    message.error('网络错误，请稍后重试')
    router.push('/admin/user')
  } finally {
    loading.value = false
  }
}

// 提交表单
const handleSubmit = async () => {
  submitting.value = true
  try {
    const updateData = {
      id: userId.value,
      ...formData
    }
    
    // 如果密码为空，则不更新密码字段
    if (!updateData.userPassword) {
      delete updateData.userPassword
    }

    const res = await updateUser(updateData)
    if (res.data.code === 0) {
      message.success('用户信息更新成功')
      router.push('/admin/userManage')
    } else {
      message.error(res.data.message || '更新用户信息失败')
    }
  } catch (error) {
    message.error('网络错误，请稍后重试')
  } finally {
    submitting.value = false
  }
}

// 取消操作
const handleCancel = () => {
  router.push('/admin/userManage')
}

// 页面加载时获取用户信息
onMounted(() => {
  if (!userId.value) {
    message.error('用户ID不存在')
    router.push('/admin/user')
    return
  }
  loadUserInfo()
})
</script>

<style scoped>
#userEditPage {
  padding: 24px;
  background: white;
  margin-top: 16px;
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.page-header {
  margin-bottom: 32px;
}

.page-title {
  font-size: 24px;
  font-weight: 600;
  color: #1f2937;
  margin: 0 0 8px 0;
}

.page-description {
  color: #6b7280;
  font-size: 14px;
  margin: 0;
}

.loading-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 0;
}

.form-container {
  max-width: 800px;
  margin: 0 auto;
}

.readonly-field {
  color: #666;
  font-size: 14px;
}

.form-tip {
  color: #888;
  font-size: 12px;
  margin-top: 4px;
}

.avatar-preview {
  margin-top: 8px;
  display: flex;
  justify-content: center;
}

:deep(.ant-form-item-label > label) {
  font-weight: 500;
}

:deep(.ant-input),
:deep(.ant-input-password),
:deep(.ant-select) {
  border-radius: 6px;
}

:deep(.ant-btn) {
  border-radius: 6px;
  min-width: 80px;
}
</style>