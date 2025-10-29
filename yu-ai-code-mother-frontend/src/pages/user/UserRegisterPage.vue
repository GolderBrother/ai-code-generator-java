<template>
  <div class="register-container">
    <div class="register-content">
      <div class="register-left">
        <div class="logo-section">
          <div class="logo">
            <svg width="48" height="48" viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.svg/2000/svg">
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
            <div class="feature-icon">🤖</div>
            <div class="feature-text">
              <h3>AI驱动</h3>
              <p>基于人工智能的代码生成技术</p>
            </div>
          </div>

          <div class="feature-item">
            <div class="feature-icon">⚡</div>
            <div class="feature-text">
              <h3>高效开发</h3>
              <p>大幅提升开发效率，减少重复工作</p>
            </div>
          </div>

          <div class="feature-item">
            <div class="feature-icon">🌐</div>
            <div class="feature-text">
              <h3>跨平台支持</h3>
              <p>支持多种编程语言和框架</p>
            </div>
          </div>
        </div>
      </div>

      <div class="register-right">
        <div class="register-form-wrapper">
          <h2 class="form-title">创建账号</h2>
          <p class="form-subtitle">注册新的管理账号</p>

          <!-- 注册方式切换 -->
          <div class="register-type-tabs">
            <div
              :class="['tab-item', { active: registerType === 'account' }]"
              @click="registerType = 'account'"
            >
              账号注册
            </div>
            <div
              :class="['tab-item', { active: registerType === 'email' }]"
              @click="registerType = 'email'"
            >
              邮箱注册
            </div>
          </div>

          <a-form
            :model="formState"
            name="register"
            autocomplete="off"
            @finish="handleSubmit"
            class="register-form"
          >
            <!-- 账号注册 -->
            <template v-if="registerType === 'account'">
              <a-form-item
                name="userAccount"
                :rules="[{ required: true, message: '请输入账号' }]"
              >
                <a-input
                  v-model:value="formState.userAccount"
                  placeholder="请输入账号"
                  size="large"
                  class="form-input"
                >
                  <template #prefix>
                    <UserOutlined class="input-icon" />
                  </template>
                </a-input>
              </a-form-item>
            </template>

            <!-- 邮箱注册 -->
            <template v-else>
              <a-form-item
                name="email"
                :rules="[
                  { required: true, message: '请输入邮箱' },
                  { type: 'email', message: '请输入正确的邮箱格式' },
                ]"
              >
                <a-input
                  v-model:value="formState.email"
                  placeholder="请输入邮箱"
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
                    placeholder="请输入验证码"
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
            </template>

            <a-form-item
              name="userPassword"
              :rules="[
                { required: true, message: '请输入密码' },
                { min: 8, message: '密码长度不能小于8位' },
              ]"
            >
              <a-input-password
                v-model:value="formState.userPassword"
                placeholder="请输入密码"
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
                { required: true, message: '请确认密码' },
                { min: 8, message: '密码长度不能小于8位' },
                { validator: validateCheckPassword },
              ]"
            >
              <a-input-password
                v-model:value="formState.checkPassword"
                placeholder="请确认密码"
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
                class="register-button"
              >
                注册
              </a-button>
            </a-form-item>

            <div class="form-footer">
              <span>已有账号？</span>
              <RouterLink to="/user/login" class="login-link">立即登录</RouterLink>
            </div>
          </a-form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { UserOutlined, LockOutlined, SafetyOutlined, MailOutlined } from '@ant-design/icons-vue'
import { userRegister, sendEmailCode } from '@/api/userController.ts'
import { message } from 'ant-design-vue'
import { reactive, ref } from 'vue'

const router = useRouter()
const loading = ref(false)
const sendingCode = ref(false)
const countdown = ref(0)
const registerType = ref<'account' | 'email'>('account')

const formState = reactive<API.UserRegisterRequest>({
  userAccount: '',
  userPassword: '',
  checkPassword: '',
  email: '',
  emailCode: '',
})

/**
 * 验证确认密码
 * @param rule
 * @param value
 * @param callback
 */
const validateCheckPassword = (rule: unknown, value: string, callback: (error?: Error) => void) => {
  if (value && value !== formState.userPassword) {
    callback(new Error('两次输入密码不一致'))
  } else {
    callback()
  }
}

/**
 * 发送验证码
 */
const handleSendCode = async () => {
  if (!formState.email) {
    message.error('请先输入邮箱')
    return
  }

  // 验证邮箱格式
  const emailRegex = /^[a-zA-Z0-9_-]+@[a-zA-Z0-9_-]+(\.[a-zA-Z0-9_-]+)+$/
  if (!emailRegex.test(formState.email)) {
    message.error('请输入正确的邮箱格式')
    return
  }

  sendingCode.value = true
  try {
    const res = await sendEmailCode({ email: formState.email })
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
 * @param values
 */
const handleSubmit = async (values: API.UserRegisterRequest) => {
  loading.value = true
  try {
    const res = await userRegister(values)
    // 注册成功，跳转到登录页面
    if (res.data.code === 0) {
      message.success('注册成功')
      router.push({
        path: '/user/login',
        replace: true,
      })
    } else {
      message.error('注册失败，' + res.data.message)
    }
  } catch (error) {
    message.error('网络错误，请稍后重试')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-container {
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

.register-content {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 12px;
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.1);
  display: flex;
  max-width: 1000px;
  width: 100%;
  overflow: hidden;
}

.register-left {
  flex: 1;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  color: white;
  padding: 60px 40px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.register-right {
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

.register-form-wrapper {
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

.register-form {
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

.register-button {
  width: 100%;
  border-radius: 8px;
  height: 48px;
  font-size: 16px;
  font-weight: 500;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  border: none;
}

.form-footer {
  text-align: center;
  margin-top: 24px;
  color: #6b7280;
  font-size: 14px;
}

.login-link {
  color: #6366f1;
  text-decoration: none;
  font-weight: 500;
  margin-left: 4px;
}

.login-link:hover {
  text-decoration: underline;
}

.register-type-tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 32px;
  background: #f3f4f6;
  padding: 4px;
  border-radius: 8px;
}

.tab-item {
  flex: 1;
  text-align: center;
  padding: 10px 16px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  color: #6b7280;
  transition: all 0.3s;
}

.tab-item:hover {
  color: #1f2937;
}

.tab-item.active {
  background: white;
  color: #6366f1;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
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
  color: #6366f1;
  font-weight: 500;
}

.send-code-btn:hover:not(:disabled) {
  border-color: #6366f1;
  color: #6366f1;
}

.send-code-btn:disabled {
  color: #9ca3af;
  border-color: #d1d5db;
}

@media (max-width: 768px) {
  .register-content {
    flex-direction: column;
  }

  .register-left {
    padding: 40px 24px;
  }

  .register-right {
    padding: 40px 24px;
  }

  .code-input-wrapper {
    flex-direction: column;
  }

  .send-code-btn {
    width: 100%;
  }
}
</style>
