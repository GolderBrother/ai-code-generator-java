<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import ModernHeader from '@/components/ModernHeader.vue'
import GlobalFooter from '@/components/GlobalFooter.vue'

const route = useRoute()

// 判断是否为对话页面（对话页面不显示header和footer，因为对话页面有自己的布局）
const isChatPage = computed(() => route.path.startsWith('/app/chat/'))
</script>

<template>
  <div class="modern-layout">
    <!-- Header - 对话页面不显示 -->
    <ModernHeader v-if="!isChatPage" />
    
    <!-- Main Content -->
    <main class="main-content" :class="{ 'chat-page': isChatPage }">
      <router-view />
    </main>
    
    <!-- Footer - 对话页面不显示 -->
    <GlobalFooter v-if="!isChatPage" />
  </div>
</template>

<style scoped>
.modern-layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--bg-primary);
}

.main-content {
  flex: 1;
  width: 100%;
}

.main-content:not(.chat-page) {
  padding-top: 72px; /* Header height */
}

.main-content.chat-page {
  padding-top: 0;
  height: 100vh;
  overflow: hidden;
}

/* Responsive */
@media (max-width: 480px) {
  .main-content:not(.chat-page) {
    padding-top: 64px;
  }
}
</style>
