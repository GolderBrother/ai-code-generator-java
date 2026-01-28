<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import { useLoginUserStore } from '@/stores/loginUser'
import { userLogout } from '@/api/userController'
import { useThemeStore, type ThemeMode } from '@/stores/theme'
import {
  HomeOutlined,
  RocketOutlined,
  InfoCircleOutlined,
  UserOutlined,
  LogoutOutlined,
  BgColorsOutlined,
  DesktopOutlined,
  CodeOutlined,
  WalletOutlined,
  GiftOutlined,
  TeamOutlined,
  DownOutlined
} from '@ant-design/icons-vue'

const router = useRouter()
const route = useRoute()
const loginUserStore = useLoginUserStore()
const themeStore = useThemeStore()

// Scroll state
const isScrolled = ref(false)
const isMobileMenuOpen = ref(false)

// Handle scroll
const handleScroll = () => {
  isScrolled.value = window.scrollY > 20
}

onMounted(() => {
  window.addEventListener('scroll', handleScroll, { passive: true })
  handleScroll()
})

onUnmounted(() => {
  window.removeEventListener('scroll', handleScroll)
})

// Theme toggle
const toggleTheme = () => {
  const modes: ThemeMode[] = ['light', 'dark', 'system']
  const currentIndex = modes.indexOf(themeStore.mode)
  const nextMode = modes[(currentIndex + 1) % modes.length]
  themeStore.setMode(nextMode)
}

const themeIcon = computed(() => {
  switch (themeStore.mode) {
    case 'dark': return BgColorsOutlined
    case 'light': return BgColorsOutlined
    default: return DesktopOutlined
  }
})

// Navigation items
const navItems = computed(() => [
  { key: '/', label: '首页', icon: HomeOutlined },
  { key: '/quick-start', label: '快速上手', icon: RocketOutlined },
  { key: '/about', label: '关于', icon: InfoCircleOutlined },
])

const isActive = (path: string) => route.path === path

// User dropdown items
const userMenuItems = computed(() => {
  const items = [
    { key: 'profile', label: '个人中心', icon: UserOutlined, action: () => router.push('/personal') },
    { key: 'points', label: '积分明细', icon: WalletOutlined, action: () => router.push('/points/detail') },
    { key: 'signin', label: '每日签到', icon: GiftOutlined, action: () => router.push('/points/sign-in') },
    { key: 'invite', label: '邀请好友', icon: TeamOutlined, action: () => router.push('/points/invite') },
  ]
  
  // Add admin items if user is admin
  if (loginUserStore.loginUser.userRole === 'admin') {
    items.push(
      { key: 'divider', divider: true },
      { key: 'admin-users', label: '用户管理', icon: TeamOutlined, action: () => router.push('/admin/userManage') },
      { key: 'admin-apps', label: '应用管理', icon: CodeOutlined, action: () => router.push('/admin/appManage') }
    )
  }
  
  items.push(
    { key: 'divider2', divider: true },
    { key: 'logout', label: '退出登录', icon: LogoutOutlined, action: doLogout }
  )
  
  return items
})

const doLogout = async () => {
  const res = await userLogout()
  if (res.data.code === 0) {
    loginUserStore.setLoginUser({ userName: '未登录' })
    message.success('退出登录成功')
    router.push('/user/login')
  } else {
    message.error('退出登录失败')
  }
}
</script>

