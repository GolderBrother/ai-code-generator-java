<template>
  <a-layout-header class="header" :class="{ 'scroll': isSticky }">
    <div class="header-container">
      <a-row :wrap="false">
        <!-- 左侧：Logo和标题 -->
        <a-col flex="200px">
          <RouterLink to="/">
            <div class="header-left">
              <img class="logo" src="@/assets/aiAvatar.png" alt="JAgent" />
              <h1 class="site-title">JAgent</h1>
            </div>
          </RouterLink>
        </a-col>
        <!-- 中间：导航菜单 -->
        <a-col flex="auto">
          <a-menu
            v-model:selectedKeys="selectedKeys"
            mode="horizontal"
            :items="menuItems"
            @click="handleMenuClick"
          />
        </a-col>
        <!-- 右侧：用户操作区域 -->
        <a-col>
          <div class="user-login-status">
            <a-dropdown placement="bottomRight">
              <a-button type="text" class="theme-btn" title="主题">
                ✨
              </a-button>
              <template #overlay>
                <a-menu @click="({ key }) => onThemeChange(key as ThemeMode)">
                  <a-menu-item key="system">
                    <span>跟随系统</span>
                    <span v-if="themeStore.mode==='system'" class="dot"></span>
                  </a-menu-item>
                  <a-menu-item key="light">
                    <span>浅色主题</span>
                    <span v-if="themeStore.mode==='light'" class="dot"></span>
                  </a-menu-item>
                  <a-menu-item key="dark">
                    <span>暗黑主题</span>
                    <span v-if="themeStore.mode==='dark'" class="dot"></span>
                  </a-menu-item>
                </a-menu>
              </template>
            </a-dropdown>
            <div v-if="loginUserStore.loginUser.id">
              <a-dropdown>
                <a-space>
                  <a-avatar :src="loginUserStore.loginUser.userAvatar">
                    {{ loginUserStore.loginUser.userName?.charAt(0) || 'U' }}
                  </a-avatar>
                  {{ loginUserStore.loginUser.userName ?? '无名' }}
                </a-space>
                <template #overlay>
                  <a-menu>
                    <a-menu-item @click="goToPersonalCenter">
                      <UserOutlined />
                      个人中心
                    </a-menu-item>
                    <a-menu-item @click="doLogout">
                      <LogoutOutlined />
                      退出登录
                    </a-menu-item>
                  </a-menu>
                </template>
              </a-dropdown>
            </div>
            <div v-else>
              <a-button type="primary" href="/user/login">登录</a-button>
            </div>
          </div>
        </a-col>
      </a-row>
    </div>
  </a-layout-header>
</template>

<script setup lang="ts">
import { computed, h, ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { type MenuProps, message } from 'ant-design-vue'
import { useLoginUserStore } from '@/stores/loginUser.ts'
import { userLogout } from '@/api/userController.ts'
import { useThemeStore, type ThemeMode } from '@/stores/theme'
import {
  LogoutOutlined,
  HomeOutlined,
  RocketOutlined,
  InfoCircleOutlined,
  UserOutlined,
  AppstoreOutlined,
  TeamOutlined,
} from '@ant-design/icons-vue'

const loginUserStore = useLoginUserStore()
const themeStore = useThemeStore()
const themeMode = ref<ThemeMode>(themeStore.mode)
const onThemeChange = (val: ThemeMode) => {
  themeStore.setMode(val)
}
const router = useRouter()
// 当前选中菜单
const selectedKeys = ref<string[]>(['/'])
// 吸顶状态
const isSticky = ref(false)

// 监听路由变化，更新当前选中菜单
router.afterEach((to) => {
  selectedKeys.value = [to.path]
})

// 滚动监听
const handleScroll = () => {
  const scrollTop = window.scrollY || document.documentElement.scrollTop
  isSticky.value = scrollTop > 50
}

onMounted(() => {
  // 立即检查一次滚动位置
  handleScroll()

  // 添加滚动监听
  window.addEventListener('scroll', handleScroll)
})

onUnmounted(() => {
  window.removeEventListener('scroll', handleScroll)
})

// 菜单配置项
const originItems = [
  {
    key: '/',
    icon: () => h(HomeOutlined),
    label: '主页',
    title: '主页',
  },
  {
    key: '/quick-start',
    icon: () => h(RocketOutlined),
    label: '快速上手',
    title: '快速上手',
  },
  // 管理员菜单
  {
    key: '/admin/userManage',
    icon: () => h(TeamOutlined),
    label: '用户管理',
    title: '用户管理',
  },
  {
    key: '/admin/appManage',
    icon: () => h(AppstoreOutlined),
    label: '应用管理',
    title: '应用管理',
  },
  {
    key: '/about',
    icon: () => h(InfoCircleOutlined),
    label: '关于我们',
    title: '关于我们',
  },
]

// 过滤菜单项
const filterMenus = (menus = [] as MenuProps['items']) => {
  return menus?.filter((menu) => {
    const menuKey = menu?.key as string
    if (menuKey?.startsWith('/admin')) {
      const loginUser = loginUserStore.loginUser
      if (!loginUser || loginUser.userRole !== 'admin') {
        return false
      }
    }
    return true
  })
}

// 展示在菜单的路由数组
const menuItems = computed<MenuProps['items']>(() => filterMenus(originItems))

// 处理菜单点击
const handleMenuClick: MenuProps['onClick'] = (e) => {
  const key = e.key as string
  selectedKeys.value = [key]
  // 跳转到对应页面
  if (key.startsWith('/')) {
    router.push(key)
  }
}

// 跳转到个人中心
const goToPersonalCenter = () => {
  router.push('/personal')
}

// 退出登录
const doLogout = async () => {
  const res = await userLogout()
  if (res.data.code === 0) {
    loginUserStore.setLoginUser({
      userName: '未登录',
    })
    message.success('退出登录成功')
    await router.push('/user/login')
  } else {
    message.error('退出登录失败，' + res.data.message)
  }
}
</script>

<style scoped>
.header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 1000;
  background: rgba(255, 255, 255, 0.95) !important;
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  border-bottom: 1px solid #e2e8f0;
  padding: 0 !important;
  height: 64px !important;
  line-height: 64px !important;
  transition: all 0.3s ease;
}

