<template>
  <a-layout class="basic-layout">
    <!-- 顶部导航栏 -->
    <GlobalHeader />
    <!-- 主要内容区域 -->
    <a-layout-content class="main-content">
      <router-view />
    </a-layout-content>
    <!-- 底部版权信息 -->
    <GlobalFooter />
  </a-layout>
</template>

<script setup lang="ts">
import GlobalHeader from '@/components/GlobalHeader.vue'
import GlobalFooter from '@/components/GlobalFooter.vue'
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

/* 移动端响应式 */
@media (max-width: 768px) {
  .main-content {
    margin-top: 56px; /* 移动端导航栏高度 */
    min-height: calc(100vh - 56px);
  }
}

@media (max-width: 480px) {
  .main-content {
    margin-top: 52px; /* 小屏幕导航栏高度 */
    min-height: calc(100vh - 52px);
  }
}
</style>