<template>
  <header class="modern-header" :class="{ 'scrolled': isScrolled }">
    <div class="header-container">
      <!-- Logo -->
      <RouterLink to="/" class="logo-link">
        <div class="logo">
          <div class="logo-icon">
            <CodeOutlined />
          </div>
          <span class="logo-text">Idea</span>
        </div>
      </RouterLink>

      <!-- Desktop Navigation -->
      <nav class="desktop-nav">
        <RouterLink
          v-for="item in navItems"
          :key="item.key"
          :to="item.key"
          class="nav-link"
          :class="{ 'active': isActive(item.key) }"
        >
          <component :is="item.icon" class="nav-icon" />
          <span>{{ item.label }}</span>
        </RouterLink>
      </nav>

      <!-- Right Actions -->
      <div class="header-actions">
        <!-- Theme Toggle -->
        <button class="icon-btn" @click="toggleTheme" :title="`当前主题: ${themeStore.mode}`">
          <component :is="themeIcon" />
        </button>

        <!-- User Menu -->
        <div v-if="loginUserStore.loginUser.id" class="user-menu">
          <a-dropdown placement="bottomRight" :trigger="['click']">
            <button class="user-btn">
              <a-avatar 
                :src="loginUserStore.loginUser.userAvatar" 
                :size="32"
                class="user-avatar"
              >
                {{ loginUserStore.loginUser.userName?.charAt(0) || 'U' }}
              </a-avatar>
              <span class="user-name">{{ loginUserStore.loginUser.userName }}</span>
              <DownOutlined class="dropdown-icon" />
            </button>
            <template #overlay>
              <a-menu class="user-dropdown-menu">
                <template v-for="item in userMenuItems" :key="item.key">
                  <a-menu-divider v-if="item.divider" />
                  <a-menu-item v-else @click="item.action">
                    <component :is="item.icon" class="menu-icon" />
                    <span>{{ item.label }}</span>
                  </a-menu-item>
                </template>
              </a-menu>
            </template>
          </a-dropdown>
        </div>

        <!-- Login Button -->
        <RouterLink v-else to="/user/login" class="login-btn">
          登录
        </RouterLink>

        <!-- Mobile Menu Toggle -->
        <button class="mobile-menu-toggle" @click="isMobileMenuOpen = !isMobileMenuOpen">
          <span class="hamburger" :class="{ 'open': isMobileMenuOpen }">
            <span></span>
            <span></span>
            <span></span>
          </span>
        </button>
      </div>
    </div>

    <!-- Mobile Menu -->
    <div class="mobile-menu" :class="{ 'open': isMobileMenuOpen }">
      <nav class="mobile-nav">
        <RouterLink
          v-for="item in navItems"
          :key="item.key"
          :to="item.key"
          class="mobile-nav-link"
          :class="{ 'active': isActive(item.key) }"
          @click="isMobileMenuOpen = false"
        >
          <component :is="item.icon" />
          <span>{{ item.label }}</span>
        </RouterLink>
        
        <template v-if="loginUserStore.loginUser.id">
          <div class="mobile-divider"></div>
          <RouterLink to="/personal" class="mobile-nav-link" @click="isMobileMenuOpen = false">
            <UserOutlined />
            <span>个人中心</span>
          </RouterLink>
          <RouterLink to="/points/detail" class="mobile-nav-link" @click="isMobileMenuOpen = false">
            <WalletOutlined />
            <span>积分明细</span>
          </RouterLink>
          <button class="mobile-nav-link logout" @click="doLogout">
            <LogoutOutlined />
            <span>退出登录</span>
          </button>
        </template>
        <template v-else>
          <div class="mobile-divider"></div>
          <RouterLink to="/user/login" class="mobile-nav-link login" @click="isMobileMenuOpen = false">
            <span>登录账号</span>
          </RouterLink>
        </template>
      </nav>
    </div>
  </header>
</template>

<style scoped>
.modern-header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 1000;
  height: 72px;
  transition: all 0.3s ease;
}

.modern-header.scrolled {
  background: var(--bg-elevated);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-bottom: 1px solid var(--border-light);
  box-shadow: var(--shadow-sm);
}

.header-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 var(--space-6);
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

/* Logo */
.logo-link {
  text-decoration: none;
}

.logo {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.logo-icon {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, var(--primary-500), var(--primary-600));
  border-radius: var(--radius-lg);
  color: white;
  font-size: 20px;
  box-shadow: 0 4px 14px rgba(99, 102, 241, 0.4);
}

.logo-text {
  font-size: 1.5rem;
  font-weight: 700;
  background: linear-gradient(135deg, var(--text-primary), var(--primary-500));
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

/* Desktop Navigation */
.desktop-nav {
  display: flex;
  align-items: center;
  gap: var(--space-1);
}

.nav-link {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-4);
  color: var(--text-secondary);
  text-decoration: none;
  font-size: 0.9375rem;
  font-weight: 500;
  border-radius: var(--radius-lg);
  transition: all 0.2s ease;
}

.nav-link:hover {
  color: var(--text-primary);
  background: var(--bg-tertiary);
}

.nav-link.active {
  color: var(--primary-500);
  background: rgba(99, 102, 241, 0.1);
}

.nav-icon {
  font-size: 16px;
}

/* Header Actions */
.header-actions {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.icon-btn {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: transparent;
  border: 1px solid var(--border-light);
  border-radius: var(--radius-lg);
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.2s ease;
}

.icon-btn:hover {
  background: var(--bg-tertiary);
  border-color: var(--border-medium);
  color: var(--text-primary);
}

/* User Menu */
.user-btn {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-1) var(--space-2) var(--space-1) var(--space-1);
  background: var(--bg-tertiary);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-full);
  cursor: pointer;
  transition: all 0.2s ease;
}

.user-btn:hover {
  background: var(--bg-secondary);
  border-color: var(--border-medium);
}

.user-avatar {
  border: 2px solid var(--border-light);
}