.header-container {
  /* max-width: 1200px; */
  margin: 0 auto;
  padding: 0 20px;
  height: 100%;
}

.scroll {
  background: rgba(255, 255, 255, 0.98) !important;
  backdrop-filter: blur(25px) !important;
  -webkit-backdrop-filter: blur(25px) !important;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15) !important;
  border-bottom: 1px solid #cbd5e1 !important;
  transform: translateY(0) !important;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.logo {
  height: 48px;
  width: 48px;
  transition: transform 0.3s ease;
}

.scroll .logo {
  transform: scale(0.9);
}

.site-title {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: #1e293b;
  letter-spacing: -0.5px;
  transition: font-size 0.3s ease;
}

.scroll .site-title {
  font-size: 18px;
}

.ant-menu-horizontal {
  border-bottom: none !important;
}

.ant-menu-horizontal .ant-menu-item {
  color: #1e293b !important;
  font-weight: 500;
}

.ant-menu-horizontal .ant-menu-item:hover {
  color: #1e293b !important;
}

.ant-menu-horizontal .ant-menu-item-selected {
  color: #1e293b !important;
  border-bottom-color: #1e293b !important;
}

.user-login-status {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #1e293b;
  font-weight: 500;
}

.theme-btn {
  font-size: 18px;
  border: none;
  background: transparent;
  transition: transform 0.2s ease;
}
.theme-btn:hover {
  transform: scale(1.2) rotate(15deg);
}

.dot {
  display: inline-block;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background-color: #4285f4;
  margin-left: 8px;
}

/* 覆盖Ant Design默认样式 */
:deep(.ant-layout-header) {
  background: transparent !important;
  padding: 0 !important;
  height: 64px !important;
  line-height: 64px !important;
}

:deep(.ant-row) {
  height: 100%;
}

:deep(.ant-col) {
  height: 100%;
  display: flex;
  align-items: center;
}

:deep(.ant-menu) {
  background: transparent !important;
  border-bottom: none !important;
}

:deep(.ant-menu-horizontal) {
  background: transparent !important;
  border-bottom: none !important;
  line-height: 64px !important;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .header {
    padding: 0 16px !important;
    height: 56px !important;
    line-height: 56px !important;
  }

  :deep(.ant-layout-header) {
    height: 56px !important;
    line-height: 56px !important;
  }

  :deep(.ant-menu-horizontal) {
    line-height: 56px !important;
  }

  .site-title {
    font-size: 16px;
  }

  .scroll .site-title {
    font-size: 14px;
  }

  .logo {
    height: 36px;
    width: 36px;
  }

  .scroll .logo {
    transform: scale(0.8);
  }

  .ant-menu-horizontal {
    font-size: 14px;
  }

  .user-login-status {
    gap: 8px;
  }
}

@media (max-width: 480px) {
  .header {
    padding: 0 12px !important;
    height: 52px !important;
    line-height: 52px !important;
  }

  :deep(.ant-layout-header) {
    height: 52px !important;
    line-height: 52px !important;
  }

  :deep(.ant-menu-horizontal) {
    line-height: 52px !important;
  }

  .site-title {
    font-size: 14px;
  }

  .logo {
    height: 32px;
    width: 32px;
  }

  .ant-menu-horizontal {
    font-size: 12px;
  }

  .user-login-status {
    gap: 6px;
  }
}
</style>
