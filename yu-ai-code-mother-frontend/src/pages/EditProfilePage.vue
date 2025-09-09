<template>
  <div class="edit-profile-page">
    <div class="container">
      <!-- 页面头部 -->
      <div class="page-header">
        <div class="header-content">
          <div class="header-left">
            <h1 class="page-title">编辑个人信息</h1>
            <p class="page-subtitle">修改您的个人信息和账户设置</p>
          </div>
          <a-button class="back-button" @click="goBack">
            <template #icon>
              <ArrowLeftOutlined />
            </template>
            返回
          </a-button>
        </div>
      </div>

      <!-- 用户信息卡片 -->
      <div class="user-profile-card">
        <div class="profile-avatar">
          <a-avatar :size="80" :src="userInfo.userAvatar" class="avatar">
            {{ userInfo.userName?.charAt(0)?.toUpperCase() || 'U' }}
          </a-avatar>
        </div>
        <div class="profile-info">
          <h2 class="username">{{ userInfo.userName || '未设置用户名' }}</h2>
          <p class="user-account">@{{ userInfo.userAccount || 'user' }}</p>
          <div class="status-tags">
            <a-tag color="gold" class="status-tag">
              <template #icon>
                <DollarOutlined />
              </template>
              积分 {{ userInfo.points || 0 }}
            </a-tag>
            <a-tag color="blue" class="status-tag">
              <template #icon>
                <CalendarOutlined />
              </template>
              已加入 {{ getJoinDays() }}天
            </a-tag>
            <a-tag :color="userInfo.email ? 'green' : 'orange'" class="status-tag">
              <template #icon>
                <MailOutlined />
              </template>
              邮箱 {{ userInfo.email ? '已绑定' : '未绑定' }}
            </a-tag>
          </div>
        </div>
      </div>

      <!-- 基本信息 -->
      <div class="info-section">
        <div class="section-header">
          <FileTextOutlined class="section-icon" />
          <h3 class="section-title">基本信息</h3>
        </div>
        <div class="section-content">
          <a-form
            :model="editForm"
            :rules="rules"
            @finish="handleSaveProfile"
            layout="vertical"
            class="profile-form"
          >
            <a-form-item label="* 用户名" name="userName">
              <a-input v-model:value="editForm.userName" placeholder="请输入用户名" />
            </a-form-item>
            <div class="form-actions">
              <a-button type="primary" html-type="submit" :loading="saveLoading" class="save-button">
                <template #icon>
                  <SaveOutlined />
                </template>
                保存修改
              </a-button>
              <a-button @click="resetForm" class="reset-button">
                <template #icon>
                  <ReloadOutlined />
                </template>
                重置
              </a-button>
            </div>
          </a-form>
        </div>
      </div>

      <!-- 邮箱管理 -->
      <div class="info-section">
        <div class="section-header">
          <MailOutlined class="section-icon" />
          <h3 class="section-title">邮箱管理</h3>
        </div>
        <div class="section-content">
          <div class="email-status">
            <div class="email-info">
              <MailOutlined class="email-icon" />
              <span class="email-text">{{ userInfo.email || '暂未绑定邮箱' }}</span>
              <a-tag :color="userInfo.email ? 'green' : 'orange'" class="email-tag">
                {{ userInfo.email ? '已绑定' : '未绑定' }}
              </a-tag>
            </div>
            <a-button type="primary" class="bind-email-button" @click="bindEmail">
              <template #icon>
                <CheckOutlined />
              </template>
              {{ userInfo.email ? '更换邮箱' : '绑定邮箱' }}
            </a-button>
          </div>
        </div>
      </div>

      <!-- 安全设置 -->
      <div class="info-section">
        <div class="section-header">
          <LockOutlined class="section-icon" />
          <h3 class="section-title">安全设置</h3>
        </div>
        <div class="section-content">
          <div class="security-item">
            <div class="security-info">
              <div class="security-label">登录密码</div>
              <div class="security-desc">用于登录账户的密码</div>
            </div>
            <a-button danger class="change-password-button" @click="changePassword">
              <template #icon>
                <SearchOutlined />
              </template>
              修改密码
            </a-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 邮箱绑定模态框 -->
    <a-modal
      v-model:open="emailModalVisible"
      title="绑定邮箱"
      :width="500"
      @ok="confirmBindEmail"
      @cancel="cancelBindEmail"
      :confirm-loading="emailLoading"
      ok-text="确认"
      cancel-text="取消"
    >
      <a-form layout="vertical">
        <a-form-item label="邮箱地址" required>
          <a-input
            v-model:value="emailForm.email"
            placeholder="请输入邮箱"
            type="email"
          >
            <template #prefix>
              <MailOutlined style="color: #bfbfbf" />
            </template>
          </a-input>
        </a-form-item>
        <a-form-item label="验证码" required>
          <div class="verification-code-input">
            <a-input
              v-model:value="emailForm.verificationCode"
              placeholder="请输入验证码"
              style="flex: 1; margin-right: 12px;"
            >
              <template #prefix>
                <KeyOutlined style="color: #bfbfbf" />
              </template>
            </a-input>
            <a-button
              type="primary"
              :loading="codeLoading"
              :disabled="countdown > 0"
              @click="sendVerificationCode"
            >
              {{ countdown > 0 ? `${countdown}s后重发` : '发送验证码' }}
            </a-button>
          </div>
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 修改密码模态框 -->
    <a-modal
      v-model:open="passwordModalVisible"
      title="修改密码"
      :width="500"
      @ok="confirmChangePassword"
      @cancel="cancelChangePassword"
      :confirm-loading="passwordLoading"
      ok-text="确认"
      cancel-text="取消"
    >
      <a-form layout="vertical">
        <a-form-item label="新密码" required>
          <a-input-password
            v-model:value="passwordForm.newPassword"
            placeholder="请输入新密码"
          />
        </a-form-item>
        <a-form-item label="确认密码" required>
          <a-input-password
            v-model:value="passwordForm.confirmPassword"
            placeholder="请再次输入新密码"
          />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onActivated } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { useLoginUserStore } from '@/stores/loginUser'
