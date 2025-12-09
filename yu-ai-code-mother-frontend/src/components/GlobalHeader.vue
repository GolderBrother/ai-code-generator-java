<template>
  <a-layout-header class="header" :class="{ 'scroll': isSticky }">
    <div class="header-container">
      <a-row :wrap="false" style="width: 100%;">
        <!-- 左侧：Logo和标题 -->
        <a-col flex="200px" style="justify-content: flex-start;">
          <RouterLink to="/">
            <div class="header-left">
              <img class="logo" src="@/assets/aiAvatar.png" alt="Idea" />
              <h1 class="site-title">Idea</h1>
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
        <a-col style="justify-content: flex-end;">
          <div class="user-login-status">
            <a-dropdown placement="bottomRight">
              <a-button type="text" class="theme-btn" title="主题">
                ✨
              </a-button>
              <template #overlay>
                <a-menu @click="onThemeMenuClick">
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
                    <a-menu-divider />
                    <a-menu-item @click="router.push('/points/detail')">
                      💰 积分明细
                    </a-menu-item>
                    <a-menu-item @click="router.push('/points/sign-in')">
                      ✍️ 每日签到
                    </a-menu-item>
                    <a-menu-item @click="router.push('/points/invite')">
                      👥 邀请好友
                    </a-menu-item>
                    <a-menu-divider />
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
  FileTextOutlined,
  PictureOutlined,
} from '@ant-design/icons-vue'

const loginUserStore = useLoginUserStore()
const themeStore = useThemeStore()
const onThemeChange = (val: ThemeMode) => {
  themeStore.setMode(val)
}
const onThemeMenuClick: MenuProps['onClick'] = ({ key }) => {
  onThemeChange(key as ThemeMode)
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
  {
    key: '/image-to-code',
    icon: () => h(PictureOutlined),
    label: '图片转代码',
    title: '图片转代码',
  },
  {
    key: 'docs',
    icon: () => h(FileTextOutlined),
    label: '使用文档',
    title: '使用文档',
    children: [
      {
        key: '/docs/quick-start',
        label: '快速开始',
        title: '快速开始',
      },
      {
        key: '/docs/api',
        label: 'API文档',
        title: 'API文档',
      },
      {
        key: '/docs/faq',
        label: '常见问题',
        title: '常见问题',
      },
    ],
  },
  {
    key: '/about',
    icon: () => h(InfoCircleOutlined),
    label: '关于我们',
    title: '关于我们',
  },
  {
    key: 'more',
    icon: () => h('span', '⋯'),
    label: '更多',
    title: '更多',
    children: [
      {
        key: 'points-submenu',
        icon: () => h('span', '💰'),
        label: '积分中心',
        title: '积分中心',
        children: [
          {
            key: '/points/sign-in',
            label: '每日签到',
            title: '每日签到',
          },
          {
            key: '/points/invite',
            label: '邀请好友',
            title: '邀请好友',
          },
          {
            key: '/points/detail',
            label: '积分明细',
            title: '积分明细',
          },
        ],
      },
      // 管理员菜单（仅管理员可见）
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
    ],
  },
]

// 深拷贝菜单项（避免修改原始数据）
const deepCloneMenus = (menus: any[]): any[] => {
  return menus.map(menu => {
    const cloned = { ...menu }
    if (cloned.children) {
      cloned.children = deepCloneMenus(cloned.children)
    }
    return cloned
  })
}

// 递归过滤菜单项
const filterMenus = (menus: any[]): any[] => {
  return menus.filter((menu) => {
    const menuKey = menu?.key as string
    
    // 过滤管理员菜单
    if (menuKey?.startsWith('/admin')) {
      const loginUser = loginUserStore.loginUser
      if (!loginUser || loginUser.userRole !== 'admin') {
        return false
      }
    }
    
    // 递归过滤子菜单
    if (menu.children && menu.children.length > 0) {
      menu.children = filterMenus(menu.children)
      // 如果子菜单全部被过滤掉，且不是积分中心，则隐藏父菜单
      if (menu.children.length === 0 && menuKey !== 'points-submenu' && menuKey !== 'more') {
        return false
      }
    }
    
    return true
  })
}

