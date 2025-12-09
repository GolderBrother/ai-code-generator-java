<template>
  <a-layout class="basic-layout">
    <!-- 顶部导航栏 -->
    <GlobalHeader />
    <!-- 主要内容区域 -->
    <a-layout-content class="main-content">
      <router-view />
    </a-layout-content>
    <!-- 底部版权信息 (对话页面不显示) -->
    <GlobalFooter v-if="!isChatPage" />
  </a-layout>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import GlobalHeader from '@/components/GlobalHeader.vue'
import GlobalFooter from '@/components/GlobalFooter.vue'

const route = useRoute()

// 判断是否为对话页面
const isChatPage = computed(() => {
  return route.path.startsWith('/app/chat/')
})
</script>

<style scoped>
.basic-layout {
  background: none;
}

.main-content {
  width: 100%;
  padding: 0;
  background: none;
  margin: 0;
  margin-top: 64px; /* 预留顶部导航栏高度 */
  min-height: calc(100vh - 64px); /* 确保内容区域占满剩余高度 */
}

/* 响应式设计 */

/* 桌面端 - 大屏幕 */
@media (min-width: 1200px) {
  .main-content {
    margin-top: 64px;
    min-height: calc(100vh - 64px);
  }
}

/* 平板端 - 横屏 */
@media (max-width: 1024px) and (min-width: 769px) {
  .main-content {
    margin-top: 64px;
    min-height: calc(100vh - 64px);
  }
}

/* 平板端 - 竖屏 */
@media (max-width: 768px) and (min-width: 481px) {
  .main-content {
    margin-top: 58px;
    min-height: calc(100vh - 58px);
  }
}

/* 移动端 - 大屏手机 */
@media (max-width: 480px) {
  .main-content {
    margin-top: 54px;
    min-height: calc(100vh - 54px);
  }
}

/* 移动端 - 小屏手机 */
@media (max-width: 360px) {
  .main-content {
    margin-top: 50px;
    min-height: calc(100vh - 50px);
  }
}
</style>
