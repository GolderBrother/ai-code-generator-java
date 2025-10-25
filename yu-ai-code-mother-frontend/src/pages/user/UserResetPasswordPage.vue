<template>
  <div class="reset-password-container">
    <div class="reset-password-content">
      <div class="reset-password-left">
        <div class="logo-section">
          <div class="logo">
            <svg width="48" height="48" viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg">
              <rect width="48" height="48" rx="8" fill="white" />
              <path d="M24 12L32 20L24 28L16 20L24 12Z" fill="#1e293b" />
              <circle cx="24" cy="32" r="2" fill="#1e293b" />
            </svg>
          </div>
          <h1 class="system-name">AI Code Generator</h1>
          <p class="system-desc">智能代码生成与管理平台</p>
        </div>

        <div class="feature-list">
          <div class="feature-item">
            <div class="feature-icon">🔒</div>
            <div class="feature-text">
              <h3>安全可靠</h3>
              <p>邮箱验证码双重保护</p>
            </div>
          </div>

          <div class="feature-item">
            <div class="feature-icon">⚡</div>
            <div class="feature-text">
              <h3>快速重置</h3>
              <p>简单几步即可完成密码重置</p>
            </div>
          </div>

          <div class="feature-item">
            <div class="feature-icon">🛡️</div>
            <div class="feature-text">
              <h3>隐私保护</h3>
              <p>密码加密存储，保障账户安全</p>
            </div>
          </div>
        </div>
      </div>

      <div class="reset-password-right">
        <div class="reset-password-form-wrapper">
          <h2 class="form-title">重置密码</h2>
          <p class="form-subtitle">通过邮箱验证码重置您的账户密码</p>

          <a-form
            :model="formState"
            name="resetPassword"
            autocomplete="off"
            @finish="handleSubmit"
            class="reset-password-form"
          >
            <a-form-item
              name="userEmail"
              :rules="[
                { required: true, message: '请输入邮箱' },
                { type: 'email', message: '请输入正确的邮箱格式' },
              ]"
            >
              <a-input
                v-model:value="formState.userEmail"
                placeholder="注册邮箱"
                size="large"
                class="form-input"
              >
                <template #prefix>
                  <MailOutlined class="input-icon" />
                </template>
              </a-input>
            </a-form-item>

            <a-form-item
              name="emailCode"
              :rules="[{ required: true, message: '请输入验证码' }]"
            >
              <div class="code-input-wrapper">
                <a-input
                  v-model:value="formState.emailCode"
                  placeholder="邮箱验证码"
                  size="large"
                  class="form-input code-input"
                >
                  <template #prefix>
                    <SafetyOutlined class="input-icon" />
                  </template>
                </a-input>
                <a-button
                  size="large"
                  :disabled="countdown > 0"
                  :loading="sendingCode"
                  @click="handleSendCode"
                  class="send-code-btn"
                >
                  {{ countdown > 0 ? `${countdown}秒后重试` : '发送验证码' }}
                </a-button>
              </div>
            </a-form-item>

            <a-form-item
              name="newPassword"
              :rules="[
                { required: true, message: '请输入新密码' },
                { min: 8, max: 20, message: '密码长度必须在8-20位之间' },
              ]"
            >
              <a-input-password
                v-model:value="formState.newPassword"
                placeholder="新密码（8-20位）"
                size="large"
                class="form-input"
              >
                <template #prefix>
                  <LockOutlined class="input-icon" />
                </template>
              </a-input-password>
            </a-form-item>

            <a-form-item
              name="checkPassword"
              :rules="[
                { required: true, message: '请确认新密码' },
                { min: 8, max: 20, message: '密码长度必须在8-20位之间' },
                { validator: validateCheckPassword },
              ]"
            >
              <a-input-password
                v-model:value="formState.checkPassword"
                placeholder="确认新密码"
                size="large"
                class="form-input"
              >
                <template #prefix>
                  <SafetyOutlined class="input-icon" />
                </template>
              </a-input-password>
            </a-form-item>

            <a-form-item>
              <a-button
                type="primary"
                html-type="submit"
                size="large"
                :loading="loading"
                class="reset-password-button"
              >
                重置密码
              </a-button>
            </a-form-item>

            <div class="form-footer">
              <span>想起密码了？</span>
              <RouterLink to="/user/login" class="login-link">返回登录</RouterLink>
            </div>
          </a-form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { MailOutlined, LockOutlined, SafetyOutlined } from '@ant-design/icons-vue'
import { sendEmailCode } from '@/api/userController.ts'
import { message } from 'ant-design-vue'
import { reactive, ref } from 'vue'
import request from '@/request'

const router = useRouter()
const loading = ref(false)
const sendingCode = ref(false)
const countdown = ref(0)

const formState = reactive({
  userEmail: '',
  emailCode: '',
  newPassword: '',
  checkPassword: '',
})

/**
 * 验证确认密码
 */
const validateCheckPassword = (rule: unknown, value: string, callback: (error?: Error) => void) => {
  if (value && value !== formState.newPassword) {
    callback(new Error('两次输入密码不一致'))
  } else {
    callback()
  }
}

/**
 * 发送验证码
 */