import { getLoginUser, userUpdateMy, sendEmailCode, bindUserEmail, changeUserPassword } from '@/api/userController'
import {
  ArrowLeftOutlined,
  DollarOutlined,
  CalendarOutlined,
  MailOutlined,
  FileTextOutlined,
  SaveOutlined,
  ReloadOutlined,
  CheckOutlined,
  LockOutlined,
  SearchOutlined,
  KeyOutlined
} from '@ant-design/icons-vue'

const router = useRouter()
const loginUserStore = useLoginUserStore()

// 用户信息
const userInfo = reactive({
  userName: '',
  userAccount: '',
  points: 0,
  email: '',
  userAvatar: '',
  userProfile: '',
  joinDate: new Date()
})

// 编辑表单
const editForm = reactive({
  userName: '',
  userProfile: '',
  userAvatar: '',
})

const saveLoading = ref(false)

// 计算加入天数
const getJoinDays = () => {
  const now = new Date()
  const joinDate = new Date(userInfo.joinDate)
  const diffTime = Math.abs(now.getTime() - joinDate.getTime())
  const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24))
  return diffDays
}

// 表单验证规则
const rules = {
  userName: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
}

// 返回上一页
const goBack = () => {
  router.back()
}

// 保存个人信息
const handleSaveProfile = async () => {
  saveLoading.value = true
  try {
    // 调用真实的API
    const response = await userUpdateMy({
      userName: editForm.userName,
      userProfile: editForm.userProfile,
      userAvatar: editForm.userAvatar
    })

    if (response.data.code === 0) {
      message.success('个人信息更新成功！')

      // 重新加载用户数据以获取最新信息
      await loadUserData()
    } else {
      message.error('更新失败：' + response.data.message)
    }
  } catch (error) {
    console.error('更新个人信息失败:', error)
    message.error('更新失败，请重试')
  } finally {
    saveLoading.value = false
  }
}

// 重置表单
const resetForm = () => {
  editForm.userName = userInfo.userName
  editForm.userProfile = userInfo.userProfile
  editForm.userAvatar = userInfo.userAvatar
  message.info('表单已重置')
}

// 邮箱绑定相关状态
const emailModalVisible = ref(false)
const emailForm = reactive({
  email: '',
  verificationCode: ''
})
const emailLoading = ref(false)
const codeLoading = ref(false)
const countdown = ref(0)

// 绑定邮箱
const bindEmail = () => {
  emailForm.email = userInfo.email || ''
  emailModalVisible.value = true
}

// 发送验证码
const sendVerificationCode = async () => {
  if (!emailForm.email) {
    message.error('请输入邮箱地址')
    return
  }

  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  if (!emailRegex.test(emailForm.email)) {
    message.error('请输入有效的邮箱地址')
    return
  }

  codeLoading.value = true
  try {
    // 调用发送验证码的API
    const response = await sendEmailCode({ email: emailForm.email })

    if (response.data.code === 0) {
      message.success('验证码已发送到您的邮箱')
      startCountdown()
    } else {
      message.error('发送验证码失败：' + response.data.message)
    }
  } catch (error) {
    console.error('发送验证码失败:', error)
    message.error('发送验证码失败，请重试')
  } finally {
    codeLoading.value = false
  }
}

