<template>
  <div id="userAddPage">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2 class="page-title">添加用户</h2>
      <p class="page-description">创建新的系统用户账户</p>
    </div>

    <!-- 用户信息表单 -->
    <div class="form-container">
      <a-form
        :model="formData"
        :rules="formRules"
        :label-col="{ span: 4 }"
        :wrapper-col="{ span: 16 }"
        @finish="handleSubmit"
      >
        <!-- 账号 -->
        <a-form-item label="账号" name="userAccount" required>
          <a-input
            v-model:value="formData.userAccount"
            placeholder="请输入用户账号"
            :maxlength="20"
          />
        </a-form-item>

        <!-- 密码 -->
        <a-form-item label="密码" name="userPassword" required>
          <a-input-password
            v-model:value="formData.userPassword"
            placeholder="请输入密码"
            :maxlength="20"
          />
        </a-form-item>

        <!-- 确认密码 -->
        <a-form-item label="确认密码" name="confirmPassword" required>
          <a-input-password
            v-model:value="confirmPassword"
            placeholder="请再次输入密码"
            :maxlength="20"
          />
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
            <a-button type="primary" html-type="submit" :loading="loading">
              添加用户
            </a-button>
            <a-button @click="handleCancel">取消</a-button>
          </a-space>
        </a-form-item>
      </a-form>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { addUser } from '@/api/userController.ts'

const router = useRouter()
const loading = ref(false)
const confirmPassword = ref('')

// 表单数据
const formData = reactive({
  userAccount: '',
  userPassword: '',
  userName: '',
  userAvatar: '',
  userProfile: '',
  userRole: 'user'
})

// 确认密码验证器
const validateConfirmPassword = (rule: any, value: string) => {
  if (!value) {
    return Promise.reject('请确认密码')
  }
  if (value !== formData.userPassword) {
    return Promise.reject('两次输入的密码不一致')
  }
  return Promise.resolve()
}

// 表单验证规则
const formRules = {
  userAccount: [
    { required: true, message: '请输入用户账号', trigger: 'blur' },
    { min: 4, max: 20, message: '账号长度在4-20个字符之间', trigger: 'blur' }
  ],
  userPassword: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度在6-20个字符之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ],
  userName: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 20, message: '用户名长度在2-20个字符之间', trigger: 'blur' }
  ],
  userRole: [
    { required: true, message: '请选择用户角色', trigger: 'change' }
  ]
}

// 提交表单
const handleSubmit = async () => {
  loading.value = true
  try {
    const res = await addUser(formData)
    if (res.data.code === 0) {
      message.success('用户添加成功')
      router.push('/admin/userManage')
    } else {
      message.error(res.data.message || '添加用户失败')
    }
  } catch (error) {
    message.error('网络错误，请稍后重试')
  } finally {
    loading.value = false
  }
}

// 取消操作
const handleCancel = () => {
  router.push('/admin/userManage')
}
</script>

<style scoped>
#userAddPage {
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

.form-container {
  max-width: 800px;
  margin: 0 auto;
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