// 展示在菜单的路由数组
const menuItems = computed<MenuProps['items']>(() => {
  // 先深拷贝，再过滤
  const clonedItems = deepCloneMenus(originItems)
  return filterMenus(clonedItems)
})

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
  background: var(--header-bg) !important;
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  border-bottom: 1px solid var(--header-border);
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
  background: var(--header-bg) !important;
  backdrop-filter: blur(25px) !important;
  -webkit-backdrop-filter: blur(25px) !important;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15) !important;
  border-bottom: 1px solid var(--header-border) !important;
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
  color: var(--text);
  letter-spacing: -0.5px;
  transition: font-size 0.3s ease;
}

.scroll .site-title {
  font-size: 18px;
}

.ant-menu-horizontal {
  border-bottom: none !important;
}



.user-login-status {
  display: flex;
  align-items: center;
  gap: 12px;
  color: var(--text);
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

/* 桌面端 - 大屏幕 */
@media (min-width: 1200px) {
  .header-container {
    max-width: 2100px;
    padding: 0 32px;
  }

  .site-title {
    font-size: 22px;
  }

  .logo {
    height: 52px;
    width: 52px;
  }
}

/* 平板端 - 横屏 */
@media (max-width: 1024px) and (min-width: 769px) {
  .header-container {
    padding: 0 24px;
  }

  .site-title {
    font-size: 19px;
  }

  .logo {
    height: 44px;
    width: 44px;
  }

  .ant-menu-horizontal {
    font-size: 15px;
  }

  .user-login-status {
    gap: 10px;
  }
}

/* 平板端 - 竖屏 */
@media (max-width: 768px) and (min-width: 481px) {
  .header {
    padding: 0 20px !important;
    height: 58px !important;
    line-height: 58px !important;
  }

  :deep(.ant-layout-header) {
    height: 58px !important;
    line-height: 58px !important;
  }

  :deep(.ant-menu-horizontal) {
    line-height: 58px !important;
  }

  .site-title {
    font-size: 17px;
  }

  .scroll .site-title {
    font-size: 15px;
  }

  .logo {
    height: 40px;
    width: 40px;
  }

  .scroll .logo {
    transform: scale(0.85);
  }

  .ant-menu-horizontal {
    font-size: 14px;
  }

  .user-login-status {
    gap: 8px;
  }

  .header-container {
    padding: 0 20px;
  }
}

/* 移动端 - 大屏手机 */
@media (max-width: 480px) {
  .header {
    padding: 0 16px !important;
    height: 54px !important;
    line-height: 54px !important;
  }

  :deep(.ant-layout-header) {
    height: 54px !important;
    line-height: 54px !important;
  }

  :deep(.ant-menu-horizontal) {
    line-height: 54px !important;
  }

  .site-title {
    font-size: 15px;
  }

  .scroll .site-title {
    font-size: 13px;
  }

  .logo {
    height: 36px;
    width: 36px;
  }

  .scroll .logo {
    transform: scale(0.8);
  }

  .ant-menu-horizontal {
    font-size: 13px;
  }

  .user-login-status {
    gap: 6px;
  }

  .header-container {
    padding: 0 16px;
  }

  /* 简化菜单项显示 */
  :deep(.ant-menu-horizontal .ant-menu-item) {
    padding: 0 8px;
  }
}

/* 移动端 - 小屏手机 */
@media (max-width: 360px) {
  .header {
    padding: 0 12px !important;
    height: 50px !important;
    line-height: 50px !important;
  }

  :deep(.ant-layout-header) {
    height: 50px !important;
    line-height: 50px !important;
  }

  :deep(.ant-menu-horizontal) {
    line-height: 50px !important;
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
    gap: 4px;
  }

  .header-container {
    padding: 0 12px;
  }

  :deep(.ant-menu-horizontal .ant-menu-item) {
    padding: 0 6px;
  }

  .theme-btn {
    font-size: 16px;
  }
}

/* 暗色主题样式 */
:global(.theme-dark) .header {
  background: rgba(15, 23, 42, 0.85) !important;
  border-bottom: 1px solid #334155;
}

:global(.theme-dark) .scroll {
  background: rgba(15, 23, 42, 0.98) !important;
  border-bottom: 1px solid #475569 !important;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3) !important;
}

:global(.theme-dark) .site-title {
  color: #f1f5f9;
}
















</style>