// 开始倒计时
const startCountdown = () => {
  countdown.value = 60
  const timer = setInterval(() => {
    countdown.value--
    if (countdown.value <= 0) {
      clearInterval(timer)
    }
  }, 1000)
}

// 确认绑定邮箱
const confirmBindEmail = async () => {
  if (!emailForm.email || !emailForm.verificationCode) {
    message.error('请填写完整信息')
    return
  }

  emailLoading.value = true
  try {
    // 调用绑定邮箱的API
    const response = await bindUserEmail({ email: emailForm.email, code: emailForm.verificationCode })

    if (response.data.code === 0) {
      message.success('邮箱绑定成功！')
      emailModalVisible.value = false

      // 重置表单
      emailForm.email = ''
      emailForm.verificationCode = ''

      // 重新加载用户数据以获取最新信息
      await loadUserData()
    } else {
      message.error('绑定失败：' + response.data.message)
    }
  } catch (error) {
    console.error('绑定邮箱失败:', error)
    message.error('绑定失败，请检查验证码是否正确')
  } finally {
    emailLoading.value = false
  }
}

// 取消绑定邮箱
const cancelBindEmail = () => {
  emailModalVisible.value = false
  emailForm.email = ''
  emailForm.verificationCode = ''
  countdown.value = 0
}

// 修改密码相关状态
const passwordModalVisible = ref(false)
const passwordForm = reactive({
  newPassword: '',
  confirmPassword: ''
})
const passwordLoading = ref(false)

// 修改密码
const changePassword = () => {
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  passwordModalVisible.value = true
}

// 确认修改密码
const confirmChangePassword = async () => {
  if (!passwordForm.newPassword || !passwordForm.confirmPassword) {
    message.error('请填写完整信息')
    return
  }

  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    message.error('两次输入的新密码不一致')
    return
  }

  if (passwordForm.newPassword.length < 6) {
    message.error('新密码长度不能少于6位')
    return
  }

  passwordLoading.value = true
  try {
    // 调用修改密码的API
    const response = await changeUserPassword({
      newPassword: passwordForm.newPassword
    })

    if (response.data.code === 0) {
      message.success('密码修改成功！')
      passwordModalVisible.value = false

      // 重置表单
      passwordForm.newPassword = ''
      passwordForm.confirmPassword = ''
    } else {
      message.error('密码修改失败：' + response.data.message)
    }
  } catch (error) {
    console.error('修改密码失败:', error)
    message.error('密码修改失败，请重试')
  } finally {
    passwordLoading.value = false
  }
}

// 取消修改密码
const cancelChangePassword = () => {
  passwordModalVisible.value = false
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
}

// 页面加载时初始化数据
onMounted(async () => {
  await loadUserData()
})

// 页面激活时重新加载数据（从其他页面返回时）
onActivated(async () => {
  await loadUserData()
})

// 加载用户数据
const loadUserData = async () => {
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
      userInfo.userProfile = userData.userProfile || ''
      userInfo.userAvatar = userData.userAvatar || ''
      userInfo.joinDate = userData.createTime ? new Date(userData.createTime) : new Date('2024-09-05')

      // 初始化编辑表单
      editForm.userName = userInfo.userName
      editForm.userProfile = userInfo.userProfile
      editForm.userAvatar = userInfo.userAvatar

      // 更新store中的用户信息
      loginUserStore.setLoginUser({
        ...loginUserStore.loginUser,
        userName: userInfo.userName,
        userAccount: userInfo.userAccount,
        points: userInfo.points,
        email: userInfo.email,
        userProfile: userInfo.userProfile,
        userAvatar: userInfo.userAvatar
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
      userInfo.userProfile = storeUser.userProfile || ''
      userInfo.userAvatar = storeUser.userAvatar || ''
      userInfo.joinDate = storeUser.createTime ? new Date(storeUser.createTime) : new Date('2024-09-05')

      // 初始化编辑表单
      editForm.userName = userInfo.userName
      editForm.userProfile = userInfo.userProfile
      editForm.userAvatar = userInfo.userAvatar
    }
  }
}
</script>

<style scoped>
.edit-profile-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 30%, #a855f7 60%, #c084fc 100%);
  padding: 20px 0;
}