const handleSendCode = async () => {
  if (!formState.userEmail) {
    message.error('请先输入邮箱')
    return
  }

  // 验证邮箱格式
  const emailRegex = /^[a-zA-Z0-9_-]+@[a-zA-Z0-9_-]+(\.[a-zA-Z0-9_-]+)+$/
  if (!emailRegex.test(formState.userEmail)) {
    message.error('请输入正确的邮箱格式')
    return
  }

  sendingCode.value = true
  try {
    const res = await sendEmailCode({ email: formState.userEmail })
    if (res.data.code === 0) {
      message.success('验证码已发送，请查收邮件')
      // 开始倒计时
      countdown.value = 60
      const timer = setInterval(() => {
        countdown.value--
        if (countdown.value <= 0) {
          clearInterval(timer)
        }
      }, 1000)
    } else {
      message.error('发送失败，' + res.data.message)
    }
  } catch (error) {
    message.error('网络错误，请稍后重试')
  } finally {
    sendingCode.value = false
  }
}

/**
 * 提交表单
 */
const handleSubmit = async () => {
  loading.value = true
  try {
    const res = await request.post('/user/reset-password', formState)
    if (res.data.code === 0) {
      message.success('密码重置成功，请使用新密码登录')
      router.push({
        path: '/user/login',
        replace: true,
      })
    } else {
      message.error('重置失败，' + res.data.message)
    }
  } catch (error) {
    message.error('网络错误，请稍后重试')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.reset-password-container {
  min-height: 100vh;
  background:
    linear-gradient(180deg, #fafdff 0%, #f3f7fa 8%, #e8eef3 20%, #dbe6ee 100%),
    radial-gradient(circle at 20% 80%, rgba(59, 130, 246, 0.08) 0%, transparent 50%),
    radial-gradient(circle at 80% 20%, rgba(139, 92, 246, 0.06) 0%, transparent 50%),
    radial-gradient(circle at 40% 40%, rgba(16, 185, 129, 0.04) 0%, transparent 50%);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.reset-password-content {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 12px;
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.1);
  display: flex;
  max-width: 1000px;
  width: 100%;
  overflow: hidden;
}

.reset-password-left {
  flex: 1;
  background: linear-gradient(135deg, #f97316 0%, #ef4444 100%);
  color: white;
  padding: 60px 40px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.reset-password-right {
  flex: 1;
  padding: 60px 40px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.logo-section {
  text-align: center;
  margin-bottom: 60px;
}

.logo {
  margin-bottom: 20px;
}

.system-name {
  font-size: 28px;
  font-weight: 700;
  margin: 0 0 8px 0;
  color: white;
}

.system-desc {
  font-size: 16px;
  color: rgba(255, 255, 255, 0.8);
  margin: 0;
}

.feature-list {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 16px;
}

.feature-icon {
  font-size: 24px;
  flex-shrink: 0;
}

.feature-text h3 {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 4px 0;
  color: white;
}

.feature-text p {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.8);
  margin: 0;
}

.reset-password-form-wrapper {
  width: 100%;
  max-width: 400px;
}

.form-title {
  font-size: 28px;
  font-weight: 700;
  color: #1f2937;
  margin: 0 0 8px 0;
  text-align: center;
}

.form-subtitle {
  font-size: 16px;
  color: #6b7280;
  margin: 0 0 40px 0;
  text-align: center;
}

.reset-password-form {
  width: 100%;
}

.form-input {
  border-radius: 8px;
  border: 1px solid #d1d5db;
}

.form-input:hover {
  border-color: #1e293b;
}

.input-icon {
  color: #9ca3af;
}

.code-input-wrapper {
  display: flex;
  gap: 8px;
}

.code-input {
  flex: 1;
}

.send-code-btn {
  flex-shrink: 0;
  border-radius: 8px;
  border: 1px solid #d1d5db;
  color: #f97316;
  font-weight: 500;
}

.send-code-btn:hover:not(:disabled) {
  border-color: #f97316;
  color: #f97316;
}

.send-code-btn:disabled {
  color: #9ca3af;
  border-color: #d1d5db;
}

.reset-password-button {
  width: 100%;
  border-radius: 8px;
  height: 48px;
  font-size: 16px;
  font-weight: 500;
  background: linear-gradient(135deg, #f97316 0%, #ef4444 100%);
  border: none;
}

.form-footer {
  text-align: center;
  margin-top: 24px;
  color: #6b7280;
  font-size: 14px;
}

.login-link {
  color: #f97316;
  text-decoration: none;
  font-weight: 500;
  margin-left: 4px;
}

.login-link:hover {
  text-decoration: underline;
}

@media (max-width: 768px) {
  .reset-password-content {
    flex-direction: column;
  }

  .reset-password-left {
    padding: 40px 24px;
  }

  .reset-password-right {
    padding: 40px 24px;
  }

  .code-input-wrapper {
    flex-direction: column;
  }

  .send-code-btn {
    width: 100%;
  }
}

/* 暗黑模式适配 */
html.dark .reset-password-content {
  background: rgba(30, 41, 59, 0.95);
}

html.dark .form-title {
  color: #f1f5f9;
}

html.dark .form-subtitle {
  color: #94a3b8;
}

html.dark .form-input {
  background: #1e293b;
  border-color: #334155;
  color: #f1f5f9;
}

html.dark .form-input:hover {
  border-color: #475569;
}

html.dark .form-footer {
  color: #94a3b8;
}
</style>