.user-name {
  font-size: 0.875rem;
  font-weight: 500;
  color: var(--text-primary);
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dropdown-icon {
  font-size: 12px;
  color: var(--text-muted);
  transition: transform 0.2s ease;
}

.user-btn:hover .dropdown-icon {
  transform: rotate(180deg);
}

/* Login Button */
.login-btn {
  padding: var(--space-2) var(--space-5);
  background: linear-gradient(135deg, var(--primary-500), var(--primary-600));
  color: white;
  text-decoration: none;
  font-size: 0.9375rem;
  font-weight: 500;
  border-radius: var(--radius-lg);
  transition: all 0.2s ease;
  box-shadow: 0 4px 14px rgba(99, 102, 241, 0.4);
}

.login-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(99, 102, 241, 0.5);
}

/* Mobile Menu Toggle */
.mobile-menu-toggle {
  display: none;
  width: 40px;
  height: 40px;
  align-items: center;
  justify-content: center;
  background: transparent;
  border: none;
  cursor: pointer;
}

.hamburger {
  display: flex;
  flex-direction: column;
  gap: 5px;
  width: 24px;
}

.hamburger span {
  display: block;
  height: 2px;
  background: var(--text-primary);
  border-radius: 2px;
  transition: all 0.3s ease;
}

.hamburger span:nth-child(1) { width: 100%; }
.hamburger span:nth-child(2) { width: 75%; }
.hamburger span:nth-child(3) { width: 50%; }

.hamburger.open span:nth-child(1) {
  transform: rotate(45deg) translate(5px, 5px);
}

.hamburger.open span:nth-child(2) {
  opacity: 0;
}

.hamburger.open span:nth-child(3) {
  width: 100%;
  transform: rotate(-45deg) translate(5px, -5px);
}

/* Mobile Menu */
.mobile-menu {
  display: none;
  position: absolute;
  top: 72px;
  left: 0;
  right: 0;
  background: var(--bg-elevated);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-bottom: 1px solid var(--border-light);
  padding: var(--space-4);
  transform: translateY(-100%);
  opacity: 0;
  visibility: hidden;
  transition: all 0.3s ease;
}

.mobile-menu.open {
  transform: translateY(0);
  opacity: 1;
  visibility: visible;
}

.mobile-nav {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.mobile-nav-link {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  color: var(--text-secondary);
  text-decoration: none;
  font-size: 1rem;
  font-weight: 500;
  border-radius: var(--radius-lg);
  transition: all 0.2s ease;
  background: transparent;
  border: none;
  cursor: pointer;
  width: 100%;
  text-align: left;
}

.mobile-nav-link:hover,
.mobile-nav-link.active {
  color: var(--primary-500);
  background: rgba(99, 102, 241, 0.1);
}

.mobile-nav-link.login {
  background: linear-gradient(135deg, var(--primary-500), var(--primary-600));
  color: white;
  justify-content: center;
}

.mobile-nav-link.logout {
  color: var(--error-500);
}

.mobile-divider {
  height: 1px;
  background: var(--border-light);
  margin: var(--space-2) 0;
}

/* User Dropdown Menu */
:global(.user-dropdown-menu) {
  min-width: 180px;
  padding: var(--space-2);
  background: var(--bg-primary) !important;
  border: 1px solid var(--border-medium);
  border-radius: var(--radius-xl) !important;
  box-shadow: var(--shadow-xl) !important;
}

:global(.user-dropdown-menu .ant-dropdown-menu-item) {
  padding: var(--space-2) var(--space-3);
  border-radius: var(--radius-lg);
  color: var(--text-primary);
  background: transparent !important;
  transition: all 0.2s ease;
}

:global(.user-dropdown-menu .ant-dropdown-menu-item:hover) {
  background: var(--bg-tertiary) !important;
  color: var(--primary-500);
}

:global(.user-dropdown-menu .ant-dropdown-menu-item-active) {
  background: transparent !important;
}

:global(.user-dropdown-menu .ant-dropdown-menu-item-selected) {
  background: transparent !important;
  color: var(--text-primary);
}

:global(.user-dropdown-menu .ant-dropdown-menu-item-divider) {
  background: var(--border-light);
  margin: var(--space-2) 0;
}

.menu-icon {
  margin-right: var(--space-2);
  font-size: 16px;
}

/* Responsive */
@media (max-width: 768px) {
  .desktop-nav {
    display: none;
  }

  .mobile-menu-toggle {
    display: flex;
  }

  .mobile-menu {
    display: block;
  }

  .user-name {
    display: none;
  }

  .dropdown-icon {
    display: none;
  }

  .header-container {
    padding: 0 var(--space-4);
  }
}

@media (max-width: 480px) {
  .logo-text {
    display: none;
  }

  .modern-header {
    height: 64px;
  }

  .mobile-menu {
    top: 64px;
  }
}
</style>