.container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

/* 页面头部 */
.page-header {
  margin-bottom: 30px;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.header-left {
  flex: 1;
}

.page-title {
  font-size: 28px;
  font-weight: 600;
  color: #ffffff;
  margin: 0 0 6px 0;
  letter-spacing: -0.5px;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.page-subtitle {
  font-size: 15px;
  color: rgba(255, 255, 255, 0.8);
  margin: 0;
  font-weight: 400;
  line-height: 1.4;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.1);
}

.back-button {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  border-radius: 8px;
  font-weight: 500;
}

/* 用户信息卡片 */
.user-profile-card {
  background: white;
  border-radius: 16px;
  padding: 30px;
  margin-bottom: 30px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  display: flex;
  align-items: center;
  gap: 30px;
}

.profile-avatar {
  flex-shrink: 0;
}

.avatar {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  font-size: 32px;
  font-weight: 700;
  color: white;
}

.profile-info {
  flex: 1;
}

.username {
  font-size: 22px;
  font-weight: 600;
  color: #2d3748;
  margin: 0 0 6px 0;
  letter-spacing: -0.3px;
}

.user-account {
  font-size: 15px;
  color: #718096;
  margin: 0 0 20px 0;
  font-weight: 400;
}

.status-tags {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.status-tag {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 20px;
  font-weight: 500;
}

/* 信息区块 */
.info-section {
  background: white;
  border-radius: 16px;
  margin-bottom: 30px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 20px 30px;
  border-bottom: 1px solid #e2e8f0;
  background: #f8fafc;
}

.section-icon {
  font-size: 18px;
  color: #667eea;
}

.section-title {
  font-size: 17px;
  font-weight: 500;
  color: #2d3748;
  margin: 0;
  letter-spacing: -0.2px;
}

.section-content {
  padding: 30px;
}

/* 表单样式 */
.profile-form {
  max-width: 500px;
}

.profile-form .ant-form-item-label > label {
  font-weight: 500;
  color: #2d3748;
  font-size: 14px;
  letter-spacing: -0.2px;
}

.profile-form .ant-input {
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  padding: 10px 12px;
  font-size: 14px;
}

.profile-form .ant-input:focus {
  border-color: #667eea;
  box-shadow: 0 0 0 2px rgba(102, 126, 234, 0.1);
}

.form-actions {
  display: flex;
  gap: 12px;
  margin-top: 20px;
}

.save-button {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 20px;
  border-radius: 8px;
  font-weight: 500;
}

.reset-button {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 20px;
  border-radius: 8px;
  font-weight: 500;
}

/* 邮箱管理 */
.email-status {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  background: #f8fafc;
  border-radius: 12px;
  border: 1px solid #e2e8f0;
}

.email-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.email-icon {
  font-size: 18px;
  color: #718096;
}

.email-text {
  font-size: 16px;
  color: #1a202c;
  font-weight: 500;
}

.email-tag {
  margin-left: 8px;
}

.bind-email-button {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  border-radius: 8px;
  font-weight: 500;
}

/* 安全设置 */
.security-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  background: #f8fafc;
  border-radius: 12px;
  border: 1px solid #e2e8f0;
}

.security-info {
  flex: 1;
}

.security-label {
  font-size: 16px;
  font-weight: 600;
  color: #1a202c;
  margin-bottom: 4px;
}

.security-desc {
  font-size: 14px;
  color: #718096;
}

.change-password-button {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  border-radius: 8px;
  font-weight: 500;
}

/* 响应式设计 */
@media (max-width: 768px) {

  .container {
    padding: 0 16px;
  }

  .page-title {
    font-size: 24px;
  }

  .header-content {
    flex-direction: column;
    gap: 16px;
    align-items: flex-start;
  }

  .user-profile-card {
    flex-direction: column;
    text-align: center;
    gap: 20px;
    padding: 20px;
  }

  .status-tags {
    justify-content: center;
    flex-wrap: wrap;
  }

  .email-status,
  .security-item {
    flex-direction: column;
    gap: 16px;
    text-align: center;
  }

  .form-actions {
    flex-direction: column;
  }

  .section-content {
    padding: 20px;
  }
}

@media (max-width: 480px) {

  .container {
    padding: 0 12px;
  }

  .page-title {
    font-size: 20px;
  }

  .user-profile-card {
    padding: 16px;
  }

  .section-content {
    padding: 16px;
  }
}

/* 验证码输入框样式 */
.verification-code-input {
  display: flex;
  align-items: center;
}
</style>
