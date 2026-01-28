import { createRouter, createWebHistory } from 'vue-router'
import ModernHomePage from '@/pages/ModernHomePage.vue'
import QuickStartPage from '@/pages/QuickStartPage.vue'
import AboutPage from '@/pages/AboutPage.vue'
import PersonalCenterPage from '@/pages/PersonalCenterPage.vue'
import PointsMallPage from '@/pages/PointsMallPage.vue'
import PointsHistoryPage from '@/pages/PointsHistoryPage.vue'
import EditProfilePage from '@/pages/EditProfilePage.vue'
import UserLoginPage from '@/pages/user/UserLoginPage.vue'
import UserRegisterPage from '@/pages/user/UserRegisterPage.vue'
import UserManagePage from '@/pages/admin/UserManagePage.vue'
import UserAddPage from '@/pages/admin/UserAddPage.vue'
import UserEditPage from '@/pages/admin/UserEditPage.vue'
import AppManagePage from '@/pages/admin/AppManagePage.vue'
import AppChatPage from '@/pages/app/AppChatPage.vue'
// import AppChatPage from '@/pages/app/AppChatPage_old.vue'
import AppEditPage from '@/pages/app/AppEditPage.vue'
import ChatManagePage from "@/pages/admin/ChatManagePage.vue";
// 文档页面
import QuickStartDoc from '@/pages/docs/QuickStartDoc.vue'
import APIDoc from '@/pages/docs/APIDoc.vue'
import FAQDoc from '@/pages/docs/FAQDoc.vue'
// 用户相关页面
import UserResetPasswordPage from '@/pages/user/UserResetPasswordPage.vue'
// 积分相关页面
import SignInPage from '@/pages/points/SignInPage.vue'
import InvitePage from '@/pages/points/InvitePage.vue'
import PointsDetailPage from '@/pages/points/PointsDetailPage.vue'
// 图片转代码页面
import ImageToCodePage from '@/views/ImageToCodePage.vue'
// 版本管理页面按需加载
const AppVersionsPage = () => import('@/pages/app/AppVersionsPage.vue')

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: '主页',
      component: ModernHomePage,
    },
    {
      path: '/quick-start',
      name: '快速上手',
      component: QuickStartPage,
    },
    {
      path: '/about',
      name: '关于我们',
      component: AboutPage,
    },
    {
      path: '/personal',
      name: '个人中心',
      component: PersonalCenterPage,
    },
    {
      path: '/points-mall',
      name: '积分商城',
      component: PointsMallPage,
    },
    {
      path: '/points-history',
      name: '积分详情',
      component: PointsHistoryPage,
    },
    {
      path: '/edit-profile',
      name: '编辑个人信息',
      component: EditProfilePage,
    },
    {
      path: '/user/login',
      name: '用户登录',
      component: UserLoginPage,
    },
    {
      path: '/user/register',
      name: '用户注册',
      component: UserRegisterPage,
    },
    {
      path: '/admin/userManage',
      name: '用户管理',
      component: UserManagePage,
    },
    {
      path: '/admin/user/add',
      name: '添加用户',
      component: UserAddPage,
    },
    {
      path: '/admin/user/edit/:id',
      name: '编辑用户',
      component: UserEditPage,
    },
    {
      path: '/admin/appManage',
      name: '应用管理',
      component: AppManagePage,
    },
    {
      path: '/admin/chatManage',
      name: '对话管理',
      component: ChatManagePage,
    },
    {
      path: '/app/chat/:id',
      name: '应用对话',
      component: AppChatPage,
    },
    {
      path: '/app/edit/:id',
      name: '编辑应用',
      component: AppEditPage,
    },
    {
      path: '/app/:id/versions',
      name: '版本管理',
      component: AppVersionsPage,
    },
    {
      path: '/docs/quick-start',
      name: '快速开始文档',
      component: QuickStartDoc,
    },
    {
      path: '/docs/api',
      name: 'API文档',
      component: APIDoc,
    },
    {
      path: '/docs/faq',
      name: '常见问题',
      component: FAQDoc,
    },
    {
      path: '/user/reset-password',
      name: '重置密码',
      component: UserResetPasswordPage,
    },
    {
      path: '/points/sign-in',
      name: '每日签到',
      component: SignInPage,
    },
    {
      path: '/points/invite',
      name: '邀请好友',
      component: InvitePage,
    },
    {
      path: '/points/detail',
      name: '积分明细',
      component: PointsDetailPage,
    },
    {
      path: '/image-to-code',
      name: '图片转代码',
      component: ImageToCodePage,
    },
  ],
})

export default router
